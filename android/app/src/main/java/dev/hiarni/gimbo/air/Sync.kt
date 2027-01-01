package dev.hiarni.gimbo.air

import kotlin.math.abs
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

// Abgleich, vom Handy gesteuert; ohne Android-Klassen, damit Tests gegen den echten PC laufen.

data class Meta(val size: Long, val mtime: Long)

/** Gleichzeitige Verbindungen beim Übertragen: bei vielen kleinen Dateien zählt die Wartezeit je Datei, 8 statt 1 ist etwa 7-mal so schnell. */
const val PARALLEL = 8

/** Stand nach dem letzten gemeinsamen Abgleich: Größe und die Zeit, die die Datei am PC und am Handy hatte. */
data class Base(val size: Long, val pc: Long, val phone: Long)

sealed interface Act {
    val path: String

    data class Download(override val path: String) : Act
    data class Upload(override val path: String) : Act
    data class DeleteLocal(override val path: String) : Act
    data class DeleteRemote(override val path: String) : Act

    /** Beide Seiten geändert: beide Fassungen behalten. */
    data class Conflict(override val path: String) : Act

    /** Erstes Treffen, beide gleich groß: als gleich ansehen (bei anderer Zeit vergleicht der [Syncer] erst den Inhalt). */
    data class Adopt(override val path: String) : Act

    /** Auf beiden Seiten weg: nur den gemerkten Stand vergessen. */
    data class Forget(override val path: String) : Act
}

/** [held] = Löschungen, die wegen ihrer Menge zurückgehalten wurden (z. B. PC-Ordner plötzlich leer). */
data class Plan(val acts: List<Act>, val held: Int)

/** Drei-Wege-Vergleich PC / Handy / letzter gemeinsamer Stand: eine Seite geändert → übernehmen; beide → Änderung schlägt Löschung, sonst beide Fassungen behalten. */
/** [ownDeletes]: Pfade (Dateien oder Ordner), die in der App gelöscht, verschoben oder umbenannt wurden; dass sie am PC wegfallen, ist gewollt (alles andere weiter nur nach Rückfrage). */
fun plan(remote: Map<String, Meta>, local: Map<String, Meta>, base: Map<String, Base>, allowMassDelete: Boolean = false, ownDeletes: Set<String> = emptySet()): Plan {
    val acts = ArrayList<Act>()
    for (p in (remote.keys + local.keys + base.keys).toSortedSet()) {
        val r = remote[p]
        val l = local[p]
        val b = base[p]
        val rCh = if (b == null) r != null else r == null || changed(r, b)
        val lCh = if (b == null) l != null else l == null || l.size != b.size || l.mtime != b.phone
        when {
            r == null && l == null -> if (b != null) acts += Act.Forget(p)
            !rCh && !lCh -> Unit
            rCh && !lCh -> acts += if (r == null) Act.DeleteLocal(p) else Act.Download(p)
            lCh && !rCh -> acts += if (l == null) Act.DeleteRemote(p) else Act.Upload(p)
            r == null -> acts += Act.Upload(p)
            l == null -> acts += Act.Download(p)
            b == null && r.size == l.size -> acts += Act.Adopt(p)
            // Schon übertragen, nur die Antwort ging verloren (WLAN weg, App beendet): dieselbe Fassung, kein Konflikt (2 s Spielraum für FAT)
            r.size == l.size && abs(r.mtime - l.mtime) < 2000 -> acts += Act.Adopt(p)
            else -> acts += Act.Conflict(p)
        }
    }
    val held = when {
        allowMassDelete || base.size < 20 -> emptyList()
        else -> acts.filter { it is Act.DeleteLocal || it is Act.DeleteRemote && !it.path.within(ownDeletes) }
    }.takeIf { it.size * 2 > base.size }.orEmpty()
    return Plan(acts - held.toSet(), held.size)
}

/** Steht der Pfad selbst oder ein Ordner darüber in [roots]? */
private fun String.within(roots: Set<String>): Boolean =
    roots.isNotEmpty() && (this in roots || indices.any { this[it] == '/' && substring(0, it) in roots })

