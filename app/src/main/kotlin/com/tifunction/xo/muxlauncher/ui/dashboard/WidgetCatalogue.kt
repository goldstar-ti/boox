package com.tifunction.xo.muxlauncher.ui.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.tifunction.xo.muxlauncher.calendar.rememberEvents
import com.tifunction.xo.muxlauncher.dashboard.MinSize
import com.tifunction.xo.muxlauncher.dashboard.Placement
import com.tifunction.xo.muxlauncher.mux.LocalMux
import com.tifunction.xo.muxlauncher.settings.Settings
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
) {
    /** The widget's cells on the screen's grid, for a widget that is one component. */
    val modifier: Modifier get() = Modifier.cell(column, row, width, height)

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
)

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
    "date" -> listOf(WidgetOption("form", listOf("header", "long", "short")), WidgetOption("align", listOf("start", "end")))
    "habits" -> listOf(WidgetOption("days", listOf("down", "across")))
    "routine" -> listOf(WidgetOption("layout", listOf("row", "grid")))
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
    else -> widgetOptions(kind, emptyList()).firstOrNull { it.key == key }?.values?.firstOrNull() ?: ""
}

/** The smallest size of [kind], from config.yaml launcher.dashboard.widgets. A kind it does not list can be 1 by 1. */
fun minSize(settings: Settings, kind: String): MinSize =
    settings.launcher.dashboard.widgets[kind]?.min?.let { MinSize(it[0], it[1]) } ?: MinSize(1, 1)

/** The size a new widget of [kind] takes. */
fun newSize(settings: Settings, kind: String): Pair<Int, Int> =
    settings.launcher.dashboard.widgets[kind]?.size?.let { it[0] to it[1] } ?: (6 to 4)

// The notebooks (20 cells), a clear cell and a column of apps (8 cells), side by side.
private const val NOTEBOOKS_BESIDE = 29

/** Draws the widget at [spot]. */
@Composable
fun DashboardWidget(spot: WidgetSpot) {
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
