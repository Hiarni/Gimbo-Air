package dev.hiarni.gimbo.air

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

/**
 * Hilfsdateien unter .gimbo-… (halbe Übertragungen, Papierkorb) werden nie abgeglichen.
 * [changed] meldet neue oder entfernte Dateien (am Handy für den Medienscanner, damit die Galerie sie sieht).
 */
class FolderStore(val root: File, private val changed: (File) -> Unit = {}) : Store {
    val bin = File(root, ".gimbo-papierkorb")

    /** Räumt nebenbei halbe Übertragungen weg, die seit einer Woche liegen (spart einen zweiten Durchlauf). */
    override fun list(): Map<String, Meta> {
        if (!root.isDirectory) throw IOException("Air-Ordner fehlt") // nie eine leere Liste: der PC löschte sonst alles
        val week = System.currentTimeMillis() - 7 * 86_400_000L
        parts.clear()
        val shut = ArrayList<String>()
        val files = scan(root, ".gimbo", shut) { file, attrs ->
            val name = file.fileName.toString()
            if (name.startsWith(PART) || name.startsWith(".gimbo-in-")) {
                if (attrs.lastModifiedTime().toMillis() < week) runCatching { Files.delete(file) } else if (name.startsWith(PART)) parts += file.toFile()
            }
        }.filterKeys { p -> p.split('/').none(::ignored) }
        // Karte ausgeworfen oder Ordner umbenannt, während gelesen wurde
        if (!root.isDirectory || opened.let { it != null && it != mark() }) throw IOException("Air-Ordner gewechselt")
        unread = shut
        return files
    }

    override var unread: List<String> = emptyList()
        private set

    private val parts = ArrayList<File>()

    override fun sweep(keep: (dir: String, key: String) -> Boolean) {
        for (p in parts) if (!keep(p.parentFile!!.relativeTo(root).invariantSeparatorsPath, p.name.removePrefix(PART))) p.delete()
        parts.clear()
    }

    private val markFile = File(root, ".gimbo-ordner")
    private var opened: String? = null

    private fun mark() = runCatching { markFile.readText() }.getOrDefault("")

    /**
     * Kennung dieses Ordners (legt ihn bei Bedarf an), null = geht nicht, z. B. Speicherkarte nicht da. Gehört zur Kennung des gemerkten Standes:
     * Wird der Ordner außerhalb der App umbenannt oder gelöscht und (egal von wem) neu angelegt, fehlt sie, und beide Seiten werden neu zusammengeführt.
     * Sonst sähe der leere neue Ordner aus wie „alles gelöscht“, und der PC räumte alles weg.
     */
    fun open(): String? {
        if (!root.isDirectory && !root.mkdirs()) return null
        if (mark().isEmpty()) runCatching { markFile.writeText(java.util.UUID.randomUUID().toString()) } // Speicher ganz voll: ohne Kennung weiter wie früher
        return mark().also { opened = it }
    }

    override fun free() = root.usableSpace

    override fun read(path: String, offset: Long): InputStream {
        if (!root.isDirectory) throw IOException("Air-Ordner fehlt") // nicht „diese Datei ist weg“
        return FileInputStream(File(root, path)).apply { if (offset > 0) channel.position(offset) }
    }

    /** Ist der ganze Ordner gerade weg (umbenannt, Karte ausgeworfen), ist die Datei nicht gelöscht: dann endet der Abgleich, und der PC behält die halbe Datei. */
    override fun isCurrent(path: String, m: Meta): Boolean {
        val f = File(root, path)
        if (!f.exists() && !root.isDirectory) throw IOException("Air-Ordner fehlt")
        return Meta(f.length(), f.lastModified()) == m
    }

    /** Neben dem Ziel: Fertigstellen ist ein Umbenennen, und gleichzeitige Übertragungen bremsen sich nicht in einem gemeinsamen Ordner. */
    private fun part(path: String, key: String) = File(File(root, path).parentFile, PART + key)

    override fun partLength(path: String, key: String) = part(path, key).length()

    override fun appendPart(path: String, key: String): OutputStream {
        if (!root.isDirectory) throw IOException("Air-Ordner fehlt") // mitten im Abgleich umbenannt: nicht nebenbei neu anlegen
        val p = part(path, key)
        p.parentFile?.mkdirs()
        return FileOutputStream(p, true)
    }

