package dev.hiarni.gimbo.air

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.pm.PackageInfoCompat
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

// App-Update von GitHub wie bei Gimbo Launcher (dort Updater.kt/ApkInstall.kt), gekürzt auf das eigene Update

data class UpdateInfo(val version: String, val url: String, val size: Long, val notes: List<String>)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Downloading(val info: UpdateInfo, val progress: Float) : UpdateState
    data class Installing(val info: UpdateInfo) : UpdateState
    data class Failed(val message: String, val info: UpdateInfo?) : UpdateState
}

object Updater {
    private const val API = "https://api.github.com/repos/Hiarni/Gimbo-Air/releases/latest"
    private const val EVERY = 3 * 60 * 60 * 1000L
    private const val ACTION = "dev.hiarni.gimbo.air.UPDATE"

    var state by mutableStateOf<UpdateState>(UpdateState.Idle)
        private set

    fun infoOf(s: UpdateState): UpdateInfo? = when (s) {
        is UpdateState.Available -> s.info
        is UpdateState.Downloading -> s.info
        is UpdateState.Installing -> s.info
        is UpdateState.Failed -> s.info
        else -> null
    }

    private val busy get() = state is UpdateState.Checking || state is UpdateState.Downloading || state is UpdateState.Installing

    /** Beim Öffnen der App: höchstens alle 3 Stunden bei GitHub fragen (blockiert, im Thread aufrufen). */
    fun checkIfDue(ctx: Context) {
        val p = ctx.getSharedPreferences("air", Context.MODE_PRIVATE)
        val age = System.currentTimeMillis() - p.getLong("updateChecked", 0)
        if (age in 0 until EVERY && state != UpdateState.Idle) return // nach einem Neustart der App einmal fragen, sonst alle 3 Stunden
        check(ctx)
    }

    /** Blockiert; im Thread aufrufen. */
    fun check(ctx: Context) {
        if (busy) return
        val before = infoOf(state)
        state = UpdateState.Checking
        val info = runCatching { latest() }
        ctx.getSharedPreferences("air", Context.MODE_PRIVATE).edit().putLong("updateChecked", System.currentTimeMillis()).apply()
        state = when {
            info.isFailure -> before?.let { UpdateState.Available(it) } ?: UpdateState.Failed(t("Keine Verbindung zu GitHub", "Can't reach GitHub"), null)
            info.getOrNull()?.let { newer(BuildConfig.VERSION_NAME, it.version) } == true -> UpdateState.Available(info.getOrNull()!!)
            else -> UpdateState.UpToDate
        }
    }

