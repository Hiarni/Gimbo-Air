package dev.hiarni.gimbo.air

import android.content.Context
import android.content.SharedPreferences
import android.media.MediaScannerConnection
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

enum class Phase { Idle, Searching, Syncing, Synced, Offline, Paused, Unpaired, NoFolder, NoPcFolder }

data class Progress(val name: String, val dir: Dir, val done: Long, val total: Long)

data class Status(
    val phase: Phase = Phase.Idle,
    val current: Progress? = null,
    val queued: Int = 0,
    /** Zurückgehaltene Löschungen (viele auf einmal): erst nach Bestätigung. */
    val held: Int = 0,
    val lastSync: Long = 0,
    /** Dateien dieses Abgleichs: geplant und schon fertig. */
    val total: Int = 0,
    val done: Int = 0,
    /** Downloads, die auf Platz am Handy warten. */
    val noSpace: Int = 0,
    /** Dateien, die sich nicht übertragen ließen (z. B. am PC gesperrt oder kein Platz dort), und eine davon beim Namen. */
    val failed: Int = 0,
    val failedName: String = "",
)

data class HistoryItem(val name: String, val dir: Dir, val time: Long)

/** Gekoppelter PC, wie beim Koppeln gemerkt. host/port ändern sich, der Fingerabdruck nie. */
data class Pc(val name: String, val fingerprint: String, val host: String, val port: Int, val token: String)

/** Zustand und Abläufe der App: Kopplung, Ordner, Abgleich. Ein Abgleich läuft nie doppelt. */
object Air {
    private val running = AtomicBoolean(false)

    val busy get() = running.get()

    /** Was der letzte Abgleich geändert hat, für die Meldung nach „Jetzt abgleichen“. */
    @Volatile
    var lastChanges = 0
        private set
    private val _status = MutableStateFlow(Status())
    private val _history = MutableStateFlow<List<HistoryItem>>(emptyList())
    val status: StateFlow<Status> = _status
    val history: StateFlow<List<HistoryItem>> = _history

    private fun prefs(ctx: Context): SharedPreferences = ctx.getSharedPreferences("air", Context.MODE_PRIVATE)

    fun pc(ctx: Context): Pc? = prefs(ctx).run {
        val fp = getString("fp", null) ?: return null
        Pc(getString("name", "PC")!!, fp, getString("host", "")!!, getInt("port", TCP_PORT), getString("token", "")!!)
    }

    // Entkoppeln vergisst nur den PC: Ordner, Kamera-Upload, Papierkorb, Einrichtung usw. bleiben wie eingestellt
    private fun savePc(ctx: Context, pc: Pc?) = prefs(ctx).edit().apply {
        if (pc == null) PC_KEYS.forEach(::remove) else putString("name", pc.name).putString("fp", pc.fingerprint)
            .putString("host", pc.host).putInt("port", pc.port).putString("token", pc.token)
    }.apply()

    private val PC_KEYS = listOf("name", "fp", "host", "port", "token")

    /** Fortschritt zeigen (Karte in der App, Benachrichtigung im Hintergrund). */
    fun showProgress(ctx: Context) = prefs(ctx).getBoolean("progress", true)

    fun setShowProgress(ctx: Context, on: Boolean) {
        prefs(ctx).edit().putBoolean("progress", on).apply()
        if (!on) Notify.cancel(ctx)
    }

    /** Spalten im Datei-Raster (2 = groß bis 6 = klein), per +/− oder zwei Fingern. */
    fun columns(ctx: Context) = prefs(ctx).getInt("columns", 3).coerceIn(MIN_COLUMNS, MAX_COLUMNS)

    fun setColumns(ctx: Context, n: Int) = prefs(ctx).edit().putInt("columns", n).apply()

    fun sort(ctx: Context) = runCatching { Sort.valueOf(prefs(ctx).getString("sort", null)!!) }.getOrDefault(Sort.Name)

    fun setSort(ctx: Context, s: Sort) = prefs(ctx).edit().putString("sort", s.name).apply()

