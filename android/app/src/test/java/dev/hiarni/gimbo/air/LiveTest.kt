package dev.hiarni.gimbo.air

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeNotNull
import org.junit.Test
import java.io.File
import java.net.InetAddress
import java.security.SecureRandom
import java.util.Base64
import kotlin.random.Random

/**
 * Ende-zu-Ende gegen das laufende PC-Programm (Debug-Build mit GIMBO_AIR_AUTOPAIR=1 und eigenem GIMBO_AIR_HOME).
 * Läuft nur mit -Pgimbo.pc=<Adresse> -Pgimbo.pcdir=<Air-Ordner des PCs>, sonst übersprungen.
 */
class LiveTest {
    private fun content(dir: File) = dir.walkTopDown().onEnter { !it.name.startsWith(".gimbo") }.filter { it.isFile && it.name != ".gimbo-ordner" }
        .associate { it.relativeTo(dir).invariantSeparatorsPath to sha256Hex(it.readBytes()) }

    @Test fun abgleichMitEchtemPc() {
        val host = System.getProperty("gimbo.pc")
        assumeNotNull(host)
        val pcDir = File(System.getProperty("gimbo.pcdir")!!)
        val phoneDir = kotlin.io.path.createTempDirectory("air-handy").toFile()
        val store = FolderStore(phoneDir)
        val baseFile = File(phoneDir.parentFile, phoneDir.name + "-base.json")

        // <Adresse>:<Port> geht direkt hin (Testinstanz neben einem laufenden Gimbo Air), sonst über das Finden im Netz
        val pc = if (":" in host) host.split(":").let { (h, p) -> AirClient.connect(h, p.toInt(), null).use { c -> FoundPc("Test", h, p.toInt(), c.fingerprint) } }
        else discover(listOf(InetAddress.getByName(host))).also { assertEquals(1, it.size) }[0]

        // Koppeln (der Test-PC lässt ohne Rückfrage zu); die Zahl ist auf beiden Seiten aus Fingerabdruck und Schlüssel gerechnet
        val token = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also { SecureRandom().nextBytes(it) })
        AirClient.connect(pc.host, pc.port, null).use { c ->
            assertEquals(pc.fingerprint, c.fingerprint)
            // Ohne Festlegung (alte App oder jemand dazwischen) und mit einem anderen Schlüssel als festgelegt: nicht gekoppelt
            assertEquals("old", (runCatching { c.call(JSONObject().put("op", "pair").put("name", "Alt").put("token", token)) }.exceptionOrNull() as RemoteError).code)
            c.pairStart("Testhandy", token)
            assertTrue(runCatching { c.pairFinish("y".repeat(43)) }.isFailure)
        }
        Thread.sleep(1200) // nach einem Fehlversuch nimmt der PC erst nach einer Sekunde den nächsten an
        AirClient.connect(pc.host, pc.port, null).use { c ->
            val first = c.pairStart("Testhandy", token)
            assertEquals(32, first.length)
            c.pairFinish(token)
        }
        // Fremder Fingerabdruck: keine Verbindung; fremder Schlüssel: abgewiesen
        assertTrue(runCatching { AirClient.connect(pc.host, pc.port, "00".repeat(32)) }.isFailure)
        AirClient.connect(pc.host, pc.port, pc.fingerprint).use { c ->
            assertEquals("unpaired", (runCatching { c.hello("x".repeat(43)) }.exceptionOrNull() as RemoteError).code)
        }

        // Warte-Anfrage: hält so lange wie gewünscht und kommt bei einer Änderung am PC sofort zurück
        AirClient.connect(pc.host, pc.port, pc.fingerprint).use { c ->
            c.hello(token)
            val rev = c.call(JSONObject().put("op", "rev")).getLong("rev")
            var t = System.nanoTime()
            assertEquals(rev, c.call(JSONObject().put("op", "wait").put("rev", rev).put("max", 1)).getLong("rev"))
            assertTrue((System.nanoTime() - t) / 1_000_000 in 900..3000)
            pcDir.mkdirs()
            Thread { Thread.sleep(500); File(pcDir, "weck.txt").writeText("x") }.start()
            t = System.nanoTime()
            assertTrue(c.call(JSONObject().put("op", "wait").put("rev", rev).put("max", 240)).getLong("rev") != rev)
            assertTrue((System.nanoTime() - t) / 1_000_000 < 5000)
            File(pcDir, "weck.txt").delete()
        }

