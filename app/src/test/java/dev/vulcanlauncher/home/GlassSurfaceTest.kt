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

    @Test
    fun folderGlassScalesOpacityWithDarkTheme() {
        assertEquals(0x99FFFFFF.toInt(), folderGlassFill(dark = false, alphaPercent = 100, top = true))
        assertEquals(0x4CFFFFFF, folderGlassFill(dark = false, alphaPercent = 50, top = true))
        assertEquals(0x66FFFFFF, folderGlassFill(dark = false, alphaPercent = 100, top = false))
        assertEquals(0x33FFFFFF, folderGlassFill(dark = false, alphaPercent = 50, top = false))
        assertEquals(0xA61B232F.toInt(), folderGlassFill(dark = true, alphaPercent = 100, top = true))
        assertEquals(0x531B232F, folderGlassFill(dark = true, alphaPercent = 50, top = true))
        assertEquals(0x391B232F, folderGlassFill(dark = true, alphaPercent = 50, top = false))
        assertEquals(0x00FFFFFF, folderGlassFill(dark = false, alphaPercent = 0, top = true))
        assertEquals(0x99FFFFFF.toInt(), folderGlassFill(dark = false, alphaPercent = 150, top = true))
        assertEquals(0x59FFFFFF, folderGlassSheen(dark = false, alphaPercent = 100))
        assertEquals(0x2CFFFFFF, folderGlassSheen(dark = false, alphaPercent = 50))
        assertEquals(0x00FFFFFF, folderGlassSheen(dark = false, alphaPercent = 0))
        assertEquals(0x2EFFFFFF, folderGlassSheen(dark = true, alphaPercent = 100))
        assertEquals(0x17FFFFFF, folderGlassSheen(dark = true, alphaPercent = 50))
        assertEquals(0x59FFFFFF, folderGlassSheen(dark = false, alphaPercent = 150))
    }
}
