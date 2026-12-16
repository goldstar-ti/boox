package com.tifunction.xo.muxlauncher.mux

import com.tifunction.xo.muxlauncher.calendar.Event
import com.tifunction.xo.muxlauncher.ui.widgets.DayWords
import com.tifunction.xo.muxlauncher.ui.widgets.comingRows
import com.tifunction.xo.muxlauncher.ui.widgets.muxDayRows
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Generic sample content in the shape Mux's Today module sends, with fields the launcher skips.
class MuxTodayTest {
    private val perth = ZoneId.of("Australia/Perth")
    private val words = DayWords(allDay = "All day", done = "Done", missed = "Missed")

    private val dayJson = """
        {"day": "2026-12-16", "now": "2026-12-16T10:00:00+08:00", "ended": false, "ended_by": "", "can_reopen": false,
         "timed": [
           {"source": "tasks", "id": "7", "title": "Call the plumber", "start": "2026-12-16T09:00:00+08:00",
            "end": "2026-12-16T09:30:00+08:00", "all_day": false, "state": "missed", "icon": "check-square",
            "url": "/x", "actions": ["done", "open"], "lead": null},
           {"source": "appointments", "id": "a1", "title": "Dentist", "start": "2026-12-16T10:00:00+08:00",
            "end": "2026-12-16T11:00:00+08:00", "all_day": false, "state": "now", "icon": "calendar-check",
            "url": "/x", "actions": [], "lead": null}
         ],
         "any": [
           {"source": "duties", "id": "9", "title": "Water the garden", "start": null, "end": null, "all_day": true,
            "state": "todo", "icon": "repeat", "url": "/x", "actions": ["done", "open"], "lead": null},
           {"source": "tasks", "id": "8", "title": "Post the letter", "start": null, "end": null, "all_day": false,
            "state": "done", "icon": "check-square", "url": "/x", "actions": ["done", "open"], "lead": null}
         ],
         "winddown": "21:30", "free_minutes": 0, "not_now_minutes": 15, "tomorrow_first": null}
    """.trimIndent()

    @Test
    fun aDayParses() {
        val day = parseMuxDay(dayJson)
        assertEquals(LocalDate.of(2026, 12, 16), day.date)
        assertEquals(listOf("Call the plumber", "Dentist", "Water the garden", "Post the letter"), day.entries.map { it.title })
        assertEquals(LocalDateTime.of(2026, 12, 16, 9, 0), day.timed[0].startAt(perth))
        assertNull(day.anyTime[0].startAt(perth))
    }

    @Test
    fun comingDaysParse() {
        val coming = parseMuxComing(
            """{"days": [{"day": "2026-12-17", "entries": [{"source": "tasks", "id": "3", "title": "Pay the rates",
               "start": null, "end": null, "all_day": true, "state": "todo", "icon": "x", "url": "/x", "actions": [], "lead": null}]}]}""",
        )
        assertEquals(listOf("Pay the rates"), coming.on(LocalDate.of(2026, 12, 17)).map { it.title })
        assertTrue(coming.on(LocalDate.of(2026, 12, 18)).isEmpty())
    }

    @Test
    fun theDayMixesTheCalendarAndMuxInTimeOrder() {
        val day = parseMuxDay(dayJson)
        val date = LocalDate.of(2026, 12, 16)
        // Times on the tablet's clock, as the Day widget reads them.
        val entries = day.entries.map { e -> e.copy(start = e.startAt(perth)?.atZone(ZoneId.systemDefault())?.toOffsetDateTime()?.toString()) }
        val events = listOf(
            Event("School holidays", date.atStartOfDay(), date.plusDays(1).atStartOfDay(), allDay = true),
            Event("Coffee", date.atTime(9, 15), date.atTime(9, 45), allDay = false),
            // The same appointment Mux has: shown once.
            Event("dentist", date.atTime(10, 0), date.atTime(11, 0), allDay = false),
        )
        val rows = muxDayRows(date, events, entries, date.atTime(10, 15), words)
        assertEquals(
            listOf("School holidays", "Call the plumber", "Coffee", "Dentist", "Water the garden", "Post the letter"),
            rows.map { it.title },
        )
        assertEquals(listOf("All day", "Missed", "", "", "", "Done"), rows.map { it.note })
        assertEquals(listOf("", "09:00", "09:15", "10:00", "", ""), rows.map { it.time })
        assertTrue(rows[3].inverted)
    }

    @Test
    fun comingRowsSayTheDayAndTime() {
        val start = LocalDateTime.of(2026, 12, 18, 9, 30).atZone(ZoneId.systemDefault()).toOffsetDateTime().toString()
        val coming = MuxComing(
            listOf(
                ComingDay("2026-12-17", listOf(DayEntry(title = "Pay the rates", allDay = true))),
                ComingDay("2026-12-18", listOf(DayEntry(title = "Haircut", start = start))),
            ),
        )
        val rows = comingRows(coming) { date, time -> "${date.dayOfMonth} $time".trim() }
        assertEquals(listOf("17", "18 09:30"), rows.map { it.note })
    }

    @Test
    fun aLocalFileWithTodayRoutesParses() {
        val local = parseMuxLocal(
            """
            url: "https://example.org/app"
            sign_in: { path: "/in", user_field: "u", password_field: "p", cookie: "c" }
            lists: {}
            today:
              day: "/today/day.json"
              coming: "/today/coming.json"
            """.trimIndent(),
        )
        assertEquals("/today/day.json", local.today.day)
        assertEquals("/today/coming.json", local.today.coming)
    }
}
