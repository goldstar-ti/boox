package com.tifunction.xo.muxlauncher.ui.diary

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.calendar.rememberEvents
import com.tifunction.xo.muxlauncher.notes.BooxNotes
import com.tifunction.xo.muxlauncher.notes.DiaryPage
import com.tifunction.xo.muxlauncher.ui.home.NotebookLoad
import com.tifunction.xo.muxlauncher.notes.Thumbnails
import com.tifunction.xo.muxlauncher.notes.diaryPages
import com.tifunction.xo.muxlauncher.notes.fillStamps
import com.tifunction.xo.muxlauncher.notes.folderNamed
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.home.rememberNotebooks
import com.tifunction.xo.muxlauncher.ui.home.startSafely
import com.tifunction.xo.muxlauncher.ui.ruleBox
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.status.rememberNow
import com.tifunction.xo.muxlauncher.ui.tasks.stackHeights
import com.tifunction.xo.muxlauncher.ui.widgets.DayWidget
import com.tifunction.xo.muxlauncher.ui.widgets.RowKind
import com.tifunction.xo.muxlauncher.ui.widgets.SplitRule
import com.tifunction.xo.muxlauncher.ui.widgets.ViewTitle
import com.tifunction.xo.muxlauncher.ui.widgets.Widget
import com.tifunction.xo.muxlauncher.ui.widgets.WidgetRow
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp
import com.tifunction.xo.muxlauncher.ui.widgets.ruleTop
import com.tifunction.xo.muxlauncher.ui.widgets.tap
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.time.temporal.IsoFields
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// A month is a strip, a row of weekday letters and six rows of weeks, each 2 cells.
private const val MONTH_CELLS = 2 + 2 * 7

/** Where the Diary screen's parts go, in cells. Pure, so a test can check they fit. */
class DiaryLayout(val area: ScreenArea) {
    private val first = area.firstColumn
    val diaryWidth = if (area.landscape) 43 else 35
    val ruleColumn = first + diaryWidth
    val weekColumn = ruleColumn + 1
    val weekWidth = area.lastColumn - weekColumn + 1
    val top = area.firstRow + 2

    // Portrait: the page across the view, over the month (14) and the entries (20).
    // Landscape: the page (28) beside a column of 14 holding the month over the entries.
    val pageColumn = first
    val pageWidth = if (area.landscape) 28 else diaryWidth
    val pageCells = if (area.landscape) area.lastRow - top + 1 else area.lastRow - top + 1 - MONTH_CELLS
    val monthColumn = if (area.landscape) first + 29 else first
    val monthRow = if (area.landscape) top else top + pageCells
    val entriesColumn = if (area.landscape) monthColumn else first + 15
    val entriesWidth = if (area.landscape) 14 else 20
    val entriesRow = if (area.landscape) top + MONTH_CELLS else monthRow
    val entriesCells = area.lastRow - entriesRow + 1

    // The week: seven days in one column in portrait, two columns (Monday to Thursday,
    // Friday to Sunday) in landscape.
    val weekColumns: List<Pair<Int, Int>> = if (area.landscape) {
        val half = (weekWidth - 1) / 2
        listOf(weekColumn to half, weekColumn + half + 1 to weekWidth - half - 1)
    } else {
        listOf(weekColumn to weekWidth)
    }
    val daysPerColumn: List<Int> = if (area.landscape) listOf(4, 3) else listOf(7)
}

/**
 * The Diary screen, as the owner chose on 16 Dec 2026: the handwritten diary on the left
 * (today's page, the month, the entries), and the week's calendar events on the right.
 * A diary page is a Boox notebook named by config.yaml's diary.notebook_pattern.
 */
@Composable
fun DiaryScreen(area: ScreenArea) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val context = LocalContext.current
    val layout = DiaryLayout(area)
    val today = rememberNow().value.toLocalDate()
    val stamps = env.settings.taxonomy.levels.stamp.entries
    val diary = env.settings.launcher.diary

    val load = rememberNotebooks()
    val all = (load as? NotebookLoad.Read)?.rows.orEmpty()
    val pages = diaryPages(all, diary.notebookPattern, stamps)
    val byDate = pages.associateBy { it.date }
    val todays = byDate[today]

    val write = {
        if (todays != null) {
            context.startSafely(BooxNotes.openIntent(todays.notebook))
        } else {
            val name = fillStamps(diary.notebookPattern, LocalDateTime.now(), stamps)
            context.startSafely(BooxNotes.createIntent(name, folderNamed(all, diary.folder)))
        }
    }

    ViewTitle(
        title = text.get("mux", "view_diary"),
        right = dayWords(today),
        modifier = Modifier.cell(area.firstColumn, area.firstRow, layout.diaryWidth, 2),
    )
    SplitRule(Modifier.cell(layout.ruleColumn, area.firstRow, 1, area.rows))
    val monday = today.with(DayOfWeek.MONDAY)
    ViewTitle(
        title = text.get("mux", "this_week"),
        right = text.get("mux", "week", mapOf("week" to "${today.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}")),
        modifier = Modifier.cell(layout.weekColumn, area.firstRow, layout.weekWidth, 2),
    )

    TodaysPage(
        page = todays,
        onWrite = write,
        modifier = Modifier.cell(layout.pageColumn, layout.top, layout.pageWidth, layout.pageCells),
    )
    MonthWidget(
        today = today,
        written = byDate,
        modifier = Modifier.cell(layout.monthColumn, layout.monthRow, 14, MONTH_CELLS),
    )
    val entryRows = (layout.entriesCells - 2) / 2
    Widget(
        title = text.get("mux", "entries"),
        right = today.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH),
        rows = pages.filter { it.date.year == today.year && it.date.month == today.month }.take(entryRows).map { page ->
            WidgetRow(
                title = dayWords(page.date),
                note = text.get("notebooks", "pages_count", mapOf("count" to "${page.notebook.pageCount}")),
                onClick = { context.startSafely(BooxNotes.openIntent(page.notebook)) },
            )
        },
        rowCount = entryRows,
        kind = RowKind.Pair,
        empty = text.get("mux", "no_entries"),
        modifier = Modifier.cell(layout.entriesColumn, layout.entriesRow, layout.entriesWidth, 2 + 2 * entryRows),
    )

    // The week, Monday to Sunday, one small Day widget per day.
    val calendar = rememberEvents(monday, monday.plusDays(6))
    var day = monday
    layout.weekColumns.forEachIndexed { index, (column, width) ->
        val count = layout.daysPerColumn[index]
        val heights = stackHeights(area.lastRow - layout.top + 1, count)
        var row = layout.top
        repeat(count) { n ->
            val rows = heights[n]
            DayWidget(
                title = dayWords(day),
                right = if (day == today) text.get("mux", "today") else "",
                day = day,
                calendar = calendar,
                tasks = emptyList(),
                rows = rows,
                modifier = Modifier.cell(column, row, width, 2 + 2 * rows),
            )
            row += 2 + 2 * rows
            day = day.plusDays(1)
        }
    }
}

