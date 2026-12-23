package com.tifunction.xo.muxlauncher.ui.dashboard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.settings.DashboardStyleConfig
import com.tifunction.xo.muxlauncher.ui.ruleEdges
import com.tifunction.xo.muxlauncher.ui.widgets.WidgetHeader
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp
import androidx.compose.ui.Modifier
import com.tifunction.xo.muxlauncher.calendar.rememberEvents
import com.tifunction.xo.muxlauncher.dashboard.MinSize
import com.tifunction.xo.muxlauncher.dashboard.Placement
import com.tifunction.xo.muxlauncher.mux.LocalMux
import com.tifunction.xo.muxlauncher.settings.Settings
import com.tifunction.xo.muxlauncher.status.IndicatorForm
import com.tifunction.xo.muxlauncher.status.Indicators
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.diary.DiaryScreen
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.home.HomeApps
import com.tifunction.xo.muxlauncher.ui.home.HomeBody
import com.tifunction.xo.muxlauncher.ui.home.NotebooksView
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.status.rememberNow
import com.tifunction.xo.muxlauncher.ui.tasks.TasksScreen
import com.tifunction.xo.muxlauncher.ui.today.MuxDayWidget
import com.tifunction.xo.muxlauncher.ui.today.MuxWeekWidget
import com.tifunction.xo.muxlauncher.ui.today.TodayScreen
import com.tifunction.xo.muxlauncher.ui.today.TomorrowWidget
import com.tifunction.xo.muxlauncher.ui.widgets.MuxListWidget
import com.tifunction.xo.muxlauncher.ui.widgets.ViewTitle
import com.tifunction.xo.muxlauncher.ui.widgets.WidgetLook
import com.tifunction.xo.muxlauncher.ui.widgets.muxSyncWords
import com.tifunction.xo.muxlauncher.ui.widgets.tap

/**
 * Where a widget is drawn and how: its placement, its cells on the screen's grid, the same cells
 * as a [ScreenArea] for a widget made of several parts (a whole page), and its look.
 */
class WidgetSpot(
    val placement: Placement,
    val column: Int,
    val row: Int,
    val width: Int,
    val height: Int,
    val landscape: Boolean,
    val look: WidgetLook,
    // The space between the widget's frame and what it draws, for a widget drawn in WidgetFrame.
    val padding: Dp = 0.dp,
    // Cells from the screen's grid to the grid the widget is drawn on (its own, from 1 at its
    // top left), so a widget that opens a menu beside itself can say where that is on the screen.
    val originColumn: Int = 0,
    val originRow: Int = 0,
) {
    /** The widget's cells on its grid, for a widget that is one component. */
    val modifier: Modifier get() = Modifier.cell(column, row, width, height).padding(padding)

    /** The column and row of the screen's grid that [column] and [row] of the widget's grid stand on. */
    val screenColumn: Int get() = column + originColumn
    val screenRow: Int get() = row + originRow

    /** The widget's cells as a screen area, for a widget that places several components itself. */
    val area: ScreenArea
        get() = ScreenArea(
            landscape = landscape,
            firstColumn = column,
            lastColumn = column + width - 1,
            firstRow = row,
            lastRow = row + height - 1,
        )

    /** Rows of 2 cells under the widget's header. */
    val rows: Int get() = look.rowsIn(height)

    /** The owner's title for this widget, or [default]. */
    fun title(default: String): String = placement.title.ifEmpty { default }

    fun option(key: String): String = placement.option(key, optionDefault(placement.widget, key))
}

/** One choice a kind of widget offers on its panel: the option's key and the values it can take, the first being the default. */
data class WidgetOption(val key: String, val values: List<String>)

/** Every kind of widget the owner can add, in the order the Add panel lists them. */
val widgetKinds = listOf(
    "mux_list", "day", "tomorrow", "coming", "timeline",
    "header_day_line", "header_type", "header_panel",
    "clock", "date", "view_title", "notebooks",
    "page_today", "page_tasks", "page_diary",
    // The D boards (22 Dec 2026).
    "capture", "status", "tasks_due", "waiting", "important_dates",
    "habits", "routine", "wheel", "notebook_strip", "panel",
    // The logo, the rail's parts and the app list (22 Dec 2026).
    "logo", "rail_top", "rail_screens", "rail_nav", "app_list",
    // The indicators and the header (23 Dec 2026).
    "indicator", "indicators", "header",
)

