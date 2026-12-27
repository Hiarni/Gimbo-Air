package dev.hiarni.gimbo.air

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PairTest {
    /** Dieselben Werte prüft der PC mit --selfcheck (Cert.SelfCheck). */
    @Test fun zahlWieAmPc() = assertEquals("313 372", pairCode("ab12", "schluessel", "zufall"))

    @Test fun zahlHaengtAmZufallDesPcs() = assertNotEquals(pairCode("ab12", "schluessel", "zufall"), pairCode("ab12", "schluessel", "anders"))
}