/** Alles, was nicht in einem der Ordner [dirs] liegt (oder selbst darin genannt ist). */
fun <T> outside(files: Map<String, T>, dirs: List<String>): Map<String, T> = files.filterKeys { p -> dirs.none { p.equals(it, ignoreCase = true) || p.startsWith("$it/", ignoreCase = true) } }

/**
 * Weder Windows noch der Speicher am Handy unterscheiden Groß und Klein: „IMG_1.JPG“ am PC ist „IMG_1.jpg“ am Handy, also unter dem Namen vom Handy vergleichen
 * (gibt es sie dort nicht mehr, unter dem gemerkten). Gemerktes mit alter Schreibweise zieht in [base] mit um.
 * Ausnahme: in der App nur groß/klein umbenannt ([renamed]), am PC unverändert. Das bleibt „alt löschen, neu hochladen“, sonst bekäme der PC den neuen Namen nie.
 */
fun sameSpelling(remote: Map<String, Meta>, local: Map<String, Meta>, base: MutableMap<String, Base>, renamed: Set<String> = emptySet()): Map<String, Meta> {
    if (remote.keys.all { it in local }) return remote
    val here = local.keys.filter { it !in remote }.associateBy { it.lowercase() }
    val known = base.keys.filter { it !in remote }.associateBy { it.lowercase() }
    return remote.mapKeys { (p, r) ->
        if (p in local) return@mapKeys p
        val low = p.lowercase()
        val b = if (p in base) p else known[low]
        val l = here[low] ?: return@mapKeys b ?: p
        if (b == p && p.within(renamed) && !changed(r, base.getValue(p))) return@mapKeys p
        if (b != null && b !in local && l !in base) base[l] = base.remove(b)!!
        l
    }
}

/** FAT-Laufwerke am PC speichern Ortszeit: nach der Zeitumstellung liegen alle Dateien genau 1 h daneben, geändert ist nichts. */
private fun changed(r: Meta, b: Base) = r.size != b.size || (r.mtime != b.pc && abs(r.mtime - b.pc) != 3_600_000L)

/** Von den in der App gelöschten Pfaden [gone] die, die am PC noch fehlen müssen: hier weg, im gemerkten Stand noch da (abgelehnt oder während des Abgleichs gelöscht). */
fun stillGone(gone: Set<String>, base: Set<String>, exists: (String) -> Boolean): Set<String> {
    if (gone.isEmpty()) return gone
    val known = HashSet<String>()
    for (p in base) { known += p; p.forEachIndexed { i, ch -> if (ch == '/') known += p.substring(0, i) } }
    return gone.filterTo(HashSet()) { it in known && !exists(it) }
}

/** „Urlaub/Foto.jpg“ → „Urlaub/Foto (PC).jpg“ für die PC-Fassung bei einem Konflikt. */
fun conflictName(path: String): String {
    val slash = path.lastIndexOf('/') + 1
    val dot = path.lastIndexOf('.').takeIf { it > slash } ?: path.length
    return path.substring(0, dot) + " (PC)" + path.substring(dot)
}

/** Der Air-Ordner am Handy (SAF) oder im Test ein normaler Ordner. Pfade mit „/“, ohne eigene Hilfsdateien (.gimbo…). */
interface Store {
    fun list(): Map<String, Meta>

    /** Ordner (oder Dateien), die sich beim letzten [list] nicht lesen ließen: fehlt etwas darin, heißt das nicht „gelöscht“. */
    val unread: List<String> get() = emptyList()
    fun read(path: String, offset: Long): InputStream

    /** Liegt [path] noch in der Fassung [m] da? */
    fun isCurrent(path: String, m: Meta): Boolean

    /** Halbe Übertragung für [path] unter [key] (Fassung der Datei): bisherige Länge. */
    fun partLength(path: String, key: String): Long
    fun appendPart(path: String, key: String): OutputStream

    /** Halbe Übertragung fertig: an [path] legen (alte Fassung, die [expect] sein muss, in den Papierkorb) und den neuen Stand liefern. */
    fun commitPart(path: String, key: String, expect: Meta?): Meta
    fun dropPart(path: String, key: String)

    /** Halbe Übertragungen aus dem letzten [list] weg, die niemand mehr fortsetzt (am PC verschoben, gelöscht oder geändert): sie belegen unsichtbar Platz. */
    fun sweep(keep: (dir: String, key: String) -> Boolean) = Unit

