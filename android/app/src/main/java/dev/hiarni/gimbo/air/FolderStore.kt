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
 * Der Air-Ordner als normaler Ordner (am Handy mit „Zugriff auf alle Dateien“, in den Tests ein Temp-Ordner).
 * Hilfsdateien liegen unter .gimbo-… und werden nie abgeglichen: halbe Übertragungen und der Papierkorb (30 Tage).
 * [changed] meldet neue oder entfernte Dateien (am Handy: Medienscanner, damit die Galerie sie sieht).
 */
class FolderStore(val root: File, private val changed: (File) -> Unit = {}) : Store {
    val bin = File(root, ".gimbo-papierkorb")

    /**
     * Alle Dateien mit Größe und Zeit. Ein Systemaufruf je Datei (statt drei mit File): bei zehntausenden Dateien spürbar.
     * Räumt nebenbei halbe Übertragungen weg, die seit einer Woche liegen (spart einen zweiten Durchlauf).
     */
    override fun list(): Map<String, Meta> {
        val week = System.currentTimeMillis() - 7 * 86_400_000L
        return scan(root, ".gimbo") { file, attrs ->
            if (file.fileName.toString().startsWith(".gimbo-part-") && attrs.lastModifiedTime().toMillis() < week) runCatching { Files.delete(file) }
        }
    }

    override fun free() = root.usableSpace

    override fun read(path: String, offset: Long): InputStream = FileInputStream(File(root, path)).apply {
        if (offset > 0) channel.position(offset)
    }

    /**
     * Halbe Übertragung liegt neben dem Ziel (wie am PC): Fertigstellen ist ein Umbenennen im selben Ordner, und gleichzeitige
     * Übertragungen streiten nicht um einen gemeinsamen Ordner (gemessen: der bremste vier Verbindungen auf die halbe Geschwindigkeit).
     */
    private fun part(path: String, key: String) = File(File(root, path).parentFile, ".gimbo-part-$key")

    override fun partLength(path: String, key: String) = part(path, key).length()

    override fun appendPart(path: String, key: String): OutputStream {
        val p = part(path, key)
        p.parentFile?.mkdirs()
        return FileOutputStream(p, true)
    }

    override fun commitPart(path: String, key: String, expect: Meta?): Meta {
        val f = File(root, path)
        // Inzwischen am Handy geändert (oder neu): nicht wegräumen, der nächste Abgleich sieht beide Fassungen als Konflikt
        if (f.exists() && Meta(f.length(), f.lastModified()) != expect) throw IOException("Am Handy inzwischen geändert: $path")
        if (f.exists()) trash(path)
        if (!part(path, key).renameTo(f)) throw IOException("Ablegen fehlgeschlagen: $path")
        changed(f)
        return Meta(f.length(), f.lastModified())
    }

    // Nur der Teil: einen dafür angelegten Ordner stehen lassen. Ihn wegzuräumen hieße bei einer am PC gesperrten Datei bei jedem
    // Abgleich anlegen und löschen, und jedes davon weckt den Beobachter für den nächsten Abgleich
    override fun dropPart(path: String, key: String) {
        part(path, key).delete()
    }

    /** In den Papierkorb: Name mit Zeitstempel vorn, damit [purge] alte Einträge erkennt. */
    override fun trash(path: String) {
        val f = File(root, path)
        bin.mkdirs()
        var name = path.replace('/', '_')
        // Android erlaubt 255 Bytes je Name: tiefe Pfade von vorn kürzen, der Dateiname am Ende bleibt (wie am PC)
        while (name.toByteArray().size > 200) name = name.drop(Character.charCount(name.codePointAt(0)))
        var t = File(bin, "${System.currentTimeMillis()}-$name")
        var n = 2
        while (t.exists()) t = File(bin, "${System.currentTimeMillis()}-$n-$name").also { n++ } // a/b_c und a_b/c ergäben sonst denselben Namen
        if (!f.renameTo(t)) throw IOException("Papierkorb fehlgeschlagen: $path")
        changed(f)
        var dir = f.parentFile
        while (dir != null && dir != root && dir.list()?.isEmpty() == true) { // leere Ordner wie am PC mit entfernen
            dir.delete()
            dir = dir.parentFile
        }
    }

