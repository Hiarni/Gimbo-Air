package dev.hiarni.gimbo.air

import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.DataInputStream
import java.io.DataOutputStream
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
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.X509TrustManager
import kotlin.concurrent.thread

// Protokoll: TLS, je Anfrage eine Zeile JSON, danach bei Bedarf Dateibytes. Große Dateien gehen in Stücken („f“), wenn beide Seiten das können:
// je Stück 4 Byte Länge, 0 = fertig, -1 = abgebrochen (Datei inzwischen geändert, verschoben oder gelöscht), -2 = Lesefehler beim Sender. Ohne Android-Klassen, damit Tests gegen den echten PC laufen.

const val TCP_PORT = 47820
const val UDP_PORT = 47821

/** In Stücken: bis zu 8 Dateien werden gleichzeitig verglichen, ganz im Speicher wäre das für die App zu viel. */
fun sha256Hex(s: InputStream): String {
    val md = MessageDigest.getInstance("SHA-256")
    val buf = ByteArray(64 * 1024)
    while (true) md.update(buf, 0, s.read(buf).also { if (it < 0) return md.digest().joinToString("") { b -> "%02x".format(b) } })
}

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

/** So oft schaut der Sender nach, ob es die Datei noch so gibt. */
private const val RECHECK_NS = 500_000_000L

class RemoteError(val code: String) : IOException(code)

/** Bis zu dieser Größe geht eine Datei ohne Rückfrage nach dem Stand einer halben Übertragung hoch. */
const val QUICK_PUT = 1L shl 20

class AirClient private constructor(private val raw: Socket, private val sock: SSLSocket, val fingerprint: String) : Closeable {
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
                return AirClient(raw, s, trust.seen ?: throw IOException("Kein Zertifikat"))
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

    fun hello(token: String): JSONObject = call(JSONObject().put("op", "hello").put("token", token)).also {
        quickPut = it.optBoolean("now")
        canHash = it.optBoolean("hash")
    }

    /** Kann der PC Prüfsummen nennen (ab 1.5.2)? */
    var canHash = false
        private set

