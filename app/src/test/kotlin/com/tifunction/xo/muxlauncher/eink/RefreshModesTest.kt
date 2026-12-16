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
}
