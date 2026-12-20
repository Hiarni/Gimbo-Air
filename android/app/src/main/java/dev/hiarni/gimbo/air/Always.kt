package dev.hiarni.gimbo.air

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.FileObserver
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import kotlin.concurrent.thread

/**
 * „Immer verbunden“: Gimbo Air läuft als Dienst mit leiser, dauerhafter Benachrichtigung (ohne die lässt Android keine App
 * dauerhaft laufen). Änderungen am PC kommen über die offene Warte-Anfrage sofort, neue Dateien am Handy meldet ein
 * Ordner-Beobachter; nach 2 s Ruhe wird abgeglichen.
 */
class AlwaysService : Service() {
    @Volatile
    private var alive = true
    private var watchers: List<FileObserver> = emptyList()
    private val main = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    // Läuft gerade ein Abgleich, danach noch einmal: sonst bliebe z. B. ein Foto während eines langen Downloads bis zum 15-Minuten-Job liegen
    private val syncLater = object : Runnable {
        override fun run() {
            if (Air.busy) main.postDelayed(this, 2000) else thread { Air.sync(applicationContext) }
        }
    }

    // Nach dem Tiefschlaf: Die Pausen des Beobachters laufen nur, solange das Handy wach ist. Ohne Weckruf
    // klopft er sonst erst Minuten nach dem Aufwachen wieder beim PC an.
    private val wake = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) = Air.kick()
    }
    private val net = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = Air.kick()
        override fun onBlockedStatusChanged(network: Network, blocked: Boolean) {
            if (!blocked) Air.kick() // Netz nach dem Tiefschlaf wieder frei
        }
    }

    override fun onBind(intent: Intent?) = null

    override fun onCreate() {
        super.onCreate()
        ServiceCompat.startForeground(this, ID, note(Air.status.value), if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0)
        thread { Air.watch(applicationContext, retry = 30_000) { alive } } // beobachtet wird ab onStartCommand
        ContextCompat.registerReceiver(this, wake, IntentFilter(Intent.ACTION_SCREEN_ON), ContextCompat.RECEIVER_NOT_EXPORTED)
        runCatching { getSystemService(ConnectivityManager::class.java).registerDefaultNetworkCallback(net) }
        var last = ""
        scope.launch {
            Air.status.collect { s ->
                val text = text(s)
                if (text != last) {
                    last = text
                    getSystemService(NotificationManager::class.java).notify(ID, note(s))
                }
                if (s.phase == Phase.Synced) observe() // neue Ordner vom PC mit beobachten
            }
        }
    }

    // Bei jedem Start (auch App geöffnet), aber nur neu beobachten, wenn sich Air- oder Kamera-Ordner geändert haben: das Durchgehen kostet bei großen Ordnern
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (roots() != watched) observe()
        return START_STICKY
    }

    private var watched: List<Pair<File, String>>? = null

    private fun roots() = listOfNotNull(Air.folder(this) to ".gimbo", Air.cameraFolder(this)?.let { it to "." })

    override fun onDestroy() {
        alive = false
        Air.kick() // der Beobachter wartet vielleicht gerade: beenden statt bis zu 10 min weiterwarten
        runCatching { unregisterReceiver(wake) }
        runCatching { getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(net) }
        scope.cancel()
        main.removeCallbacks(syncLater)
        main.removeCallbacks(observeNow)
        watchers.forEach { it.stopWatching() }
        super.onDestroy()
    }

    /**
     * Jeden Ordner im Air-Ordner beobachten (FileObserver sieht keine Unterordner). Läuft nach jedem Abgleich und bei neuen Ordnern: die
     * Ordner im Hintergrund suchen (bei großen Ordnern sonst Ruckeln bis „App reagiert nicht“) und die Beobachter immer neu setzen (ein
     * gelöschter und neu angelegter Ordner gleichen Namens braucht einen neuen). Kurz gesammelt, damit 500 neue Ordner einen Durchlauf
     * machen und nicht 500, und nur der neueste Durchlauf zählt.
     */
    private fun observe() {
        main.removeCallbacks(observeNow)
        main.postDelayed(observeNow, 500)
    }

    private var observeGen = 0
    private val observeNow = Runnable {
        // Air-Ordner ohne eigene Hilfsdateien, Kamera-Ordner ohne versteckte (.pending-… entsteht, bevor das Foto fertig ist)
        val roots = roots().also { watched = it }
        val gen = ++observeGen
        thread {
            val dirs = roots.flatMap { (root, skip) ->
                root.walkTopDown().onEnter { it == root || !it.name.startsWith(skip) }.filter { it.isDirectory }.map { it to skip }.toList()
            }
            main.post { if (alive && gen == observeGen) watch(dirs) }
        }
    }

    private fun watch(dirs: List<Pair<File, String>>) {
        watchers.forEach { it.stopWatching() }
        watchers = dirs.map { (dir, skip) ->
            @Suppress("DEPRECATION") // der neuere Konstruktor (File) kommt erst mit Android 10
            object : FileObserver(dir.path, CLOSE_WRITE or MOVED_TO or MOVED_FROM or DELETE or CREATE) {
                override fun onEvent(event: Int, path: String?) {
                    if (path == null || path.startsWith(skip)) return // halbe Übertragungen und Papierkorb zählen nicht
                    if (event and CREATE != 0 && File(dir, path).isDirectory) main.post { if (alive) observe() }
                    main.removeCallbacks(syncLater)
                    main.postDelayed(syncLater, 2000)
                }
            }.apply { startWatching() }
        }
    }

    private fun text(s: Status): String {
        val pc = Air.pc(this)?.name ?: "PC"
        return when (s.phase) {
            Phase.Synced, Phase.Idle -> t("Verbunden mit $pc · alles abgeglichen", "Connected to $pc · all in sync")
            Phase.Syncing -> t("Gleicht mit $pc ab …", "Syncing with $pc …")
            Phase.Paused -> t("Am PC angehalten", "Paused on the PC")
            else -> t("Wartet auf $pc im WLAN", "Waiting for $pc on Wi-Fi")
        }
    }

    private fun note(s: Status): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, t("Immer verbunden", "Always connected"), NotificationManager.IMPORTANCE_MIN))
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_air)
            .setContentTitle("Gimbo Air")
            .setContentText(text(s))
            .setOngoing(true)
            .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            .build()
    }

    companion object {
        private const val ID = 2
        private const val CHANNEL = "always"

        fun enabled(ctx: Context) = ctx.getSharedPreferences("air", Context.MODE_PRIVATE).getBoolean("always", true)

        fun setEnabled(ctx: Context, on: Boolean) {
            ctx.getSharedPreferences("air", Context.MODE_PRIVATE).edit().putBoolean("always", on).apply()
            update(ctx)
        }

        /** Starten oder beenden, je nach Kopplung, Dateizugriff und Schalter. Aus dem Hintergrund lässt Android das Starten teils nicht zu. */
        fun update(ctx: Context) {
            val i = Intent(ctx, AlwaysService::class.java)
            if (enabled(ctx) && Air.pc(ctx) != null && Air.hasStorage(ctx)) runCatching { ctx.startForegroundService(i) } else ctx.stopService(i)
        }

        val xiaomi: Boolean get() = Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true) // auch Redmi und Poco

        fun batteryOk(ctx: Context) = ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)

        private fun details(ctx: Context) = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))

        /** Erste Seite, die das Gerät kennt; zuletzt die App-Info. */
        private fun start(ctx: Context, vararg intents: Intent) {
            for (i in intents.toList() + details(ctx)) if (runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
        }

        fun openAutostart(ctx: Context) = start(
            ctx,
            Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")),
        )

        fun openBattery(ctx: Context) = start(
            ctx,
            *(if (xiaomi) arrayOf(
                Intent().setComponent(ComponentName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"))
                    .putExtra("package_name", ctx.packageName).putExtra("package_label", t("Gimbo Air", "Gimbo Air")),
            ) else emptyArray()),
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + ctx.packageName)),
        )
    }
}