    override fun commitPart(path: String, key: String, expect: Meta?): Meta {
        val f = File(root, path)
        // Inzwischen am Handy geändert (oder neu): nicht wegräumen, der nächste Abgleich sieht beide Fassungen als Konflikt
        synchronized(NAMES) {
            if (f.exists() && Meta(f.length(), f.lastModified()) != expect) throw Changed(path)
            if (f.exists()) trash(path)
            if (!part(path, key).renameTo(f)) throw IOException("Ablegen fehlgeschlagen: $path")
        }
        changed(f)
        return Meta(f.length(), f.lastModified())
    }

    // Angelegten Ordner stehen lassen: sonst weckt eine am PC gesperrte Datei bei jedem Abgleich den Beobachter für den nächsten
    override fun dropPart(path: String, key: String) {
        part(path, key).delete()
    }

    /** In den Papierkorb: Name mit Zeitstempel vorn, damit [purge] alte Einträge erkennt. */
    override fun trash(path: String, expect: Meta?) {
        val f = File(root, path)
        if (expect != null && Meta(f.length(), f.lastModified()) != expect) throw Changed(path) // seit der Liste bearbeitet: Änderung schlägt Löschung
        bin.mkdirs()
        var name = path.replace('/', '_')
        // Android erlaubt 255 Bytes je Name: tiefe Pfade von vorn kürzen, der Dateiname am Ende bleibt
        while (name.toByteArray().size > 200) name = name.drop(Character.charCount(name.codePointAt(0)))
        var t = File(bin, "${System.currentTimeMillis()}-$name")
        var n = 2
        while (t.exists()) t = File(bin, "${System.currentTimeMillis()}-$n-$name").also { n++ } // a/b_c und a_b/c ergäben sonst denselben Namen
        if (!f.renameTo(t)) throw IOException("Papierkorb fehlgeschlagen: $path")
        changed(f)
        var dir = f.parentFile
        while (dir != null && dir != root && dir.list()?.isEmpty() == true) { // leere Ordner mit entfernen
            dir.delete()
            dir = dir.parentFile
        }
    }

    fun binStats(): Pair<Int, Long> = bin.walkTopDown().filter { it.isFile }.fold(0 to 0L) { (n, s), f -> n + 1 to s + f.length() }

    fun emptyBin() {
        bin.deleteRecursively()
    }

    /** Papierkorb-Einträge älter als [days] Tage endgültig löschen (halbe Übertragungen räumt [list] weg). */
    fun purge(days: Int = 30) {
        val old = System.currentTimeMillis() - days * 86_400_000L
        bin.listFiles()?.forEach { if ((it.name.substringBefore('-').toLongOrNull() ?: 0) <= old) it.deleteRecursively() }
    }

    /** Datei von außen (Teilen, „+“) in den Ordner [dir] übernehmen, ohne etwas zu überschreiben. */
    fun import(dir: File, name: String, src: InputStream): File {
        dir.mkdirs()
        return place(src, dir) { free(dir, safeName(name)) }.also(changed)
    }

    /**
     * Erst unter eigenem Namen in [dir] schreiben, dann umbenennen: bricht es ab (Speicher voll, App beendet), geht keine halbe Datei an den PC.
     * [to] wählt den Namen erst nach dem Schreiben: ein großes Video braucht lange, inzwischen kann eine gleichnamige Datei angekommen sein.
     */
    private fun place(src: InputStream, dir: File, to: () -> File): File {
        val part = File(dir, ".gimbo-in-${java.util.UUID.randomUUID()}")
        try {
            src.use { i2 -> FileOutputStream(part).use { i2.copyTo(it, 256 * 1024) } }
            return synchronized(NAMES) { to().also { if (!part.renameTo(it)) throw IOException("Ablegen fehlgeschlagen: ${it.name}") } }
        } finally {
            part.delete()
        }
    }

    /** Fremder Name so angepasst, dass Windows und der Abgleich ihn annehmen (sonst käme die Datei nie am PC an). */
    private fun safeName(name: String): String {
        val n = name.replace(BAD, "_").trim().trimEnd('.', ' ').ifEmpty { "Datei" }
        return validName(n) ?: "_$n"
    }

    /** Name, den Windows und der Abgleich annehmen; sonst null. */
    fun validName(name: String): String? = name.trim().takeIf {
        it.isNotEmpty() && !BAD.containsMatchIn(it) && !it.startsWith(".gimbo") && !it.endsWith('.') && it != ".." &&
            it.substringBefore('.').trimEnd().uppercase() !in RESERVED
    }

