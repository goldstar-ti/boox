package com.tifunction.xo.muxlauncher.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import com.tifunction.xo.muxlauncher.dashboard.Area
import com.tifunction.xo.muxlauncher.dashboard.Dashboard
import com.tifunction.xo.muxlauncher.dashboard.DashboardSet
import com.tifunction.xo.muxlauncher.dashboard.DashboardStore
import com.tifunction.xo.muxlauncher.dashboard.HOME_DASHBOARD
import com.tifunction.xo.muxlauncher.dashboard.Placement
import com.tifunction.xo.muxlauncher.dashboard.boardPreset
import com.tifunction.xo.muxlauncher.dashboard.drawable
import com.tifunction.xo.muxlauncher.dashboard.freeId
import com.tifunction.xo.muxlauncher.dashboard.homePlacements
import com.tifunction.xo.muxlauncher.pattern.patternLook
import com.tifunction.xo.muxlauncher.settings.Settings
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.home.RailScreen
import com.tifunction.xo.muxlauncher.ui.screen.LocalNavigator
import com.tifunction.xo.muxlauncher.ui.screen.Navigator
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.widgets.LocalWidgetLook
import com.tifunction.xo.muxlauncher.ui.widgets.TabButton
import com.tifunction.xo.muxlauncher.ui.widgets.ViewTitle
import com.tifunction.xo.muxlauncher.ui.widgets.widgetLook

/**
 * The dashboard the screen shows now, or null when the screen is not a dashboard: Home's when
 * config.yaml dashboard.home is on, or the one the Boards screen has open. MainActivity asks
 * before drawing the frame, since a dashboard may hide the header and the rail.
 */
fun dashboardOnScreen(set: DashboardSet, navigator: Navigator, settings: Settings): Dashboard? = when (navigator.screen) {
    RailScreen.Home -> if (settings.launcher.dashboard.home) set.find(HOME_DASHBOARD) else null
    RailScreen.Boards -> boards(set).let { all -> all.firstOrNull { it.id == navigator.board } ?: all.firstOrNull() }
    else -> null
}

/** The dashboards of the Boards screen: all but Home's. */
fun boards(set: DashboardSet): List<Dashboard> = set.dashboards.filter { it.id != HOME_DASHBOARD }

/** Home as a dashboard: the owner's, or the Home drawn before dashboards until the owner edits it. */
@Composable
fun HomeDashboard(area: ScreenArea) {
    val env = LocalLauncher.current
    val context = LocalContext.current
    val set = DashboardStore.all(context)
    val saved = set.find(HOME_DASHBOARD)
    val dashboard = saved ?: Dashboard(id = HOME_DASHBOARD, name = env.settings.text.get("dashboard", "home_name"))
    val mux = env.settings.launcher.mux.enabled
    DashboardBody(dashboard, area, home = true, preset = { homePlacements(it, mux) })
}

/**
 * The Boards screen: the owner's other dashboards, one at a time, under a title with the
 * dashboard's name, arrows to the one before and after, Edit and New.
 */
@Composable
fun BoardsScreen(area: ScreenArea, fullScreen: Boolean = false) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val all = boards(DashboardStore.all(context))
    val index = all.indexOfFirst { it.id == navigator.board }.coerceAtLeast(0)
    val current = all.getOrNull(index)
    // A dashboard drawn full screen has the whole grid, with no title over it.
    val preset = { at: ScreenArea -> current?.let { boardPreset(it.id) }?.let { if (at.landscape) it.landscape else it.portrait }.orEmpty() }
    if (fullScreen && current != null) {
        DashboardBody(current, area, home = false, preset = preset)
        return
    }

    val newBoard = {
        val set = DashboardStore.all(context)
        val id = freeId("board", set.dashboards.map { it.id })
        val name = text.get("dashboard", "new_name", mapOf("number" to "${boards(set).size + 1}"))
        DashboardStore.save(context, set.put(Dashboard(id = id, name = name)))
        navigator.board = id
        navigator.editing = true
    }

    // The title: name and pager on the left, Edit and New on the right, each 6 cells.
    val buttons = 13
    val titleWidth = (area.columns - buttons - 1).coerceAtLeast(6)
    val turn = { by: Int -> if (all.isNotEmpty()) navigator.board = all[(index + by + all.size) % all.size].id }
    ViewTitle(
        title = current?.name ?: text.get("dashboard", "boards_title"),
        right = if (all.size > 1) text.get("dashboard", "board_count", mapOf("number" to "${index + 1}", "count" to "${all.size}")) else "",
        previousLabel = text.get("dashboard", "previous_board"),
        nextLabel = text.get("dashboard", "next_board"),
        onPrevious = if (all.size > 1) ({ turn(-1) }) else null,
        onNext = if (all.size > 1) ({ turn(1) }) else null,
        modifier = Modifier.cell(area.firstColumn, area.firstRow, titleWidth, 2),
    )
    if (current != null && !navigator.editing) {
        TabButton(
            label = text.get("dashboard", "edit"),
            selected = false,
            onClick = { navigator.editing = true },
            modifier = Modifier.cell(area.lastColumn - buttons + 1, area.firstRow, 6, 2),
        )
    }
    TabButton(
        label = text.get("dashboard", "new"),
        selected = false,
        onClick = newBoard,
        modifier = Modifier.cell(area.lastColumn - 5, area.firstRow, 6, 2),
    )

    val body = area.copy(firstRow = area.firstRow + 2)
    if (current == null) {
        Box(Modifier.cell(body.firstColumn, body.firstRow, body.columns, 2), contentAlignment = Alignment.CenterStart) {
            LText(text.get("dashboard", "no_boards"), role = "body")
        }
        return
    }
    DashboardBody(current, body, home = false, preset = preset)
}

