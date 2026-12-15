package com.tifunction.xo.muxlauncher.notes

import com.tifunction.xo.muxlauncher.settings.StampEntry
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotebookTest {

    private fun book(id: String, updated: Long, type: Int = NOTEBOOK_TYPE) =
        Notebook(id, null, id, type, 1, 0, updated, 1, 0)

    private val stamps = listOf(
        StampEntry("date", "Date", "yyyy-MM-dd"),
        StampEntry("datetime", "Date and time", "MM-dd HH:mm"),
    )

    @Test
    fun recentIsNewestFirstAndNotebooksOnly() {
        val rows = listOf(book("a", 10), book("b", 30), book("folder", 40, type = 2), book("c", 20))
        assertEquals(listOf("b", "c", "a"), recentFirst(rows).map { it.id })
    }

    @Test
    fun metaFollowsTheAgeOfTheChange() {
        val today = LocalDate.of(2026, 12, 16)
        assertEquals("meta_today", metaKey(today, today))
        assertEquals("meta_this_week", metaKey(today.minusDays(1), today))
        assertEquals("meta_this_week", metaKey(today.minusDays(6), today))
        assertEquals("meta_dated", metaKey(today.minusDays(7), today))
    }

    @Test
    fun stampsFillAPattern() {
        val now = LocalDateTime.of(2026, 12, 16, 8, 5)
        assertEquals("Quick 12-16 08:05", fillStamps("Quick {stamp_datetime}", now, stamps))
        assertEquals("Diary 2026-12-16", fillStamps("Diary {stamp_date}", now, stamps))
    }

    @Test
    fun aNameGivesBackItsDate() {
        assertEquals(LocalDate.of(2026, 12, 16), dateFromName("Diary 2026-12-16", "Diary {stamp_date}", stamps))
        assertNull(dateFromName("Diary notes", "Diary {stamp_date}", stamps))
        assertNull(dateFromName("Meeting 2026-12-16", "Diary {stamp_date}", stamps))
    }
}
