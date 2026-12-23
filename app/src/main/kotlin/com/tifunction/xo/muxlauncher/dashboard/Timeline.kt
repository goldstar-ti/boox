package com.tifunction.xo.muxlauncher.dashboard

import com.tifunction.xo.muxlauncher.calendar.Event
import com.tifunction.xo.muxlauncher.calendar.eventsOn
import com.tifunction.xo.muxlauncher.mux.DayEntry
import com.tifunction.xo.muxlauncher.mux.MuxComing
import com.tifunction.xo.muxlauncher.settings.TimelineConfig
import java.time.LocalDate
import java.time.LocalDateTime

// The day timeline widget, as data. This file has no Compose in it on purpose: the day is worked
// out here, from the calendar's events and Mux's entries, and the widget only draws the result.
// Plain data and plain functions are also the easiest thing to test without a tablet.

/** One thing on the day: an event, a duty or a task, on the line (channel) it belongs to. */
data class TimelineItem(
    val title: String,
    // Null for an item with no time of day (any time).
    val start: LocalDateTime?,
    val end: LocalDateTime?,
    // The line it is drawn on: a key of config.yaml's dashboard.timeline.channels.
    val channel: String,
    // todo, now, done or missed.
    val state: String,
    val allDay: Boolean,
) {
    /** True when the item has a place on the line of hours. */
    val timed: Boolean get() = start != null && !allDay
}

/** One day after today for the Coming footer: how many things are on it and the first one's title. */
data class ComingNote(val date: LocalDate, val count: Int, val first: String)

/** The day the widget draws. [items] are the timed ones first, in time order, then the untimed ones. */
class TimelineDay(
    val date: LocalDate,
    val firstHour: Int,
    val lastHour: Int,
    val now: LocalDateTime,
    val items: List<TimelineItem>,
    // Titles of overdue tasks, which have no time of day.
    val overdue: List<String>,
    val coming: List<ComingNote>,
    // The lines of the day, in the order config.yaml lists them.
    val channels: List<String> = emptyList(),
) {
    /** The items with a place on the line of hours. */
    val timed: List<TimelineItem> get() = items.filter { it.timed }

    /** The items with no time of day. */
    val untimed: List<TimelineItem> get() = items.filterNot { it.timed }

    /** The first timed item that has not started and is not done, or null when the day has nothing more. */
    val next: TimelineItem?
        get() = timed.firstOrNull { it.state == "todo" && !it.start!!.isBefore(now) }

    /** Hours the line covers. */
    val span: Int get() = lastHour - firstHour

    /** The hour numbers with a mark on the line: first_hour up to last_hour. */
    fun hourMarks(): List<Int> = (firstHour..lastHour).toList()

    /** How far [time] is along the day, from 0.0 at first_hour to 1.0 at last_hour, held inside that range. */
    fun fraction(time: LocalDateTime): Double {
        val hours = (time.toLocalDate().toEpochDay() - date.toEpochDay()) * 24.0 +
            time.hour + time.minute / 60.0
        return fractionOfHour(hours)
    }

    /** The same for a number of hours since midnight, such as 13.5 for 13:30. */
    fun fractionOfHour(hours: Double): Double =
        ((hours - firstHour) / span).coerceIn(0.0, 1.0)

    /** How far along the day [now] is. */
    val nowFraction: Double get() = fraction(now)
}

/**
 * Builds the day from the tablet's calendar [events] and Mux's [entries].
 *
 * A calendar event goes on the channel whose sources list "calendar" in config.yaml. A Mux entry
 * goes on the channel whose sources list its source. A calendar event with the same title and start
 * as a Mux entry is left out, because Mux's entry is the one with a state and a tick box.
 */
fun timelineDay(
    day: LocalDate,
    now: LocalDateTime,
    events: List<Event>,
    entries: List<DayEntry>,
    overdueTitles: List<String>,
    coming: MuxComing?,
    config: TimelineConfig,
): TimelineDay {
    val first = config.firstHour.coerceIn(0, 23)
    val last = config.lastHour.coerceIn(first + 1, 24)

    val eventChannel = channelOf(config, "calendar") ?: "events"
    val fromMux = entries.map { entry ->
        val start = entry.startAt()
        TimelineItem(
            title = entry.title,
            start = start,
            end = null,
            channel = channelOf(config, entry.source) ?: "tasks",
            state = entry.state,
            allDay = entry.allDay,
        )
    }
    val fromCalendar = eventsOn(events, day)
        .filterNot { event -> entries.any { sameThing(event, it) } }
        .map { event ->
            TimelineItem(
                title = event.title,
                start = event.start,
                end = event.end,
                channel = eventChannel,
                state = calendarState(event, now),
                allDay = event.allDay,
            )
        }
    val all = fromCalendar + fromMux
    val items = all.filter { it.timed }.sortedBy { it.start } + all.filterNot { it.timed }
    return TimelineDay(day, first, last, now, items, overdueTitles, comingNotes(day, events, coming, config.comingDays), config.channels.keys.toList())
}

/** The channel whose sources list [source], or null. A map keeps its order, so the first match wins. */
fun channelOf(config: TimelineConfig, source: String): String? =
    config.channels.entries.firstOrNull { source in it.value }?.key

private fun sameThing(event: Event, entry: DayEntry): Boolean =
    entry.title.trim().equals(event.title.trim(), ignoreCase = true) &&
        (if (event.allDay) entry.allDay || entry.start == null else entry.startAt() == event.start)

/** A calendar event has no state of its own, so it is done once it has ended and now while it runs. */
private fun calendarState(event: Event, now: LocalDateTime): String = when {
    event.allDay -> "todo"
    !now.isBefore(event.end) -> "done"
    !now.isBefore(event.start) -> "now"
    else -> "todo"
}

private fun comingNotes(day: LocalDate, events: List<Event>, coming: MuxComing?, days: Int): List<ComingNote> =
    (1..days).map { offset ->
        val date = day.plusDays(offset.toLong())
        val fromMux = coming?.on(date).orEmpty()
        val fromCalendar = eventsOn(events, date).filterNot { event -> fromMux.any { sameThing(event, it) } }
        // Mux's entries first: they are the ones the owner planned.
        val titles = fromMux.map { it.title } + fromCalendar.map { it.title }
        ComingNote(date, titles.size, titles.firstOrNull().orEmpty())
    }

// ---------------------------------------------------------------- label stacking

/**
 * Where to write labels along a line so that none overlap. [centres] are where each label would
 * like to be centred, in the order they must be written, nearest the start first; [sizes] are
 * how much room each label takes along the line (its height, or its width when the line runs
 * across). The answer is each label's start, or null for a label that does not fit between
 * [min] and [max] and is dropped.
 *
 * A label is moved along only as far as it must be, to clear the one before it. Greedy, one
 * pass, and the order of the answer is the order of the question.
 */
fun stackLabels(centres: List<Double>, sizes: List<Double>, min: Double, max: Double, gap: Double = 0.0): List<Double?> {
    var edge = min
    return centres.indices.map { index ->
        val size = sizes[index]
        // Held inside the line first, so a label near the end is pulled back rather than dropped.
        val wanted = (centres[index] - size / 2).coerceAtMost(max - size).coerceAtLeast(min)
        val start = maxOf(wanted, edge)
        if (start + size > max) {
            null
        } else {
            edge = start + size + gap
            start
        }
    }
}
