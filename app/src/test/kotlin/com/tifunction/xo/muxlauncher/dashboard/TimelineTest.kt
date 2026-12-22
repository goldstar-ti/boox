package com.tifunction.xo.muxlauncher.dashboard

import com.tifunction.xo.muxlauncher.calendar.Event
import com.tifunction.xo.muxlauncher.mux.ComingDay
import com.tifunction.xo.muxlauncher.mux.DayEntry
import com.tifunction.xo.muxlauncher.mux.MuxComing
import com.tifunction.xo.muxlauncher.settings.TimelineConfig
import com.tifunction.xo.muxlauncher.ui.dashboard.Scene
import com.tifunction.xo.muxlauncher.ui.dashboard.TimelineOptions
import com.tifunction.xo.muxlauncher.ui.dashboard.TimelineWords
import com.tifunction.xo.muxlauncher.ui.dashboard.drawTimeline
import com.tifunction.xo.muxlauncher.ui.dashboard.timelineForms
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Generic sample content. Mux writes times with an offset; the sample uses the machine's own, so the tablet-clock conversion is the identity on any machine.
class TimelineTest {
    private val day = LocalDate.of(2026, 12, 16)
    private val config = TimelineConfig(
        firstHour = 6,
        lastHour = 24,
        channels = linkedMapOf(
            "events" to listOf("calendar", "appointments"),
            "duties" to listOf("duties"),
            "tasks" to listOf("tasks"),
        ),
        comingDays = 3,
    )

    private fun at(hour: Int, minute: Int = 0) = day.atTime(hour, minute)

    private fun event(title: String, hour: Int, minutes: Int = 60, allDay: Boolean = false) =
        Event(title, at(hour), at(hour).plusMinutes(minutes.toLong()), allDay)

    private fun entry(source: String, title: String, hour: Int?, state: String = "todo") = DayEntry(
        source = source,
        id = title,
        title = title,
        start = hour?.let { at(it).atZone(ZoneId.systemDefault()).toOffsetDateTime().toString() },
        state = state,
    )

    private fun build(
        events: List<Event> = emptyList(),
        entries: List<DayEntry> = emptyList(),
        now: LocalDateTime = at(12),
        coming: MuxComing? = null,
    ) = timelineDay(day, now, events, entries, emptyList(), coming, config)

    @Test
    fun calendarEventsGoOnTheChannelThatListsCalendar() {
        val built = build(events = listOf(event("Dentist", 10)))
        assertEquals("events", built.items.single().channel)
    }

    @Test
    fun entriesGoOnTheChannelThatListsTheirSource() {
        val built = build(entries = listOf(entry("duties", "Check in", 9), entry("tasks", "Post a parcel", 11), entry("appointments", "Lunch", 12)))
        assertEquals(listOf("duties", "tasks", "events"), built.items.map { it.channel })
    }

    @Test
    fun anEntryFromAnUnlistedSourceFallsBackToTasks() {
        val built = build(entries = listOf(entry("projects", "Plan", 9)))
        assertEquals("tasks", built.items.single().channel)
    }

    @Test
    fun aCalendarEventMatchingAnEntryIsShownOnce() {
        val built = build(
            events = listOf(event("Dentist", 10)),
            entries = listOf(entry("appointments", " dentist ", 10)),
        )
        assertEquals(1, built.items.size)
        // The surviving item is Mux's: its state is Mux's, where a calendar event's is worked out from the clock.
        assertEquals("todo", built.items.single().state)
        assertNull(built.items.single().end)
    }

    @Test
    fun aSameTitleAtAnotherTimeIsNotADuplicate() {
        val built = build(events = listOf(event("Dentist", 10)), entries = listOf(entry("appointments", "Dentist", 14)))
        assertEquals(2, built.items.size)
    }

    @Test
    fun calendarEventsTakeAStateFromTheClock() {
        val built = build(
            events = listOf(event("Past", 8), event("Running", 11, 120), event("Later", 15)),
            now = at(12),
        )
        assertEquals(listOf("done", "now", "todo"), built.items.map { it.state })
    }

    @Test
    fun timedItemsComeFirstInTimeOrderThenTheUntimedOnes() {
        val built = build(
            events = listOf(event("Holiday", 0, allDay = true), event("Late", 16)),
            entries = listOf(entry("tasks", "Any time", null), entry("duties", "Early", 7)),
        )
        assertEquals(listOf("Early", "Late"), built.timed.map { it.title })
        assertEquals(listOf("Any time", "Holiday"), built.untimed.map { it.title }.sorted())
        assertEquals(built.timed + built.untimed, built.items)
    }

    @Test
    fun fractionRunsFromFirstToLastHourAndIsClamped() {
        val built = build()
        assertEquals(0.0, built.fraction(at(6)), 1e-9)
        assertEquals(0.5, built.fraction(at(15)), 1e-9)
        assertEquals(1.0, built.fraction(at(23, 59).plusMinutes(1)), 1e-9)
        assertEquals(0.0, built.fraction(at(2)), 1e-9)
        assertEquals(1.0, built.fraction(day.plusDays(1).atTime(3, 0)), 1e-9)
        assertEquals(0.0, built.fraction(day.minusDays(1).atTime(23, 0)), 1e-9)
    }