    /** Anzahl und Größe im Papierkorb. */
    fun binStats(): Pair<Int, Long> = bin.walkTopDown().filter { it.isFile }.fold(0 to 0L) { (n, s), f -> n + 1 to s + f.length() }

    /** Papierkorb von Hand leeren: endgültig. */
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
        val f = free(dir, name.replace(BAD, "_").trim().ifEmpty { "Datei" })
        val part = File(dir, ".gimbo-in-${System.nanoTime()}")
        try {
            src.use { i2 -> FileOutputStream(part).use { i2.copyTo(it, 256 * 1024) } }
            if (!part.renameTo(f)) throw IOException("Ablegen fehlgeschlagen: $name")
        } finally {
            part.delete()
        }
        changed(f)
        return f
    }

    // ---------------------------------------------------------------- Dateiaktionen der App (der Abgleich bildet sie am PC ab)

    /** Name, den Windows und der Abgleich annehmen; sonst null. */
    fun validName(name: String): String? = name.trim().takeIf {
        it.isNotEmpty() && !BAD.containsMatchIn(it) && !it.startsWith(".gimbo") && !it.endsWith('.') && it != ".." &&
            it.substringBefore('.').uppercase() !in RESERVED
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
        if (to.exists() && !to.path.equals(f.path, ignoreCase = true)) throw IOException("Gibt es schon")
        if (!f.renameTo(to)) throw IOException("Umbenennen fehlgeschlagen")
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
    fun copy(items: List<File>, dir: File) = items.forEach { f ->
        if (f.isDirectory && dir.startsWith(f)) throw IOException("Ordner in sich selbst")
        val to = free(dir, f.name, f.isDirectory)
        f.walkTopDown().onEnter { !it.name.startsWith(".gimbo") }.forEach { s ->
            val t = File(to, s.relativeTo(f).path)
            if (s.isDirectory) t.mkdirs() else if (!s.name.startsWith(".gimbo")) {
                t.parentFile?.mkdirs()
                s.copyTo(t)
                t.setLastModified(s.lastModified())
                changed(t)
            }
        }
    }

    /** Innerhalb des Air-Ordners verschieben (Umbenennen, also sofort); gleicher Name im Ziel bekommt „(2)“. */
    fun move(items: List<File>, dir: File) = items.forEach { f ->
        if (f.parentFile == dir) return@forEach
        if (f.isDirectory && dir.startsWith(f)) throw IOException("Ordner in sich selbst")
        dir.mkdirs()
        val to = free(dir, f.name, f.isDirectory)
        if (!f.renameTo(to)) throw IOException("Verschieben fehlgeschlagen: ${f.name}")
        changed(f)
        changed(to)
    }

    /** In den Papierkorb (Ordner mit allem darin); am PC landet es beim Abgleich im Windows-Papierkorb. */
    fun delete(items: List<File>) = items.forEach { trash(it.relativeTo(root).invariantSeparatorsPath) }

    private companion object {
        val BAD = Regex("[\\\\/:*?\"<>|]")
        val RESERVED = setOf("CON", "PRN", "AUX", "NUL") + (1..9).flatMap { listOf("COM$it", "LPT$it") }
    }
}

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
 * Alle Dateien unter [root] mit Größe und Zeit, Pfade mit /. Ordner und Dateien, deren Name mit [own] beginnt, gehören nicht dazu
 * (Dateien davon gehen an [onOwn]). Ein Systemaufruf je Datei und Pfade ohne File.relativeTo: gemessen bei 20.000 Dateien über 100-mal schneller.
 */
fun scan(root: File, own: String, onOwn: (Path, BasicFileAttributes) -> Unit = { _, _ -> }): Map<String, Meta> {
    val out = HashMap<String, Meta>()
    if (!root.isDirectory) return out
    val base = root.toPath()
    // Gemerkte Stände stammen von File.lastModified (auf Android teils nur ganze Sekunden). Einmal je Durchlauf vergleichen, wie die
    // schnelle NIO-Zeit dazu steht (gleich oder auf Sekunden abgerundet), und sie dann genauso liefern; passt sie nicht, eben File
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

        override fun visitFileFailed(file: Path, exc: IOException) = FileVisitResult.CONTINUE // kein Zugriff: auslassen
    })
    return out
}
