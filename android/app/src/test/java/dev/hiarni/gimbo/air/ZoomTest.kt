package dev.hiarni.gimbo.air

import org.junit.Assert.assertEquals
import org.junit.Test

class ZoomTest {
    @Test fun zweiFinger() {
        assertEquals(2, zoomColumns(3, 1.4f))   // auseinander: größer
        assertEquals(4, zoomColumns(3, 0.7f))   // zusammen: kleiner
        assertEquals(3, zoomColumns(3, 1.1f))   // kleine Bewegung: nichts
        assertEquals(1, zoomColumns(2, 1.4f))   // ganz groß: Liste
        assertEquals(MIN_COLUMNS, zoomColumns(MIN_COLUMNS, 2f))
        assertEquals(MAX_COLUMNS, zoomColumns(MAX_COLUMNS, 0.5f))
    }
}
