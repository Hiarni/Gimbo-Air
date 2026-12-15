package dev.hiarni.gimbo.air

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeNotNull
import org.junit.Test
import java.io.File
import java.security.SecureRandom
import java.util.Base64
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.LinkedBlockingQueue
import kotlin.concurrent.thread
import kotlin.random.Random

/** Vermittler, der jedes Stück um [delayNs] verspätet weiterreicht (Laufzeit wie im WLAN, ohne die Bandbreite zu drosseln). */
private fun delayProxy(host: String, port: Int, delayNs: Long): Int {
    class Chunk(val due: Long, val data: ByteArray?)
    fun pipe(from: Socket, to: Socket) {
        val q = LinkedBlockingQueue<Chunk>() // gleiche Verspätung für alle: Reihenfolge bleibt
        thread(isDaemon = true) {
            val buf = ByteArray(64 * 1024)
            try {
                while (true) {
                    val n = from.getInputStream().read(buf)
                    if (n < 0) break
                    q.put(Chunk(System.nanoTime() + delayNs, buf.copyOf(n)))
                }
            } catch (_: Exception) {}
            q.put(Chunk(System.nanoTime() + delayNs, null))
        }
        thread(isDaemon = true) {
            try {
                while (true) {
                    val c = q.take()
                    while (System.nanoTime() < c.due) Thread.onSpinWait() // genau warten: Windows weckt Schlafende nur alle 15,6 ms
                    to.getOutputStream().write(c.data ?: break)
                }
            } catch (_: Exception) {}
            runCatching { to.shutdownOutput() }
        }
    }
    val server = ServerSocket(0)
    thread(isDaemon = true) {
        while (true) {
            val a = server.accept().apply { tcpNoDelay = true }
            val b = Socket(host, port).apply { tcpNoDelay = true }
            pipe(a, b)
            pipe(b, a)
        }
    }
    return server.localPort
}

/**
 * Messlauf gegen das laufende PC-Programm (Debug-Build mit GIMBO_AIR_AUTOPAIR=1 und eigenem GIMBO_AIR_HOME):
 * eine große Datei und viele kleine, jeweils hoch und runter. Nur mit -Pgimbo.bench=<host:port> -Pgimbo.pcdir=<Air-Ordner des PCs>.
 */
class BenchTest {
    @Test fun messen() {
        val target = System.getProperty("gimbo.bench")
        assumeNotNull(target)
        val (pcHost, portText) = target!!.split(":")
        // Wie im WLAN: jede Richtung 2,5 ms später (-Pgimbo.rtt=<ms hin und zurück>, Standard 5; 0 = direkt)
        val rtt = (System.getProperty("gimbo.rtt") ?: "5").toLong()
        val host = "127.0.0.1"
        val port = if (rtt > 0) delayProxy(pcHost, portText.toInt(), rtt * 1_000_000 / 2) else portText.toInt()
        println("MESSUNG Laufzeit $rtt ms")
        val pcDir = File(System.getProperty("gimbo.pcdir")!!).apply { listFiles()?.forEach { it.deleteRecursively() } } // nur leeren: der PC überwacht den Ordner selbst
        val token = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also { SecureRandom().nextBytes(it) })
        val fp = AirClient.connect(host, port, null).use { c ->
            c.call(JSONObject().put("op", "pair").put("name", "Messhandy").put("token", token))
            c.fingerprint
        }

        fun run(label: String, phoneDir: File, bytes: Long, parallel: Boolean = true, expect: Int) {
            val baseFile = File(phoneDir.parentFile, phoneDir.name + "-base.json")
            val t0 = System.nanoTime()
            val r = AirClient.connect(host, port, fp).use { c ->
                val fid = c.hello(token).getString("fid")
                val base = BaseFile.load(baseFile, fid)
                val more = { AirClient.connect(host, port, fp).also { it.hello(token) } }
                Syncer(c, FolderStore(phoneDir), base, object : SyncListener {}, if (parallel) more else null) { BaseFile.save(baseFile, fid, base) }.run()
            }
            val s = (System.nanoTime() - t0) / 1e9
            val n = r.up + r.down
            assertEquals(label, expect, n)
            assertEquals(label, 0, r.skipped)
            println("MESSUNG $label${if (parallel) " ($PARALLEL Verbindungen)" else " (1 Verbindung)"}: $n Dateien, %.2f s, %.0f MB/s, %.2f ms je Datei".format(s, bytes / 1048576.0 / s, s * 1000 / maxOf(1, n)))
        }

        val quick = System.getProperty("gimbo.quick") != null
        val big = if (quick) 1L shl 20 else 400L * 1024 * 1024
        val many = if (quick) 20 else 1500
        val small = 40 * 1024

