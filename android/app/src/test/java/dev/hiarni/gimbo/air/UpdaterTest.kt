package dev.hiarni.gimbo.air

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class UpdaterTest {
    @Test fun versionen() {
        assertTrue(Updater.newer("0.4.0", "0.5.0"))
        assertTrue(Updater.newer("0.9.0", "0.10.0"))
        assertTrue(Updater.newer("0.4", "0.4.1"))
        assertFalse(Updater.newer("0.4.0", "0.4.0"))
        assertFalse(Updater.newer("1.0.0", "0.9.9"))
    }

    @Test fun neuerungenAusDenNotizen() {
        Locale.setDefault(Locale.GERMAN)
        val body = "* Sichtbar\n<!--\n- Ordner kopieren · Copy folders\n- S1 · F2 sind gut · S1 and F2 are good\n-->"
        assertEquals(listOf("Ordner kopieren", "S1 · F2 sind gut"), Updater.notes(body))
    }
}