    /** Wie viele Kamera-Dateien schon am PC sind (laut dem gemerkten Stand). */
    fun cameraSent(ctx: Context): Int {
        val pc = pc(ctx) ?: return 0
        return cameraFolder(ctx)?.let { cameraBase(ctx, pc, it).size } ?: 0
    }

    // Stand je PC und Kamera-Ordner: läuft beim PC-Wechsel noch ein Upload zum alten, gälte sonst alles auch für den neuen als geschickt
    private fun cameraId(pc: Pc, cam: File) = pc.fingerprint + "|" + cam.path

    private fun cameraBase(ctx: Context, pc: Pc, cam: File): Map<String, Base> {
        val (id, sent) = BaseFile.read(File(ctx.filesDir, "kamera.json")) ?: return emptyMap()
        if (id == cam.path) return sent // bis 1.4.0 ohne PC
        return if (id.startsWith(pc.fingerprint + "|")) rebase(sent, id.substringAfter('|'), cam.path) else emptyMap()
    }

    /** Kamera-Upload: dieser Ordner am Handy geht nur zum PC (null = aus). */
    fun cameraFolder(ctx: Context) = if (prefs(ctx).getBoolean("cameraOff", false)) null else lastCamera(ctx)

    /** Zuletzt gewählter Kamera-Ordner, auch wenn der Upload gerade aus ist: beim Einschalten gilt wieder derselbe. */
    fun lastCamera(ctx: Context) = prefs(ctx).getString("camera", null)?.let(::File)

    fun setCameraFolder(ctx: Context, f: File?) {
        prefs(ctx).edit().putBoolean("cameraOff", f == null).apply { if (f != null) putString("camera", f.path) }.apply()
        AlwaysService.update(ctx) // neuen Ordner beobachten
    }

    /** Verlauf führen (Liste der Übertragungen). Aus: nichts wird mehr festgehalten, die alte Liste ist weg. */
    fun keepHistory(ctx: Context) = prefs(ctx).getBoolean("history", true)

    /** So viele Tage bleibt Gelöschtes im Papierkorb; 0 = gleich nach dem Abgleich endgültig weg. */
    fun binDays(ctx: Context) = prefs(ctx).getInt("binDays", 30).coerceIn(0, BIN_DAYS.last())

    /** Gilt ab dem nächsten Abgleich: wer sich beim Tippen verzählt, verliert so nichts. */
    fun setBinDays(ctx: Context, days: Int) = prefs(ctx).edit().putInt("binDays", days).apply()

    fun setKeepHistory(ctx: Context, on: Boolean) {
        prefs(ctx).edit().putBoolean("history", on).apply()
        if (!on) clearHistory(ctx)
    }

    /** Ist die App gerade sichtbar? Dann zeigt sie den Fortschritt selbst, ohne Benachrichtigung. */
    @Volatile
    var visible = false

    fun folder(ctx: Context): File = File(prefs(ctx).getString("folder", null) ?: File(Environment.getExternalStorageDirectory(), "Gimbo Air").path)

    fun setFolder(ctx: Context, f: File) {
        prefs(ctx).edit().putString("folder", f.path).apply()
        AlwaysService.update(ctx) // neuen Ordner beobachten
        syncSoon(ctx)
    }

    /** Darf die App Dateien lesen und schreiben? (ab Android 11 „Zugriff auf alle Dateien“) */
    fun hasStorage(ctx: Context): Boolean = if (Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager()
    else ctx.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED

    fun store(ctx: Context) = FolderStore(folder(ctx)) { f ->
        MediaScannerConnection.scanFile(ctx.applicationContext, arrayOf(f.path), null, null) // Galerie und andere Apps sehen es sofort
    }

    fun deviceName(ctx: Context): String =
        Settings.Global.getString(ctx.contentResolver, Settings.Global.DEVICE_NAME)?.takeIf { it.isNotBlank() } ?: Build.MODEL

    /** Ziele für „GIMBO-AIR?“: allgemeiner Broadcast und der des aktuellen WLANs. */
    fun broadcastTargets(ctx: Context): List<InetAddress> {
        val out = mutableListOf<InetAddress>(InetAddress.getByName("255.255.255.255"))
        val cm = ctx.getSystemService(ConnectivityManager::class.java)
        cm.getLinkProperties(cm.activeNetwork)?.linkAddresses?.forEach { la ->
            val a = la.address as? Inet4Address ?: return@forEach
            val ip = a.address.fold(0) { acc, b -> (acc shl 8) or (b.toInt() and 0xff) }
            val mask = if (la.prefixLength == 0) 0 else -1 shl (32 - la.prefixLength)
            val bc = ip or mask.inv()
            out += InetAddress.getByAddress(byteArrayOf((bc ushr 24).toByte(), (bc ushr 16).toByte(), (bc ushr 8).toByte(), bc.toByte()))
        }
        return out
    }

    fun newToken(): String = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also { SecureRandom().nextBytes(it) })

