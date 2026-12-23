package com.tifunction.xo.muxlauncher.ui

import com.tifunction.xo.muxlauncher.ui.status.clockShown
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ClockTest {

    private val now = LocalDateTime.of(2026, 12, 16, 9, 48, 31)

    @Test
    fun everyMinuteShowsTheMinute() {
        assertEquals(LocalDateTime.of(2026, 12, 16, 9, 48), clockShown(now, "minute"))
    }

    @Test
    fun everyFiveMinutesShowsTheFifthMinuteBefore() {
        assertEquals(LocalDateTime.of(2026, 12, 16, 9, 45), clockShown(now, "five_minutes"))
        assertEquals(LocalDateTime.of(2026, 12, 16, 9, 50), clockShown(now.withMinute(50), "five_minutes"))
    }
}