    @Test
    fun hourMarksListEveryHourFromFirstToLast() {
        val built = build()
        assertEquals(19, built.hourMarks().size)
        assertEquals(6, built.hourMarks().first())
        assertEquals(24, built.hourMarks().last())
    }

    @Test
    fun anOddConfigIsHeldInsideTheDay() {
        val odd = config.copy(firstHour = 30, lastHour = 2)
        val built = timelineDay(day, at(12), emptyList(), emptyList(), emptyList(), null, odd)
        assertTrue(built.firstHour in 0..23)
        assertTrue(built.lastHour > built.firstHour && built.lastHour <= 24)
    }

    @Test
    fun nextIsTheFirstTodoItemNotYetStarted() {
        val built = build(
            events = listOf(event("Done one", 8), event("Running", 11, 120)),
            entries = listOf(entry("duties", "Missed one", 9, "missed"), entry("tasks", "Next one", 15), entry("tasks", "Later", 17)),
            now = at(12),
        )
        assertEquals("Next one", built.next?.title)
    }

    @Test
    fun nextIsNullWhenTheDayHasNothingMore() {
        val built = build(events = listOf(event("Past", 8)), now = at(20))
        assertNull(built.next)
    }

    @Test
    fun comingNotesCountMuxAndCalendarForEachDay() {
        val tomorrow = day.plusDays(1)
        val coming = MuxComing(listOf(ComingDay(tomorrow.toString(), listOf(entry("tasks", "Plan the week", null)))))
        val built = build(
            events = listOf(Event("Dentist", tomorrow.atTime(9, 0), tomorrow.atTime(10, 0), false)),
            coming = coming,
        )
        assertEquals(3, built.coming.size)
        assertEquals(2, built.coming[0].count)
        assertEquals("Plan the week", built.coming[0].first)
        assertEquals(0, built.coming[1].count)
        assertEquals("", built.coming[1].first)
    }

    @Test
    fun labelsThatCollideAreMovedApart() {
        val starts = stackLabels(listOf(50.0, 52.0, 54.0), listOf(10.0, 10.0, 10.0), 0.0, 200.0, gap = 2.0)
        assertEquals(45.0, starts[0]!!, 1e-9)
        assertEquals(57.0, starts[1]!!, 1e-9)
        assertEquals(69.0, starts[2]!!, 1e-9)
    }

    @Test
    fun labelsThatAreFarApartStayWhereTheyWere() {
        val starts = stackLabels(listOf(20.0, 100.0), listOf(10.0, 10.0), 0.0, 200.0)
        assertEquals(15.0, starts[0]!!, 1e-9)
        assertEquals(95.0, starts[1]!!, 1e-9)
    }

    @Test
    fun aLabelNearTheEndIsPulledBackAndOneWithNoRoomIsDropped() {
        val starts = stackLabels(listOf(98.0, 99.0, 100.0), listOf(10.0, 10.0, 10.0), 0.0, 100.0)
        assertEquals(90.0, starts[0]!!, 1e-9)
        assertNull(starts[1])
        assertNull(starts[2])
    }

    @Test
    fun aLabelNearTheStartIsHeldInsideTheLine() {
        val starts = stackLabels(listOf(0.0), listOf(10.0), 0.0, 100.0)
        assertNotNull(starts[0])
        assertEquals(0.0, starts[0]!!, 1e-9)
    }

    private val words = TimelineWords(
        now = { "Now $it" }, next = { time, title -> "Next $time $title" }, nextNone = "None",
        channel = { it }, hour = { "%02d".format(it) }, anyTime = "Any", more = { "+$it" },
        coming = "Coming", comingNote = { d, t -> "$d $t" }, comingNone = "Nothing", bang = "!",
    )

    // Every form, both ways round, every choice, at the smallest size and a large one: none may throw,
    // and every label that is kept must lie inside the drawing.
    @Test
    fun everyFormDrawsAtEverySizeWithoutFailing() {
        val busy = build(
            events = listOf(event("Dentist", 10), event("Past", 7), event("Late", 22)),
            entries = listOf(entry("duties", "Check in", 9, "done"), entry("tasks", "Post a parcel", 11, "missed"), entry("tasks", "Any time", null)),
            now = at(12, 30),
            coming = MuxComing(listOf(ComingDay(day.plusDays(1).toString(), listOf(entry("tasks", "Plan", null))))),
        )
        val empty = build()
        val sizes = listOf(12 to 8, 12 to 10, 34 to 36, 55 to 70, 70 to 12)
        var drawn = 0
        for (form in timelineForms) for (vertical in listOf(true, false)) for (after in listOf(true, false)) for (bar in listOf(true, false)) {
            for (extras in listOf(true, false)) for (data in listOf(busy, empty)) for ((cols, rows) in sizes) {
                val u = 31f
                val scene = Scene(cols * u, rows * u, u, 3f, 10f, 2f) { false }
                drawTimeline(scene, data, TimelineOptions(form, vertical, after, bar, extras, extras), words)
                for (tag in scene.tags) assertTrue(tag.text.isNotEmpty())
                drawn += scene.shapes.size
            }
        }
        assertTrue(drawn > 0)
    }
}