    /** Erst speichern, wenn beide Seiten die Zahl bestätigt haben. */
    fun confirmPair(ctx: Context, found: FoundPc, token: String) {
        savePc(ctx, Pc(found.name, found.fingerprint, found.host, found.port, token))
        stopWaiting()
        File(ctx.filesDir, "base.json").delete()
        File(ctx.filesDir, "kamera.json").delete() // neuer PC: Fotos noch einmal schicken
        _status.update { Status() }
        Background.setup(ctx)
        AlwaysService.update(ctx)
        syncSoon(ctx)
    }

    /** Entkoppeln: am PC abmelden (wenn erreichbar) und alles vergessen. Dateien bleiben auf beiden Seiten. false = der PC weiß noch nichts davon. */
    fun unpair(ctx: Context): Boolean {
        val pc = pc(ctx) ?: return true
        val told = runCatching {
            connect(ctx, pc)?.use {
                try {
                    it.hello(pc.token)
                } catch (e: RemoteError) {
                    if (e.code == "unpaired") return@use true
                    if (e.code != "paused") throw e // angehalten: abmelden geht trotzdem
                }
                it.call(JSONObject().put("op", "unpair"))
                true
            }
        }.getOrNull() ?: false
        savePc(ctx, null)
        stopWaiting()
        File(ctx.filesDir, "base.json").delete()
        File(ctx.filesDir, "kamera.json").delete() // neuer PC: Fotos noch einmal schicken
        AlwaysService.update(ctx)
        _status.update { Status(phase = Phase.Unpaired) }
        return told
    }