    /** In den Papierkorb; mit [expect] nur diese Fassung, sonst [Changed]. */
    fun trash(path: String, expect: Meta? = null)

    fun free(): Long = Long.MAX_VALUE
}

/** Die Datei am Handy ist inzwischen eine andere als in der Liste: nichts anfassen, der nächste Abgleich entscheidet neu. */
class Changed(path: String) : java.io.IOException("Am Handy inzwischen geändert: $path")

/** Conflict = beide Seiten geändert, beide Fassungen behalten (nur für den Verlauf). */
enum class Dir { Up, Down, DeleteHere, DeletePc, Conflict }

interface SyncListener {
    /** Wie viele Dateien dieser Abgleich überträgt (für „3 von 12“). */
    fun planned(transfers: Int) = Unit
    fun progress(path: String, dir: Dir, done: Long, total: Long) = Unit
    fun finished(path: String, dir: Dir) = Unit
    fun skipped(path: String, reason: String) = Unit
}

/** [noSpace] = Downloads, die wegen vollem Speicher warten; [again] = beim Vergleichen kam ein Konflikt heraus, der nächste Abgleich löst ihn. */
data class SyncResult(val up: Int, val down: Int, val deleted: Int, val held: Int, val skipped: Int, val noSpace: Int = 0, val again: Boolean = false)

