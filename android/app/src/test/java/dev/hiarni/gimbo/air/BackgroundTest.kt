package dev.hiarni.gimbo.air

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgroundTest {
    @Test
    fun onlySystemStartTriggersBootReceiver() {
        assertTrue(isStart("android.intent.action.BOOT_COMPLETED"))
        assertTrue(isStart("android.intent.action.MY_PACKAGE_REPLACED"))
        assertFalse(isStart(null))
        assertFalse(isStart("dev.hiarni.gimbo.air.SPAM"))
    }
}
