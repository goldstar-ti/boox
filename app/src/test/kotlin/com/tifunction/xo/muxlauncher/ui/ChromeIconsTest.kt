package com.tifunction.xo.muxlauncher.ui

import com.tifunction.xo.muxlauncher.ui.icons.ChromeIcons
import org.junit.Assert.assertEquals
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
}