/**
 * A dashboard's widgets in [area], and the editor over them while the owner edits. [preset]
 * gives the widgets for an orientation the owner has not laid out yet.
 */
@Composable
fun DashboardBody(dashboard: Dashboard, area: ScreenArea, home: Boolean, preset: (ScreenArea) -> List<Placement>) {
    val env = LocalLauncher.current
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val settings = env.settings
    val landscape = area.landscape
    val placements = dashboard.placements(landscape).ifEmpty { preset(area) }
    val shown = drawable(placements, Area(area.columns, area.rows)) { minSize(settings, it) }

    // The dashboard's background pattern, drawn first so everything lies over it.
    val background = patternLook(dashboard.background, settings, env.cellPx, underText = false, onInk = false)
    DashboardBackground(area, background)

    // Press and hold an empty cell to edit. Drawn first, so the widgets lie over it and keep their own taps.
    Box(
        Modifier
            .cell(area.firstColumn, area.firstRow, area.columns, area.rows)
            .pointerInput(Unit) { detectTapGestures(onLongPress = { navigator.editing = true }) },
    )

    if (shown.isEmpty() && !navigator.editing) {
        Box(Modifier.cell(area.firstColumn, area.firstRow, area.columns, 2), contentAlignment = Alignment.CenterStart) {
            LText(settings.text.get("dashboard", "empty"), role = "body")
        }
    }

    val defaults = settings.launcher.dashboard.style
    val inverted = remember(env) { env.inverted() }
    for (p in shown) {
        key(p.id) {
            val look = widgetLook(defaults, p.style, env.rules, env.cellPx, settings)
            val column = area.firstColumn + p.column - 1
            val row = area.firstRow + p.row - 1
            if (p.option("tone", "paper") == "ink") {
                // Tone ink: the widget's cells are filled with ink, and the widget is drawn with
                // ink and paper swapped, a cell in from each side when it is wide enough to spare them.
                Box(Modifier.cell(column, row, p.width, p.height).background(env.colours.ink))
                val inset = if (p.width - 2 >= minSize(settings, p.widget).width) 1 else 0
                val spot = WidgetSpot(p, column + inset, row, p.width - 2 * inset, p.height, landscape, look)
                CompositionLocalProvider(LocalLauncher provides inverted, LocalWidgetLook provides look) {
                    WidgetBackdrop(spot, overBackground = background != null)
                    DashboardWidget(spot)
                }
            } else {
                val spot = WidgetSpot(p, column, row, p.width, p.height, landscape, look)
                WidgetBackdrop(spot, overBackground = background != null)
                CompositionLocalProvider(LocalWidgetLook provides look) { DashboardWidget(spot) }
            }
        }
    }

    if (navigator.editing) {
        DashboardEditor(
            dashboard = dashboard,
            placements = placements,
            area = area,
            home = home,
            onChange = { DashboardStore.put(context, it) },
            onDelete = {
                DashboardStore.save(context, DashboardStore.all(context).remove(dashboard.id))
                navigator.editing = false
                navigator.board = ""
            },
            onDone = { navigator.editing = false },
        )
    }
}
