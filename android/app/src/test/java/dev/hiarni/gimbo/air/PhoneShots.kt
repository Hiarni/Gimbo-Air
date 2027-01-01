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
import com.android.resources.Density
import com.android.resources.NightMode
import com.android.resources.ScreenOrientation
import org.junit.Rule
import org.junit.Test
import java.awt.RenderingHints
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO

// README-Bilder der Handy-App (handy-app, handy-start und handy-quer in docs/ und docs/en/); schreibt nur bei ./gradlew :app:recordPaparazziDebug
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

    /** Beispiel-Ordner mit echten kleinen Bildern. */
    private fun sample(count: Int = 6): File {
        val root = kotlin.io.path.createTempDirectory("air-shots").toFile()
        val dir = File(root, "Urlaub 2026").apply { mkdirs() }
        File(dir, "Strand").mkdirs()
        val colors = listOf(0xF7B267 to 0xF25F5C, 0x70C1B3 to 0x247BA0, 0xB8B8FF to 0x6A4C93, 0xFFD6A5 to 0xF08A5D, 0x9BF6FF to 0x4F8CFF, 0xCAFFBF to 0x3DDCB4)  // 6 Fotos: die letzte Reihe bleibt rechts frei für den +-Knopf
        repeat(count) { i ->
            val (a, b) = colors[i % colors.size]
            // Eins davon ist ein Video (▶-Abzeichen); Größen und Tage für die Listenansicht, ohne echte Daten zu schreiben
            val f = File(dir, if (i == 1) "VID_2042.mp4" else "IMG_${2041 + i}.jpg")
            java.io.RandomAccessFile(f, "rw").use { it.setLength(if (i == 1) 48_300_000L else 2_100_000L + i * 310_000L) }
            f.setLastModified(1_734_200_000_000L - i * 86_400_000L)
            if (i == 1) durations.put(f.path + f.lastModified(), 83_000L)
            // Vorschaubild direkt in den Zwischenspeicher der App (ThumbnailUtils gibt es im Test nicht)
            val bmp = android.graphics.Bitmap.createBitmap(240, 240, android.graphics.Bitmap.Config.ARGB_8888)
            android.graphics.Canvas(bmp).drawPaint(android.graphics.Paint().apply {
                shader = android.graphics.LinearGradient(0f, 0f, 240f, 240f, (0xFF000000 or a.toLong()).toInt(), (0xFF000000 or b.toLong()).toInt(), android.graphics.Shader.TileMode.CLAMP)
            })
            thumbs.put(f.path + f.lastModified(), Preview(bmp, Int.MAX_VALUE))
        }
        File(dir, "Reiseplan.pdf").apply { java.io.RandomAccessFile(this, "rw").use { it.setLength(420_000L) } }.setLastModified(1_733_800_000_000L)
        return dir
    }

    @Test fun deutsch() = shoot(Locale.GERMAN, "handy-app.png")

    @Test fun english() = shoot(Locale.ENGLISH, "en/handy-app.png")

    @Test fun startDeutsch() = start(Locale.GERMAN, "handy-start.png")

    @Test fun startEnglish() = start(Locale.ENGLISH, "en/handy-start.png")

    @Test fun querDeutsch() = wide(Locale.GERMAN, "handy-quer.png")

    @Test fun querEnglish() = wide(Locale.ENGLISH, "en/handy-quer.png")

    /** Einrichten, Koppeln, Hinzufügen und große Schrift. */
    private fun start(locale: Locale, file: String) {
        Locale.setDefault(locale)
        lateinit var dir: File
        paparazzi.snapshot("0") { dir = remember { sample() } }
        shots.remove("0")
        val synced = Status(phase = Phase.Synced, lastSync = 1_734_200_000_000L)
        val night = DeviceConfig.PIXEL_5.copy(nightMode = NightMode.NIGHT)
        paparazzi.snapshot("1") {
            // Texte wie in MainActivity
            Page {
                SetupScreen(
                    listOf(
                        Grant(Ic.Folder, t("Dateizugriff", "File access"), t("Für den Air-Ordner, frei wählbar", "For the Air folder, any location"), true, needed = true) {},
                        Grant(Ic.Progress, t("Benachrichtigungen", "Notifications"), t("Fortschritt im Hintergrund und neue Versionen", "Progress in the background and new versions"), true) {},
                        Grant(Ic.Battery, t("Akku: keine Einschränkungen", "Battery: no restrictions"), t("Sonst beendet Android Gimbo Air im Hintergrund", "Otherwise Android stops Gimbo Air in the background"), false) {},
                        Grant(Ic.Download, t("Updates installieren", "Install updates"), t("Neue Versionen mit einem Tipp", "New versions with one tap"), false) {},
                    ),
                ) {}
            }
        }
        paparazzi.unsafeUpdateConfig(night)
        paparazzi.snapshot("2") {
            Page {
                Column {
                    Header(t("Verbinden", "Connect"))
                    PairScreen(PairStep.Code(FoundPc("HOME-PC", "192.168.1.20", 47820, ""), "471 208", null, false), {}, {}, {}, {})
                }
            }
        }
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5)
        paparazzi.snapshot("3") {
            Box {
                Screen(Tab.Files, t("Dateien", "Files")) { Explorer(dir.parentFile!!, dir, Filter.All, 0, synced, "HOME-PC", {}, {}, {}, {}) }
                AirTheme { AddSheet({}, {}, {}, {}) }
            }
        }
        paparazzi.unsafeUpdateConfig(night.copy(fontScale = 1.6f))
        paparazzi.snapshot("4") {
            Screen(Tab.Files, t("Dateien", "Files")) { Explorer(dir.parentFile!!, dir, Filter.All, 0, synced, "HOME-PC", {}, {}, {}, {}) }
        }
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5)
        dir.parentFile!!.deleteRecursively()
        write(file)
    }

    /** Querformat am Handy und Tablet. */
    private fun wide(locale: Locale, file: String) {
        Locale.setDefault(locale)
        lateinit var dir: File
        paparazzi.snapshot("0") { dir = remember { sample(24) } }
        shots.remove("0")
        val synced = Status(phase = Phase.Synced, lastSync = 1_734_200_000_000L)
        fun quer(w: Int, h: Int) = DeviceConfig.PIXEL_5.copy(
            screenWidth = w * 2, screenHeight = h * 2, density = Density.XHIGH, xdpi = 320, ydpi = 320, orientation = ScreenOrientation.LANDSCAPE,
        )
        paparazzi.unsafeUpdateConfig(quer(900, 420))
        paparazzi.snapshot("1") {
            // USB-Stick am PC abgezogen: das Handy sagt, woran es liegt
            WideScreen(Tab.Files, t("Dateien", "Files")) { Explorer(dir.parentFile!!, dir, Filter.All, 0, Status(phase = Phase.NoPcFolder), "HOME-PC", {}, {}, {}, {}) }
        }
        paparazzi.unsafeUpdateConfig(quer(1280, 800).copy(nightMode = NightMode.NIGHT))
        paparazzi.snapshot("2") {
            WideScreen(Tab.Files, t("Dateien", "Files")) { Explorer(dir.parentFile!!, dir, Filter.All, 0, synced, "HOME-PC", {}, {}, {}, {}) }
        }
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5)
        dir.parentFile!!.deleteRecursively()
        write(file)
    }

    private fun shoot(locale: Locale, file: String) {
        Locale.setDefault(locale)
        lateinit var dir: File
        paparazzi.snapshot("0") { dir = remember { sample() } } // Bitmaps gibt es erst, wenn Paparazzi läuft
        shots.remove("0")
        val now = 1_734_200_000_000L
        val synced = Status(phase = Phase.Synced, lastSync = now)
        paparazzi.snapshot("1") {
            Screen(Tab.Files, t("Dateien", "Files")) {
                Explorer(dir.parentFile!!, dir, Filter.All, 0, synced, "HOME-PC", {}, {}, {}, {})
            }
        }
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5.copy(nightMode = NightMode.NIGHT))
        paparazzi.snapshot("2") {
            Screen(Tab.History, t("Verlauf", "History")) {
                val busy = Status(phase = Phase.Syncing, current = Progress("Drohnenflug_4K.mp4", Dir.Up, 61, 100), total = 12, done = 2)
                HistoryScreen(
                    "HOME-PC", busy,
                    listOf(
                        HistoryItem("Rechnung_Dezember.pdf", Dir.Down, now - 60_000),
                        HistoryItem("IMG_2041.heic", Dir.Up, now - 600_000),
                        HistoryItem("Präsentation.pptx", Dir.Down, now - 3_600_000),
                        HistoryItem("alt_entwurf.docx", Dir.DeleteHere, now - 7_200_000),
                    ),
                )
            }
        }
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5)
        paparazzi.snapshot("3") {
            AirTheme {
                // Listenansicht (ganz groß gezoomt) mit Auswahl: lang drücken, dann teilen, kopieren, verschieben, umbenennen, löschen
                val picked = remember { entries(dir, Filter.All).filter { it.isFile }.take(3).toSet() }
                Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    StatusBar()
                    Box(Modifier.weight(1f)) {
                        MainFrame(Tab.Files, {}, null, { SelectionHeader(picked.size, {}, {}) }, { v -> SelectionBar(picked.size, {}, {}, {}, {}, {}, v) }) {
                            Explorer(dir.parentFile!!, dir, Filter.All, 0, synced, "HOME-PC", {}, {}, {}, {}, selected = picked, columns = 1)
                        }
                    }
                }
            }
        }
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5.copy(nightMode = NightMode.NIGHT))
        paparazzi.snapshot("4") {
            Screen(Tab.Settings, t("Einstellungen", "Settings")) {
                SettingsScreen(
                    File("\u2215storage\u2215emulated\u22150\u2215Gimbo Air") /* Divisionsstrich: java.io.File macht am PC aus / sonst \ */, "HOME-PC", {}, {}, {}, "1.5.2",
                    3 to 18_400_000L, {}, true, {}, update = UpdateState.UpToDate,
                )
            }
        }
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5)
        dir.parentFile!!.deleteRecursively()
        write(file)
    }

    private fun write(file: String) {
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

    /** Seite ohne Leiste unten (Einrichten, Koppeln). */
    @Composable
    private fun Page(content: @Composable () -> Unit) = AirTheme {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            StatusBar()
            Box(Modifier.weight(1f)) { content() }
            GestureBar(MaterialTheme.colorScheme.background)
        }
    }

    @Composable
    private fun Screen(tab: Tab, title: String, content: @Composable () -> Unit) = AirTheme {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            StatusBar()
            Box(Modifier.weight(1f)) { MainFrame(tab, {}, if (tab == Tab.Files) ({}) else null, { Header(title) }, null) { content() } }
            GestureBar(MaterialTheme.colorScheme.surface)
        }
    }

    /** Quer reichen Seitenleiste und Inhalt bis unter die Gestenleiste. */
    @Composable
    private fun WideScreen(tab: Tab, title: String, content: @Composable () -> Unit) = AirTheme {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            StatusBar()
            Box(Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) {
                MainFrame(tab, {}, {}, { Header(title) }, null) { content() }
                GestureBar(Color.Transparent)
            }
        }
    }

    // Paparazzi liefert höchstens 1000 px hoch: ungeschmälert übernehmen (gut das Doppelte der README-Breite 760, scharf auf hochauflösenden Bildschirmen)
    private fun combine(images: List<BufferedImage>): BufferedImage {
        val gap = 96
        val pad = 112
        val high = images.maxOf { it.height }
        val result = BufferedImage(pad * 2 + images.sumOf { it.width } + (images.size - 1) * gap, pad * 2 + high, BufferedImage.TYPE_INT_ARGB)
        val g = result.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.color = java.awt.Color(0x0C, 0x0F, 0x27)
        g.fillRoundRect(0, 0, result.width, result.height, 128, 128)
        var x = pad
        images.forEach { img ->
            val y = pad + (high - img.height) / 2
            val round = if (img.width > img.height) 56f else 88f
            val shape = RoundRectangle2D.Float(x.toFloat(), y.toFloat(), img.width.toFloat(), img.height.toFloat(), round, round)
            g.clip = shape
            g.drawImage(img, x, y, null)
            g.clip = null
            g.color = java.awt.Color(255, 255, 255, 40)
            g.draw(shape)
            x += img.width + gap
        }
        g.dispose()
        return result
    }
}
