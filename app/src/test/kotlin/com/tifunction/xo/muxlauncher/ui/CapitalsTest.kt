package com.tifunction.xo.muxlauncher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class CapitalsTest {
    @Test
    fun theNameMuxKeepsItsOwnLetters() {
        assertEquals("μx", inCapitals("μx"))
        assertEquals("SYNC WITH μx NOW", inCapitals("Sync with μx now"))
        assertEquals("NEW TASK", inCapitals("New task"))
        assertEquals("", inCapitals(""))
    }
}