        val log = ArrayList<String>()
        /** [before] läuft nach der Liste des PCs, vor dem Übertragen; [slow] bei jedem Fortschritt. */
        var loaded = 0L // vom PC geladene Bytes des letzten Abgleichs
        fun sync(force: Boolean = false, own: Set<String> = emptySet(), slow: () -> Unit = {}, saveEvery: Long = 5_000_000_000L, free: Long? = null, before: () -> Unit = {}): SyncResult = AirClient.connect(pc.host, pc.port, pc.fingerprint).use { c ->
            val fid = c.hello(token).getString("fid")
            val base = BaseFile.load(baseFile, fid)
            loaded = 0
            val seen = HashMap<String, Long>()
            Syncer(c, object : Store by store { override fun list() = store.list().also { before() }; override fun free() = free ?: store.free() }, base, object : SyncListener {
                override fun progress(path: String, dir: Dir, done: Long, total: Long) {
                    if (dir == Dir.Down) synchronized(seen) { loaded += done - (seen.put(path, done) ?: (done - 1)) }
                    slow()
                }
                override fun skipped(path: String, reason: String) {
                    synchronized(log) { log += "$path: $reason" }
                }
            }, { AirClient.connect(pc.host, pc.port, pc.fingerprint).also { it.hello(token) } }, saveEvery) { BaseFile.save(baseFile, fid, base) }.run(force, own)
        }

        // 1. Erstes Treffen: beide Seiten haben Dateien, eine davon gleich
        pcDir.mkdirs()
        File(pcDir, "a.txt").writeText("vom PC")
        File(pcDir, "Urlaub/Strand").mkdirs()
        File(pcDir, "Urlaub/Strand/groß.bin").writeBytes(Random(1).nextBytes(3_500_000))
        File(pcDir, "same.txt").writeText("gleich")
        File(phoneDir, "c.txt").writeText("vom Handy")
        File(phoneDir, "same.txt").writeText("gleich")
        File(phoneDir, "Ä ö ü/ß.txt").apply { parentFile!!.mkdirs() }.writeText("Umlaute")
        val r1 = sync()
        assertEquals(content(pcDir), content(phoneDir))
        assertEquals(2, r1.down)
        assertEquals(2, r1.up)
        assertEquals(0, sync().let { it.up + it.down + it.deleted })

        // 2. Am PC geändert, am Handy gelöscht
        Thread.sleep(20)
        File(pcDir, "a.txt").writeText("vom PC, geändert")
        File(phoneDir, "c.txt").delete()
        // Versteckt am PC gehört trotzdem dazu (sonst löschte das Handy die Datei, sobald man sie am PC versteckt)
        val hidden = File(pcDir, "versteckt.txt").apply { writeText("h") }
        java.nio.file.Files.setAttribute(hidden.toPath(), "dos:hidden", true)
        val r2 = sync()
        assertEquals("h", File(phoneDir, "versteckt.txt").readText())
        assertEquals(2, r2.down)
        assertEquals(1, r2.deleted)
        assertFalse(File(pcDir, "c.txt").exists())
        assertEquals(content(pcDir), content(phoneDir))

        // 3. Am PC gelöscht (ganzer Ordner), am Handy neu
        File(pcDir, "Urlaub").deleteRecursively()
        File(phoneDir, "neu.txt").writeText("neu")
        sync()
        assertFalse(File(phoneDir, "Urlaub/Strand/groß.bin").exists())
        assertEquals(content(pcDir), content(phoneDir))

        // 4. Beide geändert: beide Fassungen bleiben
        Thread.sleep(20)
        File(pcDir, "same.txt").writeText("PC-Fassung")
        File(phoneDir, "same.txt").writeText("Handy-Fassung!")
        sync()
        assertEquals("Handy-Fassung!", File(pcDir, "same.txt").readText())
        assertEquals("PC-Fassung", File(phoneDir, "same (PC).txt").readText())
        assertEquals(content(pcDir), content(phoneDir))

        // 5. Böse Pfade und Namen, die Windows nicht kennt, prallen am PC ab; die Verbindung bleibt nutzbar
        AirClient.connect(pc.host, pc.port, pc.fingerprint).use { c ->
            c.hello(token)
            for (p in listOf("../raus.txt", "a/../../raus.txt", "C:/raus.txt", "/raus.txt", ".gimbo-part-x", "frage?.txt", "con.txt", "a/aux", "punkt.")) {
                assertNotNull(runCatching { c.put(p, Meta(1, 0), { "x".byteInputStream() }) }.exceptionOrNull() as? RemoteError)
            }
            assertEquals("missing", (runCatching { c.get("../settings.json", 0) { _, _ -> } }.exceptionOrNull() as RemoteError).code)
            // Datei am PC anders als erwartet (wächst gerade): kommt nicht ganz umsonst, nur „changed“
            val a = File(pcDir, "a.txt")
            assertEquals("changed", (runCatching { c.get("a.txt", 0, Meta(a.length() + 1, a.lastModified())) { _, _ -> } }.exceptionOrNull() as RemoteError).code)
            // Datei am Handy zwischen Liste und Hochladen gelöscht: noch nichts gesendet, die Verbindung bleibt brauchbar
            for (gross in listOf(false, true)) {
                assertTrue(runCatching { c.put("weg.txt", Meta(if (gross) 2L shl 20 else 5, 0), { throw java.io.FileNotFoundException() }) }.exceptionOrNull() is java.io.FileNotFoundException)
            }
            c.get("a.txt", 0, Meta(a.length(), a.lastModified())) { _, b -> assertEquals("vom PC, geändert", b.readBytes().decodeToString()) }
        }
        assertFalse(File(pcDir.parentFile, "raus.txt").exists())