/**
 * The kinds that draw their own header and border from the look (Widget.kt and the timeline).
 * Every other kind is drawn inside WidgetFrame, which draws them for it.
 */
val selfFramedKinds = setOf("mux_list", "day", "tomorrow", "coming", "timeline")

/** The kinds made of rows of 2 cells, which have row lines, empty rows and a margin to set. */
val rowKinds = setOf("mux_list", "day", "tomorrow", "coming")

/** The kinds laid out cell by cell or as a whole page, which have no padding to set. */
val unpaddedKinds = setOf("notebooks", "page_today", "page_tasks", "page_diary", "header_day_line", "header_type", "header_panel", "wheel", "rail_top", "rail_screens", "rail_nav", "app_list", "header")

/** The kinds a press held on them does not open the editor for: the diary page, where the pen may rest. */
val noLongPressKinds = setOf("page_diary")

/**
 * The look [kind] starts with. A widget drawn in WidgetFrame (the clock, the date, the D board
 * widgets, the banners) was designed with no header and no padding, so it starts with none; the
 * clock and the date keep the default border, the others start with none. The owner can turn
 * each on in the widget's panel. A self-framed widget starts with config.yaml's dashboard.style.
 */
fun styleDefaults(kind: String, style: DashboardStyleConfig): DashboardStyleConfig = when (kind) {
    in selfFramedKinds -> style
    "clock", "date" -> style.copy(header = "none", padding = 0.0)
    else -> style.copy(header = "none", padding = 0.0, border = "")
}

/** The kinds that show one μx list, chosen by the List option or by config.yaml dashboard.lists. */
val boardListKinds = listOf("tasks_due", "waiting", "important_dates")

/** The timeline's forms, the E boards of the header banner canvas: E0 and E1 (channels), E3 (stack), E5 (grid), E2 (dial), E4 (diagonal), E6 (winding), and the A header's day line. */
val timelineForms = listOf("channels", "stack", "grid", "line", "dial", "diagonal", "winding")

/**
 * The options of [kind]. A μx list's choices are the lists mux.local.yaml names, passed in as
 * [muxLists]; for a D board card the list config.yaml dashboard.lists gives its kind
 * ([listDefaults]) comes first, as its default. Every kind also has Tone: paper, or ink, which
 * sets the widget on ink with its ink and paper swapped (the D4 board's black column).
 */
fun widgetOptions(kind: String, muxLists: List<String>, listDefaults: Map<String, String> = emptyMap()): List<WidgetOption> =
    ownOptions(kind, muxLists, listDefaults) + WidgetOption("tone", listOf("paper", "ink"))

private fun ownOptions(kind: String, muxLists: List<String>, listDefaults: Map<String, String>): List<WidgetOption> = when (kind) {
    "mux_list" -> listOf(WidgetOption("list", muxLists.ifEmpty { listOf("tasks") }))
    in boardListKinds -> listOf(WidgetOption("list", (listOfNotNull(listDefaults[kind]) + muxLists).distinct().ifEmpty { listOf(kind) }))
    "clock" -> listOf(WidgetOption("form", listOf("plain", "pill")))
    "date" -> listOf(WidgetOption("form", listOf("header", "long", "short", "lines")), WidgetOption("align", listOf("start", "end")))
    "habits" -> listOf(WidgetOption("days", listOf("down", "across")))
    "routine" -> listOf(WidgetOption("layout", listOf("row", "grid")))
    "rail_top", "rail_screens", "rail_nav" -> listOf(WidgetOption("run", listOf("down", "across")))
    "app_list" -> listOf(WidgetOption("apps", listOf("all", "pinned")))
    // Every indicator, in the catalogue's order; the panel groups them (DashboardEditor's IndicatorPicker).
    "indicator" -> listOf(
        WidgetOption("item", Indicators.all.map { it.key }),
        WidgetOption("form", listOf("icon", "icon_words", "lines")),
        WidgetOption("align", listOf("start", "centre", "end")),
    )
    "indicators" -> listOf(
        WidgetOption("form", listOf("header", "icon", "icon_words", "lines")),
        WidgetOption("run", listOf("across", "down")),
        WidgetOption("align", listOf("start", "centre", "end")),
    )
    "header" -> listOf(WidgetOption("style", listOf("framed", "light")))
    "view_title" -> listOf(WidgetOption("right", listOf("sync", "date", "none")))
    "timeline" -> listOf(
        WidgetOption("form", timelineForms),
        WidgetOption("orientation", listOf("vertical", "horizontal")),
        WidgetOption("labels", listOf("after", "before")),
        WidgetOption("now", listOf("bar", "line")),
        WidgetOption("coming", listOf("on", "off")),
        WidgetOption("entries", listOf("off", "on")),
    )
    else -> emptyList()
}

