package dev.hiarni.gimbo.air

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/**
 * Der Air-Ordner als normaler Ordner (am Handy mit „Zugriff auf alle Dateien“, in den Tests ein Temp-Ordner).
 * Hilfsdateien liegen unter .gimbo-… und werden nie abgeglichen: halbe Übertragungen und der Papierkorb (30 Tage).
 * [changed] meldet neue oder entfernte Dateien (am Handy: Medienscanner, damit die Galerie sie sieht).
 */
class FolderStore(val root: File, private val changed: (File) -> Unit = {}) : Store {
    private val oldParts = File(root, ".gimbo-parts") // bis 0.2.0 lagen halbe Übertragungen alle hier: nur noch aufräumen
    val bin = File(root, ".gimbo-papierkorb")

    override fun list(): Map<String, Meta> = root.walkTopDown()
        .onEnter { !it.name.startsWith(".gimbo") }
        .filter { it.isFile && !it.name.startsWith(".gimbo") }
        .associate { it.relativeTo(root).invariantSeparatorsPath to Meta(it.length(), it.lastModified()) }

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

    override fun commitPart(path: String, key: String): Meta {
        val f = File(root, path)
        if (f.exists()) trash(path)
        if (!part(path, key).renameTo(f)) throw IOException("Ablegen fehlgeschlagen: $path")
        changed(f)
        return Meta(f.length(), f.lastModified())
    }

    override fun dropPart(path: String, key: String) {
        part(path, key).delete()
    }

    /** In den Papierkorb: Name mit Zeitstempel vorn, damit [purge] alte Einträge erkennt. */
    override fun trash(path: String) {
        val f = File(root, path)
        bin.mkdirs()
        val t = File(bin, "${System.currentTimeMillis()}-${path.replace('/', '_')}")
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

    /** Papierkorb-Einträge älter als [days] Tage endgültig löschen, halbe Übertragungen nach einer Woche. */
    fun purge(days: Int = 30) {
        val old = System.currentTimeMillis() - days * 86_400_000L
        bin.listFiles()?.forEach { if ((it.name.substringBefore('-').toLongOrNull() ?: 0) < old) it.deleteRecursively() }
        val week = System.currentTimeMillis() - 7 * 86_400_000L
        root.walkTopDown().onEnter { it == root || !it.name.startsWith(".gimbo") }
            .filter { it.isFile && it.name.startsWith(".gimbo-part-") && it.lastModified() < week }.forEach { it.delete() }
        oldParts.listFiles()?.forEach { if (it.lastModified() < week) it.delete() }
        if (oldParts.list()?.isEmpty() == true) oldParts.delete()
    }

    /** Datei von außen (Teilen, „+“) in den Ordner [dir] übernehmen, ohne etwas zu überschreiben. */
    fun import(dir: File, name: String, src: InputStream): File {
        dir.mkdirs()
        val clean = name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifEmpty { "Datei" }
        var f = File(dir, clean)
        var i = 2
        while (f.exists()) {
            f = File(dir, clean.substringBeforeLast('.', clean) + " ($i)" + (if ('.' in clean) "." + clean.substringAfterLast('.') else ""))
            i++
        }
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
}
