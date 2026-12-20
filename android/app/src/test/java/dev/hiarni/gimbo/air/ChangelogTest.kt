package dev.hiarni.gimbo.air

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class ChangelogTest {
    @Test fun echterChangelog() {
        val all = Changelog.parse(File("../../CHANGELOG.md").readText())
        assertEquals("1.3.2", all.first().version)
        assertEquals("0.1.0", all.last().version)
        assertEquals(1, all.first { it.version == "0.4.0" }.fixes.size)
        assertEquals(4, all.first { it.version == "0.4.0" }.points.size)
        // Englisch hat dieselben Versionen und gleich viele Punkte
        val en = Changelog.parse(File("../../CHANGELOG.en.md").readText())
        assertEquals(all.map { it.version to it.points.size + it.fixes.size }, en.map { it.version to it.points.size + it.fixes.size })
    }
}
