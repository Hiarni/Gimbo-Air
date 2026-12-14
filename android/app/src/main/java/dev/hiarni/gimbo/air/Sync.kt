package dev.hiarni.gimbo.air

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream

// Abgleich, vom Handy gesteuert. Ohne Android-Klassen (Tests laufen gegen den echten PC).

data class Meta(val size: Long, val mtime: Long)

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

    /** Erstes Treffen, beide gleich groß: als gleich ansehen. */
    data class Adopt(override val path: String) : Act

    /** Auf beiden Seiten weg: nur den gemerkten Stand vergessen. */
    data class Forget(override val path: String) : Act
}

/** [held] = Löschungen, die wegen ihrer Menge zurückgehalten wurden (z. B. PC-Ordner plötzlich leer). */
data class Plan(val acts: List<Act>, val held: Int)

/**
 * Drei-Wege-Vergleich PC / Handy / letzter gemeinsamer Stand. Geändert heißt: anders als im gemerkten Stand.
 * Nur eine Seite geändert → übernehmen; beide → Änderung schlägt Löschung, sonst beide Fassungen behalten.
 */
fun plan(remote: Map<String, Meta>, local: Map<String, Meta>, base: Map<String, Base>, allowMassDelete: Boolean = false): Plan {
    val acts = ArrayList<Act>()
    for (p in (remote.keys + local.keys + base.keys).toSortedSet()) {
        val r = remote[p]
        val l = local[p]
        val b = base[p]
        val rCh = if (b == null) r != null else r == null || r.size != b.size || r.mtime != b.pc
        val lCh = if (b == null) l != null else l == null || l.size != b.size || l.mtime != b.phone
        when {
            r == null && l == null -> if (b != null) acts += Act.Forget(p)
            !rCh && !lCh -> Unit
            rCh && !lCh -> acts += if (r == null) Act.DeleteLocal(p) else Act.Download(p)
            lCh && !rCh -> acts += if (l == null) Act.DeleteRemote(p) else Act.Upload(p)
            r == null -> acts += Act.Upload(p)
            l == null -> acts += Act.Download(p)
            b == null && r.size == l.size -> acts += Act.Adopt(p) // shortcut: gleiche Größe gilt als gleich; bei Bedarf Hash vergleichen
            else -> acts += Act.Conflict(p)
        }
    }
    val deletes = acts.count { it is Act.DeleteLocal || it is Act.DeleteRemote }
    if (!allowMassDelete && base.size >= 20 && deletes * 2 > base.size) {
        return Plan(acts.filterNot { it is Act.DeleteLocal || it is Act.DeleteRemote }, deletes)
    }
    return Plan(acts, 0)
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
    fun read(path: String, offset: Long): InputStream

    /** Halbe Übertragung unter [key]: bisherige Länge. */
    fun partLength(key: String): Long
    fun appendPart(key: String): OutputStream

    /** Halbe Übertragung fertig: an [path] legen (alte Fassung in den Papierkorb) und den neuen Stand liefern. */
    fun commitPart(key: String, path: String): Meta
    fun dropPart(key: String)
    fun trash(path: String)
}

enum class Dir { Up, Down, DeleteHere, DeletePc }

interface SyncListener {
    /** Wie viele Dateien dieser Abgleich überträgt (für „3 von 12“). */
    fun planned(transfers: Int) = Unit
    fun progress(path: String, dir: Dir, done: Long, total: Long) = Unit
    fun finished(path: String, dir: Dir) = Unit
    fun skipped(path: String, reason: String) = Unit
}

data class SyncResult(val up: Int, val down: Int, val deleted: Int, val held: Int, val skipped: Int)

/** Führt einen Plan aus und hält den gemeinsamen Stand nach. Netzfehler brechen ab (der Stand bis dahin bleibt), abgelehnte Dateien werden übersprungen. */
class Syncer(private val client: AirClient, private val store: Store, private val base: MutableMap<String, Base>, private val listener: SyncListener, private val saveBase: () -> Unit) {
    private var sinceSave = 0

