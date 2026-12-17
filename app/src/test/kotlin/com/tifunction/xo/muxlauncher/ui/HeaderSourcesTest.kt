package com.tifunction.xo.muxlauncher.ui

import com.tifunction.xo.muxlauncher.calendar.Event
import com.tifunction.xo.muxlauncher.mux.DayEntry
import com.tifunction.xo.muxlauncher.mux.MuxItem
import com.tifunction.xo.muxlauncher.ui.home.TaskCounts
import com.tifunction.xo.muxlauncher.ui.home.nextUp
import com.tifunction.xo.muxlauncher.ui.home.taskCounts
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HeaderSourcesTest {

    private val now = LocalDateTime.of(2026, 12, 16, 10, 0)

    private fun event(title: String, hour: Int, allDay: Boolean = false, day: Int = 16) =
        Event(title, LocalDateTime.of(2026, 12, day, hour, 0), LocalDateTime.of(2026, 12, day, hour + 1, 0), allDay)

    // A Mux entry at [hour] today, written with the tablet's own offset so the test passes in any zone.
    private fun entry(title: String, hour: Int?, state: String = "todo", source: String = "tasks"): DayEntry {
        val start = hour?.let {
            LocalDateTime.of(2026, 12, 16, it, 30).atZone(ZoneId.systemDefault()).toOffsetDateTime().toString()
        }
        return DayEntry(source = source, id = title, title = title, start = start, state = state)
    }

    @Test
    fun nextIsTheFirstTimedThingFromNowOn() {
        val events = listOf(event("Earlier", 8), event("All day", 0, allDay = true), event("Lunch", 12), event("Tomorrow", 9, day = 17))
        val entries = listOf(entry("Call", 11), entry("No time", null))
        val next = nextUp(events, entries, now)!!
        assertEquals("Call", next.title)
        assertEquals(LocalDateTime.of(2026, 12, 16, 11, 30), next.start)
    }

    @Test
    fun doneAndMissedEntriesAreNotNext() {
        val entries = listOf(entry("Done", 11, state = "done"), entry("Missed", 11, state = "missed"))
        assertEquals("Lunch", nextUp(listOf(event("Lunch", 12)), entries, now)!!.title)
        assertNull(nextUp(emptyList(), entries, now))
    }

    @Test
    fun tasksFromTheDayCountOnlyTasks() {
        val entries = listOf(
            entry("a", 9, state = "done"),
            entry("b", null, state = "missed"),
            entry("c", null),
            entry("Dentist", 10, source = "appointments"),
        )
        assertEquals(TaskCounts(open = 2, done = 1), taskCounts(entries))
    }

    @Test
    fun tasksFromTheListsCountEachTaskOnce() {
        val picked = listOf(MuxItem(id = 1, title = "a"), MuxItem(id = 2, title = "b", doneToday = true))
        val due = listOf(MuxItem(id = 1, title = "a"), MuxItem(id = 3, title = "c", closedAt = "2026-12-16T08:00:00Z"))
        assertEquals(TaskCounts(open = 1, done = 2), taskCounts(picked, due))
    }
}