    /** Im WLAN (oder am Kabel)? Nur dort kann der PC sein; unterwegs gar nicht erst suchen, das hält den Mobilfunk in Ruhe. */
    fun onLan(ctx: Context): Boolean {
        val cm = ctx.getSystemService(ConnectivityManager::class.java)
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    private val kick = Object()

    /** Neues Netz: wartende Beobachter sofort weiterprobieren lassen. */
    fun kick() = synchronized(kick) { kick.notifyAll() }

    /** Erst die zuletzt bekannte Adresse, sonst im WLAN suchen (nur der PC mit dem gemerkten Fingerabdruck). */
    fun connect(ctx: Context, pc: Pc): AirClient? {
        if (!onLan(ctx)) return null
        if (pc.host.isNotEmpty()) runCatching { return AirClient.connect(pc.host, pc.port, pc.fingerprint) }
        val f = discover(broadcastTargets(ctx)).firstOrNull { it.fingerprint == pc.fingerprint } ?: return null
        prefs(ctx).edit().putString("host", f.host).putInt("port", f.port).putString("name", f.name).apply()
        return runCatching { AirClient.connect(f.host, f.port, pc.fingerprint) }.getOrNull()
    }

    /** Im Hintergrund abgleichen lassen (Job, braucht WLAN). */
    fun syncSoon(ctx: Context) = Background.now(ctx)

    private val again = AtomicBoolean(false)

    /** „Trotzdem abgleichen“ getippt, während einer lief: gilt für den angehängten. */
    private val allowNext = AtomicBoolean(false)

    /** Ein Abgleich, blockierend; false, wenn schon einer lief: der hängt dann noch einen an (er hat vielleicht schon den alten Ordner gelesen). */
    fun sync(ctx: Context, allowMassDelete: Boolean = false): Boolean {
        var allow = allowMassDelete
        var ran = false
        while (true) {
            if (!running.compareAndSet(false, true)) {
                if (allow) allowNext.set(true)
                again.set(true)
                if (running.get() || !again.getAndSet(false)) return ran
                allow = false
                continue // genau dazwischen fertig geworden
            }
            again.set(false)
            syncNow(ctx, allowNext.getAndSet(false) || allow)
            ran = true
            allow = false
            if (!again.getAndSet(false)) return true
        }
    }

    /** So lange am Stück schickt der Kamera-Upload, dann kommt erst wieder der Air-Ordner dran: sonst wartete der beim ersten Mal stundenlang auf das letzte Foto. */
    private const val CAMERA_SLICE = 60_000_000_000L

    /** Der letzte Abgleich war nur ein Abschnitt des Kamera-Uploads: [lastChanges] zählt weiter. */
    private var continued = false

    /** In der App gelöscht, verschoben oder umbenannt: bis zum nächsten gelungenen Abgleich merken, auch wenn der PC gerade aus ist. */
    @Synchronized
    fun markGone(ctx: Context, files: List<File>) {
        val root = folder(ctx)
        val paths = files.filter { it.startsWith(root) }.map { it.relativeTo(root).invariantSeparatorsPath }
        prefs(ctx).edit().putStringSet("gone", gone(ctx) + paths).apply()
    }

    private fun gone(ctx: Context): Set<String> = prefs(ctx).getStringSet("gone", null)?.toSet().orEmpty()

    @Synchronized
    private fun forgetGone(ctx: Context, done: Set<String>) {
        if (done.isNotEmpty()) prefs(ctx).edit().putStringSet("gone", gone(ctx) - done).apply()
    }

    private fun syncNow(ctx: Context, allowMassDelete: Boolean) {
        var awake: PowerManager.WakeLock? = null
        try {
            loadHistory(ctx)
            val pc = pc(ctx)
            when {
                pc == null -> return _status.update { it.copy(phase = Phase.Unpaired) }
                !hasStorage(ctx) -> return _status.update { it.copy(phase = Phase.NoFolder) }
            }
            pc!!
            _status.update { it.copy(phase = Phase.Searching) }
            val client = connect(ctx, pc)
            if (client == null) {
                lastRev = -1
                return _status.update { it.copy(phase = Phase.Offline, current = null) }
            }
            // Bildschirm aus: ohne das schläft das Handy mitten in einem großen Video ein
            awake = ctx.getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "GimboAir:sync").apply { acquire(60 * 60_000L) }
            client.use { c ->
                val hello = try {
                    c.hello(pc.token)
                } catch (e: RemoteError) {
                    if (e.code == "unpaired") {
                        if (!paired(ctx, pc)) return // inzwischen neu gekoppelt: den neuen nicht vergessen
                        savePc(ctx, null) // am PC entkoppelt
                        AlwaysService.update(ctx)
                        return _status.update { Status(phase = Phase.Unpaired) }
                    }
                    lastRev = -1
                    return _status.update { it.copy(phase = if (e.code == "paused") Phase.Paused else Phase.Offline) }
                }
                if (hello.optString("name").isNotEmpty() && hello.getString("name") != pc.name) {
                    prefs(ctx).edit().putString("name", hello.getString("name")).apply()
                }
                val store = store(ctx)
                store.purge(binDays(ctx))
                val baseFile = File(ctx.filesDir, "base.json")
                val (fid, base) = openBase(baseFile, store, hello.getString("fid")) ?: return _status.update { it.copy(phase = Phase.NoFolder) }
                _status.update { it.copy(phase = Phase.Syncing) }
                val more = {
                    (connect(ctx, pc) ?: throw IOException("PC weg")).apply {
                        try { hello(pc.token) } catch (e: IOException) { close(); throw e } // sonst bliebe die Verbindung offen
                    }
                }
                var camSent = 0
                val listener = Listener(ctx, pc)
                val gone = gone(ctx)
                val result = try {
                    Syncer(c, store, base, listener, more) { BaseFile.save(baseFile, fid, base) }.run(allowMassDelete, gone)
                } catch (e: RemoteError) {
                    if (e.code != "nofolder") throw e
                    null // Stick am PC abgezogen o. Ä.: sagen, woran es liegt, und die Fotos trotzdem sichern
                }
                if (result != null) forgetGone(ctx, gone - stillGone(gone, base.keys) { File(store.root, it).exists() })
                // Überschneidet sich der Kamera-Ordner mit dem Air-Ordner, nicht: sonst ginge alles doppelt
                var unfinished = result?.again == true
                cameraFolder(ctx)?.takeIf { hello.optBoolean("cam") && !it.startsWith(store.root) && !store.root.startsWith(it) }?.let { cam ->
                    if (!cam.isDirectory) return@let listener.skipped(cam.name, "nocam") // umbenannt oder Karte getauscht: sagen statt still nichts mehr zu sichern
                    val start = System.nanoTime()
                    var timeUp = false
                    val f = File(ctx.filesDir, "kamera.json")
                    val sent = cameraBase(ctx, pc, cam).mapValuesTo(HashMap()) { Meta(it.value.size, it.value.pc) }
                    camSent = uploadCamera(c, cam, sent, listener, go = { timeUp = System.nanoTime() - start > CAMERA_SLICE; !timeUp && cameraFolder(ctx) == cam }) { BaseFile.save(f, cameraId(pc, cam), sent.mapValues { Base(it.value.size, it.value.mtime, 0) }) }
                    if (timeUp && camSent > 0) unfinished = true
                }
                lastRev = if (result == null) -1 else hello.optLong("rev", -1)
                if (result == null && !unfinished) return _status.update { it.copy(phase = Phase.NoPcFolder, current = null) }
                if (binDays(ctx) == 0) store.purge(0) // „sofort“: auch was dieser Abgleich gelöscht hat
                lastChanges = (if (continued) lastChanges else 0) + (result?.run { up + down + deleted } ?: 0) + camSent
                continued = unfinished
                if (unfinished) again.set(true)
                _status.update { Status(phase = if (unfinished) Phase.Syncing else Phase.Synced, held = result?.held ?: 0, noSpace = result?.noSpace ?: 0, lastSync = System.currentTimeMillis(), failed = listener.failed.size, failedName = listener.failed.firstOrNull().orEmpty()) }
            }
        } catch (e: IOException) {
            continued = false
            lastRev = -1 // mittendrin abgebrochen: sobald der PC wieder da ist weitermachen, auch wenn sich dort nichts ändert
            _status.update { it.copy(phase = if (pc(ctx) == null) Phase.Unpaired else Phase.Offline, current = null) } // WLAN weg o. Ä.: beim nächsten Mal weiter
        } finally {
            runCatching { awake?.release() } // nach einer Stunde schon von selbst
            Notify.cancel(ctx)
            saveHistory(ctx)
            running.set(false)
        }
    }