        // Am PC seit der Liste geändert (oder neu dazugekommen): weder ersetzen noch löschen, klein wie groß; unverändert geht beides
        AirClient.connect(pc.host, pc.port, pc.fingerprint).use { c ->
            c.hello(token)
            val f = File(pcDir, "stand.txt").apply { writeText("alt") }
            val listed = c.list().getValue("stand.txt")
            f.writeText("neu am PC")
            for (size in listOf(5L, 2L shl 20)) for (expect in listOf(listed, NONE)) {
                assertEquals("changed", (runCatching { c.put("stand.txt", Meta(size, 1000), { ByteArray(size.toInt()).inputStream() }, expect = expect) }.exceptionOrNull() as RemoteError).code)
            }
            assertEquals("changed", (runCatching { c.delete("stand.txt", listed) }.exceptionOrNull() as RemoteError).code)
            assertEquals("neu am PC", f.readText())
            c.put("stand.txt", Meta(5, 1000), { "Handy".byteInputStream() }, expect = c.list().getValue("stand.txt"))
            assertEquals("Handy", f.readText())
            c.delete("stand.txt", c.list().getValue("stand.txt"))
            assertFalse(f.exists())
            // Am PC liegt eine Datei, wo das Handy einen Ordner hat: nur diese Datei fällt aus, die Verbindung bleibt
            File(pcDir, "ordner").writeText("Datei")
            for (size in listOf(5L, 2L shl 20)) assertEquals("busy", (runCatching { c.put("ordner/b.jpg", Meta(size, 1000), { ByteArray(size.toInt()).inputStream() }) }.exceptionOrNull() as RemoteError).code)
            assertTrue(c.list().isNotEmpty())
            File(pcDir, "ordner").delete()
        }

        // Große Datei am PC verschoben, während sie gesendet wird: Abbruch statt alles zu schicken und danach zu löschen; die Verbindung bleibt brauchbar
        AirClient.connect(pc.host, pc.port, pc.fingerprint).use { c ->
            c.hello(token)
            val zip = File(pcDir, "riesig.zip").apply { writeBytes(Random(2).nextBytes(64 shl 20)) }
            val away = File(pcDir.parentFile, "riesig.zip")
            var got = 0L
            val e = runCatching {
                c.get("riesig.zip", 0, c.list().getValue("riesig.zip")) { _, body ->
                    val buf = ByteArray(256 * 1024)
                    while (true) {
                        val n = body.read(buf, 0, buf.size)
                        if (n < 0) break
                        if (got == 0L) { assertTrue(zip.renameTo(away)); Thread.sleep(700) }
                        got += n
                    }
                }
            }.exceptionOrNull()
            assertEquals("changed", (e as RemoteError).code)
            assertTrue("$got", got in 1 until (32L shl 20))
            assertFalse("riesig.zip" in c.list())
            // Unverändert kommt sie ganz an, auch ab der Mitte
            assertTrue(away.renameTo(zip))
            val half = 32L shl 20
            c.get("riesig.zip", half, c.list().getValue("riesig.zip")) { _, body -> assertEquals(sha256Hex(zip.readBytes().copyOfRange(half.toInt(), 64 shl 20)), sha256Hex(body.readBytes())) }
            zip.delete()

            // Umgekehrt: am Handy geändert, während sie zum PC geht. Nichts davon bleibt dort liegen
            var ask = 0
            assertEquals("changed", (runCatching {
                c.put("rauf.zip", Meta(64L shl 20, 1000), { ByteArray(64 shl 20).inputStream() }, progress = { if (it < 1 shl 20) Thread.sleep(600) }, current = { ask++; false })
            }.exceptionOrNull() as RemoteError).code)
            assertEquals(1, ask) // gleich beim ersten Nachsehen
            assertFalse(pcDir.list()!!.any { it == "rauf.zip" || it.startsWith(".gimbo-part") })
            c.put("rauf.zip", Meta(3L shl 20, 1000), { Random(3).nextBytes(3 shl 20).inputStream() }, current = { true })
            assertEquals(sha256Hex(Random(3).nextBytes(3 shl 20)), sha256Hex(File(pcDir, "rauf.zip").readBytes()))
            File(pcDir, "rauf.zip").delete()
        }
        // Verbindung weg zwischen letztem Byte und Abschlusszeichen: der PC behält die halbe Datei, das nächste Mal geht es am Ende weiter
        val last = Random(5).nextBytes(3 shl 20)
        AirClient.connect(pc.host, pc.port, pc.fingerprint).use { c ->
            c.hello(token)
            assertTrue(runCatching { c.put("rest.zip", Meta(3L shl 20, 1000), { last.inputStream() }, current = { c.close(); true }) }.isFailure)
        }
        Thread.sleep(500)
        AirClient.connect(pc.host, pc.port, pc.fingerprint).use { c ->
            c.hello(token)
            var sent = 0L
            c.put("rest.zip", Meta(3L shl 20, 1000), { last.inputStream() }, progress = { sent++ })
            assertEquals(0L, sent)
            assertEquals(sha256Hex(last), sha256Hex(File(pcDir, "rest.zip").readBytes()))
            File(pcDir, "rest.zip").delete()
        }
        // Derselbe Fall im ganzen Abgleich: kein Rest am Handy, und danach gibt es nichts zu löschen
        File(pcDir, "riesig.zip").writeBytes(Random(4).nextBytes(64 shl 20))
        log.clear()
        val cut = sync(slow = { File(pcDir, "riesig.zip").let { if (it.exists()) { it.renameTo(File(pcDir.parentFile, "riesig.zip")); Thread.sleep(700) } } })
        assertEquals(0, cut.down)
        assertEquals(emptyList<String>(), log)
        assertFalse(phoneDir.list()!!.any { it == "riesig.zip" || it.startsWith(".gimbo-part") })
        assertEquals(0, sync().let { it.up + it.down + it.deleted })
        File(pcDir.parentFile, "riesig.zip").delete()