/** Führt einen Plan aus und hält den Stand nach: Netzfehler brechen ab (Stand bleibt), abgelehnte Dateien werden übersprungen; bis zu [PARALLEL] Verbindungen gleichzeitig. */
class Syncer(
    private val client: AirClient, private val store: Store, private val base: MutableMap<String, Base>, private val listener: SyncListener,
    private val connect: (() -> AirClient)? = null, private val saveEvery: Long = 5_000_000_000L, private val saveBase: () -> Unit,
) {
    private var saved = System.nanoTime()
    private var unsaved = 0
    private val up = AtomicInteger()
    private val down = AtomicInteger()
    private val del = AtomicInteger()
    private val skipped = AtomicInteger()

    fun run(allowMassDelete: Boolean = false, ownDeletes: Set<String> = emptySet()): SyncResult {
        val listed = client.list()
        val local = store.list()
        val remote = sameSpelling(listed, local, base, ownDeletes)
        val shut = client.unread + store.unread
        val plan = if (shut.isEmpty()) plan(remote, local, base, allowMassDelete, ownDeletes)
        else plan(outside(remote, shut), outside(local, shut), outside(base, shut), allowMassDelete, ownDeletes)
        // Die Kopie „X (PC)“ ersetzt der Konflikt selbst; im selben Lauf übertragen, arbeitete sie mit veralteten Angaben. Sie kommt beim nächsten Abgleich dran
        val copies = plan.acts.filterIsInstance<Act.Conflict>().mapTo(HashSet()) { conflictName(it.path) }
        val (all, first) = plan.acts.filter { it is Act.Conflict || it.path !in copies }.partition { it is Act.Download || it is Act.Upload }
        val wanted = plan.acts.filter { it is Act.Download || it is Act.Conflict }.mapTo(HashSet()) { partKey(it.path, remote.getValue(it.path)) }
        store.sweep { dir, key -> key in wanted || shut.any { "$dir/".startsWith("$it/", ignoreCase = true) } }
        val (fits, noSpace) = fitSpace(first + all, remote, store.free()) { have(it, remote, local) } // Konflikte laden auch eine Fassung und kommen zuerst dran
        val (moves, rest) = fits.partition { it is Act.Download || it is Act.Upload }
        listener.planned(moves.size + rest.count { it is Act.Conflict })
        try {
            val (compare, quick) = rest.partition { unsure(it, remote, local) }
            compare.mapTo(unsure) { it.path }
            for (a in quick) step(client, a, remote, local) // Löschen, Konflikte, Merken: nacheinander, vorher (macht Platz)
            transfer(compare + moves, remote, local)
        } finally {
            synchronized(base) { saveBase() }
        }
        return SyncResult(up.get(), down.get(), del.get(), plan.held, skipped.get(), noSpace, different)
    }

    /** Vor dem Merken den Inhalt vergleichen; steht fest, bevor mehrere Verbindungen laufen. */
    private val unsure = HashSet<String>()

    /** Dabei waren welche verschieden. */
    @Volatile
    private var different = false

    /**
     * Zum ersten Mal beieinander (neu gekoppelt), gleich groß, aber zu anderer Zeit geändert: „10:00“ und „11:00“ sind beide 5 Bytes lang, also Inhalt vergleichen.
     * shortcut: über [HASH_MAX] gilt gleiche Größe als gleich (Fotos und Videos ändern beim Bearbeiten praktisch immer die Größe).
     */
    private fun unsure(a: Act, remote: Map<String, Meta>, local: Map<String, Meta>): Boolean {
        if (a !is Act.Adopt || !client.canHash || base[a.path] != null) return false
        val r = remote.getValue(a.path)
        return r.size in 1..HASH_MAX && abs(r.mtime - local.getValue(a.path).mtime) >= 2000
    }

    /** Ist [path] am Handy in der Fassung [l] dieselbe Datei wie am PC? */
    private fun sameContent(c: AirClient, path: String, r: Meta, l: Meta): Boolean {
        val mine = local(path) { store.read(path, 0).use(::sha256Hex) }
        if (!store.isCurrent(path, l)) throw RemoteError("changed")
        return c.hash(path, r) == mine
    }

    /** Was von der PC-Fassung schon am Handy liegt (halbe Übertragung, Kopie vom letzten Konflikt): braucht keinen Platz mehr. */
    private fun have(a: Act, remote: Map<String, Meta>, local: Map<String, Meta>): Long {
        val r = remote.getValue(a.path)
        if (r.size < QUICK_PUT) return 0 // fällt nicht ins Gewicht, spart bei vielen Dateien je einen Zugriff
        val to = if (a is Act.Conflict) conflictName(a.path) else a.path
        return if (a is Act.Conflict && local[to]?.let { base[to] == copied(r, it) } == true) r.size else store.partLength(to, partKey(a.path, r))
    }

    /** Merkt „[l] ist die geladene Kopie der PC-Fassung [r], aber noch nicht hochgeladen“: die Handy-Zeit ist negativ, für den Abgleich gilt die Kopie also als neu. */
    private fun copied(r: Meta, l: Meta) = Base(r.size, r.mtime, -l.mtime)

    private fun transfer(moves: List<Act>, remote: Map<String, Meta>, local: Map<String, Meta>) {
        val queue = ConcurrentLinkedQueue(moves)
        val open = connect
        val extra = if (open == null) emptyList() else (1 until minOf(PARALLEL, moves.size)).mapNotNull { runCatching { open() }.getOrNull() }
        val failure = AtomicReference<Throwable>()
        val workers = (listOf(client) + extra).map { c ->
            thread(name = "air-transfer") {
                try {
                    while (failure.get() == null) step(c, queue.poll() ?: break, remote, local)
                } catch (e: Throwable) {
                    failure.compareAndSet(null, e) // Netz weg o. Ä.: alle hören auf, der nächste Abgleich macht weiter
                }
            }
        }
        workers.forEach { it.join() }
        extra.forEach { runCatching { it.close() } }
        failure.get()?.let { throw it }
    }

    private fun step(c: AirClient, a: Act, remote: Map<String, Meta>, local: Map<String, Meta>) {
        try {
            when (a) {
                is Act.Download -> if (download(c, a.path, a.path, remote.getValue(a.path), local[a.path]) != null) down.incrementAndGet()
                is Act.Upload -> {
                    upload(c, a.path, local.getValue(a.path), remote[a.path])
                    up.incrementAndGet()
                }
                is Act.DeleteLocal -> {
                    local(a.path) { store.trash(a.path, local[a.path]) }
                    remember { base.remove(a.path) }
                    listener.finished(a.path, Dir.DeleteHere)
                    del.incrementAndGet()
                }
                is Act.DeleteRemote -> {
                    c.delete(a.path, remote[a.path])
                    remember { base.remove(a.path) }
                    listener.finished(a.path, Dir.DeletePc)
                    del.incrementAndGet()
                }
                is Act.Conflict -> {
                    val copy = conflictName(a.path)
                    // Im Verlauf nur eine Zeile „Konflikt“, nicht vier Übertragungen
                    val r = remote.getValue(a.path)
                    // Beim letzten Mal nur das Hochladen gescheitert: dieselbe Kopie weiterverwenden statt sie neu zu laden. Eine von einem früheren Konflikt wird ersetzt
                    val got = local[copy]?.takeIf { it.size == r.size && base[copy] == copied(r, it) } ?: download(c, a.path, copy, r, local[copy], report = false)
                    if (got != null) {
                        upload(c, copy, got, remote[copy], report = false)
                        // PC-Fassung ist als Kopie gesichert: scheitert das Hochladen, nächstes Mal nur noch das statt jedes Mal einer neuen Kopie
                        remember { base[a.path] = Base(r.size, r.mtime, -1) }
                        upload(c, a.path, local.getValue(a.path), remote[a.path], report = false)
                        down.incrementAndGet()
                        up.addAndGet(2)
                        listener.finished(a.path, Dir.Conflict)
                    }
                }
                is Act.Adopt -> {
                    val r = remote.getValue(a.path)
                    val l = local.getValue(a.path)
                    if (a.path in unsure && !sameContent(c, a.path, r, l)) {
                        // Als „beide geändert“ merken statt gleich lösen: die Kopie „X (PC)“ kann in diesem Lauf selbst schon unterwegs sein
                        remember { base[a.path] = Base(-1, 0, -1) }
                        different = true
                    } else remember { base[a.path] = Base(l.size, r.mtime, l.mtime) }
                }
                is Act.Forget -> remember { base.remove(a.path) }
            }
        } catch (e: RemoteError) {
            listener.skipped(a.path, e.code) // z. B. Name, den Windows nicht kennt: diese Datei auslassen
            skipped.incrementAndGet()
        }
    }

    /** Ablegen am Handy klappt nicht (z. B. Name für Android zu lang): nur diese Datei auslassen, nicht den ganzen Abgleich. */
    private fun <T> local(path: String, block: () -> T): T = try {
        block()
    } catch (e: RemoteError) {
        throw e
    } catch (e: Changed) {
        throw RemoteError("changed")
    } catch (e: java.io.IOException) {
        throw RemoteError("local: ${e.message ?: path}")
    }

    /** Stand ändern (mehrere Verbindungen gleichzeitig) und ab und zu sichern, damit ein Abbruch wenig wiederholt. */
    private fun remember(change: () -> Unit) = synchronized(base) {
        change()
        unsaved++
        saveIfDue()
    }

    /** Auch aus dem Fortschritt gerufen: sonst bliebe Fertiges ungesichert, solange danach nur noch ein großes Video läuft. */
    private fun saveIfDue() = synchronized(base) {
        // Alle 5 s oder 500 Änderungen: nur nach Anzahl würde bei 20.000 Dateien zu oft gesichert, nur nach Zeit ginge bei einem Absturz viel verloren
        if (unsaved >= 500 || unsaved > 0 && System.nanoTime() - saved > saveEvery) {
            saveBase()
            saved = System.nanoTime()
            unsaved = 0
        }
    }

    private fun progress(path: String, dir: Dir, done: Long, total: Long) {
        listener.progress(path, dir, done, total)
        saveIfDue()
    }

    /** PC-Datei nach [localPath], ersetzt am Handy nur die Fassung [l]; null, wenn sie sich seit der Liste geändert hat (kommt beim nächsten Mal). */
    private fun download(client: AirClient, remotePath: String, localPath: String, r: Meta, l: Meta?, report: Boolean = true): Meta? {
        val key = partKey(remotePath, r)
        var ok = false
        var full: java.io.IOException? = null
        val have = store.partLength(localPath, key)
        // Ziel öffnen, bevor die Datei unterwegs ist: klappt es nicht (Name zu lang), nur diese Datei auslassen, die Verbindung bleibt sauber
        try {
            local(localPath) { store.appendPart(localPath, key) }.use { out ->
                client.get(remotePath, have, r) { head, body ->
                    if (head != r) return@get // Datei am PC inzwischen anders: Rest verwerfen, nächster Abgleich holt die neue
                    val buf = ByteArray(256 * 1024)
                    var done = have
                    while (true) {
                        var n = 0 // Puffer ganz füllen: TLS liefert höchstens 16 KB je Lesen, so gibt es 16-mal weniger Schreib- und Fortschrittsaufrufe
                        while (n < buf.size) {
                            val got = body.read(buf, n, buf.size - n)
                            if (got < 0) break
                            n += got
                        }
                        if (n == 0) break
                        // Schreiben am Handy gescheitert (Speicher voll, FAT32-Karte über 4 GB) ist kein Netzfehler: Rest überlesen, damit die Verbindung weiter passt
                        if (full == null) try { out.write(buf, 0, n) } catch (e: java.io.IOException) { full = e }
                        done += n
                        progress(localPath, Dir.Down, done, r.size)
                    }
                    ok = true
                }
            }
        } catch (e: RemoteError) {
            if (e.code != "changed") { // „changed“: wächst gerade am PC, nächstes Mal (Teil räumt der Zweig unten weg)
                if (store.partLength(localPath, key) == 0L) store.dropPart(localPath, key) // z. B. am PC inzwischen weg: keine leere Teildatei hinterlassen
                throw e
            }
        }
        if (!ok) {
            store.dropPart(localPath, key)
            return null
        }
        full?.let {
            if (store.free() < SPACE_RESERVE) store.dropPart(localPath, key)
            throw RemoteError("local: ${it.message}")
        }
        val now = local(localPath) { store.commitPart(localPath, key, l) }
        remember { base[localPath] = if (report) Base(r.size, r.mtime, now.mtime) else copied(r, now) }
        if (report) listener.finished(localPath, Dir.Down)
        return now
    }

    /** [r] = Fassung am PC laut Liste; ist sie inzwischen anders, bleibt sie, und der nächste Abgleich sieht den Konflikt. */
    private fun upload(client: AirClient, path: String, l: Meta, r: Meta?, report: Boolean = true) {
        val m = try {
            client.put(path, l, { offset -> store.read(path, offset) }, progress = { done -> progress(path, Dir.Up, done, l.size) }, expect = r ?: NONE, current = { store.isCurrent(path, l) })
        } catch (e: java.io.FileNotFoundException) {
            throw RemoteError("local: gone") // seit der Liste am Handy gelöscht: nur diese Datei, kein Netzfehler
        }
        remember { base[path] = Base(l.size, m, l.mtime) }
        if (report) listener.finished(path, Dir.Up)
    }
}

