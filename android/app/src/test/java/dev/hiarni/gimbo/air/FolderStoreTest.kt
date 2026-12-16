package dev.hiarni.gimbo.air

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import kotlin.io.path.createTempDirectory

class FolderStoreTest {
    private val root = createTempDirectory("air").toFile()
    private val store = FolderStore(root)
    private fun file(p: String, text: String = p) = File(root, p).apply { parentFile!!.mkdirs(); writeText(text) }

    @Test fun namen() {
        assertEquals("Foto.jpg", store.validName("  Foto.jpg "))
        listOf("", "a/b", "frage?", "con", "COM1.txt", "punkt.", ".gimbo-x", "..").forEach { assertNull(it, store.validName(it)) }
        file("Foto.jpg")
        assertEquals("Foto (2).jpg", store.free(root, "Foto.jpg").name)
        File(root, "Urlaub.2025").mkdirs()
        assertEquals("Urlaub.2025 (2)", store.free(root, "Urlaub.2025", folder = true).name)
    }

    @Test fun umbenennenKopierenVerschiebenLoeschen() {
        val a = file("Urlaub/Strand/a.jpg", "A")
        file("Urlaub/b.txt", "B")
        val urlaub = File(root, "Urlaub")

        assertEquals("c.jpg", store.rename(a, "c.jpg").name)
        assertTrue(runCatching { store.rename(File(root, "Urlaub/b.txt"), "x?.txt") }.exceptionOrNull() is IOException)

        // Ganzen Ordner kopieren: alles drin, zweite Kopie bekommt „(2)“; nie in sich selbst
        val ziel = File(root, "Ziel").apply { mkdirs() }
        store.copy(listOf(urlaub), ziel)
        store.copy(listOf(urlaub), ziel)
        assertEquals("A", File(ziel, "Urlaub/Strand/c.jpg").readText())
        assertEquals("B", File(ziel, "Urlaub (2)/b.txt").readText())
        assertTrue(runCatching { store.copy(listOf(urlaub), File(urlaub, "Strand")) }.isFailure)

        // Verschieben: Quelle weg, Ziel da; gleicher Name → „(2)“
        file("b.txt", "B2")
        store.move(listOf(File(root, "b.txt")), urlaub)
        assertFalse(File(root, "b.txt").exists())
        assertEquals("B2", File(urlaub, "b (2).txt").readText())
        assertTrue(runCatching { store.move(listOf(urlaub), File(urlaub, "Strand")) }.isFailure)

        // Löschen: Ordner mit allem in den Papierkorb, nichts davon wird mehr abgeglichen
        store.delete(listOf(urlaub))
        assertFalse(urlaub.exists())
        assertTrue(store.binStats().first >= 3)
        assertTrue(store.list().keys.none { it.startsWith("Urlaub/") })

        assertEquals("Neu (2)", store.newFolder(root, "Neu").let { store.newFolder(root, "Neu") }.name)
    }

    @Test fun suche() {
        file("Urlaub/Strand.jpg"); file("Urlaub/2026/strand-2.png"); file("Arbeit/Bericht.pdf"); file("Urlaub/.gimbo-papierkorb/strand-alt.jpg")
        assertEquals(listOf("Strand.jpg", "strand-2.png"), search(root, " STRAND ", Filter.All).map { it.name }.sorted())
        assertEquals(listOf("Urlaub"), search(root, "urlaub", Filter.All).map { it.name }) // Ordner zählen mit
        assertEquals(listOf("Bericht.pdf"), search(root, "e", Filter.Docs).filter { it.isFile }.map { it.name })
        assertEquals(listOf("strand-2.png"), search(File(root, "Urlaub/2026"), "strand", Filter.All).map { it.name }) // nur unterhalb
    }

    @Test fun tieferPfadInDenPapierkorb() {
        val deep = (1..4).joinToString("/") { "Ordner $it mit einem recht langen Namen für den Urlaub im Sommer 2026 ä" } + "/IMG_20260714_153012_HDR.jpg"
        file(deep, "x")
        store.trash(deep) // ganzer Pfad als Name wäre über 255 Zeichen
        assertFalse(File(root, deep).exists())
        val binned = File(root, ".gimbo-papierkorb").listFiles()!!.single()
        assertTrue(binned.name.endsWith("IMG_20260714_153012_HDR.jpg"))
        assertTrue(binned.name.toByteArray().size <= 255)
    }

    @Test fun sortieren() {
        file("b.txt", "1234567890").setLastModified(1_000_000)
        file("a.txt", "1").setLastModified(3_000_000)
        file("c.txt", "12345").setLastModified(2_000_000)
        File(root, "Ordner").mkdirs()
        assertEquals(listOf("Ordner", "a.txt", "b.txt", "c.txt"), entries(root, Filter.All, Sort.Name).map { it.name })
        assertEquals(listOf("Ordner", "a.txt", "c.txt", "b.txt"), entries(root, Filter.All, Sort.Date).map { it.name }) // neueste oben
        assertEquals(listOf("Ordner", "b.txt", "c.txt", "a.txt"), entries(root, Filter.All, Sort.Size).map { it.name }) // größte oben
        assertEquals("1:15", fmtLength(75_000))
        assertEquals("1:02:03", fmtLength(3_723_000))
    }

    @Test fun geteilteNamen() {
        assertEquals("Foto.jpg", withExtension("Foto.jpg", "png"))
        assertEquals("IMG-2041.jpg", withExtension("IMG-2041", "jpg"))
        assertEquals("Datei.pdf", withExtension(null, "pdf"))
        assertEquals(".hidden.txt", withExtension(".hidden", "txt"))
        assertEquals("Notiz", withExtension("Notiz", null))
        assertEquals("Einkauf.txt", textFileName("Einkauf", "Milch", 0))
        assertEquals("example.com watch v=1.txt", textFileName(null, "https://example.com/watch?v=1", 0))
        assertTrue(textFileName(" ", "  ", 0).matches(Regex("Text \\d{4}-\\d{2}-\\d{2} \\d{4}\\.txt")))
        assertEquals(64, textFileName("x".repeat(200), "", 0).length)
    }
}
