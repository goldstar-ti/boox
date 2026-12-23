package com.tifunction.xo.muxlauncher.mux

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NewTaskTest {
    // A Monday.
    private val today = LocalDate.of(2026, 12, 21)

    @Test
    fun dueChoicesNameTheirDays() {
        assertNull(dueDate("none", today))
        assertEquals(today, dueDate("today", today))
        assertEquals(LocalDate.of(2026, 12, 22), dueDate("tomorrow", today))
        // Next week from a Monday is the Monday after, never today.
        assertEquals(LocalDate.of(2026, 12, 28), dueDate("next_week", today))
        assertEquals(LocalDate.of(2026, 12, 28), dueDate("next_week", LocalDate.of(2026, 12, 27)))
    }

    @Test
    fun aTaskSendsItsTitleDatesAndTheFixedFields() {
        assertEquals(
            mapOf("kind" to "task", "title" to "Ring the plumber", "due_on" to "2026-12-22", "planned_on" to "2026-12-21"),
            newTaskFields("  Ring the plumber ", LocalDate.of(2026, 12, 22), pick = true, today = today, body = mapOf("kind" to "task")),
        )
        assertEquals(mapOf("title" to "Read"), newTaskFields("Read", null, pick = false, today = today, body = emptyMap()))
    }

    @Test
    fun muxsReasonIsReadFromItsErrorAnswer() {
        assertEquals("Title is required", muxDetail("HTTP 400 from /items: {\"detail\": \"Title is required\", \"field\": \"title\"}"))
        assertEquals("", muxDetail("HTTP 500 from /items: Internal Server Error"))
    }

    @Test
    fun theNewRoutesAreOptionalInMuxLocal() {
        val local = parseMuxLocal(
            """
            url: "https://example.invalid"
            sign_in: { path: "/in", user_field: "u", password_field: "p", cookie: "c" }
            lists: {}
            actions: { create: "/items", create_body: { kind: "task" }, capture: "/capture" }
            """.trimIndent(),
        )
        assertEquals("/items", local.actions.create)
        assertEquals(mapOf("kind" to "task"), local.actions.createBody)
        assertEquals("/capture", local.actions.capture)
        assertEquals("", parseMuxLocal("url: \"x\"\nsign_in: { path: \"/in\", user_field: \"u\", password_field: \"p\", cookie: \"c\" }\nlists: {}").actions.create)
    }
}
