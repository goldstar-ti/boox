package com.tifunction.xo.muxlauncher.ui.widgets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.tifunction.xo.muxlauncher.calendar.CalendarLoad
import com.tifunction.xo.muxlauncher.calendar.Event
import com.tifunction.xo.muxlauncher.calendar.eventsOn
import com.tifunction.xo.muxlauncher.mux.DayEntry
import com.tifunction.xo.muxlauncher.mux.MuxComing
import com.tifunction.xo.muxlauncher.mux.MuxItem
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale

/**
 * A day in one list: the calendar's events in time order, the one happening now in black,
 * then the Mux tasks for that day (picked or due), with no time. Tasks that are in two of
 * the lists show once.
 */
fun dayRows(day: LocalDate, events: List<Event>, tasks: List<MuxItem>, now: LocalDateTime, allDay: String): List<WidgetRow> {
    val eventRows = eventsOn(events, day).map { event ->
        WidgetRow(
            title = event.title,
            time = if (event.allDay) "" else "%02d:%02d".format(event.start.hour, event.start.minute),
            note = if (event.allDay) allDay else "",
            inverted = !event.allDay && !now.isBefore(event.start) && now.isBefore(event.end),
        )
    }
    val taskRows = tasks.distinctBy { it.id }.map { item ->
        WidgetRow(title = item.title, done = item.closedAt != null || item.doneToday)
    }
    return eventRows + taskRows
}

/** The words a Day row from Mux needs, from text.yaml. */
data class DayWords(val allDay: String, val done: String, val missed: String)

/**
 * A day in one list, with Mux's Today module as the source of the tasks: the calendar's
 * all-day events, then everything with a time (calendar events and Mux entries together,
 * in time order), then Mux's entries with no time. Mux can read the same calendar, so a
 * calendar event with the same title and start as a Mux entry is shown once, as Mux's.
 * The entry happening now is in black; done and missed entries say so on the right.
 */
fun muxDayRows(day: LocalDate, events: List<Event>, entries: List<DayEntry>, now: LocalDateTime, words: DayWords): List<WidgetRow> {
    val timedEntries = entries.mapNotNull { entry -> entry.startAt()?.takeIf { !entry.allDay }?.let { it to entry } }
    val untimed = entries.filter { it.allDay || it.startAt() == null }
    val mine = eventsOn(events, day).filterNot { event ->
        entries.any { entry ->
            entry.title.trim().equals(event.title.trim(), ignoreCase = true) &&
                (if (event.allDay) entry.allDay || entry.start == null else entry.startAt() == event.start)
        }
    }
    val allDayRows = mine.filter { it.allDay }.map { WidgetRow(title = it.title, note = words.allDay) }
    val timed = mine.filterNot { it.allDay }.map { event ->
        event.start to WidgetRow(
            title = event.title,
            time = hhmm(event.start),
            inverted = !now.isBefore(event.start) && now.isBefore(event.end),
        )
    } + timedEntries.map { (start, entry) -> start to entryRow(entry, hhmm(start), words) }
    return allDayRows + timed.sortedBy { it.first }.map { it.second } + untimed.map { entryRow(it, "", words) }
}

private fun entryRow(entry: DayEntry, time: String, words: DayWords) = WidgetRow(
    title = entry.title,
    time = time,
    note = when (entry.state) {
        "done" -> words.done
        "missed" -> words.missed
        else -> ""
    },
    inverted = entry.state == "now",
)

private fun hhmm(at: LocalDateTime) = "%02d:%02d".format(at.hour, at.minute)

/**
 * The Day widget, paged by tapping its strip. [calendar] says when calendar access is off.
 * With [entries] from Mux's Today module, those are shown in place of [tasks].
 */
@Composable
fun DayWidget(
    title: String,
    right: String,
    day: LocalDate,
    calendar: CalendarLoad,
    tasks: List<MuxItem>,
    rows: Int,
    modifier: Modifier,
    entries: List<DayEntry>? = null,
) {
    val text = LocalLauncher.current.settings.text
    var page by rememberSaveable(title) { mutableIntStateOf(1) }
    val events = (calendar as? CalendarLoad.Read)?.events.orEmpty()
    val all = if (entries != null) {
        val words = DayWords(text.get("mux", "all_day"), text.get("mux", "entry_done"), text.get("mux", "entry_missed"))
        muxDayRows(day, events, entries, LocalDateTime.now(), words)
    } else {
        dayRows(day, events, tasks, LocalDateTime.now(), text.get("mux", "all_day"))
    }
    val shown = pageOf(all, page, maxOf(1, rows))
    Widget(
        title = title,
        right = if (shown.pages > 1) text.get("mux", "page_short", mapOf("page" to "${shown.page}", "pages" to "${shown.pages}")) else right,
        rows = shown.items,
        rowCount = rows,
        kind = RowKind.Day,
        modifier = modifier,
        empty = if (calendar is CalendarLoad.NotAllowed) text.get("mux", "calendar_off") else text.get("mux", "no_events"),
        onStrip = if (shown.pages > 1) ({ page = if (shown.page >= shown.pages) 1 else shown.page + 1 }) else null,
    )
}

/**
 * The rows of the Coming widget: every entry of the coming days from Mux's Today module, in
 * Mux's order (by day, timed first). [note] gives the words on the right from the day and
 * the time of day, which is empty for an entry with no time.
 */
fun comingRows(coming: MuxComing, note: (LocalDate, String) -> String): List<WidgetRow> =
    coming.days.flatMap { day ->
        val date = day.date ?: return@flatMap emptyList()
        day.entries.map { entry ->
            val start = entry.startAt()?.takeIf { !entry.allDay }
            WidgetRow(title = entry.title, note = note(date, start?.let(::hhmm).orEmpty()))
        }
    }

/** What Mux has due or planned on the days after today, paged by tapping the strip. */
@Composable
fun ComingWidget(title: String, coming: MuxComing, rows: Int, modifier: Modifier) {
    val text = LocalLauncher.current.settings.text
    var page by rememberSaveable(title) { mutableIntStateOf(1) }
    val all = comingRows(coming) { date, time ->
        val fields = mapOf(
            "weekday" to date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
            "day" to "${date.dayOfMonth}",
            "time" to time,
        )
        text.get("mux", if (time.isEmpty()) "coming_note" else "coming_note_time", fields)
    }
    val shown = pageOf(all, page, maxOf(1, rows))
    Widget(
        title = title,
        right = when {
            shown.pages > 1 -> text.get("mux", "page_short", mapOf("page" to "${shown.page}", "pages" to "${shown.pages}"))
            all.isNotEmpty() -> "${all.size}"
            else -> ""
        },
        rows = shown.items,
        rowCount = rows,
        kind = RowKind.Pair,
        modifier = modifier,
        empty = text.get("mux", "list_empty"),
        onStrip = if (shown.pages > 1) ({ page = if (shown.page >= shown.pages) 1 else shown.page + 1 }) else null,
    )
}
