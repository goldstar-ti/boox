package com.tifunction.xo.muxlauncher.notes

import com.tifunction.xo.muxlauncher.settings.StampEntry
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotebookTest {

    private fun book(id: String, updated: Long, type: Int = NOTEBOOK_TYPE, parent: String? = null, status: Int = STATUS_IN_USE, favorite: Int = 0) =
        Notebook(id, parent, id, type, 1, 0, updated, status, favorite)

    private val stamps = listOf(
        StampEntry("date", "Date", "yyyy-MM-dd"),
        StampEntry("datetime", "Date and time", "MM-dd HH:mm"),
    )

    @Test
    fun recentIsNewestFirstAndNotebooksOnly() {
        val rows = listOf(book("a", 10), book("b", 30), book("folder", 40, type = FOLDER_TYPE), book("c", 20), book("binned", 50, status = 0))
        assertEquals(listOf("b", "c", "a"), recentFirst(rows).map { it.id })
    }

    @Test
    fun favouritesAreTheMarkedNotebooks() {
        val rows = listOf(book("a", 10, favorite = 1), book("b", 30), book("c", 20, favorite = 1, parent = "f"))
        assertEquals(listOf("c", "a"), favourites(rows).map { it.id })
    }

    @Test
    fun aFolderListsItsFoldersByNameThenItsNotebooks() {
        val rows = listOf(
            book("Zed", 1, type = FOLDER_TYPE), book("alpha", 2, type = FOLDER_TYPE),
            book("old", 3), book("new", 9), book("inside", 5, parent = "alpha"),
        )
        assertEquals(listOf("alpha", "Zed", "new", "old"), folderContents(rows, null).map { it.id })
        assertEquals(listOf("inside"), folderContents(rows, "alpha").map { it.id })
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

    @Test
    fun diaryPagesAreFoundByName() {
        val rows = listOf(
            Notebook("a", null, "Diary 2026-12-16", NOTEBOOK_TYPE, 3, 0, 20, STATUS_IN_USE, 0),
            Notebook("b", null, "Diary 2026-12-14", NOTEBOOK_TYPE, 1, 0, 30, STATUS_IN_USE, 0),
            Notebook("c", null, "Diary 2026-12-16", NOTEBOOK_TYPE, 1, 0, 10, STATUS_IN_USE, 0),
            Notebook("d", null, "Meeting notes", NOTEBOOK_TYPE, 1, 0, 40, STATUS_IN_USE, 0),
            Notebook("e", null, "Diary 2026-12-15", NOTEBOOK_TYPE, 1, 0, 50, 0, 0),
        )
        val pages = diaryPages(rows, "Diary {stamp_date}", stamps)
        assertEquals(listOf("a", "b"), pages.map { it.notebook.id })
        assertEquals(LocalDate.of(2026, 12, 16), pages.first().date)
    }

    @Test
    fun aFolderIsFoundByName() {
        val rows = listOf(book("f1", 1, type = FOLDER_TYPE).copy(title = "Diary"), book("n", 2))
        assertEquals("f1", folderNamed(rows, "Diary"))
        assertNull(folderNamed(rows, ""))
        assertNull(folderNamed(rows, "Missing"))
    }
}
