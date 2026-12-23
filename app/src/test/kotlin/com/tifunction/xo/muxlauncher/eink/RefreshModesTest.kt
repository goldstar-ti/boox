package com.tifunction.xo.muxlauncher.eink

import org.junit.Assert.assertEquals
import org.junit.Test

class RefreshModesTest {
    @Test
    fun nextStepsThroughTheModesAndGoesRound() {
        assertEquals("fast_quality", nextRefreshMode("normal"))
        assertEquals("fast", nextRefreshMode("regal"))
        assertEquals("normal", nextRefreshMode("fast_x"))
    }

    @Test
    fun anUnknownModeGivesTheFirst() {
        assertEquals("normal", nextRefreshMode(null))
        assertEquals("normal", nextRefreshMode("something_new"))
    }

    @Test
    fun lightPercentIsTheReverseOfLightIndex() {
        assertEquals(29, lightPercent(lightIndex(29, 255), 255))
        assertEquals(100, lightPercent(31, 31))
        assertEquals(0, lightPercent(5, 0))
    }

    @Test
    fun aPresetMatchesWithinTheMargin() {
        val presets = mapOf("bright" to (70 to 20), "soft" to (30 to 60))
        assertEquals("bright", matchingPreset(72, 18, presets, 3))
        assertEquals(null, matchingPreset(29, 13, presets, 3))
        assertEquals("soft", matchingPreset(30, null, presets, 3))
    }
}
