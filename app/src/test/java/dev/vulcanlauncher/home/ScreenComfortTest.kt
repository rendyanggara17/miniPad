package dev.vulcanlauncher.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenComfortTest {
    private fun combined(a: Pair<Float, Float>) = 1f - (1f - a.first) * (1f - a.second)

    @Test
    fun zeroLevelsProduceNoOverlay() {
        assertEquals(0f to 0f, safeWindowAlphas(0, 0))
    }

    @Test
    fun presetsStayWithinPlatformTouchCap() {
        val min = safeWindowAlphas(ScreenComfort.MIN_NITS_DIM, 0, 0.8f)
        assertEquals(0.7225f, min.first, 0.0001f)
        assertEquals(0f, min.second, 0.0001f)
        val ebook = safeWindowAlphas(ScreenComfort.MIN_NITS_DIM, ScreenComfort.EBOOK_WARMTH, 0.8f)
        assertTrue(ebook.first <= 0.8f)
        assertTrue(ebook.second <= 0.8f)
        assertTrue(combined(ebook) <= 0.8f + 0.0001f)
        val max = safeWindowAlphas(ScreenComfort.MAX_DIM_PERCENT, ScreenComfort.MAX_WARMTH_PERCENT, 0.8f)
        assertTrue(combined(max) <= 0.8f + 0.0001f)
        assertTrue(max.first > 0f && max.second > 0f)
    }

    @Test
    fun stricterCapScalesLayersDownWithoutExceedingTheCap() {
        val moderate = safeWindowAlphas(ScreenComfort.MAX_DIM_PERCENT, ScreenComfort.MAX_WARMTH_PERCENT, 0.75f)
        assertTrue(combined(moderate) <= 0.75f + 0.0001f)
        assertTrue(moderate.first > 0f && moderate.second > 0f)
        // Both layers are reduced while both stay positive.
        val loose = safeWindowAlphas(ScreenComfort.MAX_DIM_PERCENT, ScreenComfort.MAX_WARMTH_PERCENT, 0.8f)
        assertTrue(moderate.first < loose.first && moderate.second < loose.second)

        // A very strict cap that would push warmth below zero still never exceeds the combined cap.
        val strict = safeWindowAlphas(ScreenComfort.MAX_DIM_PERCENT, ScreenComfort.MAX_WARMTH_PERCENT, 0.5f)
        assertTrue(combined(strict) <= 0.5f + 0.0001f)
        assertTrue(strict.first > 0f)
        assertTrue(strict.second >= 0f)
    }

    @Test
    fun outOfRangeValuesClampToDocumentedMaximums() {
        val high = safeWindowAlphas(500, 500, 0.8f)
        val capped = safeWindowAlphas(ScreenComfort.MAX_DIM_PERCENT, ScreenComfort.MAX_WARMTH_PERCENT, 0.8f)
        assertEquals(capped, high)
        assertEquals(0f to 0f, safeWindowAlphas(-20, -5))
    }
}