/** Name der halben Übertragung: fortgesetzt wird nur dieselbe Fassung. */
private fun partKey(remotePath: String, r: Meta) = sha256Hex("$remotePath|${r.size}|${r.mtime}".toByteArray()).take(24)

/** Bis hierher wird beim ersten Treffen der Inhalt verglichen. */
private const val HASH_MAX = 16L shl 20

/** Platz, der am Handy immer frei bleibt (Fotos, Updates, System). */
const val SPACE_RESERVE = 200L shl 20

/** Downloads und Konflikte (laden die PC-Fassung), die nicht mehr in [free] passen, auslassen (sie kommen, sobald Platz ist); Uploads bleiben alle. [have] = was davon schon am Handy liegt. Gibt die übrigen und die Zahl der ausgelassenen. */
fun fitSpace(moves: List<Act>, remote: Map<String, Meta>, free: Long, have: (Act) -> Long = { 0 }): Pair<List<Act>, Int> {
    var left = free - SPACE_RESERVE
    var skipped = 0
    val keep = moves.filter { a ->
        if (a !is Act.Download && a !is Act.Conflict) return@filter true
        val size = remote.getValue(a.path).size - have(a)
        (size <= left).also { if (it) left -= size else skipped++ }
    }
    return keep to skipped
}

/**
 * Kamera-Upload: Dateien aus [root] gehen nur in den Kamera-Ordner des PCs, nichts kommt zurück, Löschen am Handy lässt sie am PC; versteckte (.pending-…, .trashed-…) bleiben außen vor.
 * [go] wird vor jeder Datei gefragt (ausgeschaltet, Zeit um).
 */
