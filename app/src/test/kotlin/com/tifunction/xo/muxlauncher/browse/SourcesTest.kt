package com.tifunction.xo.muxlauncher.browse

import com.tifunction.xo.muxlauncher.apps.AppEntry
import com.tifunction.xo.muxlauncher.apps.AppGroup
import com.tifunction.xo.muxlauncher.apps.AppUse
import com.tifunction.xo.muxlauncher.mux.MuxItem
import com.tifunction.xo.muxlauncher.notes.Notebook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class SourcesTest {

    private fun row(id: String, title: String, parent: String? = null, type: Int = 1, status: Int = 1, favorite: Int = 0) =
        Notebook(id, parent, title, type, 1, 0L, 1_000L, status, favorite)

    @Test
    fun notebooksTakeAreaAndTopicFromTheirFoldersOrTheirName() {
        val rows = listOf(
            row("f1", "Study", type = 0),
            row("f2", "Kotlin course", parent = "f1", type = 0),
            row("n1", "Meeting 2026-12-01", parent = "f2", favorite = 1),
            row("n2", "Home / Garden / Plan 2026-12-02"),
            row("n3", "Scratch"),
            row("n4", "Deleted", status = 0),
        )
        val items = notebookItems(rows, " / ", listOf("area", "topic")).associateBy { it.id }
        assertEquals(setOf("notebook:n1", "notebook:n2", "notebook:n3"), items.keys)
        val n1 = items.getValue("notebook:n1")
        assertEquals(listOf("Study / Kotlin course"), n1.fields[FACET_FOLDER])
        assertEquals(listOf("Study"), n1.fields[FACET_AREA])
        assertEquals(listOf("Kotlin course"), n1.fields[FACET_TOPIC])
        assertEquals(listOf(YES), n1.fields[FACET_PINNED])
        assertEquals(listOf("Home"), items.getValue("notebook:n2").fields[FACET_AREA])
        assertEquals(listOf("Garden"), items.getValue("notebook:n2").fields[FACET_TOPIC])
        assertNull(items.getValue("notebook:n3").fields[FACET_AREA])
    }

    @Test
    fun anAppInTwoGroupsIsListedOnceWithItsLastUse() {
        val reader = AppEntry("Reader", "a.reader", "a.reader.Main")
        val groups = listOf(
            AppGroup("boox", "Boox", listOf(reader), 1, 1),
            AppGroup("apps", "Apps", listOf(reader, AppEntry("Keyboard", "", action = "settings.KEYBOARD")), 1, 1),
        )
        val items = appItems(groups, listOf("a.reader"), mapOf("a.reader/a.reader.Main" to AppUse(3, 5_000L)))
        assertEquals(listOf("Reader", "Keyboard"), items.map { it.title })
        assertEquals(listOf("Boox"), items[0].fields[FACET_APP_GROUP])
        assertEquals(5_000L, items[0].changedAt)
        assertEquals(listOf(YES), items[0].fields[FACET_PINNED])
        assertEquals("setting", items[1].kind)
    }

    @Test
    fun aMuxItemOnTwoListsIsOneItemWithBothListsAndAFutureDueDayIsComing() {
        val zone = ZoneOffset.UTC
        val task = MuxItem(id = 7, kind = "task", title = "Post the form", status = "open", dueOn = "2026-12-30")
        val items = muxItems(mapOf("tasks" to listOf(task), "week" to listOf(task, MuxItem(title = "Heading"))), zone)
        assertEquals(1, items.size)
        assertEquals(listOf("tasks", "week"), items[0].fields[FACET_MUX_LIST])
        assertEquals("coming", whenGroup(items[0].changedAt, LocalDate.of(2026, 12, 24), zone))
    }

    @Test
    fun diaryPagesAreTitledByTheirDate() {
        val items = diaryItems(setOf(LocalDate.of(2026, 12, 17)), ZoneOffset.UTC) { "Diary $it" }
        assertEquals("Diary 2026-12-17", items.single().title)
        assertEquals(Open.DiaryDay("2026-12-17"), items.single().open)
    }
}
