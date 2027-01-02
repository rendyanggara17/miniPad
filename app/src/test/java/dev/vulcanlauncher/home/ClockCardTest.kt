package dev.vulcanlauncher.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Layout rules of the MiniPad Glass clock card. */
class ClockCardTest {
    @Test
    fun glassClockDefaultIsLargeAndDateOnlyOptsOut() {
        assertTrue(glassClockBig("style"))
        assertTrue(glassClockBig("clock"))
        assertFalse(glassClockBig("date"))
    }

    @Test
    fun clockCardCollapsesToHorizontalRowWhenShort() {
        assertTrue(clockCardCompact(71f))
        assertTrue(clockCardCompact(96f))
        assertTrue(clockCardCompact(CLOCK_CARD_COMPACT_DP - 0.1f))
        assertFalse(clockCardCompact(CLOCK_CARD_COMPACT_DP))
        assertEquals(false, clockCardCompact(143f))
    }
}