fun uploadCamera(client: AirClient, root: File, sent: MutableMap<String, Meta>, listener: SyncListener, go: () -> Boolean = { true }, save: () -> Unit): Int {
    val unread = ArrayList<String>()
    val files = scan(root, ".", unread).filterKeys { p -> p.split('/').none(::ignored) }
    if (!root.isDirectory) { // gerade eben weg: nicht für gelöscht halten
        listener.skipped(root.name, "nocam")
        return 0
    }
    // Am Handy gelöscht: vergessen (bleibt am PC), und das gleich sichern. Sonst gälte ein späteres Foto mit demselben Namen als Bearbeitung und ersetzte das alte
    val forgot = sent.keys.retainAll { p -> p in files || unread.any { p == it || p.startsWith("$it/") } }
    val todo = files.filter { (p, m) -> sent[p] != m }
    if (todo.isEmpty()) {
        if (forgot) save()
        return 0
    }
    listener.planned(todo.size)
    var n = 0
    var saved = System.nanoTime()
    val store = FolderStore(root)
    try {
        for ((p, m) in todo) {
            if (!go()) break
            try {
                client.put(p, m, { o -> store.read(p, o) }, { d -> listener.progress(p, Dir.Up, d, m.size) }, to = "cam", was = sent[p], current = { store.isCurrent(p, m) })
                sent[p] = m
                listener.finished(p, Dir.Up)
                n++
                // Nach Zeit und nach jedem großen Video: beendet Android die App, geht höchstens wenig noch einmal
                if (m.size >= 32L shl 20 || System.nanoTime() - saved > 5_000_000_000L) {
                    save()
                    saved = System.nanoTime()
                }
            } catch (e: RemoteError) {
                listener.skipped(p, e.code) // z. B. am PC gerade gesperrt: nächstes Mal
            } catch (e: java.io.FileNotFoundException) {
                listener.skipped(p, "gone") // inzwischen am Handy gelöscht: kein Netzfehler
            } catch (e: java.io.IOException) {
                if (root.isDirectory) throw e
                listener.skipped(root.name, "nocam") // ganzer Ordner weg (Karte ausgeworfen)
                break
            }
        }
    } finally {
        save()
    }
    return n
}

