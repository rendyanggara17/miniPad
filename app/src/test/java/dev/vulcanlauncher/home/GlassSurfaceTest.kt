package dev.vulcanlauncher.home

import org.junit.Assert.assertEquals
import org.junit.Test

class GlassSurfaceTest {
    @Test
    fun staticGlassTintUsesThemeColorsAndScalesOpacity() {
        assertEquals(0xD1FFFFFF.toInt(), staticGlassTint(dark = false))
        assertEquals(0xCC1B232F.toInt(), staticGlassTint(dark = true))
        assertEquals(0x68FFFFFF, staticGlassTint(dark = false, alphaPercent = 50))
        assertEquals(0x661B232F, staticGlassTint(dark = true, alphaPercent = 50))
        assertEquals(0x00FFFFFF, staticGlassTint(dark = false, alphaPercent = 0))
        assertEquals(0xD1FFFFFF.toInt(), staticGlassTint(dark = false, alphaPercent = 150))
        assertEquals(0x00FFFFFF, staticGlassTint(dark = false, alphaPercent = -10))
    }
}
