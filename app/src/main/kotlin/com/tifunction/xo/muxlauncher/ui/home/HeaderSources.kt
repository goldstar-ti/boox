package com.tifunction.xo.muxlauncher.ui.home

import com.tifunction.xo.muxlauncher.calendar.Event
import com.tifunction.xo.muxlauncher.mux.DayEntry
import com.tifunction.xo.muxlauncher.mux.MuxItem
import java.time.LocalDateTime

// What the header's next, tasks and sync items show, worked out from the calendar and the
// Mux lists. Pure, so the unit tests can check them without a tablet.

/** The next thing with a time today: when it starts and its title. */
data class NextUp(val start: LocalDateTime, val title: String)

/**
 * The first calendar event or Mux entry that starts at [now] or later, today. All-day events
 * and entries with no time are left out, since "Next 09:30" needs a time. A Mux entry that is
 * done or missed is left out too.
 */
fun nextUp(events: List<Event>, entries: List<DayEntry>, now: LocalDateTime): NextUp? {
    val today = now.toLocalDate()
    val fromCalendar = events
        .filter { !it.allDay && it.start.toLocalDate() == today && !it.start.isBefore(now) }
        .map { NextUp(it.start, it.title) }
    val fromMux = entries
        .filter { !it.allDay && it.state != "done" && it.state != "missed" }
        .mapNotNull { entry -> entry.startAt()?.let { NextUp(it, entry.title) } }
        .filter { it.start.toLocalDate() == today && !it.start.isBefore(now) }
    return (fromCalendar + fromMux).minByOrNull { it.start }
}

/** Today's tasks: how many are still to do and how many are done. */
data class TaskCounts(val open: Int, val done: Int)

/**
 * Today's tasks from Mux's Today module: the entries that come from the task list. A missed
 * task is still to do.
 */
fun taskCounts(entries: List<DayEntry>): TaskCounts {
    val tasks = entries.filter { it.source == "tasks" }
    val done = tasks.count { it.state == "done" }
    return TaskCounts(open = tasks.size - done, done = done)
}

/**
 * Today's tasks from the lists, for a Mux without the Today module: the tasks picked for
 * today and those due today, each counted once.
 */
fun taskCounts(picked: List<MuxItem>, dueToday: List<MuxItem>): TaskCounts {
    val tasks = (picked + dueToday).distinctBy { it.id }
    val done = tasks.count { it.doneToday || it.closedAt != null }
    return TaskCounts(open = tasks.size - done, done = done)
}
