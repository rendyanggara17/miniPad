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

    @Test
    fun dockGlassIsThemeAwareAndKeepsCustomColorTransparent() {
        assertEquals(0x99FFFFFF.toInt(), dockGlassFill(system = true, dark = false, color = 0, top = true))
        assertEquals(0x66FFFFFF, dockGlassFill(system = true, dark = false, color = 0, top = false))
        assertEquals(0xA61B232F.toInt(), dockGlassFill(system = true, dark = true, color = 0, top = true))
        assertEquals(0x731B232F, dockGlassFill(system = true, dark = true, color = 0, top = false))
        assertEquals(0x3D112233, dockGlassFill(system = false, dark = false, color = 0xFF112233.toInt(), top = true))
        assertEquals(0x24112233, dockGlassFill(system = false, dark = true, color = 0x112233, top = false))
        assertEquals(0x1F000000, dockGlassEdge(false))
        assertEquals(0x2EFFFFFF, dockGlassEdge(true))
        assertEquals(0x59FFFFFF, dockGlassSheen(false))
        assertEquals(0x2EFFFFFF, dockGlassSheen(true))
    }
}