    @Volatile
    private var lastRev = -1L

    private fun paired(ctx: Context, pc: Pc) = pc(ctx)?.token == pc.token

    /** Verbindung, auf der [watch] gerade wartet. */
    @Volatile
    private var waiting: AirClient? = null

    /** Entkoppelt oder anderer PC: nicht noch Minuten beim alten warten. */
    private fun stopWaiting() {
        lastRev = -1
        waiting?.let { thread { runCatching { it.close() } } } // nie im Hauptthread: das schickt noch eine Abmeldung
        kick()
    }

    /** Änderungen am PC beobachten (offene Warte-Anfrage, sonst alle 3 s fragen), solange einer gekoppelt ist; PC weg: Pausen bis [retry] × 4, ohne WLAN auf [kick] warten. */
    fun watch(ctx: Context, retry: Long = 5000, alive: () -> Boolean) {
        var pause = retry
        while (alive()) {
            val pc = pc(ctx) ?: return
            runCatching {
                connect(ctx, pc)?.use { c ->
                    waiting = c
                    val canWait = c.hello(pc.token).optBoolean("wait")
                    pause = retry
                    c.soTimeout(WAIT_SECONDS * 1000 + 30_000)
                    while (alive() && paired(ctx, pc)) {
                        val rev = if (canWait) c.call(JSONObject().put("op", "wait").put("rev", lastRev).put("max", WAIT_SECONDS)).getLong("rev")
                        else c.call(JSONObject().put("op", "rev")).getLong("rev")
                        if (rev != lastRev && !running.get()) {
                            // Klappt der Abgleich nicht (am PC angehalten, Ordner weg …), bleibt die Revision anders: nicht im Sekundentakt neu versuchen
                            if (sync(ctx) && _status.value.phase != Phase.Synced && paired(ctx, pc)) Thread.sleep(30_000)
                        }
                        else if (!canWait || running.get()) Thread.sleep(if (canWait) 1000 else 3000) // läuft gerade ein Abgleich: nicht im Kreis fragen
                    }
                }
            }.onFailure { if ((it as? RemoteError)?.code == "unpaired") sync(ctx) } // am PC entkoppelt: gleich zeigen, der Abgleich vergisst ihn
            if (!alive()) break
            if (!paired(ctx, pc)) continue
            val wait = if (onLan(ctx)) pause else 10 * 60_000L // unterwegs: erst wieder, wenn das WLAN zurück ist (kick)
            synchronized(kick) { kick.wait(wait) }
            if (onLan(ctx)) pause = minOf(pause * 2, retry * 4) // PC aus: immer seltener fragen
        }
    }