        // Konflikt bei einer großen Datei, die Kopie lässt sich nicht hochladen (dort liegt ein Ordner): beim nächsten Mal nicht noch einmal laden, nichts im Papierkorb
        File(pcDir, "video.bin").writeBytes(Random(6).nextBytes(3 shl 20))
        File(phoneDir, "video.bin").writeBytes(Random(7).nextBytes(2 shl 20))
        File(pcDir, "video (PC).bin").mkdirs()
        val binned = store.bin.list()?.size ?: 0
        sync()
        assertEquals(3L shl 20, File(phoneDir, "video (PC).bin").length())
        assertTrue(loaded > 0)
        sync()
        assertEquals(0L, loaded)
        assertEquals(binned, store.bin.list()?.size ?: 0)
        File(pcDir, "video (PC).bin").delete()
        sync()
        assertEquals(0L, loaded)
        assertEquals(content(pcDir), content(phoneDir))
        assertEquals(0, sync().let { it.up + it.down + it.deleted })
        for (n in listOf("video.bin", "video (PC).bin")) File(pcDir, n).delete()
        sync()

        // WLAN weg beim Hochladen, der PC hat es noch nicht gemerkt: die neue Verbindung macht trotzdem bei der halben Datei weiter
        val stuck = AirClient.connect(pc.host, pc.port, pc.fingerprint)
        stuck.hello(token)
        val halfway = java.util.concurrent.CountDownLatch(1)
        val hang = Thread {
            runCatching {
                stuck.put("abriss.bin", Meta(8L shl 20, 1000), { Random(8).nextBytes(8 shl 20).inputStream() }, progress = { if (it >= 4L shl 20) { halfway.countDown(); Thread.sleep(60_000) } })
            }
        }.apply { isDaemon = true; start() }
        halfway.await()
        Thread.sleep(300)
        AirClient.connect(pc.host, pc.port, pc.fingerprint).use { c ->
            c.hello(token)
            var first = 0L
            c.put("abriss.bin", Meta(8L shl 20, 1000), { Random(8).nextBytes(8 shl 20).inputStream() }, progress = { if (first == 0L) first = it })
            assertTrue("$first", first > 3L shl 20)
            assertEquals(sha256Hex(Random(8).nextBytes(8 shl 20)), sha256Hex(File(pcDir, "abriss.bin").readBytes()))
            File(pcDir, "abriss.bin").delete()
            // Kleine Datei am Handy inzwischen kürzer: nur sie fällt aus, die Verbindung bleibt
            assertEquals("changed", (runCatching { c.put("kurz.txt", Meta(800, 1000), { ByteArray(300).inputStream() }) }.exceptionOrNull() as RemoteError).code)
            assertEquals("changed", (runCatching { c.put("kurz.txt", Meta(300, 1000), { ByteArray(300).inputStream() }, current = { false }) }.exceptionOrNull() as RemoteError).code)
            // Lesefehler am Handy mitten in einer großen Datei: der PC behält den Anfang
            val broken = object : java.io.InputStream() {
                var n = 0L
                override fun read() = throw java.io.IOException("E/A")
                override fun read(b: ByteArray, off: Int, len: Int) = if (n >= 2L shl 20) throw java.io.IOException("E/A") else len.also { n += it }
            }
            assertEquals("busy", (runCatching { c.put("defekt.bin", Meta(3L shl 20, 1000), { broken }) }.exceptionOrNull() as RemoteError).code)
            first = 0
            c.put("defekt.bin", Meta(3L shl 20, 1000), { ByteArray(3 shl 20).inputStream() }, progress = { if (first == 0L) first = it })
            assertTrue("$first", first > 2L shl 20)
            File(pcDir, "defekt.bin").delete()
        }
        hang.interrupt()
        stuck.close()