    /** Laden, prüfen, an Androids Installer geben (blockiert; im Thread aufrufen). */
    fun install(ctx: Context) {
        val info = infoOf(state) ?: return
        if (state is UpdateState.Downloading || state is UpdateState.Installing) return
        val app = ctx.applicationContext
        val file = File(File(app.cacheDir, "update").apply { mkdirs(); listFiles()?.forEach { it.delete() } }, "Gimbo-Air.apk")
        state = UpdateState.Downloading(info, 0f)
        val ok = runCatching { download(info, file) }.isSuccess
        if (!ok) {
            state = UpdateState.Failed(t("Download fehlgeschlagen", "Download failed"), info)
            return
        }
        // Nur ein neueres Gimbo Air; die Signatur prüft Android beim Installieren selbst (fremd signiert = abgelehnt)
        val pm = app.packageManager
        val archive = pm.getPackageArchiveInfo(file.path, 0)
        val installed = pm.getPackageInfo(app.packageName, 0)
        if (archive == null || archive.packageName != app.packageName ||
            PackageInfoCompat.getLongVersionCode(archive) <= PackageInfoCompat.getLongVersionCode(installed)
        ) {
            file.delete()
            state = UpdateState.Failed(t("Die Datei ist kein gültiges Update", "The file isn't a valid update"), info)
            return
        }
        state = UpdateState.Installing(info)
        runCatching { commit(app, file) }.onFailure { state = UpdateState.Failed(t("Installation fehlgeschlagen", "Installation failed"), info) }
        file.delete()
    }

    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 10_000
        readTimeout = 20_000
        setRequestProperty("User-Agent", "Gimbo-Air")
    }

    private fun latest(): UpdateInfo? {
        val c = open(API).apply { setRequestProperty("Accept", "application/vnd.github+json") }
        try {
            kotlin.check(c.responseCode == 200) { "HTTP ${c.responseCode}" }
            val root = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            if (root.optBoolean("draft") || root.optBoolean("prerelease")) return null
            val assets = root.optJSONArray("assets") ?: return null
            val apk = (0 until assets.length()).map { assets.getJSONObject(it) }.firstOrNull { it.optString("name").endsWith(".apk") } ?: return null
            val url = apk.getString("browser_download_url")
            kotlin.check(url.startsWith("https://")) { "url" }
            return UpdateInfo(root.getString("tag_name").removePrefix("v"), url, apk.optLong("size"), notes(root.optString("body")))
        } finally {
            c.disconnect()
        }
    }

    /** Hauptpunkte aus dem versteckten Block der Release-Notizen: „- Deutsch · English“. */
    fun notes(body: String): List<String> = body.lines().map { it.trim() }.filter { it.startsWith("- ") && " · " in it }.map {
        val text = it.removePrefix("- ")
        val cut = text.lastIndexOf(" · ")
        t(text.substring(0, cut), text.substring(cut + 3))
    }

    /** „0.4.0“ < „0.10.0“: Teile als Zahlen vergleichen. */
    fun newer(current: String, latest: String): Boolean {
        val a = current.split('.').map { it.toIntOrNull() ?: 0 }
        val b = latest.split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(a.size, b.size)) {
            val d = b.getOrElse(i) { 0 } - a.getOrElse(i) { 0 }
            if (d != 0) return d > 0
        }
        return false
    }

    private fun download(info: UpdateInfo, file: File) {
        val c = open(info.url)
        try {
            kotlin.check(c.responseCode == 200) { "HTTP ${c.responseCode}" }
            val total = if (info.size > 0) info.size else c.contentLength.toLong()
            var done = 0L
            var shown = -1
            c.inputStream.use { input ->
                file.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        val pct = if (total > 0) (done * 100 / total).toInt() else 0
                        if (pct != shown) {
                            shown = pct
                            state = UpdateState.Downloading(info, pct / 100f)
                        }
                    }
                }
            }
            kotlin.check(info.size <= 0 || file.length() == info.size) { "size" }
        } catch (e: Exception) {
            file.delete()
            throw e
        } finally {
            c.disconnect()
        }
    }

    private fun commit(ctx: Context, file: File) {
        val installer = ctx.packageManager.packageInstaller
        installer.mySessions.forEach { runCatching { installer.abandonSession(it.sessionId) } }
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply { setAppPackageName(ctx.packageName) }
        val id = installer.createSession(params)
        try {
            installer.openSession(id).use { session ->
                session.openWrite("base.apk", 0, file.length()).use { out ->
                    file.inputStream().use { it.copyTo(out) }
                    session.fsync(out)
                }
                // Mutable, damit das System Status und Bestätigungs-Abfrage eintragen kann
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
                session.commit(PendingIntent.getBroadcast(ctx, id, Intent(ctx, UpdateReceiver::class.java).setAction(ACTION), flags).intentSender)
            }
        } catch (e: Exception) {
            runCatching { installer.abandonSession(id) }
            throw e
        }
    }

    /** Rückmeldung des Installers: Bestätigung öffnen oder Fehler zeigen. Erfolg beendet die App ohnehin (neue Version startet). */
    class UpdateReceiver : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
                PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                    @Suppress("DEPRECATION")
                    val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
                    runCatching { ctx.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
                PackageInstaller.STATUS_SUCCESS -> Unit
                else -> state = UpdateState.Failed(t("Installation abgebrochen", "Installation cancelled"), infoOf(state))
            }
        }
    }
}