    /** Kein Fehler: gerade geändert oder gelöscht, der nächste Abgleich nimmt die neue Fassung. */
    private val PASSING = setOf("changed", "missing", "gone", "local: gone")

    /** So lange darf der PC eine Warte-Anfrage offen halten. */
    private const val WAIT_SECONDS = 240

    private class Listener(val ctx: Context, val pc: Pc) : SyncListener {
        val failed = java.util.concurrent.ConcurrentLinkedQueue<String>()

        override fun skipped(path: String, reason: String) {
            if (reason !in PASSING) failed += path.substringAfterLast('/')
        }

        override fun planned(transfers: Int) = _status.update { it.copy(total = transfers, done = 0) }

        @Volatile
        private var shown = 0L

        override fun progress(path: String, dir: Dir, done: Long, total: Long) {
            // Bei hohem Tempo kommen Hunderte Meldungen je Sekunde: die Oberfläche braucht höchstens zehn
            val now = System.nanoTime()
            if (now - shown < 100_000_000L && done < total) return
            shown = now
            if (!paired(ctx, pc)) throw IOException("entkoppelt") // gilt sofort, auch mitten in einem großen Video
            val s = _status.updateAndGet { it.copy(current = Progress(path.substringAfterLast('/'), dir, done, total)) }
            if (!visible && showProgress(ctx)) Notify.progress(ctx, s)
        }

        override fun finished(path: String, dir: Dir) {
            val name = path.substringAfterLast('/') // mehrere laufen gleichzeitig: nur die eigene Anzeige räumen
            _status.update { it.copy(current = it.current?.takeIf { c -> c.name != name }, done = it.done + if (dir == Dir.Up || dir == Dir.Down) 1 else 0) }
            if (keepHistory(ctx)) _history.update { (listOf(HistoryItem(path.substringAfterLast('/'), dir, System.currentTimeMillis())) + it).take(100) }
        }
    }

    private var historyLoaded = false

    fun loadHistory(ctx: Context) {
        if (historyLoaded) return
        historyLoaded = true
        runCatching {
            val a = JSONArray(File(ctx.filesDir, "verlauf.json").readText())
            _history.value = (0 until a.length()).map { a.getJSONArray(it).let { e -> HistoryItem(e.getString(0), Dir.valueOf(e.getString(1)), e.getLong(2)) } }
        }
    }

    fun clearHistory(ctx: Context) {
        loadHistory(ctx)
        _history.value = emptyList()
        saveHistory(ctx)
    }

    private fun saveHistory(ctx: Context) = runCatching {
        val a = JSONArray()
        _history.value.forEach { a.put(JSONArray().put(it.name).put(it.dir.name).put(it.time)) }
        File(ctx.filesDir, "verlauf.json").writeText(a.toString())
    }
}
