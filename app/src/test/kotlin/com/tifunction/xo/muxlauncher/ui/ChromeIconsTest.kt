package com.tifunction.xo.muxlauncher.ui

import com.tifunction.xo.muxlauncher.ui.icons.ChromeIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChromeIconsTest {

    @Test
    fun everyIconIsDrawnInEveryPhosphorWeight() {
        for ((weight, icons) in ChromeIcons.phosphor) {
            // "spark" was drawn for this launcher as strokes and has no Phosphor shape; ChromeIcon draws it as strokes in either set.
            assertEquals("Phosphor $weight", ChromeIcons.tabler.keys - ChromeIcons.strokeOnly, icons.keys)
        }
        assertEquals(setOf("regular", "bold", "fill"), ChromeIcons.phosphor.keys)
    }

    // The icons the indicators draw (23 Dec 2026), added through tools/match_icons.py.
    private val indicatorKeys = listOf(
        "alarm", "inbox", "charging", "current", "temperature", "voltage", "health", "cycles", "saver",
        "wifi1", "wifi2", "speed", "vpn", "metered", "datasaver", "airplane", "network", "btconnected",
        "dnd", "ringer", "ringeroff", "vibrate", "volume", "volumeoff", "headphones", "rotationlock",
        "timeout", "storage", "memory", "uptime", "location", "locationoff", "debug", "system", "bell",
        "clock", "keyboard",
    )

    @Test
    fun everyIndicatorIconExistsInTablerAndEveryPhosphorWeight() {
        for (key in indicatorKeys) {
            assertTrue("tabler $key", !ChromeIcons.tabler[key].isNullOrBlank())
            for ((weight, icons) in ChromeIcons.phosphor) {
                assertTrue("phosphor $weight $key", !icons[key].isNullOrBlank())
            }
        }
    }
}