/**
 * Today's page: the thumbnail Notes made of today's diary notebook, and Write, which opens
 * it, or makes it by name when the day has no page yet.
 */
@Composable
private fun TodaysPage(page: DiaryPage?, onWrite: () -> Unit, modifier: Modifier) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val context = LocalContext.current
    val thumbnail by produceState<ImageBitmap?>(null, page?.notebook?.id, page?.notebook?.updatedAt) {
        val book = page?.notebook ?: return@produceState
        value = withContext(Dispatchers.IO) { Thumbnails.load(context.contentResolver, book, env.cellPx * 30)?.asImageBitmap() }
    }
    val right = if (page == null) {
        text.get("mux", "not_written")
    } else {
        text.get("notebooks", "pages_count", mapOf("count" to "${page.notebook.pageCount}"))
    }
    Widget(
        title = text.get("mux", "todays_page"),
        right = right,
        rows = emptyList(),
        rowCount = 0,
        kind = RowKind.Pair,
        modifier = modifier,
    )
    // The page itself, inside the widget under its strip.
    Box(modifier.padding(top = cellsDp(2)).padding(horizontal = cellsDp(1)).padding(bottom = cellsDp(1))) {
        val image = thumbnail
        if (image != null) {
            Image(image, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(top = cellsDp(1)))
        }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .width(cellsDp(6))
                .height(cellsDp(2))
                .background(env.colours.accent)
                .tap(onWrite),
            contentAlignment = Alignment.Center,
        ) {
            LText(text.get("mux", "write"), role = "button", color = env.colours.onAccent)
        }
    }
}

/**
 * This month on 14 columns, so a day is 2 x 2 cells. Today is black; a day with a diary
 * page is underlined, and tapping it opens that page.
 */
@Composable
private fun MonthWidget(today: LocalDate, written: Map<LocalDate, DiaryPage>, modifier: Modifier) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val context = LocalContext.current
    val first = today.withDayOfMonth(1)
    val lead = first.dayOfWeek.value - 1
    val rule = with(androidx.compose.ui.platform.LocalDensity.current) { env.rulePx.toDp() }

    Column(modifier) {
        Widget(
            title = today.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + today.year,
            right = text.get("mux", "week", mapOf("week" to "${today.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}")),
            rows = emptyList(),
            rowCount = 0,
            kind = RowKind.Pair,
            modifier = Modifier.fillMaxWidth().height(cellsDp(2)),
        )
        Column(Modifier.fillMaxSize().ruleBox(env.rulePx, env.colours.ink)) {
            Row(Modifier.fillMaxWidth().height(cellsDp(2))) {
                for (d in DayOfWeek.entries) {
                    Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
                        LText(d.getDisplayName(TextStyle.NARROW, Locale.ENGLISH), role = "label")
                    }
                }
            }
            for (week in 0 until 6) {
                Row(Modifier.fillMaxWidth().height(cellsDp(2)).ruleTop(env.rulePx, env.colours.ink)) {
                    for (col in 0 until 7) {
                        val date = first.plusDays((week * 7 + col - lead).toLong())
                        val inMonth = date.month == today.month
                        val page = written[date]
                        val isToday = date == today
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxSize()
                                // Only today has a fill: a white fill would hide the week's rule.
                                .then(if (isToday) Modifier.background(env.colours.ink) else Modifier)
                                .tap(page?.let { { context.startSafely(BooxNotes.openIntent(it.notebook)) } }),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (inMonth) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    LText("${date.dayOfMonth}", role = "numeral", color = if (isToday) env.colours.paper else env.colours.ink)
                                    if (page != null) {
                                        Box(Modifier.width(cellsDp(1)).height(rule).background(if (isToday) env.colours.paper else env.colours.ink))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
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
