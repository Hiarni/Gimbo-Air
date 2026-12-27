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
        val local = mapOf("Fotos/IMG_1.jpg" to m, "gleich.txt" to m)
        assertEquals(setOf("Fotos/IMG_1.jpg", "gleich.txt", "Neu.txt"), sameSpelling(mapOf("fotos/IMG_1.JPG" to m, "gleich.txt" to m, "Neu.txt" to m), local).keys)
        // Am PC umbenannt (nur Groß/Klein): nichts löschen, nichts laden
        assertEquals(emptyList<Act>(), plan(sameSpelling(mapOf("BILD.jpg" to m), mapOf("Bild.jpg" to m)), mapOf("Bild.jpg" to m), mapOf("Bild.jpg" to b)).acts)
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
    }

    @Test fun konfliktName() {
        assertEquals("Urlaub/Foto (PC).jpg", conflictName("Urlaub/Foto.jpg"))
        assertEquals("a.b/Notiz (PC)", conflictName("a.b/Notiz"))
        assertEquals("datei.tar (PC).gz", conflictName("datei.tar.gz"))
    }

    @Test fun koppelZahlWieAmPc() = assertEquals(7, pairCode("ab".repeat(32), "x".repeat(40), "00".repeat(16)).length)
}