/** The default of [key] for [kind]: the first of its values. */
fun optionDefault(kind: String, key: String): String = when {
    kind == "view_title" && key == "text" -> ""
    kind == "indicator" && key == "item" -> "battery"
    else -> widgetOptions(kind, emptyList()).firstOrNull { it.key == key }?.values?.firstOrNull() ?: ""
}

/**
 * The default of an option that is not simply the first of its values, or null. Two depend on
 * something else: the Indicator widget's Form starts as the header draws its indicator, and the
 * Header widget's Style starts as config.yaml header.style.
 */
fun optionStart(settings: Settings, p: Placement, key: String): String? = when {
    p.widget == "indicator" && key == "form" ->
        if (Indicators.spec(p.option("item", optionDefault("indicator", "item")))?.headerForm == IndicatorForm.ICON) "icon" else "lines"
    p.widget == "header" && key == "style" -> settings.launcher.header.style
    else -> null
}

/** The value of option [key] on [p]: what the owner chose, else its start, else the first of its values. */
fun optionValue(settings: Settings, p: Placement, key: String): String =
    p.options[key] ?: optionStart(settings, p, key) ?: optionDefault(p.widget, key)

/** The smallest size of [kind], from config.yaml launcher.dashboard.widgets. A kind it does not list can be 1 by 1. */
fun minSize(settings: Settings, kind: String): MinSize =
    settings.launcher.dashboard.widgets[kind]?.min?.let { MinSize(it[0], it[1]) } ?: MinSize(1, 1)

/** The size a new widget of [kind] takes. */
fun newSize(settings: Settings, kind: String): Pair<Int, Int> =
    settings.launcher.dashboard.widgets[kind]?.size?.let { it[0] to it[1] } ?: (6 to 4)

// The notebooks (20 cells), a clear cell and a column of apps (8 cells), side by side.
private const val NOTEBOOKS_BESIDE = 29

/**
 * Draws the widget at [spot]. A kind that does not draw its own header and border is drawn in
 * WidgetFrame, so every setting of the widget's panel shows on it as soon as it is changed.
 */
@Composable
fun DashboardWidget(spot: WidgetSpot) {
    if (spot.placement.widget in selfFramedKinds) WidgetContent(spot) else WidgetFrame(spot)
}

/**
 * The header, border and padding the look asks for, round a widget that does not draw its own.
 * The header takes the top 2 cells (when the widget is taller than that), the widget the cells
 * under it, inset by the padding; the border is drawn last, over both.
 */
@Composable
private fun WidgetFrame(spot: WidgetSpot) {
    val env = LocalLauncher.current
    val look = spot.look
    val p = spot.placement
    val head = if (look.header != "none" && spot.height > look.headerCells) look.headerCells else 0
    if (head > 0) {
        WidgetHeader(
            title = spot.title(env.settings.text.get("dashboard_widgets", p.widget)),
            right = "",
            look = look,
            modifier = Modifier.cell(spot.column, spot.row, spot.width, head),
        )
    }
    val padding = if (p.widget in unpaddedKinds) 0.dp else cellsDp(look.paddingCells)
    WidgetContent(
        WidgetSpot(p, spot.column, spot.row + head, spot.width, spot.height - head, spot.landscape, look, padding, spot.originColumn, spot.originRow),
    )
    look.border?.let { Box(spot.modifier.ruleEdges(it, look.borderColour ?: env.colours.ink, top = look.header != "strip" || head == 0)) }
}

