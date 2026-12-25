package dev.vulcanlauncher.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlanceTest {
    @Test
    fun themeDefaultBigClockCoversApplianceAndMiniPadGlass() {
        assertTrue(clockIsBig("style", glass = false, housing = true))
        assertTrue(clockIsBig("style", glass = true, housing = false))
        assertFalse(clockIsBig("style", glass = false, housing = false))
        assertTrue(clockIsBig("clock", glass = false, housing = false))
        assertFalse(clockIsBig("date", glass = true, housing = false))
    }
}
