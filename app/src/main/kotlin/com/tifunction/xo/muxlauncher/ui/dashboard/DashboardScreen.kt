package com.tifunction.xo.muxlauncher.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.tifunction.xo.muxlauncher.ui.ruleEdges
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.CellGrid
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.home.RailScreen
import com.tifunction.xo.muxlauncher.ui.screen.LocalNavigator
import com.tifunction.xo.muxlauncher.ui.screen.Navigator
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.widgets.LocalWidgetLook
import com.tifunction.xo.muxlauncher.ui.widgets.PickerButton
import com.tifunction.xo.muxlauncher.ui.widgets.PickerList
import com.tifunction.xo.muxlauncher.ui.widgets.TabButton
import com.tifunction.xo.muxlauncher.ui.widgets.pickerCells
import com.tifunction.xo.muxlauncher.ui.widgets.ViewTitle
import com.tifunction.xo.muxlauncher.ui.widgets.longPress
import com.tifunction.xo.muxlauncher.ui.widgets.swatchColour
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

    // The title: name and pager on the left; Full screen (7 cells), Edit and New (6 each) on the right.
    val buttons = 21
    val titleWidth = (area.columns - buttons - 1).coerceAtLeast(6)
    val turn = { by: Int -> if (all.isNotEmpty()) navigator.board = all[(index + by + all.size) % all.size].id }
    // The picker: every dashboard by name, wide enough for the longest name (owner, 22 Dec 2026).
    // The pager and the count stand after it.
    val names = all.map { it.name }
    var picking by remember { mutableStateOf(false) }
    val pickerWidth = if (current != null) pickerCells(names).coerceAtMost(titleWidth - 8) else 0
    if (current != null) {
        PickerButton(
            name = current.name,
            open = picking,
            description = text.get("dashboard", "pick_board"),
            column = area.firstColumn,
            row = area.firstRow,
            width = pickerWidth,
            onClick = { picking = !picking },
        )
    }
    val titleStart = area.firstColumn + if (current != null) pickerWidth + 1 else 0
    ViewTitle(
        title = if (current != null) "" else text.get("dashboard", "boards_title"),
        right = if (all.size > 1) text.get("dashboard", "board_count", mapOf("number" to "${index + 1}", "count" to "${all.size}")) else "",
        previousLabel = text.get("dashboard", "previous_board"),
        nextLabel = text.get("dashboard", "next_board"),
        onPrevious = if (all.size > 1) ({ turn(-1) }) else null,
        onNext = if (all.size > 1) ({ turn(1) }) else null,
        modifier = Modifier.cell(titleStart, area.firstRow, titleWidth - (titleStart - area.firstColumn), 2),
    )
    if (current != null) {
        // Full screen hides the header and the rail round this dashboard; the arrow in its corner
        // (or the wheel's) shows them again, with this button on, and a tap here turns it off.
        TabButton(
            label = text.get("dashboard", "full_screen"),
            selected = current.chrome == "none",
            onClick = {
                DashboardStore.put(context, current.copy(chrome = if (current.chrome == "none") "full" else "none"))
                navigator.chromeShown = false
            },
            modifier = Modifier.cell(area.lastColumn - buttons + 1, area.firstRow, 7, 2),
        )
    }
    if (current != null && !navigator.editing) {
        TabButton(
            label = text.get("dashboard", "edit"),
            selected = false,
            onClick = { navigator.editing = true },
            modifier = Modifier.cell(area.lastColumn - 12, area.firstRow, 6, 2),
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
    if (picking) {
        PickerList(
            names = names,
            chosen = index,
            column = area.firstColumn,
            row = area.firstRow + 2,
            width = pickerWidth,
            screenColumns = area.lastColumn,
            screenRows = area.lastRow,
            onPick = {
                navigator.board = all[it].id
                picking = false
            },
            onClose = { picking = false },
        )
    }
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
    // The dashboard's colour lies under its pattern (owner, 22 Dec 2026).
    val background = patternLook(dashboard.background, settings, env.cellPx, underText = false, onInk = false)
    val fill = swatchColour(dashboard.fill, settings)
    fill?.let { Box(Modifier.cell(area.firstColumn, area.firstRow, area.columns, area.rows).background(it)) }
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
    val mirrored = settings.launcher.look.hand == "left"
    for (p in shown) {
        key(p.id) {
            val look = widgetLook(styleDefaults(p.widget, defaults), p.style, env.rules, env.cellPx, settings)
            val column = area.firstColumn + p.column - 1
            val row = area.firstRow + p.row - 1
            val ink = p.option("tone", "paper") == "ink"
            // Each widget is drawn on a grid of its own, from 1 at its top left, inside a box on
            // the screen's grid. The box takes a press held anywhere on the widget, even on a
            // row or a button, and opens the editor with the widget selected (owner, 22 Dec 2026).
            Box(
                Modifier
                    .cell(column, row, p.width, p.height)
                    // Tone ink: the widget's cells are filled with ink, and the widget is drawn with
                    // ink and paper swapped, a cell in from each side when it is wide enough to spare them.
                    .then(if (ink) Modifier.background(env.colours.ink) else Modifier)
                    // The colour the owner chose behind the widget, over the ink of tone ink.
                    .then(look.fill?.let { Modifier.background(it) } ?: Modifier)
                    // Tone ink: the border goes round the ink block, not a cell inside it, in the
                    // colour chosen for it, else the ink, so by default the block is its own edge.
                    .then(if (ink && p.widget !in selfFramedKinds) look.border?.let { Modifier.ruleEdges(it, look.borderColour ?: env.colours.ink, top = true) } ?: Modifier else Modifier)
                    .then(if (p.widget in noLongPressKinds) Modifier else Modifier.longPress { navigator.editWidget(p.id) }),
            ) {
                CellGrid(env.cellPx, Modifier.fillMaxSize(), mirrored = mirrored) {
                    val inset = if (ink && p.width - 2 >= minSize(settings, p.widget).width) 1 else 0
                    val inner = if (ink && p.widget !in selfFramedKinds) look.withoutBorder() else look
                    val spot = WidgetSpot(p, 1 + inset, 1, p.width - 2 * inset, p.height, landscape, inner, originColumn = column - 1, originRow = row - 1)
                    CompositionLocalProvider(LocalLauncher provides if (ink) inverted else env, LocalWidgetLook provides inner) {
                        WidgetBackdrop(spot, overBackground = (background != null || fill != null) && look.fill == null)
                        DashboardWidget(spot)
                    }
                }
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