    /** Freier Name in [dir]: „Foto.jpg“, sonst „Foto (2).jpg“ usw. (bei Ordnern ohne Endung). */
    fun free(dir: File, name: String, folder: Boolean = false): File {
        var f = File(dir, name)
        var i = 2
        while (f.exists()) {
            f = File(dir, if (folder || '.' !in name) "$name ($i)" else name.substringBeforeLast('.') + " ($i)." + name.substringAfterLast('.'))
            i++
        }
        return f
    }

    fun rename(f: File, name: String): File {
        val n = validName(name) ?: throw IOException("Name")
        if (n == f.name) return f
        val to = File(f.parentFile, n)
        synchronized(NAMES) {
            if (to.exists() && !to.path.equals(f.path, ignoreCase = true)) throw IOException("Gibt es schon")
            if (!f.renameTo(to)) throw IOException("Umbenennen fehlgeschlagen")
        }
        changed(f)
        changed(to)
        return to
    }

    fun newFolder(dir: File, name: String): File {
        val f = free(dir, validName(name) ?: throw IOException("Name"), folder = true)
        if (!f.mkdirs()) throw IOException("Ordner anlegen fehlgeschlagen")
        return f
    }

    /** Dateien und Ordner (mit allem darin) nach [dir] kopieren, ohne etwas zu überschreiben; auch von außerhalb des Air-Ordners. */
    fun copy(items: List<File>, dir: File) = outermost(items).forEach { f ->
        if (f.isDirectory && dir.startsWith(f)) throw IOException("Ordner in sich selbst")
        if (!f.isDirectory) {
            dir.mkdirs()
            val t = place(FileInputStream(f), dir) { free(dir, f.name) }
            t.setLastModified(f.lastModified())
            changed(t)
            return@forEach
        }
        val to = synchronized(NAMES) { free(dir, f.name, folder = true).also { it.mkdirs() } }
        f.walkTopDown().onEnter { !it.name.startsWith(".gimbo") }.forEach { s ->
            val want = File(to, s.relativeTo(f).path)
            if (s.isDirectory) want.mkdirs() else if (!s.name.startsWith(".gimbo")) {
                val sub = want.parentFile!!.apply { mkdirs() }
                val t = place(FileInputStream(s), sub) { free(sub, s.name) } // inzwischen kann dort schon etwas liegen
                t.setLastModified(s.lastModified())
                changed(t)
            }
        }
    }

    /** Innerhalb des Air-Ordners verschieben (Umbenennen, also sofort); gleicher Name im Ziel bekommt „(2)“. */
    fun move(items: List<File>, dir: File) = outermost(items).forEach { f ->
        if (f.parentFile == dir) return@forEach
        if (f.isDirectory && dir.startsWith(f)) throw IOException("Ordner in sich selbst")
        dir.mkdirs()
        val to = synchronized(NAMES) { free(dir, f.name, f.isDirectory).also { if (!f.renameTo(it)) throw IOException("Verschieben fehlgeschlagen: ${f.name}") } }
        changed(f)
        changed(to)
    }

    /** In den Papierkorb (Ordner mit allem darin); am PC landet es beim Abgleich im Windows-Papierkorb. */
    fun delete(items: List<File>) = outermost(items).forEach { trash(it.relativeTo(root).invariantSeparatorsPath) }

    private companion object {
        const val PART = ".gimbo-part-"

        /** Namen prüfen und belegen in einem Schritt: renameTo ersetzt auf Android ohne Nachfrage. Gemeinsam, weil jede Übernahme ihren eigenen [FolderStore] hat. */
        val NAMES = Any()
        val BAD = Regex("[\\\\/:*?\"<>|\\x00-\\x1f]")
        val RESERVED = setOf("CON", "PRN", "AUX", "NUL") + (1..9).flatMap { listOf("COM$it", "LPT$it") }
    }
}

/**
 * Gemerkter Stand für den Ordner [store] und den PC-Ordner [pc], samt Kennung zum Sichern; null = Ordner nicht da.
 * Anderer Ordner auf einer Seite: leerer Stand, also neu zusammenführen und nichts löschen.
 */
fun openBase(f: File, store: FolderStore, pc: String): Pair<String, MutableMap<String, Base>>? {
    val known = store.root.isDirectory
    val mark = store.open() ?: return null
    if (!known) f.delete() // gerade neu angelegt: der Stand gehört zu einem anderen
    val old = "$pc|${store.root.path}" // Stand bis 1.4.0, ohne Kennung: nur, wenn noch etwas davon da ist
    val fid = "$old|$mark"
    val base = BaseFile.load(f, fid)
    if (base.isEmpty()) BaseFile.load(f, old).takeIf { m -> m.keys.any { File(store.root, it).exists() } }?.let { base += it }
    return fid to base
}

