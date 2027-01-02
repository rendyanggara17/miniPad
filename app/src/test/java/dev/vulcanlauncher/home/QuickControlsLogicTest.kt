package dev.vulcanlauncher.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure helpers used by MiniPad Quick Controls. */
class QuickControlsLogicTest {
    @Test
    fun mediaTimeFormatsMinutesAndHours() {
        assertEquals("0:00", formatQuickTime(-5000))
        assertEquals("0:00", formatQuickTime(0))
        assertEquals("0:59", formatQuickTime(59_999))
        assertEquals("1:05", formatQuickTime(65_000))
        assertEquals("59:59", formatQuickTime(3_599_000))
        assertEquals("1:00:00", formatQuickTime(3_600_000))
        assertEquals("2:03:04", formatQuickTime(7_384_000))
    }

    @Test
    fun brightnessMapsBetweenSystemScaleAndPercent() {
        assertEquals(0, brightnessPercent(0))
        assertEquals(4, brightnessPercent(11))
        assertEquals(50, brightnessPercent(128))
        assertEquals(76, brightnessPercent(193))
        assertEquals(100, brightnessPercent(255))
        assertEquals(0, brightnessPercent(-10))
        assertEquals(100, brightnessPercent(999))
        assertEquals(0, brightnessPercent(10, max = 0))
        assertEquals(1, brightnessWriteValue(0))
        assertEquals(255, brightnessWriteValue(300))
        assertEquals(42, brightnessWriteValue(42))
    }

    @Test
    fun calculatorFallbackMatchesPackageOrClassOnly() {
        assertTrue(calculatorCandidate("com.huawei.calculator", "com.huawei.calculator.Calculator"))
        assertTrue(calculatorCandidate("com.example.tools", "com.example.ToolsCalcActivity"))
        assertTrue(calculatorCandidate("com.android.calculator2", "com.android.calculator2.Calculator"))
        assertFalse(calculatorCandidate("com.android.settings", "com.android.settings.Settings"))
        assertFalse(calculatorCandidate("com.example.notes", "com.example.notes.Main"))
    }
}
