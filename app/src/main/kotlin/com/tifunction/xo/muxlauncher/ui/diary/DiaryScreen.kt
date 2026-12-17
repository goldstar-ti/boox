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
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.tifunction.xo.muxlauncher.calendar.rememberEvents
import com.tifunction.xo.muxlauncher.ink.InkPage
import com.tifunction.xo.muxlauncher.ink.InkStore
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
import java.io.File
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

    // Opens today's notebook in Boox Notes, or makes it by name when the day has none.
    val openInNotes = { date: LocalDate ->
        val book = byDate[date]
        if (book != null) {
            context.startSafely(BooxNotes.openIntent(book.notebook))
        } else {
            val name = fillStamps(diary.notebookPattern, date.atTime(LocalDateTime.now().toLocalTime()), stamps)
            context.startSafely(BooxNotes.createIntent(name, folderNamed(all, diary.folder)))
        }
    }

    // Pages written on this screen (diary.write_in: launcher). They are files in the app's
    // own folder on the tablet's storage, one a day.
    val inLauncher = diary.writeIn == "launcher"
    val store = remember { InkStore(File(context.getExternalFilesDir(null) ?: context.filesDir, "diary")) }
    // The day whose page is on screen. It starts as today, and goes back to today at midnight.
    var shown by remember(today) { mutableStateOf(today) }
    // The page read for a day, kept with its day so a page is never drawn, or saved, under another day.
    var held by remember { mutableStateOf<Pair<LocalDate, InkPage?>?>(null) }
    var inkDays by remember { mutableStateOf(emptySet<LocalDate>()) }
    LaunchedEffect(shown, inLauncher) {
        if (!inLauncher) return@LaunchedEffect
        held = withContext(Dispatchers.IO) { shown to store.read(shown) }
        inkDays = withContext(Dispatchers.IO) { store.dates() }
    }
    val savePage = { date: LocalDate, page: InkPage ->
        held = date to page
        inkDays = if (page.strokes.isEmpty()) inkDays - date else inkDays + date
        store.writeLater(date, page) { Log.w("Diary", "The page for $date could not be saved", it) }
    }
    // What a tap on a day does: show the page written here, open the page written in Notes,
    // or, for today and earlier days with neither, show an empty page to write on.
    val onDay: (LocalDate) -> (() -> Unit)? = { date ->
        when {
            inLauncher && date in inkDays -> ({ shown = date })
            byDate[date] != null -> ({ openInNotes(date) })
            inLauncher && !date.isAfter(today) -> ({ shown = date })
            else -> null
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

    val pageModifier = Modifier.cell(layout.pageColumn, layout.top, layout.pageWidth, layout.pageCells)
    if (inLauncher) {
        val read = held?.takeIf { it.first == shown }
        InkPageWidget(
            date = shown,
            today = today,
            loaded = read != null,
            page = read?.second,
            onPage = { savePage(shown, it) },
            onToday = { shown = today },
            onNotes = { openInNotes(shown) },
            modifier = pageModifier,
        )
    } else {
        TodaysPage(page = todays, onWrite = { openInNotes(today) }, modifier = pageModifier)
    }
    MonthWidget(
        today = today,
        marked = byDate.keys + inkDays,
        onDay = onDay,
        modifier = Modifier.cell(layout.monthColumn, layout.monthRow, 14, MONTH_CELLS),
    )
    val entryRows = (layout.entriesCells - 2) / 2
    val entryDays = (byDate.keys + inkDays).filter { it.year == today.year && it.month == today.month }.sortedDescending()
    Widget(
        title = text.get("mux", "entries"),
        right = today.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH),
        rows = entryDays.take(entryRows).map { date ->
            val book = byDate[date]
            WidgetRow(
                title = dayWords(date),
                note = when {
                    inLauncher && date in inkDays -> text.get("mux", "written_here")
                    book != null -> text.get("notebooks", "pages_count", mapOf("count" to "${book.notebook.pageCount}"))
                    else -> ""
                },
                onClick = onDay(date),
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
 * The page for [date], written on with the pen, under a strip that names the day. Along the
 * bottom: Undo, Clear (which asks once before it clears), Today when another day is shown,
 * and Notes, which opens the day's notebook in Boox Notes as the Write button did.
 */
@Composable
private fun InkPageWidget(
    date: LocalDate,
    today: LocalDate,
    loaded: Boolean,
    page: InkPage?,
    onPage: (InkPage) -> Unit,
    onToday: () -> Unit,
    onNotes: () -> Unit,
    modifier: Modifier,
) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val diary = env.settings.launcher.diary
    val rule = with(androidx.compose.ui.platform.LocalDensity.current) { env.rulePx.toDp() }
    val written = page != null && page.strokes.isNotEmpty()
    // Clear takes two taps. Anything else done to the page in between calls it off.
    var confirming by remember(date) { mutableStateOf(false) }

    Widget(
        title = if (date == today) text.get("mux", "todays_page") else dayWords(date),
        right = if (written) "" else text.get("mux", "not_written"),
        rows = emptyList(),
        rowCount = 0,
        kind = RowKind.Pair,
        modifier = modifier,
    )
    // Inside the widget: under its strip, and inside the rules down its sides and along its bottom.
    Column(modifier.padding(top = cellsDp(2)).padding(start = rule, end = rule, bottom = rule)) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            // The page is not put up until its file has been read, so a stroke cannot be
            // written onto an empty page that then replaces the saved one.
            if (loaded) {
                AndroidView(
                    factory = { context ->
                        InkView(
                            context = context,
                            inkColour = env.colours.ink.toArgb(),
                            paperColour = env.colours.paper.toArgb(),
                            penWidth = diary.penWidth.toFloat(),
                            eraserWidth = diary.eraserWidth.toFloat(),
                        )
                    },
                    update = { view ->
                        view.onChange = {
                            confirming = false
                            onPage(it)
                        }
                        view.show(page)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Row(Modifier.fillMaxWidth().height(cellsDp(2)).ruleTop(env.rulePx, env.colours.ink)) {
            PageButton(text.get("mux", "undo"), enabled = written) {
                confirming = false
                page?.let { onPage(it.undone()) }
            }
            PageButton(text.get("mux", if (confirming) "clear_page_confirm" else "clear_page"), enabled = written) {
                if (confirming) page?.let { onPage(it.copy(strokes = emptyList())) }
                confirming = !confirming
            }
            if (date != today) PageButton(text.get("mux", "today"), onClick = onToday)
            PageButton(text.get("mux", "open_in_notes"), filled = true, onClick = onNotes)
        }
    }
}

/** One of the buttons under the page. They share the row's width evenly. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.PageButton(label: String, enabled: Boolean = true, filled: Boolean = false, onClick: () -> Unit) {
    val env = LocalLauncher.current
    Box(
        Modifier
            .weight(1f)
            .fillMaxSize()
            .then(if (filled) Modifier.background(env.colours.accent) else Modifier)
            .tap(if (enabled) onClick else null),
        contentAlignment = Alignment.Center,
    ) {
        // A button with nothing to act on is left blank; there is no grey text on this screen.
        if (enabled) LText(label, role = "button", color = if (filled) env.colours.onAccent else env.colours.ink)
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
 * This month on 14 columns, so a day is 2 x 2 cells. Today is black; a day in [marked] has
 * a diary page and is underlined. [onDay] gives what a tap on a day does, or null for nothing.
 */
@Composable
private fun MonthWidget(today: LocalDate, marked: Set<LocalDate>, onDay: (LocalDate) -> (() -> Unit)?, modifier: Modifier) {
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
                        val written = date in marked
                        val isToday = date == today
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxSize()
                                // Only today has a fill: a white fill would hide the week's rule.
                                .then(if (isToday) Modifier.background(env.colours.ink) else Modifier)
                                .tap(if (inMonth) onDay(date) else null),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (inMonth) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    LText("${date.dayOfMonth}", role = "numeral", color = if (isToday) env.colours.paper else env.colours.ink)
                                    if (written) {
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