/** What the widget at [spot] draws, inside any frame. */
@Composable
private fun WidgetContent(spot: WidgetSpot) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val today = rememberNow().value.toLocalDate()
    val p = spot.placement
    when (p.widget) {
        "mux_list" -> {
            val key = spot.option("list")
            MuxListWidget(spot.title(listName(text, key)), key, spot.rows, spot.modifier)
        }
        "day" -> MuxDayWidget(today, rememberEvents(today, today), spot.rows, spot.modifier, title = p.title.ifEmpty { null })
        "tomorrow" -> TomorrowWidget(today, spot.rows, spot.modifier, title = p.title.ifEmpty { null })
        "coming" -> MuxWeekWidget(spot.rows, spot.modifier, title = p.title.ifEmpty { null })
        "view_title" -> {
            val key = spot.option("text")
            val title = spot.title(if (key.isNotEmpty() && key in text.keys("mux")) text.get("mux", key) else "")
            val right = when (spot.option("right")) {
                "sync" -> muxSyncWords()
                "date" -> dateWords(text, today)
                else -> ""
            }
            ViewTitle(title = title, right = right, modifier = spot.modifier)
        }
        "notebooks" -> {
            // The Notebooks view and the app groups, as on Home: HomeBody places them inside the widget's cells.
            // The apps stand beside the notebooks (as in landscape) only when the widget is wide enough for both: 20 + 1 + 8 cells.
            val body = HomeBody(spot.area.copy(landscape = spot.landscape && spot.width >= NOTEBOOKS_BESIDE))
            NotebooksView(body)
            HomeApps(body)
        }
        "clock" -> ClockWidget(spot)
        "date" -> DateWidget(spot)
        "capture" -> CaptureWidget(spot)
        "status" -> StatusWidget(spot)
        "tasks_due" -> TasksDueWidget(spot)
        "waiting" -> WaitingWidget(spot)
        "important_dates" -> ImportantDatesWidget(spot)
        "habits" -> HabitsWidget(spot)
        "routine" -> RoutineWidget(spot)
        "wheel" -> ControlWheel(spot)
        "notebook_strip" -> NotebookStripWidget(spot)
        "panel" -> PanelWidget(spot)
        "logo" -> LogoWidget(spot)
        "rail_top" -> RailWidget(spot, "top")
        "rail_screens" -> RailWidget(spot, "screens")
        "rail_nav" -> RailWidget(spot, "nav")
        "app_list" -> AppListWidget(spot)
        "indicator" -> IndicatorWidget(spot)
        "indicators" -> IndicatorsWidget(spot)
        "header" -> HeaderWidget(spot)
        "header_day_line", "header_type", "header_panel" -> HeaderBanner(spot)
        "timeline" -> TimelineWidget(spot)
        // A whole page, laid out inside the widget's cells as it is on its own screen: as in
        // landscape when the widget is wide enough for that layout, otherwise as in portrait.
        "page_today", "page_tasks", "page_diary" -> {
            val area = spot.area.copy(landscape = spot.width >= env.settings.launcher.dashboard.pageWide)
            when (p.widget) {
                "page_today" -> TodayScreen(area)
                "page_tasks" -> TasksScreen(area)
                else -> DiaryScreen(area)
            }
        }
        else -> UnknownWidget(spot)
    }
}

/** A μx list's name from text.yaml, or its key when text.yaml has none. */
fun listName(text: com.tifunction.xo.muxlauncher.settings.TextCatalogue, key: String): String =
    if (key in text.keys("mux")) text.get("mux", key) else key

/** A widget of a kind this launcher does not know, from a newer launcher's file: a box that says so, which the owner can delete. */
@Composable
private fun UnknownWidget(spot: WidgetSpot) {
    val text = LocalLauncher.current.settings.text
    ViewTitle(title = text.get("dashboard", "unknown_widget", mapOf("kind" to spot.placement.widget)), right = "", modifier = spot.modifier.tap(null))
}

/** Whether the widget panel lists μx lists: true once mux.local.yaml names any. */
@Composable
fun muxListKeys(): List<String> = LocalMux.current.listKeys
