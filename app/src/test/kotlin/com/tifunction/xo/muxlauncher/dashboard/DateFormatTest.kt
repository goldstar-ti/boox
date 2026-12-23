package com.tifunction.xo.muxlauncher.dashboard

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class DateFormatTest {
    // Tuesday 22 December 2026, 09:05:07.
    private val at = LocalDateTime.of(2026, 12, 22, 9, 5, 7)

    @Test
    fun theCommonCodesWriteTheDateAsPythonDoes() {
        assertEquals("Tuesday 22 December 2026", strftime("%A %d %B %Y", at))
        assertEquals("Tue 22 Dec 26", strftime("%a %d %b %y", at))
        assertEquals("09:05:07 AM", strftime("%H:%M:%S %p", at))
        assertEquals("09", strftime("%I", at))
    }

    @Test
    fun aDashDropsTheLeadingZero() {
        assertEquals("9:05", strftime("%-H:%M", at))
        assertEquals("356", strftime("%-j", at))
        assertEquals("12/22", strftime("%-m/%-d", at))
    }

    @Test
    fun weeksAndDayNumbers() {
        assertEquals("Week 52 of 2026", strftime("Week %V of %G", at))
        assertEquals("2 2", strftime("%u %w", at))
        assertEquals("356", strftime("%j", at))
    }

    @Test
    fun percentAndUnknownCodesAreKept() {
        assertEquals("100% %Q", strftime("100%% %Q", at))
        assertEquals("ends %", strftime("ends %", at))
    }
}
