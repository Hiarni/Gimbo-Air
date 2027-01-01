package dev.hiarni.gimbo.air

import org.junit.Assert.assertEquals
import org.junit.Test

class PlanTest {
    private val m = Meta(10, 100)
    private val b = Base(10, 100, 100)

    private fun acts(r: Meta?, l: Meta?, base: Base?) =
        plan(listOfNotNull(r?.let { "f" to it }).toMap(), listOfNotNull(l?.let { "f" to it }).toMap(), listOfNotNull(base?.let { "f" to it }).toMap()).acts

    @Test fun neuAmPc() = assertEquals(listOf(Act.Download("f")), acts(m, null, null))
    @Test fun neuAmHandy() = assertEquals(listOf(Act.Upload("f")), acts(null, m, null))
    @Test fun unveraendert() = assertEquals(emptyList<Act>(), acts(m, m, b))
    @Test fun amPcGeaendert() = assertEquals(listOf(Act.Download("f")), acts(Meta(10, 200), m, b))
    // FAT-Laufwerk am PC nach der Zeitumstellung: genau 1 h daneben ist nicht geändert, 1 h und 1 ms schon
    @Test fun zeitumstellungAmPc() = assertEquals(emptyList<Act>(), acts(Meta(10, 100 + 3_600_000), m, b))
    @Test fun echteAenderungNahe1h() = assertEquals(listOf(Act.Download("f")), acts(Meta(10, 101 + 3_600_000), m, b))
    @Test fun amHandyGeaendert() = assertEquals(listOf(Act.Upload("f")), acts(m, Meta(11, 100), b))
    @Test fun amPcGeloescht() = assertEquals(listOf(Act.DeleteLocal("f")), acts(null, m, b))
    @Test fun amHandyGeloescht() = assertEquals(listOf(Act.DeleteRemote("f")), acts(m, null, b))
    @Test fun beideGeloescht() = assertEquals(listOf(Act.Forget("f")), acts(null, null, b))
    @Test fun aenderungSchlaegtLoeschungPc() = assertEquals(listOf(Act.Download("f")), acts(Meta(12, 300), null, b))
    @Test fun aenderungSchlaegtLoeschungHandy() = assertEquals(listOf(Act.Upload("f")), acts(null, Meta(12, 300), b))
    @Test fun beideGeaendert() = assertEquals(listOf(Act.Conflict("f")), acts(Meta(12, 300), Meta(13, 400), b))
    @Test fun erstesTreffenGleich() = assertEquals(listOf(Act.Adopt("f")), acts(Meta(10, 5), Meta(10, 9), null))
    @Test fun erstesTreffenVerschieden() = assertEquals(listOf(Act.Conflict("f")), acts(Meta(10, 5), Meta(11, 9), null))