    /** SHA-256 der PC-Datei in der Fassung [m]; inzwischen eine andere: „changed“. */
    fun hash(path: String, m: Meta): String = call(JSONObject().put("op", "hash").put("p", path).put("s", m.size).put("m", m.mtime)).getString("h")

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
        val req = JSONObject().put("op", "get").put("p", path).put("o", offset).put("f", true)
        if (expect != null) req.put("s", expect.size).put("m", expect.mtime)
        val head = call(req)
        val meta = Meta(head.getLong("s"), head.getLong("m"))
        val body = Body(inp, meta.size - offset, head.optBoolean("f"))
        sink(meta, body)
        body.drain() // was der Empfänger nicht wollte, trotzdem lesen, sonst passt die nächste Zeile nicht
    }

    /** Datei hochladen, gibt die neue Zeit am PC zurück. [to] = "cam": Kamera-Ordner des PCs (nur wenn hello „cam“ meldet). */
    /** [was]: zuletzt geschickte Fassung; der PC ersetzt genau die statt eines anderen Fotos mit gleichem Namen. */
    /** [expect]: Fassung am PC laut Liste ([NONE] = gab es nicht); ist dort inzwischen eine andere, kommt „changed“ und nichts wird ersetzt. */
    /** [current]: gibt es die Datei hier noch in dieser Fassung? Wenn nicht, bricht das Senden ab (auch „changed“), statt alles umsonst zu schicken. */
    fun put(path: String, meta: Meta, open: (Long) -> InputStream, progress: (Long) -> Unit = {}, to: String? = null, was: Meta? = null, expect: Meta? = null, current: () -> Boolean = { true }): Long {
        val req = JSONObject().put("op", "put").put("p", path).put("s", meta.size).put("m", meta.mtime).putOpt("to", to)
        if (was != null) req.put("ws", was.size).put("wm", was.mtime)
        if (expect != null) req.put("es", expect.size).put("em", expect.mtime)
        val now = quickPut && meta.size < QUICK_PUT // klein: gleich alles senden, Fortsetzen lohnt nicht
        // Erst öffnen, dann anfragen: fehlt die Datei inzwischen, ist noch nichts gesendet und die Verbindung bleibt brauchbar
        val src = open(0)
        if (now) {
            // Klein: ganz lesen und noch einmal nachsehen, bevor etwas gesendet ist. Geändert oder unlesbar trifft so nur diese Datei
            val all = ByteArray(meta.size.toInt())
            try {
                src.use { s -> DataInputStream(s).readFully(all) }
            } catch (e: EOFException) {
                throw RemoteError("changed")
            } catch (e: IOException) {
                throw RemoteError("local: ${e.message}")
            }
            if (!current()) throw RemoteError("changed")
            out.write(req.put("now", true).toString().toByteArray())
            out.write('\n'.code)
            out.write(all)
            if (all.isNotEmpty()) progress(meta.size)
            out.flush()
            return check(readLine()).getLong("m")
        }
        var framed = false
        val have = try {
            call(req.put("f", true)).also { framed = it.optBoolean("f") }.getLong("o")
        } catch (e: IOException) {
            src.close()
            throw e
        }
        guarded { alive -> src.use { src ->
            var skip = have
            while (skip > 0) skip -= src.skip(skip).also { if (it <= 0) throw IOException("Datei kürzer als angegeben: $path") }
            var left = meta.size - have
            val buf = ByteArray(256 * 1024)
            var done = have
            val frames = DataOutputStream(out)
            var checked = System.nanoTime()
            var unreadable = false
            while (left > 0) {
                if (framed && System.nanoTime() - checked > RECHECK_NS) {
                    if (!current()) break
                    checked = System.nanoTime()
                }
                val n = try {
                    src.read(buf, 0, minOf(buf.size.toLong(), left).toInt())
                } catch (e: IOException) {
                    if (!framed) throw e
                    unreadable = true // defekte Stelle: nur diese Datei fällt aus, der PC behält den Anfang
                    break
                }
                if (n < 0) if (framed) break else throw IOException("Datei kürzer als angegeben: $path")
                if (framed) frames.writeInt(n)
                out.write(buf, 0, n)
                left -= n
                done += n
                alive()
                progress(done)
            }
            if (framed) frames.writeInt(if (unreadable) -2 else if (left == 0L && current()) 0 else -1)
            out.flush()
        } }
        // Der PC schreibt den Rest erst ganz auf die Platte, bevor er antwortet: auf einem langsamen Stick mit mehreren großen Dateien dauert das
        val limit = sock.soTimeout
        sock.soTimeout = maxOf(limit, 120_000)
        try {
            return check(readLine()).getLong("m")
        } finally {
            sock.soTimeout = limit
        }
    }

    /** Schreiben kennt keine Zeitgrenze: schläft der PC mitten im Hochladen ein, hinge es, bis das System nach vielen Minuten aufgibt. */
    private fun guarded(block: (alive: () -> Unit) -> Unit) {
        val last = AtomicLong(System.nanoTime())
        val done = CountDownLatch(1)
        thread(isDaemon = true, name = "air-guard") {
            while (!done.await(stallSeconds.coerceAtMost(5), TimeUnit.SECONDS)) if (System.nanoTime() - last.get() > stallSeconds * 1_000_000_000) {
                raw.close() // nicht die TLS-Hülle: deren Schließen wartet auf das hängende Schreiben
                break
            }
        }
        try {
            block { last.set(System.nanoTime()) }
        } finally {
            done.countDown()
        }
    }

    /** So lange darf beim Hochladen gar nichts weitergehen (ein langsamer Stick am PC schreibt zwischendurch eine Weile). */
    internal var stallSeconds = 60L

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

/** Liest die [left] Bytes einer Datei aus dem Verbindungsstrom, am Stück oder [framed] in Stücken, und schließt ihn nicht. Bricht der PC ab, kommt „changed“, kann er nicht weiterlesen, „busy“; die Verbindung passt danach weiter. */
internal class Body(private val src: InputStream, private var left: Long, private val framed: Boolean) : InputStream() {
    private var piece = if (framed) 0 else left
    private var ended = !framed

    private fun more(): Boolean {
        if (piece > 0) return true
        if (ended) return false
        val n = DataInputStream(src).readInt()
        if (n > left || n == 0 && left > 0) throw IOException("Länge passt nicht")
        ended = n <= 0
        if (n < 0) throw RemoteError(if (n == -2) "busy" else "changed")
        piece = n.toLong()
        return n > 0
    }

    override fun read(): Int {
        val one = ByteArray(1)
        return if (read(one, 0, 1) < 0) -1 else one[0].toInt() and 0xff
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (!more()) return -1
        val n = src.read(b, off, minOf(len.toLong(), piece).toInt())
        if (n < 0) throw EOFException()
        piece -= n
        left -= n
        return n
    }

    fun drain() {
        val buf = ByteArray(64 * 1024)
        while (read(buf, 0, buf.size) >= 0) Unit
    }

    override fun close() = Unit
}
