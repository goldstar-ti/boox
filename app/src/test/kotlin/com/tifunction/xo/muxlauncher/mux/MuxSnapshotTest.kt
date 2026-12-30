package com.tifunction.xo.muxlauncher.mux

import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MuxSnapshotTest {

    // Generic sample content in the shape Mux's API document gives, with fields the launcher skips.
    private val json = """
        {"api": 1, "plugin": "9.9.9", "now": "2026-12-23T09:00:00+08:00", "today": "2026-12-23",
         "day": {"day": "2026-12-23", "now": "2026-12-23T09:00:00+08:00", "ended": false, "free_minutes": 90,
                 "timed": [{"source": "item", "id": "7", "title": "Water the garden", "start": "2026-12-23T09:30:00+08:00", "state": "todo"}], "any": []},
         "coming": {"days": [{"day": "2026-12-24", "entries": [{"source": "item", "id": "8", "title": "Post the letter"}]}]},
         "counts": {"inbox": 3}, "picks": {"items": []},
         "views": {"tasks": {"label": "Tasks", "total": 340, "items": [
            {"id": 7, "kind": "task", "title": "Water the garden", "status": "to do", "priority": null, "due_on": "2026-12-23",
             "due_time": null, "planned_on": null, "closed_at": null, "waiting_on": null, "chase_on": null, "sleep_until": null,
             "est_minutes": 10, "contexts": ["home"], "done_today": false}]}},
         "dated": {"overdue": {"items": [], "total": 0}},
         "unknown": ["no_such_list"]}
    """.trimIndent()

    @Test
    fun theSnapshotParses() {
        val snapshot = parseMuxSnapshot(json)
        assertEquals(MUX_API_VERSION, snapshot.api)
        assertEquals(setOf("tasks", "overdue"), snapshot.lists.keys)
        assertEquals("2026-12-23", snapshot.lists.getValue("tasks").single().dueOn)
        assertEquals(340, snapshot.views.getValue("tasks").total)
        assertEquals("Water the garden", snapshot.day!!.timed.single().title)
        assertEquals(1, snapshot.coming!!.on(LocalDate.of(2026, 12, 24)).size)
        assertEquals(listOf("no_such_list"), snapshot.unknown)
    }

    @Test
    fun anotherVersionIsSeen() {
        assertEquals(1, parseMuxAbout("""{"api": 1, "plugin": "9.9.9"}""").api)
        assertFalse(parseMuxAbout("""{"api": 2}""").api == MUX_API_VERSION)
        assertFalse(parseMuxAbout("{}").api == MUX_API_VERSION)
    }

    @Test
    fun theExampleFileNamesTheSnapshot() {
        val local = parseMuxLocal(File("../scripts/mux.local.example.yaml").readText())
        assertEquals("", local.token)
        assertTrue(local.api.act.contains("{id}") && local.api.act.contains("{action}"))
        val path = snapshotPath(local.api)
        assertTrue(path.endsWith("?views=tasks,projects,duties,someday&dated=overdue,due_today,picked,week,unscheduled,tomorrow&size=200"))
        // Waiting is fetched from its own path until the snapshot says since when an item has waited.
        assertFalse("waiting" in local.api.listKeys)
    }

    // A file from before the API was used has no api block: every list keeps its own path.
    @Test
    fun aFileWithoutTheApiHasNoSnapshotLists() {
        val local = parseMuxLocal(
            """
            url: "https://example.org/app"
            sign_in: { path: "/in", user_field: "u", password_field: "p", cookie: "c" }
            lists: { tasks: "/tasks" }
            """.trimIndent(),
        )
        assertEquals("", local.api.snapshot)
        assertTrue(local.api.listKeys.isEmpty())
    }
}