    /** „IMG_1.JPG“ am PC und „IMG_1.jpg“ am Handy sind dieselbe Datei. */
    @Test fun grossUndKleinGeschrieben() {
        fun acts(remote: Map<String, Meta>, local: Map<String, Meta>, base: Map<String, Base>, renamed: Set<String> = emptySet()): List<Act> {
            val bs = HashMap(base)
            return plan(sameSpelling(remote, local, bs, renamed), local, bs).acts
        }
        val neu = Meta(11, 500)
        // Erstes Treffen: gleich groß übernehmen, sonst Konflikt; ganz Neues bleibt neu
        assertEquals(listOf(Act.Adopt("Fotos/a.jpg")), acts(mapOf("fotos/A.JPG" to m), mapOf("Fotos/a.jpg" to m), emptyMap()))
        assertEquals(listOf(Act.Conflict("a.jpg")), acts(mapOf("A.JPG" to neu), mapOf("a.jpg" to m), emptyMap()))
        assertEquals(listOf(Act.Download("Neu.txt")), acts(mapOf("Neu.txt" to m), emptyMap(), emptyMap()))
        // Danach steht im Stand der Name vom Handy: unverändert, geändert, auf einer Seite gelöscht
        assertEquals(emptyList<Act>(), acts(mapOf("A.JPG" to m), mapOf("a.jpg" to m), mapOf("a.jpg" to b)))
        assertEquals(listOf(Act.Download("a.jpg")), acts(mapOf("A.JPG" to neu), mapOf("a.jpg" to m), mapOf("a.jpg" to b)))
        assertEquals(listOf(Act.DeleteRemote("a.jpg")), acts(mapOf("A.JPG" to m), emptyMap(), mapOf("a.jpg" to b)))
        assertEquals(listOf(Act.DeleteLocal("a.jpg")), acts(emptyMap(), mapOf("a.jpg" to m), mapOf("a.jpg" to b)))
        // Neue PC-Datei landet am Handy im anders geschriebenen Ordner, gemerkt unter dem PC-Namen: nichts zu tun, auch wenn beide Schreibweisen gemerkt sind
        assertEquals(emptyList<Act>(), acts(mapOf("fotos/b" to m), mapOf("Fotos/b" to m), mapOf("fotos/b" to b)))
        assertEquals(listOf(Act.Forget("fotos/b")), acts(mapOf("fotos/b" to m), mapOf("Fotos/b" to m), mapOf("fotos/b" to Base(9, 9, 9), "Fotos/b" to b)))
        // In der App nur groß/klein umbenannt: der PC bekommt den neuen Namen; hat er die Datei inzwischen geändert, kommt erst die Änderung
        assertEquals(setOf(Act.DeleteRemote("a.jpg"), Act.Upload("A.jpg")), acts(mapOf("a.jpg" to m), mapOf("A.jpg" to m), mapOf("a.jpg" to b), setOf("a.jpg")).toSet())
        assertEquals(listOf(Act.Download("A.jpg")), acts(mapOf("a.jpg" to neu), mapOf("A.jpg" to m), mapOf("a.jpg" to b), setOf("a.jpg")))
        assertEquals(setOf("x"), outside(mapOf("zu/a" to 1, "x" to 1), listOf("Zu")).keys)
    }

    /** In der App gelöscht: erst vergessen, wenn es auch am PC weg ist. */
    @Test fun eigeneLoeschungBleibtGemerkt() {
        val gone = setOf("Ordner", "fertig.txt", "wieder.txt", "offen.txt")
        assertEquals(setOf("Ordner", "offen.txt"), stillGone(gone, setOf("Ordner/tief/a.jpg", "wieder.txt", "offen.txt")) { it == "wieder.txt" })
        assertEquals(emptySet<String>(), stillGone(gone, setOf("Ordner 2/a.jpg")) { false })
    }

    @Test fun pcOrdnerPloetzlichLeer() {
        val base = (1..30).associate { "d$it" to b }
        val local = (1..30).associate { "d$it" to m }
        val p = plan(emptyMap(), local, base)
        assertEquals(30, p.held)
        assertEquals(emptyList<Act>(), p.acts)
        assertEquals(30, plan(emptyMap(), local, base, allowMassDelete = true).acts.size)
    }

    @Test fun eigeneLoeschungenGehenDurchVomPcNicht() {
        val base = (1..30).associate { "d$it" to b }
        val all = (1..30).associate { "d$it" to m }
        val own = plan(all, emptyMap(), base, ownDeletes = all.keys) // in der App 30 gelöscht: gewollt
        assertEquals(0, own.held)
        assertEquals(30, own.acts.count { it is Act.DeleteRemote })
        assertEquals(30, plan(emptyMap(), all, base, ownDeletes = all.keys).held) // gleichzeitig am PC 30 weg: trotzdem nachfragen
    }

    @Test fun umbenannterOrdnerIstGewolltAnderesNicht() {
        val base = (1..30).associate { "Fotos/2026/$it.jpg" to b }
        val remote = base.mapValues { m }
        val renamed = (1..30).associate { "Fotos neu/2026/$it.jpg" to m }
        assertEquals(0, plan(remote, renamed, base, ownDeletes = setOf("Fotos")).held)
        assertEquals(30, plan(remote, renamed, base, ownDeletes = setOf("Foto", "Fotos/2025", "Fotos/2026/1.jpg-x")).held) // etwas anderes gelöscht: Speicherkarte weg o. Ä.
    }

    @Test fun antwortVerlorenIstKeinKonflikt() {
        assertEquals(listOf(Act.Adopt("f")), acts(Meta(12, 300_000), Meta(12, 301_000), b)) // schon am PC, FAT rundet
        assertEquals(listOf(Act.Conflict("f")), acts(Meta(12, 300_000), Meta(12, 303_000), b))
    }

