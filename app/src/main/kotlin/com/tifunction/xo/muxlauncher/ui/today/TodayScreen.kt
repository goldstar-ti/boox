package com.tifunction.xo.muxlauncher.ui.today

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.tifunction.xo.muxlauncher.calendar.CalendarLoad
import com.tifunction.xo.muxlauncher.calendar.rememberEvents
import com.tifunction.xo.muxlauncher.mux.LocalMux
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.status.rememberNow
import com.tifunction.xo.muxlauncher.ui.tasks.stackHeights
import com.tifunction.xo.muxlauncher.ui.widgets.ComingWidget
import com.tifunction.xo.muxlauncher.ui.widgets.DayWidget
import com.tifunction.xo.muxlauncher.ui.widgets.MuxListWidget
import com.tifunction.xo.muxlauncher.ui.widgets.ViewTitle
import com.tifunction.xo.muxlauncher.ui.widgets.muxSyncWords
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.IsoFields
import java.util.Locale

/** A widget's place: its key, first column, width and the column of widgets it stacks in. */
data class Slot(val key: String, val column: Int, val width: Int)

/**
 * Where Today's widgets go, from the C3 Today and plan boards, cut to the widgets that have
 * a source: the Today view (Day and Duties, Tasks and Overdue), a clear cell, then the Plan view.
 * Each inner list is one column, stacked top to bottom.
 */
class TodayLayout(val area: ScreenArea) {
    private val first = area.firstColumn
    val todayWidth = if (area.landscape) 33 else 35
    val ruleColumn = first + todayWidth
    val planColumn = ruleColumn + 1
    val planWidth = area.lastColumn - planColumn + 1

    val columns: List<List<Slot>> = if (area.landscape) {
        listOf(
            listOf(Slot("day", first, 13), Slot("duties", first, 13)),
            listOf(Slot("tasks", first + 14, 19), Slot("overdue", first + 14, 19)),
            listOf(Slot("tomorrow", planColumn, 13)),
            listOf(Slot("week", planColumn + 14, 13)),
            listOf(Slot("unscheduled", planColumn + 28, planWidth - 28), Slot("someday", planColumn + 28, planWidth - 28)),
        )
    } else {
        listOf(
            listOf(Slot("day", first, 14), Slot("duties", first, 14)),
            listOf(Slot("tasks", first + 15, 20), Slot("overdue", first + 15, 20)),
            listOf(Slot("tomorrow", planColumn, planWidth), Slot("week", planColumn, planWidth), Slot("unscheduled", planColumn, planWidth)),
        )
    }
}

/**
 * The Today screen: today and tomorrow from the calendar and Mux's Today module, and the Mux
 * lists that plan the week. Without the Today routes in mux.local.yaml, the day is made from
 * the picked and due lists, as before the module existed.
 */
@Composable
fun TodayScreen(area: ScreenArea) {
    val text = LocalLauncher.current.settings.text
    val mux = LocalMux.current
    val layout = TodayLayout(area)
    val today = rememberNow().value.toLocalDate()
    val calendar = rememberEvents(today, today.plusDays(1))

    ViewTitle(
        title = text.get("mux", "view_today"),
        right = dayWords(today),
        modifier = Modifier.cell(area.firstColumn, area.firstRow, layout.todayWidth, 2),
    )
    ViewTitle(
        title = text.get("mux", "view_plan"),
        right = muxSyncWords().ifEmpty { text.get("mux", "week", mapOf("week" to "${today.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}")) },
        modifier = Modifier.cell(layout.planColumn, area.firstRow, area.titleWidth(layout.planColumn), 2),
    )

    val top = area.firstRow + 2
    for (column in layout.columns) {
        val heights = stackHeights(area.lastRow - top + 1, column.size)
        var row = top
        column.forEachIndexed { index, slot ->
            val rows = heights[index]
            val place = Modifier.cell(slot.column, row, slot.width, 2 + 2 * rows)
            when (slot.key) {
                "day" -> MuxDayWidget(today, calendar, rows, place)
                "tomorrow" -> TomorrowWidget(today, rows, place, calendar = calendar)
                "week" -> MuxWeekWidget(rows, place)
                else -> MuxListWidget(text.get("mux", slot.key), slot.key, rows, place)
            }
            row += 2 + 2 * rows
        }
    }
}

/**
 * Today's Day widget. With Mux's Today module set up in mux.local.yaml, its entries for today
 * stand in for the picked and due lists, and the strip says when the day has been ended.
 */
@Composable
fun MuxDayWidget(today: LocalDate, calendar: CalendarLoad, rows: Int, modifier: Modifier, title: String? = null) {
    val text = LocalLauncher.current.settings.text
    val mux = LocalMux.current
    // A saved copy from yesterday is not today's: then the widget shows the calendar only.
    val day = mux.day
    val entries = when {
        day == null -> null
        day.date == today -> day.entries
        else -> emptyList()
    }
    DayWidget(
        title = title ?: text.get("mux", "day"),
        right = if (day?.date == today && day.ended) text.get("mux", "day_ended") else "",
        day = today,
        calendar = calendar,
        tasks = mux.list("picked").orEmpty() + mux.list("due_today").orEmpty(),
        rows = rows,
        modifier = modifier,
        entries = entries,
    )
}

/** Mux's coming days when its Today module is set up, otherwise the week list. */
@Composable
fun MuxWeekWidget(rows: Int, modifier: Modifier, title: String? = null) {
    val text = LocalLauncher.current.settings.text
    val coming = LocalMux.current.coming
    if (coming != null) {
        ComingWidget(title ?: text.get("mux", "coming"), coming, rows, modifier)
    } else {
        MuxListWidget(title ?: text.get("mux", "this_week"), "week", rows, modifier)
    }
}

/** Tomorrow from the calendar and μx: its coming entries when Mux's Today module is set up, otherwise the tomorrow list. */
@Composable
fun TomorrowWidget(
    today: LocalDate,
    rows: Int,
    modifier: Modifier,
    title: String? = null,
    calendar: CalendarLoad = rememberEvents(today.plusDays(1), today.plusDays(1)),
) {
    val text = LocalLauncher.current.settings.text
    val mux = LocalMux.current
    DayWidget(
        title = title ?: text.get("mux", "tomorrow"),
        right = dayWords(today.plusDays(1)),
        day = today.plusDays(1),
        calendar = calendar,
        tasks = mux.list("tomorrow").orEmpty(),
        rows = rows,
        modifier = modifier,
        entries = mux.coming?.on(today.plusDays(1)),
    )
}

// "Wed 16 Dec", from the header's date string.
@Composable
private fun dayWords(day: LocalDate): String =
    LocalLauncher.current.settings.text.get(
        "header",
        "date_bold",
        mapOf(
            "weekday" to day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
            "day" to "${day.dayOfMonth}",
            "month" to day.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
        ),
    )
