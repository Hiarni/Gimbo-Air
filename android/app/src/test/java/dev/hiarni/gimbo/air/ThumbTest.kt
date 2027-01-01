package dev.hiarni.gimbo.air

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/** Vorschaubilder müssen die Kachel scharf füllen, auch bei hohen Screenshots und breiten Panoramen. */
class ThumbTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5)

    @Test fun kachelGroesse() {
        assertEquals(576, thumbEdge(557f))   // zwei Spalten am Handy
        assertEquals(576, thumbEdge(576f))
        assertEquals(64, thumbEdge(0f))
        assertEquals(768, thumbEdge(3000f))  // Tablet: begrenzt
    }

    @Test fun kurzeSeiteFuelltDieKachel() {
        assertEquals(576 to 1280, cover(1220, 2712, 576))  // Screenshot hochkant
        assertEquals(2304 to 576, cover(8000, 2000, 576))  // Panorama
        assertEquals(100 to 50, cover(100, 50, 576))       // kleines Bild wird nicht vergrößert
        assertEquals(1 to 5000, cover(1, 5000, 576))
    }

    @Test fun screenshotWirdScharfGeladen() {
        // Oben und unten rot, das mittlere Quadrat blau: nur das darf in der Kachel landen
        val img = BufferedImage(1220, 2712, BufferedImage.TYPE_INT_RGB).apply {
            createGraphics().run {
                color = Color.RED; fillRect(0, 0, 1220, 2712)
                color = Color.BLUE; fillRect(0, 740, 1220, 1232)
                dispose()
            }
        }
        val f = File.createTempFile("air-thumb", ".png")
        try {
            ImageIO.write(img, "PNG", f)
            val bmp = loadThumb(f, 576)!!.bmp
            assertEquals(576 to 576, bmp.width to bmp.height)
            listOf(4 to 4, 571 to 4, 288 to 288, 4 to 571, 571 to 571).forEach { (x, y) -> assertEquals("$x/$y", 0xFF0000FF.toInt(), bmp.getPixel(x, y)) }
        } finally {
            f.delete()
        }
    }
}
