package dev.hiarni.gimbo.air

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.KeyStore
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import kotlin.concurrent.thread

class StallTest {
    /** Der PC nimmt die Anfrage an und liest dann nichts mehr (Standby): das Hochladen endet nach der Grenze statt viele Minuten zu hängen. */
    @Test fun pcSchlaeftBeimHochladenEin() {
        val dir = kotlin.io.path.createTempDirectory("air-tls").toFile()
        val store = File(dir, "k.p12")
        val made = ProcessBuilder(
            File(System.getProperty("java.home"), "bin/keytool").path, "-genkeypair", "-alias", "a", "-keyalg", "EC", "-dname", "CN=Test",
            "-storetype", "PKCS12", "-keystore", store.path, "-storepass", "testtest", "-validity", "30",
        ).redirectErrorStream(true).start()
        made.inputStream.readBytes()
        assertTrue(made.waitFor() == 0)
        val ks = KeyStore.getInstance("PKCS12").apply { store.inputStream().use { load(it, "testtest".toCharArray()) } }
        val keys = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply { init(ks, "testtest".toCharArray()) }
        val server = SSLContext.getInstance("TLS").apply { init(keys.keyManagers, null, null) }.serverSocketFactory.createServerSocket(0)
        thread(isDaemon = true) {
            val s = server.accept()
            while (s.inputStream.read() != '\n'.code) Unit
            s.outputStream.write("{\"ok\":true,\"o\":0,\"f\":true}\n".toByteArray())
            s.outputStream.flush()
            Thread.sleep(60_000)
        }
        val endless = object : InputStream() {
            override fun read() = 0
            override fun read(b: ByteArray, off: Int, len: Int) = len
        }
        val start = System.nanoTime()
        AirClient.connect("127.0.0.1", server.localPort, null).use { c ->
            c.stallSeconds = 2
            assertTrue(runCatching { c.put("a.bin", Meta(1L shl 30, 1), { endless }) }.exceptionOrNull() is IOException)
        }
        assertTrue((System.nanoTime() - start) / 1_000_000_000 < 15)
        server.close()
        dir.deleteRecursively()
    }
}