        // Am PC ist ein Stück einer Datei gesperrt (oder ein Sektor defekt): nur sie fällt aus, der Rest kommt an; frei geht es dort weiter
        for ((n, mb) in listOf("sperre.bin" to 3, "sperre klein.bin" to 0)) File(pcDir, n).writeBytes(Random(9).nextBytes((mb shl 20) + 500_000))
        File(pcDir, "sperre danach.txt").writeText("kommt")
        log.clear()
        java.io.RandomAccessFile(File(pcDir, "sperre.bin"), "rw").use { big ->
            java.io.RandomAccessFile(File(pcDir, "sperre klein.bin"), "rw").use { small ->
                big.channel.lock(3L shl 20, 1000, false)
                small.channel.lock(1000, 1000, false)
                sync()
            }
        }
        assertEquals(setOf("sperre.bin: busy", "sperre klein.bin: busy"), log.toSet())
        assertEquals("kommt", File(phoneDir, "sperre danach.txt").readText())
        assertEquals(0, sync(free = SPACE_RESERVE + (2L shl 20)).noSpace) // Platz nur noch für den Rest genügt
        assertTrue("$loaded", loaded in 1 until (2L shl 20))
        assertEquals(content(pcDir), content(phoneDir))

        // Abbruch mitten im Laden, dann am PC verschoben: der Rest am Handy verschwindet beim nächsten Abgleich. Die kleine Datei davor ist da schon gemerkt
        File(pcDir, "sperre danach.txt").writeText("am PC neu")
        File(pcDir, "halb.bin").writeBytes(Random(10).nextBytes(8 shl 20))
        val until = System.nanoTime() + 2_500_000_000L
        fun remembered() = JSONObject(baseFile.readText()).getJSONObject("files").optJSONArray("sperre danach.txt")?.getLong(0) == 9L
        var inTime = false
        assertTrue(runCatching { sync(saveEvery = 1_000_000_000L, slow = { Thread.sleep(200); if (remembered()) inTime = true; if (System.nanoTime() > until) throw java.io.IOException("Netz weg") }) }.isFailure)
        assertTrue(inTime)
        assertTrue(phoneDir.list()!!.any { it.startsWith(".gimbo-part") })
        File(pcDir, "halb.bin").let { assertTrue(it.renameTo(File(pcDir.parentFile, it.name))) }
        sync()
        assertFalse(phoneDir.list()!!.any { it.startsWith(".gimbo-part") })
        File(pcDir.parentFile, "halb.bin").delete()
        for (n in listOf("sperre.bin", "sperre klein.bin", "sperre danach.txt")) File(pcDir, n).delete()
        sync()

        // Am PC geändert, während der Abgleich schon läuft: weder ersetzen noch löschen; am PC gesperrt: beim Namen genannt; ohne Leserecht: nichts anfassen
        for (n in listOf("lauf1.txt", "lauf2.txt", "zu/drin.txt")) File(pcDir, n).apply { parentFile!!.mkdirs() }.writeText("alt")
        sync()
        File(phoneDir, "lauf1.txt").writeText("Handy neu")
        File(phoneDir, "lauf2.txt").delete()
        val offen = File(pcDir, "offen.txt").apply { writeText("gesperrt") }
        log.clear()
        lateinit var lock: java.nio.channels.FileChannel
        // exklusiv öffnen (ohne Freigabe), wie Outlook oder eine Datenbank
        lock = java.nio.channels.FileChannel.open(offen.toPath(), java.nio.file.StandardOpenOption.READ, com.sun.nio.file.ExtendedOpenOption.NOSHARE_READ, com.sun.nio.file.ExtendedOpenOption.NOSHARE_WRITE, com.sun.nio.file.ExtendedOpenOption.NOSHARE_DELETE)
        fun icacls(vararg a: String) = assertEquals(0, ProcessBuilder("icacls", File(pcDir, "zu").path, *a).redirectErrorStream(true).start().also { it.inputStream.readBytes() }.waitFor())
        icacls("/deny", "*S-1-1-0:(RD)")
        try {
            sync(before = { for (n in listOf("lauf1.txt", "lauf2.txt")) File(pcDir, n).writeText("am PC weitergeschrieben") })
        } finally {
            icacls("/remove:d", "*S-1-1-0")
            lock.close()
        }
        assertEquals("am PC weitergeschrieben", File(pcDir, "lauf1.txt").readText())
        assertEquals("am PC weitergeschrieben", File(pcDir, "lauf2.txt").readText())
        assertEquals("alt", File(phoneDir, "zu/drin.txt").readText())
        assertEquals(setOf("lauf1.txt: changed", "lauf2.txt: changed", "offen.txt: busy"), log.toSet())
        // Nur Groß/Klein verschieden: dieselbe Datei, beide Fassungen bleiben
        File(pcDir, "Bild.JPG").writeText("PC")
        File(phoneDir, "bild.jpg").writeText("Handy")
        repeat(2) { sync() }
        assertEquals("Handy", File(pcDir, "bild.jpg").readText())
        assertEquals(content(pcDir), content(phoneDir))
        // Am Handy nur groß/klein umbenannt: der PC zeigt den neuen Namen
        assertTrue(File(phoneDir, "offen.txt").renameTo(File(phoneDir, "Offen.txt")))
        sync(own = setOf("offen.txt"))
        assertTrue("Offen.txt" in pcDir.list()!!)
        assertEquals(content(pcDir), content(phoneDir))
        // Ordner auf beiden Seiten verschieden geschrieben, neue Datei vom PC: beim zweiten Mal nichts zu tun
        File(phoneDir, "Zug").mkdirs()
        File(pcDir, "zug/neu.txt").apply { parentFile!!.mkdirs() }.writeText("vom PC")
        sync()
        assertEquals("vom PC", File(phoneDir, "Zug/neu.txt").readText())
        assertEquals(0, sync().let { it.up + it.down + it.deleted })
        File(pcDir, "zug").deleteRecursively()
        // Air-Ordner am PC weg (Stick abgezogen): eine Löschung gilt nicht als erledigt
        AirClient.connect(pc.host, pc.port, pc.fingerprint).use { c ->
            c.hello(token)
            val weg = File(pcDir.parentFile, pcDir.name + "-weg")
            assertTrue(pcDir.renameTo(weg))
            try {
                assertEquals("busy", (runCatching { c.delete("bild.jpg", null) }.exceptionOrNull() as RemoteError).code)
                assertEquals("busy", (runCatching { c.get("bild.jpg", 0) { _, _ -> } }.exceptionOrNull() as RemoteError).code)
            } finally {
                assertTrue(weg.renameTo(pcDir))
            }
        }
        for (n in listOf("lauf1.txt", "lauf2.txt", "offen.txt", "bild.jpg", "bild (PC).jpg", "zu/drin.txt")) File(pcDir, n).delete()
        repeat(2) { sync() }
        log.clear()

