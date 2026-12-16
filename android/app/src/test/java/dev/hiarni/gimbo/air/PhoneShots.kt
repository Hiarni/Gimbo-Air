package dev.hiarni.gimbo.air

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.Snapshot
import app.cash.paparazzi.SnapshotHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.resources.NightMode
import org.junit.Rule
import org.junit.Test
import java.awt.RenderingHints
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO

// README-Bild der Handy-App: Explorer (hell), Verlauf (dunkel), Koppeln (hell) nebeneinander,
// Deutsch (docs/handy-app.png) und Englisch (docs/en/handy-app.png). Schreibt nur bei ./gradlew :app:recordPaparazziDebug.
class PhoneShots {
    private val shots = LinkedHashMap<String, BufferedImage>()

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        theme = "android:Theme.Material.NoActionBar",
        snapshotHandler = object : SnapshotHandler {
            override fun newFrameHandler(snapshot: Snapshot, frameCount: Int, fps: Int) = object : SnapshotHandler.FrameHandler {
                override fun handle(image: BufferedImage) {
                    shots[snapshot.name!!] = image
                }

                override fun close() = Unit
            }

            override fun close() = Unit
        },
    )

    /** Beispiel-Ordner mit echten kleinen Bildern (Farbverläufe wie in der Vorschau). */
    private fun sample(): File {
        val root = kotlin.io.path.createTempDirectory("air-shots").toFile()
        val dir = File(root, "Urlaub 2026").apply { mkdirs() }
        File(dir, "Strand").mkdirs()
        val colors = listOf(0xF7B267 to 0xF25F5C, 0x70C1B3 to 0x247BA0, 0xB8B8FF to 0x6A4C93, 0xFFD6A5 to 0xF08A5D, 0x9BF6FF to 0x4F8CFF, 0xCAFFBF to 0x3DDCB4)  // 6 Fotos: die letzte Reihe bleibt rechts frei für den +-Knopf
        colors.forEachIndexed { i, (a, b) ->
            // Eins davon ist ein Video (▶-Abzeichen); Größen und Tage für die Listenansicht, ohne echte Daten zu schreiben
            val f = File(dir, if (i == 1) "VID_2042.mp4" else "IMG_20${41 + i}.jpg")
            java.io.RandomAccessFile(f, "rw").use { it.setLength(if (i == 1) 48_300_000L else 2_100_000L + i * 310_000L) }
            f.setLastModified(1_734_200_000_000L - i * 86_400_000L)
            if (i == 1) durations.put(f.path + f.lastModified(), 83_000L)
            // Vorschaubild direkt in den Zwischenspeicher der App (ThumbnailUtils gibt es im Test nicht)
            val bmp = android.graphics.Bitmap.createBitmap(240, 240, android.graphics.Bitmap.Config.ARGB_8888)
            android.graphics.Canvas(bmp).drawPaint(android.graphics.Paint().apply {
                shader = android.graphics.LinearGradient(0f, 0f, 240f, 240f, (0xFF000000 or a.toLong()).toInt(), (0xFF000000 or b.toLong()).toInt(), android.graphics.Shader.TileMode.CLAMP)
            })
            thumbs.put(f.path + f.lastModified(), bmp)
        }
        File(dir, "Reiseplan.pdf").apply { java.io.RandomAccessFile(this, "rw").use { it.setLength(420_000L) } }.setLastModified(1_733_800_000_000L)
        return dir
    }

    @Test fun deutsch() = shoot(Locale.GERMAN, "handy-app.png")

    @Test fun english() = shoot(Locale.ENGLISH, "en/handy-app.png")

    private fun shoot(locale: Locale, file: String) {
        Locale.setDefault(locale)
        lateinit var dir: File
        paparazzi.snapshot("0") { dir = remember { sample() } } // Bitmaps gibt es erst, wenn Paparazzi läuft
        shots.remove("0")
        val now = 1_734_200_000_000L
        val synced = Status(phase = Phase.Synced, lastSync = now)
        paparazzi.snapshot("1") {
            Screen(Tab.Files, t("Dateien", "Files")) {
                Explorer(dir.parentFile!!, dir, Filter.All, 0, synced, "STEFAN-PC", {}, {}, {}, {})
                Box(Modifier.fillMaxSize().padding(18.dp), contentAlignment = Alignment.BottomEnd) {
                    Box(Modifier.size(58.dp).clip(RoundedCornerShape(20.dp)).background(AirGradient), contentAlignment = Alignment.Center) {
                        Icon(Ic.Plus, null, tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                }
            }
        }
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5.copy(nightMode = NightMode.NIGHT))
        paparazzi.snapshot("2") {
            Screen(Tab.History, t("Verlauf", "History")) {
                val busy = Status(phase = Phase.Syncing, current = Progress("Drohnenflug_4K.mp4", Dir.Up, 61, 100), total = 12, done = 2)
                HistoryScreen(
                    "STEFAN-PC", busy,
                    listOf(
                        HistoryItem("Rechnung_Dezember.pdf", Dir.Down, now - 60_000),
                        HistoryItem("IMG_2041.heic", Dir.Up, now - 600_000),
                        HistoryItem("Präsentation.pptx", Dir.Down, now - 3_600_000),
                        HistoryItem("alt_entwurf.docx", Dir.DeleteHere, now - 7_200_000),
                    ),
                )
                Box(Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.BottomCenter) { ProgressCard(busy) }
            }
        }
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5)
        paparazzi.snapshot("3") {
            AirTheme {
                // Listenansicht (ganz groß gezoomt) mit Auswahl: lang drücken, dann teilen, kopieren, verschieben, umbenennen, löschen
                val picked = remember { entries(dir, Filter.All).filter { it.isFile }.take(3).toSet() }
                Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    StatusBar()
                    SelectionHeader(picked.size, {}, {})
                    Box(Modifier.weight(1f)) {
                        Explorer(dir.parentFile!!, dir, Filter.All, 0, synced, "STEFAN-PC", {}, {}, {}, {}, selected = picked, columns = 1)
                    }
                    SelectionBar(picked.size, {}, {}, {}, {}, {})
                }
            }
        }
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5.copy(nightMode = NightMode.NIGHT))
        paparazzi.snapshot("4") {
            Screen(Tab.Settings, t("Einstellungen", "Settings")) {
                SettingsScreen(
                    File("\u2215storage\u2215emulated\u22150\u2215Gimbo Air") /* Divisionsstrich: java.io.File macht am PC aus / sonst \ */, "STEFAN-PC", {}, {}, {}, "1.1.1",
                    3 to 18_400_000L, {}, true, {}, update = UpdateState.UpToDate,
                )
            }
        }
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5)
        dir.parentFile!!.deleteRecursively()
        if (!System.getProperty("paparazzi.test.record").toBoolean()) return
        val docs = File(System.getProperty("gimbo.docs") ?: return)
        val out = File(docs, file).apply { parentFile!!.mkdirs() }
        ImageIO.write(combine(shots.values.toList()), "PNG", out)
        println("Screenshot geschrieben: $out")
    }

    /** Nachgebaute Statusleiste (Paparazzis eigene ist schwarz und halbiert die Auflösung). */
    @Composable
    private fun StatusBar() {
        val c = MaterialTheme.colorScheme.onBackground
        Row(Modifier.fillMaxWidth().height(38.dp).padding(start = 36.dp, end = 34.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("9:41", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c, modifier = Modifier.weight(1f))
            Icon(Wifi, null, tint = c, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Icon(Battery, null, tint = c, modifier = Modifier.size(15.dp))
        }
    }

    /** Gestenleiste unter dem Inhalt (in der App reicht die untere Leiste bis dorthin). */
    @Composable
    private fun GestureBar(color: Color) {
        Box(Modifier.fillMaxWidth().height(22.dp).background(color), contentAlignment = Alignment.Center) {
            Box(Modifier.width(108.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f)))
        }
    }

    private fun path(d: String) = ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(PathParser().parsePathString(d).toNodes(), fill = SolidColor(Color.Black)).build()

    private val Wifi = path("M1,9l2,2c4.97,-4.97 13.03,-4.97 18,0l2,-2C16.93,2.93 7.08,2.93 1,9zM9,17l3,3 3,-3c-1.65,-1.66 -4.34,-1.66 -6,0zM5,13l2,2c2.76,-2.76 7.24,-2.76 10,0l2,-2C15.14,9.14 8.87,9.14 5,13z")
    private val Battery = path("M15.67,4H14V2h-4v2H8.33C7.6,4 7,4.6 7,5.33v15.33C7,21.4 7.6,22 8.33,22h7.33c0.74,0 1.34,-0.6 1.34,-1.33V5.33C17,4.6 16.4,4 15.67,4z")

    @Composable
    private fun Screen(tab: Tab, title: String, content: @Composable () -> Unit) = AirTheme {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            StatusBar()
            Header(title)
            Box(Modifier.weight(1f)) { content() }
            BottomBar(tab) {}
            GestureBar(MaterialTheme.colorScheme.surface)
        }
    }

    // Vier Handys nebeneinander auf dunklem Grund, mit runden Ecken. Paparazzi liefert höchstens 1000 px hoch: ungeschmälert übernehmen,
    // das ergibt gut das Doppelte der README-Breite (760) und bleibt auf hochauflösenden Bildschirmen scharf
    private fun combine(images: List<BufferedImage>): BufferedImage {
        val scale = 1.0
        val w = (images[0].width * scale).toInt()
        val h = (images[0].height * scale).toInt()
        val gap = 96
        val pad = 112
        val result = BufferedImage(pad * 2 + images.size * w + (images.size - 1) * gap, pad * 2 + h, BufferedImage.TYPE_INT_ARGB)
        val g = result.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        g.color = java.awt.Color(0x0C, 0x0F, 0x27)
        g.fillRoundRect(0, 0, result.width, result.height, 128, 128)
        images.forEachIndexed { i, img ->
            val x = pad + i * (w + gap)
            val shape = RoundRectangle2D.Float(x.toFloat(), pad.toFloat(), w.toFloat(), h.toFloat(), 88f, 88f)
            g.clip = shape
            g.drawImage(img, x, pad, w, h, null)
            g.clip = null
            g.color = java.awt.Color(255, 255, 255, 40)
            g.draw(shape)
        }
        g.dispose()
        return result
    }
}
