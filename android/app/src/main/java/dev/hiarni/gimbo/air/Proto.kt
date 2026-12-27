package dev.hiarni.gimbo.air

import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.security.MessageDigest
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.X509TrustManager

// Protokoll: TLS, je Anfrage eine Zeile JSON, danach bei Bedarf Dateibytes; ohne Android-Klassen, damit Tests gegen den echten PC laufen.

const val TCP_PORT = 47820
const val UDP_PORT = 47821

fun sha256Hex(b: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

/** Vergleichszahl beim Koppeln; muss genau wie am PC (Cert.PairCode) gerechnet werden. [nonce] = Zufall vom PC aus [AirClient.pairStart]. */
fun pairCode(fingerprint: String, token: String, nonce: String): String {
    val h = MessageDigest.getInstance("SHA-256").digest("$fingerprint:$token:$nonce".toByteArray())
    val n = (((h[0].toLong() and 0xff) shl 24) or ((h[1].toLong() and 0xff) shl 16) or ((h[2].toLong() and 0xff) shl 8) or (h[3].toLong() and 0xff)) % 1_000_000
    return "%06d".format(n).let { it.substring(0, 3) + " " + it.substring(3) }
}

data class FoundPc(val name: String, val host: String, val port: Int, val fingerprint: String)

/** Fragt im WLAN „GIMBO-AIR?“ und sammelt die Antworten der PCs. */
fun discover(targets: List<InetAddress>, timeoutMs: Long = 1500): List<FoundPc> {
    val found = LinkedHashMap<String, FoundPc>()
    DatagramSocket().use { s ->
        s.broadcast = true
        s.soTimeout = 250
        val ask = "GIMBO-AIR?".toByteArray()
        val end = System.currentTimeMillis() + timeoutMs
        var nextSend = 0L
        val buf = ByteArray(2048)
        while (System.currentTimeMillis() < end) {
            if (System.currentTimeMillis() >= nextSend) { // UDP kann verloren gehen: alle 500 ms neu fragen
                for (t in targets) runCatching { s.send(DatagramPacket(ask, ask.size, t, UDP_PORT)) }
                nextSend = System.currentTimeMillis() + 500
            }
            val p = DatagramPacket(buf, buf.size)
            try {
                s.receive(p)
            } catch (_: SocketTimeoutException) {
                continue
            }
            runCatching {
                val j = JSONObject(String(p.data, 0, p.length))
                val fp = j.getString("fp")
                found[fp] = FoundPc(j.getString("name"), p.address.hostAddress!!, j.getInt("port"), fp)
            }
        }
    }
    return found.values.toList()
}

/** Prüft das Zertifikat des PCs gegen den beim Koppeln gemerkten Fingerabdruck (pin == null nur beim Koppeln). */
private class PinTrust(private val pin: String?) : X509TrustManager {
    var seen: String? = null
    override fun checkServerTrusted(chain: Array<out X509Certificate>, authType: String) {
        val fp = sha256Hex(chain[0].encoded)
        if (pin != null && fp != pin) throw CertificateException("Unbekannter PC")
        seen = fp
    }

    override fun checkClientTrusted(chain: Array<out X509Certificate>, authType: String) = throw CertificateException()
    override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
}

/** Pfad aus der PC-Liste, der im Air-Ordner bleibt und keine eigene Hilfsdatei ist (am PC prüft das SafePath). */
fun inside(path: String) = path.split('/').none { it.isEmpty() || it == "." || it == ".." || it.startsWith(".gimbo") || '\u0000' in it }

/** „Diese Datei gab es am PC nicht“ für [AirClient.put]. */
val NONE = Meta(-1, 0)

class RemoteError(val code: String) : IOException(code)

/** Bis zu dieser Größe geht eine Datei ohne Rückfrage nach dem Stand einer halben Übertragung hoch. */
const val QUICK_PUT = 1L shl 20

class AirClient private constructor(private val sock: SSLSocket, val fingerprint: String) : Closeable {
    private val inp = BufferedInputStream(sock.inputStream, 64 * 1024)
    private val out = BufferedOutputStream(sock.outputStream, 64 * 1024)

    companion object {
        fun connect(host: String, port: Int, pin: String?): AirClient {
            val trust = PinTrust(pin)
            val ctx = SSLContext.getInstance("TLS").apply { init(null, arrayOf(trust), null) }
            val raw = Socket()
            try {
                raw.connect(InetSocketAddress(host, port), 3000)
                raw.soTimeout = 30_000
                raw.tcpNoDelay = true
                val s = ctx.socketFactory.createSocket(raw, host, port, true) as SSLSocket
                s.startHandshake()
                return AirClient(s, trust.seen ?: throw IOException("Kein Zertifikat"))
            } catch (e: Exception) {
                raw.close()
                throw e
            }
        }
    }

    /** Länger warten, z. B. beim Koppeln, bis am PC jemand klickt. */
    fun soTimeout(ms: Int) {
        sock.soTimeout = ms
    }

    /** Anfrage senden, Antwort lesen; ok=false wird zu [RemoteError]. */
    fun call(req: JSONObject): JSONObject {
        send(req)
        return check(readLine())
    }

    fun hello(token: String): JSONObject = call(JSONObject().put("op", "hello").put("token", token)).also { quickPut = it.optBoolean("now") }

    /** Koppeln, Schritt 1: nur den Hash von [token] schicken (Festlegung), der PC antwortet mit Zufall für [pairCode]. */
    fun pairStart(device: String, token: String): String =
        call(JSONObject().put("op", "pair").put("name", device).put("commit", sha256Hex(token.toByteArray()))).getString("nonce")

    /** Koppeln, Schritt 2: [token] aufdecken; blockiert, bis am PC jemand klickt. */
    fun pairFinish(token: String) {
        sock.soTimeout = 150_000
        call(JSONObject().put("token", token))
    }

    /** PC nimmt kleine Dateien ohne vorherige Rückfrage an (spart je Datei einmal hin und zurück). */
    private var quickPut = false

    /** Ordner, die der PC beim letzten [list] nicht lesen konnte (kein Zugriff): fehlt etwas darin, heißt das nicht „gelöscht“. */
    var unread = emptyList<String>()
        private set

    fun list(): Map<String, Meta> {
        val j = call(JSONObject().put("op", "list"))
        val files = j.getJSONArray("files")
        unread = j.optJSONArray("unread")?.let { a -> List(a.length()) { a.getString(it) } }.orEmpty()
        val m = HashMap<String, Meta>(files.length())
        for (i in 0 until files.length()) {
            val f = files.getJSONObject(i)
            if (inside(f.getString("p"))) m[f.getString("p")] = Meta(f.getLong("s"), f.getLong("m"))
        }
        return m
    }

    /** Datei ab [offset] holen; [sink] muss genau die Bytes laut Kopf lesen. Ist die Fassung am PC nicht [expect], kommt „changed“. */
    fun get(path: String, offset: Long, expect: Meta? = null, sink: (Meta, InputStream) -> Unit) {
        val req = JSONObject().put("op", "get").put("p", path).put("o", offset)
        if (expect != null) req.put("s", expect.size).put("m", expect.mtime)
        val head = call(req)
        val meta = Meta(head.getLong("s"), head.getLong("m"))
        val body = Limited(inp, meta.size - offset)
        sink(meta, body)
        body.drain() // was der Empfänger nicht wollte, trotzdem lesen, sonst passt die nächste Zeile nicht
    }

    /** Datei hochladen, gibt die neue Zeit am PC zurück. [to] = "cam": Kamera-Ordner des PCs (nur wenn hello „cam“ meldet). */
    /** [was]: zuletzt geschickte Fassung; der PC ersetzt genau die statt eines anderen Fotos mit gleichem Namen. */
    /** [expect]: Fassung am PC laut Liste ([NONE] = gab es nicht); ist dort inzwischen eine andere, kommt „changed“ und nichts wird ersetzt. */
    fun put(path: String, meta: Meta, open: (Long) -> InputStream, progress: (Long) -> Unit = {}, to: String? = null, was: Meta? = null, expect: Meta? = null): Long {
        val req = JSONObject().put("op", "put").put("p", path).put("s", meta.size).put("m", meta.mtime).putOpt("to", to)
        if (was != null) req.put("ws", was.size).put("wm", was.mtime)
        if (expect != null) req.put("es", expect.size).put("em", expect.mtime)
        val now = quickPut && meta.size < QUICK_PUT // klein: gleich alles senden, Fortsetzen lohnt nicht
        // Erst öffnen, dann anfragen: fehlt die Datei inzwischen, ist noch nichts gesendet und die Verbindung bleibt brauchbar
        val src = open(0)
        val have = try {
            if (now) {
                out.write(req.put("now", true).toString().toByteArray())
                out.write('\n'.code)
                0
            } else call(req).getLong("o")
        } catch (e: IOException) {
            src.close()
            throw e
        }
        src.use { src ->
            var skip = have
            while (skip > 0) skip -= src.skip(skip).also { if (it <= 0) throw IOException("Datei kürzer als angegeben: $path") }
            var left = meta.size - have
            val buf = ByteArray(256 * 1024)
            var done = have
            while (left > 0) {
                val n = src.read(buf, 0, minOf(buf.size.toLong(), left).toInt())
                if (n < 0) throw IOException("Datei kürzer als angegeben: $path")
                out.write(buf, 0, n)
                left -= n
                done += n
                progress(done)
            }
        }
        out.flush()
        return check(readLine()).getLong("m")
    }

    /** [expect] wie bei [put]: am PC inzwischen geändert, dann bleibt die Datei. */
    fun delete(path: String, expect: Meta? = null) {
        val req = JSONObject().put("op", "del").put("p", path)
        if (expect != null) req.put("es", expect.size).put("em", expect.mtime)
        call(req)
    }

    fun send(req: JSONObject) {
        out.write(req.toString().toByteArray())
        out.write('\n'.code)
        out.flush()
    }

    fun readLine(): JSONObject {
        val b = ByteArrayOutputStream()
        while (true) {
            val c = inp.read()
            if (c < 0) throw EOFException()
            if (c == '\n'.code) return JSONObject(b.toString("UTF-8"))
            b.write(c)
        }
    }

    private fun check(j: JSONObject): JSONObject {
        if (j.has("ok") && !j.getBoolean("ok")) throw RemoteError(j.optString("error", "error"))
        return j
    }

    override fun close() = sock.close()
}

/** Liest höchstens [left] Bytes aus dem Verbindungsstrom und schließt ihn nicht. */
private class Limited(private val src: InputStream, private var left: Long) : InputStream() {
    override fun read(): Int {
        if (left <= 0) return -1
        val c = src.read()
        if (c < 0) throw EOFException()
        left--
        return c
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (left <= 0) return -1
        val n = src.read(b, off, minOf(len.toLong(), left).toInt())
        if (n < 0) throw EOFException()
        left -= n
        return n
    }

    fun drain() {
        val buf = ByteArray(64 * 1024)
        while (read(buf, 0, buf.size) >= 0) Unit
    }

    override fun close() = Unit
}

