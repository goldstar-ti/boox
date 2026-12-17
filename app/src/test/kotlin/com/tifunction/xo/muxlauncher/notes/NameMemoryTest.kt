package com.tifunction.xo.muxlauncher.notes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NameMemoryTest {

    private val meeting = NamePicks("Work", "Planning", "Meeting", "date")
    private val notes = NamePicks(area = "Study", kind = "Notes")

    @Test
    fun theNewestNameComesFirstOnce() {
        val recent = rememberPicks(listOf(notes, meeting), meeting, keep = 8)
        assertEquals(listOf(meeting, notes), recent)
        assertEquals(listOf(notes), rememberPicks(listOf(meeting), notes, keep = 1))
    }

    @Test
    fun picksSurviveTheRoundTripWithUnpickedLevels() {
        assertEquals(notes, decodePicks(encodePicks(notes)))
        assertEquals(meeting, decodePicks(encodePicks(meeting)))
        assertNull(decodePicks("not a line"))
    }

    @Test
    fun anAddedEntryTheListHasIsLeftOut() {
        assertEquals(listOf("Work", "Study", "Garden"), withAdded(listOf("Work", "Study"), listOf("study", "Garden", "garden")))
    }
}