        // 6. Sehr lange Namen kommen an (die halbe Datei am PC heißt nach einem kurzen Hash), klein und groß.
        // Eine Datei, die der PC nicht ablegen kann (dort liegt ein Ordner gleichen Namens), hält den Rest nicht auf
        val lang = File(phoneDir, "L".repeat(240) + ".txt").apply { writeText("lang") }
        val langGross = File(phoneDir, "G".repeat(240) + ".bin").apply { writeBytes(ByteArray(2 shl 20)) }
        val sperren = listOf("blockiert.txt", "blockiert.bin").map { File(pcDir, it).apply { mkdirs() } }
        val klein = File(phoneDir, "blockiert.txt").apply { writeText("x") }
        val gross = File(phoneDir, "blockiert.bin").apply { writeBytes(ByteArray(2 shl 20)) }
        File(phoneDir, "danach.txt").writeText("kommt trotzdem an")
        val r6 = sync()
        assertEquals(2, r6.skipped)
        assertEquals("lang", File(pcDir, lang.name).readText())
        assertEquals(2L shl 20, File(pcDir, langGross.name).length())
        assertEquals("kommt trotzdem an", File(pcDir, "danach.txt").readText())
        listOf(lang, langGross, klein, gross).forEach { it.delete() }
        sperren.forEach { it.delete() }

        // 7. PC-Ordner plötzlich leer: Handy löscht nicht alles, nur mit Bestätigung
        (1..25).forEach { File(phoneDir, "viele/$it.txt").apply { parentFile!!.mkdirs() }.writeText("$it") }
        sync()
        pcDir.listFiles { f -> f.name != ".gimbo-ordner" }!!.forEach { it.deleteRecursively() }
        assertTrue(sync().held > 20)
        assertTrue(File(phoneDir, "viele/1.txt").exists())
        sync(force = true)
        assertFalse(File(phoneDir, "viele/1.txt").exists())

        // Air-Ordner am PC umbenannt: „nofolder“ statt leerer Liste, nichts wird leer neu angelegt; wieder da, wird er auch wieder beobachtet
        AirClient.connect(pc.host, pc.port, pc.fingerprint).use { c ->
            c.hello(token)
            val away = File(pcDir.parentFile, "air-weg")
            assertTrue(pcDir.renameTo(away))
            assertEquals("nofolder", (runCatching { c.list() }.exceptionOrNull() as RemoteError).code)
            System.getProperty("gimbo.camdir")?.let { // die Fotos gehen trotzdem, über dieselbe Verbindung
                c.put("ohne Stick.jpg", Meta(4, 1000), { "foto".byteInputStream() }, to = "cam")
                assertTrue(File(it, "ohne Stick.jpg").delete())
            }
            assertTrue(runCatching { c.put("a/x.txt", Meta(1, 1000), { "x".byteInputStream() }) }.exceptionOrNull() is RemoteError)
            assertFalse(pcDir.exists())
            // Wieder da: die wartende Anfrage kommt von selbst zurück, das Handy muss nicht ständig nachfragen
            val gone = c.call(JSONObject().put("op", "rev")).getLong("rev")
            assertEquals(gone, c.call(JSONObject().put("op", "wait").put("rev", gone).put("max", 1)).getLong("rev"))
            assertTrue(away.renameTo(pcDir))
            assertTrue(c.call(JSONObject().put("op", "wait").put("rev", gone).put("max", 12)).getLong("rev") != gone)
            c.list()
            val rev = c.call(JSONObject().put("op", "rev")).getLong("rev")
            File(pcDir, "wieder.txt").writeText("x")
            assertTrue(c.call(JSONObject().put("op", "wait").put("rev", rev).put("max", 10)).getLong("rev") != rev)
            File(pcDir, "wieder.txt").delete()
        }

