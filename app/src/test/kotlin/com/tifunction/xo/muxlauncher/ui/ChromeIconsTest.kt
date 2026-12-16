package com.tifunction.xo.muxlauncher.ui

import com.tifunction.xo.muxlauncher.ui.icons.ChromeIcons
import org.junit.Assert.assertEquals
import org.junit.Test

class ChromeIconsTest {

    @Test
    fun everyIconIsDrawnInEveryPhosphorWeight() {
        for ((weight, icons) in ChromeIcons.phosphor) {
            assertEquals("Phosphor $weight", ChromeIcons.tabler.keys, icons.keys)
        }
        assertEquals(setOf("regular", "bold", "fill"), ChromeIcons.phosphor.keys)
    }
}
