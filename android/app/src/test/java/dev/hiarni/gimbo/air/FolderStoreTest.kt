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

    @Test fun listeUndAufraeumen() {
        file("a.txt", "12345")
        file("Ordner/ü b.jpg", "x")
        File(root, "Ordner/x.jpg.tmp").mkdirs() // leerer Ordner zählt nicht als Datei
        file(".gimbo-papierkorb/1-alt.txt")
        val fresh = file("Ordner/.gimbo-part-neu")
        val old = file("Ordner/.gimbo-part-alt").apply { setLastModified(System.currentTimeMillis() - 8 * 86_400_000L) }
        val list = store.list()
        assertEquals(setOf("a.txt", "Ordner/ü b.jpg"), list.keys)
        assertEquals(5L, list["a.txt"]!!.size)
        assertEquals(File(root, "a.txt").lastModified(), list["a.txt"]!!.mtime)
        assertTrue(fresh.exists()) // läuft vielleicht noch
        assertFalse(old.exists()) // seit über einer Woche liegen geblieben

        store.trash("a.txt")
        store.purge(30)
        assertEquals(1, store.binStats().first) // frisch Gelöschtes bleibt, das Alte (Zeitstempel 1) ist weg
        store.purge(0) // „sofort“
        assertEquals(0, store.binStats().first)
    }

    @Test fun ablegenNurUeberDieErwarteteFassung() {
        val f = file("x.txt", "alt")
        val alt = Meta(f.length(), f.lastModified())
        store.appendPart("x.txt", "k").use { it.write("neu".toByteArray()) }
        f.writeText("am Handy geändert, während der Download lief")
        assertTrue(runCatching { store.commitPart("x.txt", "k", alt) }.exceptionOrNull() is IOException)
        assertEquals("am Handy geändert, während der Download lief", f.readText()) // nicht in den Papierkorb
        assertEquals(0, store.binStats().first)
        store.commitPart("x.txt", "k", Meta(f.length(), f.lastModified()))
        assertEquals("neu", f.readText())
        assertEquals(1, store.binStats().first)
        assertTrue(runCatching { store.commitPart("y.txt", "k2", null) }.isFailure) // kein Teil da
    }

    @Test fun loeschenNurDieErwarteteFassung() {
        val f = file("z.txt", "alt")
        val listed = store.list().getValue("z.txt")
        f.writeText("inzwischen bearbeitet")
        assertTrue(runCatching { store.trash("z.txt", listed) }.exceptionOrNull() is Changed)
        assertEquals("inzwischen bearbeitet", f.readText())
        store.trash("z.txt", store.list().getValue("z.txt"))
        assertFalse(f.exists())
    }

    @Test fun fremdeNamenPassenFuerWindows() {
        fun got(n: String) = store.import(root, n, "x".byteInputStream()).name
        assertEquals("_con.txt", got("con.txt"))
        assertEquals("Bericht", got("Bericht. "))
        assertEquals("a_b_.txt", got("a:b\n.txt"))
        assertEquals("_.gimbo-x", got(".gimbo-x"))
        assertEquals("Datei", got("..."))
        assertEquals("Foto.jpg", got("Foto.jpg"))
    }

    @Test fun ordnerUndInhaltZusammenGewaehlt() {
        val urlaub = File(root, "Urlaub")
        val items = listOf(urlaub, file("Urlaub/Urlaub 1.jpg"), file("Urlaub-Liste.pdf"), file("Urlaub/a/Urlaub 2.jpg"))
        val ziel = File(root, "Ziel").apply { mkdirs() }
        store.copy(items, ziel)
        assertEquals(setOf("Ziel/Urlaub/Urlaub 1.jpg", "Ziel/Urlaub/a/Urlaub 2.jpg", "Ziel/Urlaub-Liste.pdf"), store.list().keys.filter { it.startsWith("Ziel/") }.toSet())
        store.delete(items)
        assertEquals(3, store.list().size) // nur noch die Kopien
    }

    /** Während ein großes Video noch kopiert, kommt eine andere Datei gleichen Namens: beide bleiben. */
    @Test fun gleicherNameWaehrendDesKopierens() {
        val langsam = object : java.io.InputStream() {
            var n = 0
            override fun read(): Int {
                if (n == 0) FolderStore(root).import(root, "video.mp4", "zweites".byteInputStream())
                return if (n < 6) "erstes"[n++].code else -1
            }
        }
        store.import(root, "video.mp4", langsam)
        assertEquals("zweites", File(root, "video.mp4").readText())
        assertEquals("erstes", File(root, "video (2).mp4").readText())
        // Kopieren geht denselben Weg
        val ziel = File(root, "Ziel").apply { mkdirs() }
        repeat(2) { store.copy(listOf(File(root, "video.mp4")), ziel) }
        assertEquals(setOf("video.mp4", "video (2).mp4"), ziel.list()!!.toSet())
    }

    /** Teilen, „+“ und der Abgleich legen gleichzeitig denselben Namen ab: nichts geht verloren. */
    @Test fun gleicherNameZurSelbenZeit() {
        val pool = java.util.concurrent.Executors.newFixedThreadPool(8)
        try {
            repeat(25) { n ->
                val los = java.util.concurrent.CountDownLatch(1)
                val jobs = (0 until 8).map { i -> pool.submit { los.await(); FolderStore(root).import(root, "bild$n.jpg", "$i".byteInputStream()) } }
                los.countDown()
                jobs.forEach { it.get() }
                assertEquals((0 until 8).map { "$it" }.toSet(), root.listFiles()!!.filter { it.name.startsWith("bild$n.") || it.name.startsWith("bild$n (") }.map { it.readText() }.toSet())
            }
        } finally {
            pool.shutdownNow()
        }
    }

    @Test fun abgebrochenesHinzufuegenHinterlaesstNichts() {
        val kaputt = object : java.io.InputStream() {
            var n = 0
            override fun read(): Int = if (n++ < 1000) 1 else throw IOException("Speicher voll")
        }
        assertTrue(runCatching { store.import(root, "video.mp4", kaputt) }.isFailure)
        assertEquals(0, root.list()!!.size)
        // Kopieren geht denselben Weg; ein Rest nach App-Ende verschwindet nach einer Woche
        val rest = file(".gimbo-in-1").apply { setLastModified(System.currentTimeMillis() - 8 * 86_400_000L) }
        val frisch = file(".gimbo-in-2")
        store.list()
        assertFalse(rest.exists())
        assertTrue(frisch.exists())
        val q = file("alt.txt", "x").apply { setLastModified(1_000_000_000) }
        store.copy(listOf(q), File(root, "b"))
        assertEquals(1_000_000_000, File(root, "b/alt.txt").lastModified())
    }

    @Test fun hilfsdateienBleibenAussenVor() {
        listOf("desktop.ini", "Fotos/Thumbs.db", "Fotos/~\$Brief.docx", ".DS_Store", "Fotos/echt.jpg").forEach { file(it) }
        assertEquals(setOf("Fotos/echt.jpg"), store.list().keys)
    }

    /** Air-Ordner außerhalb der App umbenannt: der alte Stand darf nie gegen den leeren neuen Ordner verglichen werden, egal wer ihn anlegt und wann. */
    @Test fun umbenannterOrdnerHatNeueKennung() {
        val weg = File(root.parentFile, root.name + "-alt")
        try {
            file("a.txt")
            val first = store.open()!!
            assertEquals(first, FolderStore(root).open())
            assertEquals(setOf("a.txt"), store.list().keys) // die Kennung selbst zählt nicht
            // Mitten im Abgleich weg: keine leere Liste, nichts nebenbei neu anlegen
            assertTrue(root.renameTo(weg))
            assertTrue(runCatching { store.list() }.isFailure)
            assertTrue(runCatching { store.appendPart("b.txt", "k") }.isFailure)
            assertFalse(root.exists())
            // Die App legt ihn über „Neuer Ordner“ neu an, während der alte Abgleich noch läuft
            File(root, "Neu").mkdirs()
            assertTrue(runCatching { store.list() }.isFailure)
            assertTrue(first != FolderStore(root).open())
            // Zurückbenannt: wieder derselbe
            root.deleteRecursively()
            assertTrue(weg.renameTo(root))
            assertEquals(first, FolderStore(root).open())
            assertEquals(null, FolderStore(File(file("belegt"), "Air")).open()) // Speicherkarte weg
        } finally {
            weg.deleteRecursively()
        }
    }

    /** Stand laden: gilt nur für genau diesen Ordner; der Stand von 1.4.0 (ohne Kennung) wird übernommen, aber nicht für einen neu angelegten. */
    @Test fun standGiltNurFuerDiesenOrdner() {
        val f = File(root.parentFile, root.name + "-base.json")
        val weg = File(root.parentFile, root.name + "-alt")
        val alt = mapOf("a.txt" to Base(1, 2, 3))
        try {
            file("a.txt")
            BaseFile.save(f, "pc|${root.path}", alt)
            val (fid, base) = openBase(f, store, "pc")!!
            assertEquals(alt, base)
            BaseFile.save(f, fid, base)
            assertEquals(alt, openBase(f, FolderStore(root), "pc")!!.second)
            assertEquals(0, openBase(f, FolderStore(root), "pc2")!!.second.size)
            // Umbenannt, dann legt „Hinzufügen“ den Ordner neu an: mit neuem Stand und mit dem von 1.4.0
            for (id in listOf(fid, "pc|${root.path}")) {
                BaseFile.save(f, id, alt)
                assertTrue(root.renameTo(weg))
                file("neu.txt")
                assertEquals(0, openBase(f, FolderStore(root), "pc")!!.second.size)
                root.deleteRecursively()
                // Vom Abgleich selbst neu angelegt, dann bricht das WLAN ab: auch beim nächsten Mal nicht
                assertEquals(0, openBase(f, FolderStore(root), "pc")!!.second.size)
                assertFalse(f.exists())
                root.deleteRecursively()
                assertTrue(weg.renameTo(root))
            }
        } finally {
            f.delete()
            weg.deleteRecursively()
        }
    }

    @Test fun nurFremdeInhalteAnnehmen() {
        val own = "dev.hiarni.gimbo.air"
        assertTrue(shareable("content", "com.android.providers.media", own))
        assertTrue(shareable("content", "10@com.whatsapp.provider.media", own))
        listOf("file" to null, "content" to "$own.files", "content" to "0@$own.files", "content" to null, null to null).forEach { (s, a) -> assertFalse("$s $a", shareable(s, a, own)) }
    }

    @Test fun zeitenWieFile() {
        val times = listOf(1_734_200_000_000L, 1_734_200_000_123L, 1_734_200_001_999L, 1_734_200_002_500L)
        times.forEachIndexed { i, ms -> file("z/$i.txt").setLastModified(ms) }
        val list = store.list()
        times.indices.forEach { i -> assertEquals(File(root, "z/$i.txt").lastModified(), list["z/$i.txt"]!!.mtime) }
    }

    @Test fun verworfenerTeilLaesstDenOrdnerStehen() {
        store.appendPart("neu/tief/x.txt", "k").use { it.write(1) }
        store.dropPart("neu/tief/x.txt", "k")
        assertTrue(File(root, "neu/tief").isDirectory) // kein Anlegen und Löschen bei jedem Abgleich (weckt sonst den Beobachter)
        assertEquals(0, File(root, "neu/tief").list()!!.size)
    }

    @Test fun papierkorbNamenUeberschreibenSichNicht() {
        file("a/b_c.txt", "1")
        file("a_b/c.txt", "2")
        store.trash("a/b_c.txt")
        store.trash("a_b/c.txt") // ergäbe denselben Namen, oft in derselben Millisekunde
        assertEquals(setOf("1", "2"), File(root, ".gimbo-papierkorb").listFiles()!!.map { it.readText() }.toSet())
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

    @Test fun ordnerWegIstNichtDateiWeg() {
        val root = kotlin.io.path.createTempDirectory("air-weg").toFile()
        val s = FolderStore(root)
        val f = File(root, "a.txt").apply { writeText("x") }
        val m = Meta(f.length(), f.lastModified())
        assertTrue(s.isCurrent("a.txt", m))
        f.delete()
        assertFalse(s.isCurrent("a.txt", m))
        assertTrue(runCatching { s.read("a.txt", 0) }.exceptionOrNull() is java.io.FileNotFoundException)
        root.deleteRecursively()
        assertTrue(runCatching { s.isCurrent("a.txt", m) }.exceptionOrNull() is java.io.IOException)
        assertFalse(runCatching { s.read("a.txt", 0) }.exceptionOrNull() is java.io.FileNotFoundException)
    }

    @Test fun nichtLesbarerOrdnerIstNichtGeloescht() {
        val root = kotlin.io.path.createTempDirectory("air-zu").toFile()
        File(root, "Urlaub/Strand").mkdirs()
        for (n in listOf("a.txt", "Urlaub/b.txt", "Urlaub/Strand/c.txt")) File(root, n).writeText("x")
        val s = FolderStore(root)
        val base = s.list().mapValues { (_, m) -> Base(m.size, m.mtime, m.mtime) }
        val remote = base.mapValues { (_, b) -> Meta(b.size, b.pc) }
        assertEquals(emptyList<String>(), s.unread)
        val dir = File(root, "Urlaub").toPath()
        val view = java.nio.file.Files.getFileAttributeView(dir, java.nio.file.attribute.AclFileAttributeView::class.java)
        val posix = view == null
        val before = view?.acl
        if (posix) dir.toFile().setReadable(false) else view.acl = listOf(
            java.nio.file.attribute.AclEntry.newBuilder().setType(java.nio.file.attribute.AclEntryType.DENY).setPrincipal(view.owner)
                .setPermissions(java.nio.file.attribute.AclEntryPermission.LIST_DIRECTORY).build(),
        ) + before!!
        try {
            val local = s.list()
            assertEquals(setOf("a.txt"), local.keys)
            assertEquals(listOf("Urlaub"), s.unread)
            assertEquals(emptyList<Act>(), plan(outside(remote, s.unread), outside(local, s.unread), outside(base, s.unread)).acts)
        } finally {
            if (posix) dir.toFile().setReadable(true) else view.acl = before
        }
        root.deleteRecursively()
    }
}