        // Groß hoch, dann neues Handy holt sie
        val up1 = kotlin.io.path.createTempDirectory("bench-gross").toFile()
        File(up1, "gross.bin").outputStream().use { o -> val b = Random(1).nextBytes(1 shl 20); repeat((big shr 20).toInt()) { o.write(b) } }
        run("groß hoch", up1, big, expect = 1)
        val down0 = kotlin.io.path.createTempDirectory("bench-gross-neu").toFile()
        run("groß runter", down0, big, expect = 1)
        assertEquals(File(up1, "gross.bin").length(), File(down0, "gross.bin").length())
        down0.deleteRecursively()
        pcDir.listFiles()!!.forEach { it.deleteRecursively() }

        // Viele kleine hoch, dann neues Handy holt sie
        val up2 = kotlin.io.path.createTempDirectory("bench-klein").toFile()
        val bytes = Random(2).nextBytes(small)
        repeat(many) { File(up2, "ordner${it / 100}/datei$it.jpg").apply { parentFile!!.mkdirs() }.writeBytes(bytes) }
        run("klein hoch", up2, many.toLong() * small, parallel = false, expect = many)
        pcDir.listFiles()!!.forEach { it.deleteRecursively() }
        File(up2.parentFile, up2.name + "-base.json").delete()
        run("klein hoch", up2, many.toLong() * small, expect = many)
        val down1 = kotlin.io.path.createTempDirectory("bench-klein-neu").toFile()
        run("klein runter", down1, many.toLong() * small, parallel = false, expect = many)
        val down2 = kotlin.io.path.createTempDirectory("bench-klein-neu").toFile()
        run("klein runter", down2, many.toLong() * small, expect = many)
        // Alles da und nichts Halbes liegen geblieben
        fun files(d: File) = d.walkTopDown().filter { it.isFile }.associate { it.relativeTo(d).invariantSeparatorsPath to it.length() }
        assertEquals(files(up2), files(down2))
        assertEquals(files(up2).keys, files(pcDir).keys)

        // Änderung am PC: wie schnell weiß es das Handy (offene App, Anfrage wartet am PC)?
        AirClient.connect(host, port, fp).use { c ->
            val rev = c.hello(token).getLong("rev")
            thread { Thread.sleep(300); File(pcDir, "neu.txt").writeText("neu") }
            val t0 = System.nanoTime()
            val now = c.call(JSONObject().put("op", "wait").put("rev", rev)).getLong("rev")
            assertTrue(now != rev)
            println("MESSUNG Änderung am PC gemeldet nach %.0f ms (davon 300 ms bis zum Schreiben, 500 ms Ruhe abwarten)".format((System.nanoTime() - t0) / 1e6))
        }
        listOf(down1, down2).forEach { it.deleteRecursively() }

        // Abgelehnte Namen beim Hochladen ohne Rückfrage: Fehler je Datei, die Verbindung bleibt nutzbar
        AirClient.connect(host, port, fp).use { c ->
            assertTrue(c.hello(token).optBoolean("now"))
            for (bad in listOf("../raus.txt", "con.txt", "frage?.txt")) {
                assertEquals("path", (runCatching { c.put(bad, Meta(5, 0), { "hallo".byteInputStream() }) }.exceptionOrNull() as RemoteError).code)
            }
            c.put("gut.txt", Meta(5, 1_700_000_000_000), { "hallo".byteInputStream() })
            fun ms(label: String, f: () -> Unit) { f(); val t = System.nanoTime(); repeat(20) { f() }; println("MESSUNG einzeln $label: %.1f ms".format((System.nanoTime() - t) / 20e6)) }
            ms("rev") { c.call(JSONObject().put("op", "rev")) }
            ms("get") { c.get("gut.txt", 0) { _, b -> b.readBytes() } }
            var i = 0
            ms("put (neue Datei)") { c.put("neu/${i++}.txt", Meta(5, 1_700_000_000_000), { "hallo".byteInputStream() }) }
            // Hinweis: am PC kostet das Öffnen frisch geschriebener Dateien ~3,5 ms (Virenscanner); darum wirkt „klein hoch“ hier langsamer als am Handy
            val k40 = Random(3).nextBytes(40 * 1024)
            ms("put 40 KB") { c.put("neu/${i++}.bin", Meta(k40.size.toLong(), 1_700_000_000_000), { k40.inputStream() }) }
            ms("get 40 KB") { c.get("neu/${i - 1}.bin", 0) { _, b -> b.readBytes() } }
            assertEquals("hallo", File(pcDir, "gut.txt").readText())
            assertEquals(1_700_000_000_000, File(pcDir, "gut.txt").lastModified())
            c.call(JSONObject().put("op", "unpair"))
        }
        pcDir.listFiles()?.forEach { it.deleteRecursively() }
        listOf(up1, up2).forEach { it.deleteRecursively() }
    }
}
