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
import com.tifunction.xo.muxlauncher.mux.MuxItem
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import java.time.LocalDate
import java.time.LocalDateTime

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

/** The Day widget, paged by tapping its strip. [calendar] says when calendar access is off. */
@Composable
fun DayWidget(
    title: String,
    right: String,
    day: LocalDate,
    calendar: CalendarLoad,
    tasks: List<MuxItem>,
    rows: Int,
    modifier: Modifier,
) {
    val text = LocalLauncher.current.settings.text
    var page by rememberSaveable(title) { mutableIntStateOf(1) }
    val events = (calendar as? CalendarLoad.Read)?.events.orEmpty()
    val all = dayRows(day, events, tasks, LocalDateTime.now(), text.get("mux", "all_day"))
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