/** Stand des Kamera-Uploads nach einem Wechsel von [from] auf einen Ordner darüber oder darunter ([to]): dieselben Fotos heißen dann anders und gingen sonst alle noch einmal zum PC. */
fun <T> rebase(sent: Map<String, T>, from: String, to: String): Map<String, T> = when {
    from == to -> sent
    from.startsWith("$to/") -> sent.mapKeys { from.removePrefix("$to/") + "/" + it.key }
    to.startsWith("$from/") -> (to.removePrefix("$from/") + "/").let { dir -> sent.filterKeys { it.startsWith(dir) }.mapKeys { it.key.removePrefix(dir) } }
    else -> emptyMap()
}

/** Gemerkter Stand als JSON-Datei: {"fid": Ordner-Kennung des PCs, "files": {pfad: [größe, pc, handy]}}. */
object BaseFile {
    /** [old] = frühere Kennung desselben Standes, gilt weiter. */
    fun load(f: File, fid: String, old: String? = null): MutableMap<String, Base> {
        val (id, m) = read(f) ?: return HashMap()
        return if (id == fid || id == old) m else HashMap() // anderer PC-Ordner: neu zusammenführen, nichts löschen
    }

    /** Kennung und Stand, wie sie in der Datei stehen; null = keine oder kaputt. */
    fun read(f: File): Pair<String, MutableMap<String, Base>>? {
        val m = HashMap<String, Base>()
        return runCatching {
            val j = JSONObject(f.readText())
            val files = j.getJSONObject("files")
            for (k in files.keys()) {
                val a = files.getJSONArray(k)
                m[k] = Base(a.getLong(0), a.getLong(1), a.getLong(2))
            }
            j.getString("fid") to m
        }.getOrNull()
    }

    fun save(f: File, fid: String, base: Map<String, Base>) {
        val files = JSONObject()
        for ((k, b) in base) files.put(k, JSONArray().put(b.size).put(b.pc).put(b.phone))
        val tmp = File(f.parentFile, f.name + ".tmp")
        tmp.writeText(JSONObject().put("fid", fid).put("files", files).toString())
        if (!tmp.renameTo(f)) {
            f.delete()
            tmp.renameTo(f)
        }
    }
}