        // Erstes Treffen, gleich groß, andere Zeit: verschiedener Inhalt ist ein Konflikt, gleicher wird nur gemerkt (ohne zu laden)
        for ((n, here, there) in listOf(Triple("termin.txt", "11:00", "10:00"), Triple("gleich.txt", "12:00", "12:00"))) {
            File(phoneDir, n).apply { writeText(here); setLastModified(1_700_000_000_000) }
            File(pcDir, n).apply { writeText(there); setLastModified(1_700_000_060_000) }
        }
        File(phoneDir, "termin (PC).txt").writeText("Kopie von früher")
        assertTrue(sync().again)
        assertFalse(sync().again)
        assertEquals("11:00", File(pcDir, "termin.txt").readText())
        assertEquals("10:00", File(phoneDir, "termin (PC).txt").readText())
        assertEquals(1_700_000_060_000, File(pcDir, "gleich.txt").lastModified())
        assertEquals(1_700_000_000_000, File(phoneDir, "gleich.txt").lastModified())
        assertEquals(content(phoneDir), content(pcDir))
        assertFalse(File(phoneDir, "termin (PC) (PC).txt").exists())
        assertEquals(0, sync().let { it.up + it.down + it.deleted })
        for (n in listOf("termin.txt", "termin (PC).txt", "gleich.txt")) File(pcDir, n).delete()
        sync()

        // Anderer Stick unter demselben Buchstaben (oder Ordner neu angelegt), nur wenige Dateien: am Handy bleibt alles und geht in den neuen; der alte wieder da, ebenso
        (1..12).forEach { File(phoneDir, "stick $it.txt").writeText("$it") }
        sync()
        val stick = File(pcDir.parentFile, "air-stick1")
        assertTrue(pcDir.renameTo(stick))
        assertTrue(pcDir.mkdirs())
        assertEquals(0, sync().deleted)
        assertEquals(12, phoneDir.list()!!.count { it.startsWith("stick") })
        assertEquals(content(phoneDir), content(pcDir))
        File(phoneDir, "stick 1.txt").delete()
        File(phoneDir, "stick neu.txt").writeText("auf Stick 2")
        sync()
        assertFalse(File(pcDir, "stick 1.txt").exists()) // derselbe Ordner wie beim letzten Mal: Löschen gilt
        pcDir.deleteRecursively()
        assertTrue(stick.renameTo(pcDir))
        assertEquals(0, sync().deleted)
        assertEquals("auf Stick 2", File(pcDir, "stick neu.txt").readText())
        assertEquals(content(phoneDir), content(pcDir))

