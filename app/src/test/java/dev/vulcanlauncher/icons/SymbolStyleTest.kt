package dev.vulcanlauncher.icons

import dev.vulcanlauncher.model.LOOKS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SymbolStyleTest {
    @Test
    fun parsesStoredValuesAndFallsBackToOutline() {
        assertEquals(SymbolStyle.OUTLINE, symbolStyleOf("outline"))
        assertEquals(SymbolStyle.BOLD, symbolStyleOf("bold"))
        assertEquals(SymbolStyle.OUTLINE, symbolStyleOf(null))
        assertEquals(SymbolStyle.OUTLINE, symbolStyleOf("unknown"))
        assertTrue(SymbolStyle.BOLD.strokeWidth > SymbolStyle.OUTLINE.strokeWidth)
        assertTrue(SymbolStyle.BOLD.dotScale > SymbolStyle.OUTLINE.dotScale)
    }

    @Test
    fun settingExposesBothStylesWithOutlineDefault() {
        val c = LOOKS.first { it.key == "iconStyle" }
        assertEquals("Look & feel", c.group)
        assertEquals("outline", c.default)
        assertEquals(listOf("outline", "bold"), c.values)
        assertEquals(c.values.size, c.names.size)
    }
}