    @Test fun gesperrterOrdnerAmPcBleibtAussenVor() {
        val all = mapOf("zu/a" to 1, "zu/tief/b" to 2, "zu.txt" to 3, "auf/c" to 4)
        assertEquals(setOf("zu.txt", "auf/c"), outside(all, listOf("zu")).keys)
    }

    @Test fun pfadeVomPcBleibenImOrdner() {
        listOf("../x", "a/../../x", "/x", "a//b", "", ".", "a/.gimbo-part-x", "a\u0000b").forEach { assertEquals(it, false, inside(it)) }
        listOf("a/b.jpg", "..a", "a..b/c", ".nomedia").forEach { assertEquals(it, true, inside(it)) }
    }

    @Test fun kameraStandGiltNurFuerSeinenPc() {
        val f = java.io.File.createTempFile("kamera", ".json")
        BaseFile.save(f, "pcA|/DCIM", mapOf("1.jpg" to b))
        assertEquals(1, BaseFile.load(f, "pcA|/DCIM", old = "/DCIM").size)
        assertEquals(0, BaseFile.load(f, "pcB|/DCIM", old = "/DCIM").size)
        BaseFile.save(f, "/DCIM", mapOf("1.jpg" to b)) // Stand von 1.4.0
        assertEquals(1, BaseFile.load(f, "pcA|/DCIM", old = "/DCIM").size)
        f.delete()
    }

    @Test fun speicherVoll() {
        val mb = 1L shl 20
        val remote = mapOf("a" to Meta(100 * mb, 1), "b" to Meta(150 * mb, 1), "c" to Meta(10, 1))
        val (keep, skipped) = fitSpace(listOf(Act.Download("a"), Act.Upload("u"), Act.Download("b"), Act.Download("c")), remote, SPACE_RESERVE + 120 * mb)
        assertEquals(listOf(Act.Download("a"), Act.Upload("u"), Act.Download("c")), keep) // b passt nicht mehr, wartet
        assertEquals(1, skipped)
        assertEquals(1, fitSpace(listOf(Act.Conflict("b"), Act.Upload("u")), remote, SPACE_RESERVE + 120 * mb).second) // auch ein Konflikt lädt die PC-Fassung
        assertEquals(0, fitSpace(listOf(Act.Download("c")), remote, Long.MAX_VALUE).second)
        assertEquals(0, fitSpace(listOf(Act.Download("b")), remote, SPACE_RESERVE + 30 * mb) { 130 * mb }.second) // halb geladen: nur der Rest zählt
    }

    /** Größer als der Speicher des Tests: liest jemand die Datei dafür ganz ein, scheitert es. */
    @Test fun pruefsummeOhneDieDateiZuLaden() {
        var left = 700L shl 20
        val s = object : java.io.InputStream() {
            override fun read() = 0
            override fun read(b: ByteArray, off: Int, len: Int) = if (left <= 0) -1 else len.also { left -= it }
        }
        assertEquals(64, sha256Hex(s).length)
        assertEquals(sha256Hex("abc".toByteArray()), sha256Hex("abc".byteInputStream()))
    }

    @Test fun kameraOrdnerDarueberOderDarunter() {
        val sent = mapOf("IMG_1.jpg" to 1, "2026/IMG_2.jpg" to 2)
        val up = rebase(sent, "/s/DCIM/Camera", "/s/DCIM")
        assertEquals(mapOf("Camera/IMG_1.jpg" to 1, "Camera/2026/IMG_2.jpg" to 2), up)
        assertEquals(sent, rebase(up + ("Screenshots/a.png" to 3), "/s/DCIM", "/s/DCIM/Camera"))
        assertEquals(sent, rebase(sent, "/s/DCIM", "/s/DCIM"))
        assertEquals(emptyMap<String, Int>(), rebase(sent, "/s/DCIM/Camera", "/s/DCIM/CameraPro"))
    }

    @Test fun konfliktName() {
        assertEquals("Urlaub/Foto (PC).jpg", conflictName("Urlaub/Foto.jpg"))
        assertEquals("a.b/Notiz (PC)", conflictName("a.b/Notiz"))
        assertEquals("datei.tar (PC).gz", conflictName("datei.tar.gz"))
    }

    @Test fun koppelZahlWieAmPc() = assertEquals(7, pairCode("ab".repeat(32), "x".repeat(40), "00".repeat(16)).length)
}
