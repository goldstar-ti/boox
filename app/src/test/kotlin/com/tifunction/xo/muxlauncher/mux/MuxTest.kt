package com.tifunction.xo.muxlauncher.mux

import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.tasks.stackHeights
import com.tifunction.xo.muxlauncher.ui.tasks.tasksColumns
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MuxTest {

    @Test
    fun theExampleLocalFileParses() {
        val local = parseMuxLocal(File("../scripts/mux.local.example.yaml").readText())
        assertTrue(local.lists.containsKey("tasks"))
        assertEquals("", local.accessClientId)
        assertTrue(local.actions.close.contains("{id}"))
    }

    // A file from before ticking was built has no actions, and still parses: the boxes then do nothing.
    @Test
    fun aLocalFileWithoutActionsParses() {
        val local = parseMuxLocal(
            """
            url: "https://example.org/app"
            sign_in: { path: "/in", user_field: "u", password_field: "p", cookie: "c" }
            lists: { tasks: "/tasks" }
            """.trimIndent(),
        )
        assertEquals("", local.actions.close)
        assertEquals(emptyMap<String, String>(), local.actions.closeBody)
    }

    @Test
    fun actionsParseWithTheirBody() {
        val local = parseMuxLocal(
            """
            url: "https://example.org/app"
            sign_in: { path: "/in", user_field: "u", password_field: "p", cookie: "c" }
            lists: { tasks: "/tasks" }
            actions: { close: "/items/{id}/close", close_body: { resolution: "done" }, reopen: "/items/{id}/reopen" }
            """.trimIndent(),
        )
        assertEquals("/items/7/close", local.actions.close.replace("{id}", "7"))
        assertEquals("done", local.actions.closeBody["resolution"])
    }

    // Generic sample content: the shape of a list page, with a group heading and fields the launcher skips.
    @Test
    fun aListPageParses() {
        val json = """
            {"data": [
              {"id": 7, "kind": "task", "title": "Water the garden", "status": "to do", "due_on": "2026-12-16",
               "planned_on": null, "closed_at": null, "done_today": false, "progress": null, "checks": {"done": 1, "all": 2}},
              {"id": null, "title": "Group heading"},
              {"id": 8, "kind": "task", "title": "Post the letter", "status": "done", "closed_at": "2026-12-16T09:00:00+10:00", "done_today": true}
            ], "last_page": 1, "last_row": 3, "total": 3}
        """.trimIndent()
        val items = parseMuxPage(json)
        assertEquals(listOf(7L, 8L), items.map { it.id })
        assertEquals("2026-12-16", items[0].dueOn)
        assertTrue(items[1].doneToday)
    }

    @Test
    fun datesFillAPath() {
        assertEquals("/x?from=2026-12-17&to=2026-12-17", fillDates("/x?from={tomorrow}&to={tomorrow}", LocalDate.of(2026, 12, 16)))
        assertFalse(fillDates("/x?d={today}", LocalDate.of(2026, 12, 16)).contains("{"))
    }

    @Test
    fun stackedWidgetsFillTheirCellsExactly() {
        for (cells in 20..70) for (count in 1..3) {
            val used = stackHeights(cells, count).sumOf { 2 + 2 * it }
            assertTrue("$cells cells, $count widgets", used <= cells && cells - used < 2)
        }
    }

    @Test
    fun tasksColumnsFit() {
        for (area in listOf(ScreenArea(false, 2, 56, 8, 75), ScreenArea(true, 2, 76, 8, 55))) {
            val columns = tasksColumns(area)
            columns.zipWithNext().forEach { (a, b) -> assertTrue(a.column + a.width < b.column) }
            assertEquals(area.lastColumn, columns.last().column + columns.last().width - 1)
        }
    }

    private val areas = listOf(ScreenArea(false, 2, 56, 8, 75), ScreenArea(true, 2, 76, 8, 55))

    @Test
    fun todayFitsItsArea() {
        for (area in areas) {
            val layout = com.tifunction.xo.muxlauncher.ui.today.TodayLayout(area)
            for (slot in layout.columns.flatten()) {
                assertTrue(slot.key, slot.column >= area.firstColumn && slot.column + slot.width - 1 <= area.lastColumn)
                assertTrue(slot.key, slot.column + slot.width - 1 != layout.ruleColumn && slot.column != layout.ruleColumn)
            }
        }
    }

    @Test
    fun diaryFitsItsArea() {
        for (area in areas) {
            val layout = com.tifunction.xo.muxlauncher.ui.diary.DiaryLayout(area)
            assertTrue(layout.pageColumn + layout.pageWidth - 1 < layout.ruleColumn)
            assertTrue(layout.entriesColumn + layout.entriesWidth - 1 < layout.ruleColumn)
            assertTrue(layout.entriesRow + layout.entriesCells - 1 <= area.lastRow)
            assertTrue(layout.pageCells >= 20)
            assertEquals(7, layout.daysPerColumn.sum())
        }
    }
}