    fun run(allowMassDelete: Boolean = false): SyncResult {
        val remote = client.list()
        val local = store.list()
        val plan = plan(remote, local, base, allowMassDelete)
        listener.planned(plan.acts.count { it is Act.Download || it is Act.Upload || it is Act.Conflict })
        var up = 0
        var down = 0
        var del = 0
        var skipped = 0
        try {
            for (a in plan.acts) {
                try {
                    when (a) {
                        is Act.Download -> if (download(a.path, a.path, remote.getValue(a.path)) != null) down++
                        is Act.Upload -> {
                            upload(a.path, local.getValue(a.path))
                            up++
                        }
                        is Act.DeleteLocal -> {
                            store.trash(a.path)
                            base.remove(a.path)
                            listener.finished(a.path, Dir.DeleteHere)
                            del++
                        }
                        is Act.DeleteRemote -> {
                            client.delete(a.path)
                            base.remove(a.path)
                            listener.finished(a.path, Dir.DeletePc)
                            del++
                        }
                        is Act.Conflict -> {
                            val copy = conflictName(a.path)
                            val got = download(a.path, copy, remote.getValue(a.path))
                            if (got != null) {
                                upload(copy, got)
                                upload(a.path, local.getValue(a.path))
                                down++
                                up += 2
                            }
                        }
                        is Act.Adopt -> base[a.path] = Base(local.getValue(a.path).size, remote.getValue(a.path).mtime, local.getValue(a.path).mtime)
                        is Act.Forget -> base.remove(a.path)
                    }
                } catch (e: RemoteError) {
                    listener.skipped(a.path, e.code) // z. B. Name, den Windows nicht kennt: diese Datei auslassen
                    skipped++
                }
                if (++sinceSave >= 20) {
                    saveBase()
                    sinceSave = 0
                }
            }
        } finally {
            saveBase()
        }
        return SyncResult(up, down, del, plan.held, skipped)
    }

    /** PC-Datei [remotePath] nach [localPath]; null, wenn sie sich seit der Liste geändert hat (kommt beim nächsten Mal). */
    private fun download(remotePath: String, localPath: String, r: Meta): Meta? {
        val key = sha256Hex("$remotePath|${r.size}|${r.mtime}".toByteArray()).take(24)
        var ok = false
        client.get(remotePath, store.partLength(key)) { head, body ->
            if (head != r) return@get // Datei am PC inzwischen anders: Rest verwerfen, nächster Abgleich holt die neue
            store.appendPart(key).use { out ->
                val buf = ByteArray(256 * 1024)
                var done = store.partLength(key)
                while (true) {
                    val n = body.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    done += n
                    listener.progress(localPath, Dir.Down, done, r.size)
                }
            }
            ok = true
        }
        if (!ok) {
            store.dropPart(key)
            return null
        }
        val now = store.commitPart(key, localPath)
        base[localPath] = Base(r.size, r.mtime, now.mtime)
        listener.finished(localPath, Dir.Down)
        return now
    }

    private fun upload(path: String, l: Meta) {
        val m = client.put(path, l, { offset -> store.read(path, offset) }) { done -> listener.progress(path, Dir.Up, done, l.size) }
        base[path] = Base(l.size, m, l.mtime)
        listener.finished(path, Dir.Up)
    }
}

/** Gemerkter Stand als JSON-Datei: {"fid": Ordner-Kennung des PCs, "files": {pfad: [größe, pc, handy]}}. */
object BaseFile {
    fun load(f: File, fid: String): MutableMap<String, Base> {
        val m = HashMap<String, Base>()
        runCatching {
            val j = JSONObject(f.readText())
            if (j.getString("fid") != fid) return m // anderer PC-Ordner: neu zusammenführen, nichts löschen
            val files = j.getJSONObject("files")
            for (k in files.keys()) {
                val a = files.getJSONArray(k)
                m[k] = Base(a.getLong(0), a.getLong(1), a.getLong(2))
            }
        }
        return m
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