        // 8. Kamera-Upload: nur zum PC in dessen Kamera-Ordner (nie in den Air-Ordner), versteckte halbe Fotos nicht,
        //    ein zweites Mal schickt nichts, am Handy gelöscht bleibt am PC
        System.getProperty("gimbo.camdir")?.let { camDir ->
            val cam = kotlin.io.path.createTempDirectory("air-kamera").toFile()
            File(cam, "IMG_1.jpg").writeText("foto")
            File(cam, ".pending-1-IMG_2.jpg").writeText("halb")
            File(cam, "2026/VID_1.mp4").apply { parentFile!!.mkdirs() }.writeBytes(ByteArray(2 shl 20))
            val sent = HashMap<String, Meta>()
            val none = object : SyncListener {}
            AirClient.connect(pc.host, pc.port, pc.fingerprint).use { c ->
                assertTrue(c.hello(token).optBoolean("cam"))
                assertEquals(2, uploadCamera(c, cam, sent, none) {})
                assertEquals(0, uploadCamera(c, cam, sent, none) {})
                File(cam, "IMG_1.jpg").delete()
                assertEquals(0, uploadCamera(c, cam, sent, none) {})
                // Stand verloren (Handy neu eingerichtet): schickt noch einmal, der PC behält die gleiche Datei ohne Papierkorb
                assertEquals(1, uploadCamera(c, cam, HashMap(), none) {})
                // Kamera zählt neu, gleicher Name, anderes Foto (nie geschickt): beide bleiben am PC
                val sent2 = HashMap<String, Meta>()
                File(cam, "2026/VID_1.mp4").writeText("anderes Video")
                assertEquals(1, uploadCamera(c, cam, sent2, none) {})
                assertEquals("anderes Video", File(camDir, "2026/VID_1 (2).mp4").readText())
                // Dasselbe noch einmal ohne Stand: liegt schon unter „(2)“, also kein „(3)“
                assertEquals(1, uploadCamera(c, cam, HashMap(), none) {})
                assertFalse(File(camDir, "2026/VID_1 (3).mp4").exists())
                // Am Handy bearbeitet: ersetzt genau seine Fassung „(2)“, das andere Foto bleibt
                File(cam, "2026/VID_1.mp4").writeText("bearbeitet")
                assertEquals(1, uploadCamera(c, cam, sent2, none) {})
            }
            assertEquals("bearbeitet", File(camDir, "2026/VID_1 (2).mp4").readText())
            assertFalse(File(camDir, "2026/VID_1 (3).mp4").exists())
            assertEquals(2L shl 20, File(camDir, "2026/VID_1.mp4").length())
            assertEquals("foto", File(camDir, "IMG_1.jpg").readText())
            assertEquals(2L shl 20, File(camDir, "2026/VID_1.mp4").length())
            assertFalse(File(camDir, ".pending-1-IMG_2.jpg").exists())
            assertFalse(File(pcDir, "IMG_1.jpg").exists())
            assertFalse("IMG_1.jpg" in sent)

            // Der Stand überlebt nur, was gesichert wurde (wie nach einem Neustart der App)
            var disk = HashMap<String, Meta>()
            var bytes = 0L
            val skips = ArrayList<String>()
            val count = object : SyncListener {
                override fun progress(path: String, dir: Dir, done: Long, total: Long) { if (total >= QUICK_PUT) bytes++ }
                override fun skipped(path: String, reason: String) { skips += "$path: $reason" }
            }
            fun upload(go: () -> Boolean = { true }) = AirClient.connect(pc.host, pc.port, pc.fingerprint).use { c ->
                c.hello(token)
                val mem = HashMap(disk)
                bytes = 0
                uploadCamera(c, cam, mem, count, go) { disk = HashMap(mem) }
            }
            // Foto am Handy gelöscht, Abgleich ohne Neues, dann ein anderes Foto mit demselben Namen: beide bleiben am PC
            val dsc = File(cam, "DSC_0001.jpg").apply { writeText("erstes") }
            upload()
            dsc.delete()
            assertEquals(0, upload())
            dsc.writeText("zweites Foto")
            assertEquals(1, upload())
            assertEquals("erstes", File(camDir, "DSC_0001.jpg").readText())
            assertEquals("zweites Foto", File(camDir, "DSC_0001 (2).jpg").readText())
            // Neu gekoppelt, alles liegt schon am PC (klein und groß, auch unter „(2)“): vom Video geht kein Byte noch einmal über das Netz
            File(cam, "gross.mp4").writeBytes(ByteArray(3 shl 20))
            upload()
            assertTrue(bytes > 0)
            val there = content(File(camDir))
            disk = HashMap()
            assertTrue(upload() >= 3)
            assertEquals(0L, bytes) // bei kleinen steht der Inhalt schon in der Anfrage
            assertEquals(there, content(File(camDir)))
            // Ausgeschaltet oder Zeit um: nach der laufenden Datei Schluss, der Rest beim nächsten Mal; Thumbs.db vom PC wird still ausgelassen
            for (i in 1..3) File(cam, "neu $i.jpg").writeText("neu $i")
            File(cam, "Thumbs.db").writeText("x")
            var left = 1
            assertEquals(1, upload { left-- > 0 })
            assertEquals(2, upload())
            assertEquals(emptyList<String>(), skips)
            cam.deleteRecursively()
        }

        // Entkoppeln gilt sofort, auch für eine schon offene Verbindung
        AirClient.connect(pc.host, pc.port, pc.fingerprint).use { open ->
            open.hello(token)
            open.list()
            val rev = open.call(JSONObject().put("op", "rev")).getLong("rev")
            assertTrue(rev > 1_700_000_000_000L) // beginnt nach einem Neustart nicht wieder bei 0
            val woken = java.util.concurrent.FutureTask { open.call(JSONObject().put("op", "wait").put("rev", rev).put("max", 60)).getLong("rev") }
            Thread(woken).start()
            Thread.sleep(300)
            AirClient.connect(pc.host, pc.port, pc.fingerprint).use { c ->
                c.hello(token)
                assertTrue(c.call(JSONObject().put("op", "unpair")).getBoolean("ok"))
            }
            assertTrue(woken.get(5, java.util.concurrent.TimeUnit.SECONDS) != rev) // die wartende erfährt es sofort
            assertTrue(runCatching { open.list() }.isFailure)
        }
        println("Übersprungen: $log")
        phoneDir.deleteRecursively()
        baseFile.delete()
    }
}