private val JUNK = setOf("desktop.ini", "thumbs.db", ".ds_store")

/** Hilfsdateien von Windows, macOS und Office: gleicht der PC nie ab (dort SafePath.Ignored), also hier auch nicht. */
fun ignored(name: String): Boolean = name.startsWith("~$") || name.lowercase() in JUNK

/** Ohne das, was in einem ebenfalls gewählten Ordner liegt (Suche › „Alle“ liefert beides): es geht mit dem Ordner mit. */
fun outermost(items: Collection<File>): List<File> {
    val all = items.toHashSet()
    return items.filter { f -> generateSequence(f.parentFile) { it.parentFile }.none { it in all } }
}

/** Nur Dateien anderer Apps annehmen: über file:// oder die eigene Adresse ließen sich sonst private Dateien (Kopplung) in den Air-Ordner holen. */
fun shareable(scheme: String?, authority: String?, own: String): Boolean =
    scheme == "content" && authority?.substringAfterLast('@').let { it != null && it != own && !it.startsWith("$own.") }

/** Name für eine geteilte Datei: fehlt die Endung, kommt sie vom Dateityp ([ext]). */
fun withExtension(name: String?, ext: String?): String {
    val n = name?.trim().orEmpty().ifEmpty { "Datei" }
    return if ('.' in n.drop(1) || ext.isNullOrBlank()) n else "$n.$ext"
}

/** Name für geteilten Text (Link, Notiz): Betreff, sonst erste Zeile, sonst Datum; immer .txt. */
fun textFileName(subject: String?, text: String, now: Long): String {
    val base = (subject?.takeIf { it.isNotBlank() } ?: text.lineSequence().firstOrNull { it.isNotBlank() })
        ?.replace(Regex("^https?://"), "")?.replace(Regex("[\\\\/:*?\"<>|\\s]+"), " ")?.trim()?.take(60)?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: "Text " + java.text.SimpleDateFormat("yyyy-MM-dd HHmm", java.util.Locale.ROOT).format(java.util.Date(now))
    return "$base.txt"
}

/**
 * Pfade mit /; Namen, die mit [own] beginnen, gehören nicht dazu (Dateien davon gehen an [onOwn]).
 * Was sich nicht lesen lässt, kommt nach [unread]: es fehlt dann in der Liste, ist aber nicht gelöscht. Ist das der Ordner selbst, wirft es.
 * Ein Systemaufruf je Datei und kein File.relativeTo: bei zehntausenden Dateien vielfach schneller.
 */
fun scan(root: File, own: String, unread: MutableList<String>? = null, onOwn: (Path, BasicFileAttributes) -> Unit = { _, _ -> }): Map<String, Meta> {
    val out = HashMap<String, Meta>()
    if (!root.isDirectory) return out
    val base = root.toPath()
    // Gemerkte Stände stammen von File.lastModified (auf Android teils ganze Sekunden): NIO-Zeit einmal daran angleichen, sonst File
    var mode = 0 // 0 = noch offen, 1 = gleich, 2 = Sekunden, 3 = File
    fun time(file: Path, attrs: BasicFileAttributes): Long {
        val nio = attrs.lastModifiedTime().toMillis()
        if (mode == 1) return nio
        if (mode == 2) return nio - nio % 1000
        val f = file.toFile().lastModified()
        if (mode == 0 && nio > 0 && nio % 1000 != 0L) mode = when (f) { nio -> 1; nio - nio % 1000 -> 2; else -> 3 }
        return f
    }
    Files.walkFileTree(base, object : SimpleFileVisitor<Path>() {
        override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes) =
            if (dir != base && dir.fileName.toString().startsWith(own)) FileVisitResult.SKIP_SUBTREE else FileVisitResult.CONTINUE

        override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
            if (file.fileName.toString().startsWith(own)) onOwn(file, attrs)
            else if (attrs.isRegularFile) out[base.relativize(file).toString().replace(File.separatorChar, '/')] = Meta(attrs.size(), time(file, attrs))
            return FileVisitResult.CONTINUE
        }

        override fun visitFileFailed(file: Path, exc: IOException): FileVisitResult {
            if (file == base) throw exc
            if (exc !is java.nio.file.NoSuchFileException) unread?.add(base.relativize(file).toString().replace(File.separatorChar, '/')) // sonst gerade gelöscht
            return FileVisitResult.CONTINUE
        }
    })
    return out
}
