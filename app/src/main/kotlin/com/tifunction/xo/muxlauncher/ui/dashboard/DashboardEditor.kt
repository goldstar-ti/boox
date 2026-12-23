package com.tifunction.xo.muxlauncher.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.tifunction.xo.muxlauncher.settings.SliderConfig
import com.tifunction.xo.muxlauncher.ui.screen.LocalNavigator
import com.tifunction.xo.muxlauncher.ui.widgets.tap
import com.tifunction.xo.muxlauncher.ui.widgets.SliderControl
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.tifunction.xo.muxlauncher.dashboard.Area
import com.tifunction.xo.muxlauncher.dashboard.Dashboard
import com.tifunction.xo.muxlauncher.dashboard.DateLine
import com.tifunction.xo.muxlauncher.dashboard.boardPreset
import com.tifunction.xo.muxlauncher.dashboard.LineChoice
import com.tifunction.xo.muxlauncher.dashboard.Placement
import com.tifunction.xo.muxlauncher.dashboard.StyleChoice
import com.tifunction.xo.muxlauncher.dashboard.firstFreeSpot
import com.tifunction.xo.muxlauncher.dashboard.fits
import com.tifunction.xo.muxlauncher.dashboard.freeId
import com.tifunction.xo.muxlauncher.dashboard.moved
import com.tifunction.xo.muxlauncher.dashboard.resized
import com.tifunction.xo.muxlauncher.settings.TextCatalogue
import com.tifunction.xo.muxlauncher.status.IndicatorGroup
import com.tifunction.xo.muxlauncher.status.Indicators
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.ruleBottom
import com.tifunction.xo.muxlauncher.ui.cornerMarks
import com.tifunction.xo.muxlauncher.ui.ruleEdges
import com.tifunction.xo.muxlauncher.ui.ruleTop
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.widgets.TabButton
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp
import com.tifunction.xo.muxlauncher.ui.widgets.widgetLook
import kotlin.math.roundToInt

// Editing a dashboard on the tablet. Every widget gets a dashed outline; a tap selects one,
// which then has a heavy outline and a black square at its bottom right corner. Drag the
// widget to move it and drag the square to resize it: while the pen moves, only an outline
// shows where it will land, drawn solid where it fits and dotted where it does not, so the
// panel redraws a frame and not the widgets. Lifting the pen puts the widget there if it fits.
// The bar along the bottom (or the top, when the selected widget is at the bottom) opens the
// panels: Add, Widget (its place, header, lines and options), Dashboard, and Done. A press held
// on a widget, here or on the dashboard itself, selects it and opens its panel.
//
// The panel is tinted (dashboard.panel.tint) so it reads as the editor, not as a widget. Drag its
// top strip to move it and the black square at its bottom right to resize it; it opens where it
// was left until the launcher restarts. Each setting has its name and, under it, a line or two
// from text.yaml dashboard_help that says what it does.
//
// Every change is saved at once, so there is no Save and nothing to lose.

/**
 * The editor over a dashboard's widgets in [area]. [placements] are the widgets in this
 * orientation. [onChange] saves the dashboard; [onDelete] removes it; [onDone] ends editing.
 */
@Composable
fun DashboardEditor(
    dashboard: Dashboard,
    placements: List<Placement>,
    area: ScreenArea,
    home: Boolean,
    onChange: (Dashboard) -> Unit,
    onDelete: () -> Unit,
    onDone: () -> Unit,
) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val grid = Area(area.columns, area.rows)
    val mirrored = env.settings.launcher.look.hand == "left"

    val navigator = LocalNavigator.current
    // A press held on a widget opened the editor: start with it selected and its panel open.
    val target = remember { navigator.takeEditTarget() }
    var selectedId by remember { mutableStateOf(target) }
    var panel by remember { mutableStateOf(if (target != null) "widget" else "") }
    var preview by remember { mutableStateOf<Placement?>(null) }
    val selected = placements.firstOrNull { it.id == selectedId }

    // The latest list, for gestures that started on an earlier one.
    val current by rememberUpdatedState(placements)
    val save = { list: List<Placement> -> onChange(dashboard.withPlacements(area.landscape, list)) }
    val update = { p: Placement -> save(current.map { if (it.id == p.id) p else it }) }

    fun col(c: Int) = area.firstColumn + c - 1
    fun row(r: Int) = area.firstRow + r - 1

    // Outlines, and the taps and drags on them.
    for (p in placements) {
        val isSelected = p.id == selectedId
        // The selected widget is marked at its corners, outside it, so its own border shows as it is.
        Box(
            Modifier
                .cell(col(p.column), row(p.row), p.width, p.height)
                .then(
                    if (isSelected) {
                        Modifier.cornerMarks(env.rules.group, env.colours.ink, env.cellPx.toFloat())
                    } else {
                        Modifier.ruleEdges(env.rules.part, env.colours.ink, top = true)
                    },
                )
                .pointerInput(p.id) {
                    detectTapGestures(
                        onTap = { selectedId = p.id },
                        onLongPress = {
                            selectedId = p.id
                            panel = "widget"
                        },
                    )
                }
                .then(
                    if (!isSelected) {
                        Modifier
                    } else {
                        Modifier.pointerInput(p.id, "move") {
                            var travel = Offset.Zero
                            detectDragGestures(
                                onDragStart = { travel = Offset.Zero },
                                onDragEnd = {
                                    preview?.let { landing -> if (fits(landing, current, grid)) update(landing) }
                                    preview = null
                                },
                                onDragCancel = { preview = null },
                            ) { change, amount ->
                                change.consume()
                                travel += amount
                                val start = current.firstOrNull { it.id == p.id } ?: return@detectDragGestures
                                val dc = (travel.x / env.cellPx).roundToInt() * if (mirrored) -1 else 1
                                val dr = (travel.y / env.cellPx).roundToInt()
                                val landing = start.copy(column = start.column + dc, row = start.row + dr)
                                // Only a change of cell redraws, so the panel is not asked to refresh for every pixel.
                                if (landing != preview) preview = landing
                            }
                        }
                    },
                ),
        )
    }

    // The resize square at the selected widget's bottom right corner, 2 by 2 cells.
    if (selected != null && selected.width >= 2 && selected.height >= 2) {
        val min = minSize(env.settings, selected.widget)
        Box(
            Modifier
                .cell(col(selected.lastColumn - 1), row(selected.lastRow - 1), 2, 2)
                .background(env.colours.ink)
                .pointerInput(selected.id, "size") {
                    var travel = Offset.Zero
                    detectDragGestures(
                        onDragStart = { travel = Offset.Zero },
                        onDragEnd = {
                            preview?.let { landing -> if (fits(landing, current, grid)) update(landing) }
                            preview = null
                        },
                        onDragCancel = { preview = null },
                    ) { change, amount ->
                        change.consume()
                        travel += amount
                        val start = current.firstOrNull { it.id == selected.id } ?: return@detectDragGestures
                        val dc = (travel.x / env.cellPx).roundToInt() * if (mirrored) -1 else 1
                        val dr = (travel.y / env.cellPx).roundToInt()
                        val landing = start.copy(width = maxOf(min.width, start.width + dc), height = maxOf(min.height, start.height + dr))
                        if (landing != preview) preview = landing
                    }
                },
        )
    }

    // Where the widget will land: solid where it fits, dotted where it does not.
    preview?.let { p ->
        val ok = fits(p, placements, grid)
        val inside = p.copy(
            column = p.column.coerceIn(1, grid.columns),
            row = p.row.coerceIn(1, grid.rows),
        ).let { it.copy(width = minOf(it.width, grid.columns - it.column + 1), height = minOf(it.height, grid.rows - it.row + 1)) }
        Box(
            Modifier
                .cell(col(inside.column), row(inside.row), inside.width, inside.height)
                .ruleEdges(if (ok) env.rules.group else env.rules.empty, env.colours.ink, top = true),
        )
    }

    // The bar: along the bottom, or along the top when the selected widget reaches the bottom rows.
    val barAtTop = selected != null && selected.lastRow > grid.rows - 4
    val barRow = if (barAtTop) area.firstRow else area.lastRow - 1
    // Full screen hides the header and the rail while editing, and shows them again (owner, 22 Dec 2026).
    val labels = listOf("add", "widget", "board", "full", "done")
    val buttonWidth = minOf(8, (area.columns - (labels.size - 1)) / labels.size)
    Box(
        Modifier
            .cell(area.firstColumn, barRow, area.columns, 2)
            .background(env.colours.paper)
            .then(if (barAtTop) Modifier.ruleBottom(env.rules.frame, env.colours.ink) else Modifier.ruleTop(env.rules.frame, env.colours.ink))
            .pointerInput(Unit) { detectTapGestures { } },
    )
    labels.forEachIndexed { index, key ->
        val enabled = key != "widget" || selected != null
        TabButton(
            label = text.get("dashboard", "bar_$key"),
            selected = if (key == "full") navigator.editFullScreen else panel == key,
            onClick = {
                when {
                    key == "done" -> onDone()
                    key == "full" -> navigator.editFullScreen = !navigator.editFullScreen
                    !enabled -> {}
                    else -> panel = if (panel == key) "" else key
                }
            },
            modifier = Modifier.cell(area.firstColumn + index * (buttonWidth + 1), barRow, buttonWidth, 2),
        )
    }

    if (panel.isEmpty()) return

    // The panel: where the owner left it, or on the side away from the selected widget, kept clear of the bar.
    val config = env.settings.launcher.dashboard.panel
    val top = if (barAtTop) area.firstRow + 2 else area.firstRow
    val bottom = if (barAtTop) area.lastRow else area.lastRow - 2
    val room = PanelRoom(area.firstColumn, area.lastColumn, top, bottom, config.minWidth, config.minHeight)
    val place = room.fit(
        navigator.editorPanel?.let { PanelPlace(it[0], it[1], it[2], it[3]) } ?: run {
            val width = minOf(config.width, area.columns)
            val onRight = selected == null || (selected.column + selected.width / 2) <= grid.columns / 2
            PanelPlace(if (onRight) area.lastColumn - width + 1 else area.firstColumn, top, width, config.height)
        },
    )
    var panelPreview by remember { mutableStateOf<PanelPlace?>(null) }
    val keep = { next: PanelPlace -> navigator.editorPanel = room.fit(next).let { listOf(it.column, it.row, it.width, it.height) } }

    // Rolled up, the panel is its top strip alone; the arrow on the strip brings it back at its size.
    var rolled by remember { mutableStateOf(false) }
    val shownHeight = if (rolled) 2 else place.height
    // Taps on the panel's own space go nowhere, so they never reach the widgets under it.
    Box(
        Modifier
            .cell(place.column, place.row, place.width, shownHeight)
            .background(env.colours.paper)
            .background(env.colours.ink.copy(alpha = config.tint.toFloat()))
            .ruleEdges(env.rules.frame, env.colours.ink, top = true)
            .pointerInput(Unit) { detectTapGestures { } },
    )
    // The top strip carries the panel's title: drag it to move the panel.
    val title = when (panel) {
        "add" -> text.get("dashboard", "add_title")
        "widget" -> selected?.let { it.title.ifEmpty { text.get("dashboard_widgets", it.widget) } } ?: ""
        "board" -> text.get("dashboard", "board_title")
        else -> ""
    }
    PanelHandle(
        title = title,
        rolled = rolled,
        onRoll = { rolled = !rolled },
        onClose = { panel = "" },
        modifier = Modifier.cell(place.column, place.row, place.width, 2),
        onDrag = { dc, dr -> panelPreview = room.fit(place.copy(column = place.column + dc * if (mirrored) -1 else 1, row = place.row + dr)) },
        onEnd = {
            panelPreview?.let(keep)
            panelPreview = null
        },
    )
    if (!rolled) Column(
        Modifier
            .cell(place.column, place.row + 2, place.width, place.height - 2)
            .clipToBounds()
            .padding(horizontal = cellsDp(0.5)),
    ) {
        when (panel) {
            "add" -> AddPanel(text, widthCells = place.width - 1.0, heightCells = place.height - 2.0, onAdd = { kind ->
                val (w, h) = newSize(env.settings, kind)
                val min = minSize(env.settings, kind)
                // The new size if there is room for it, otherwise the smallest.
                val spot = firstFreeSpot(minOf(w, grid.columns), minOf(h, grid.rows), current, grid)?.let { it to (minOf(w, grid.columns) to minOf(h, grid.rows)) }
                    ?: firstFreeSpot(min.width, min.height, current, grid)?.let { it to (min.width to min.height) }
                if (spot != null) {
                    val (at, size) = spot
                    val added = Placement(
                        id = freeId(kind, current.map { it.id }),
                        widget = kind,
                        column = at.first,
                        row = at.second,
                        width = size.first,
                        height = size.second,
                    )
                    save(current + added)
                    selectedId = added.id
                    panel = "widget"
                } else {
                    panel = "full"
                }
            })
            "full" -> PanelTitle(text.get("dashboard", "no_room"))
            "widget" -> if (selected != null) {
                WidgetPanel(
                    p = selected,
                    others = placements,
                    grid = grid,
                    onChange = update,
                    onRemove = {
                        save(current.filterNot { it.id == selected.id })
                        selectedId = null
                        panel = ""
                    },
                )
            }
            "board" -> BoardPanel(
                dashboard = dashboard,
                home = home,
                onChange = onChange,
                onReset = { onChange(dashboard.withPlacements(area.landscape, emptyList())); selectedId = null },
                onDelete = onDelete,
            )
        }
    }
    // The square at the bottom right: drag it to resize the panel.
    if (!rolled) Box(
        Modifier
            .cell(place.column + place.width - 2, place.row + place.height - 2, 2, 2)
            .background(env.colours.ink)
            .semantics { contentDescription = text.get("dashboard", "panel_resize") }
            .pointerInput(place) {
                var travel = Offset.Zero
                detectDragGestures(
                    onDragStart = { travel = Offset.Zero },
                    onDragEnd = {
                        panelPreview?.let(keep)
                        panelPreview = null
                    },
                    onDragCancel = { panelPreview = null },
                ) { change, amount ->
                    change.consume()
                    travel += amount
                    val dc = (travel.x / env.cellPx).roundToInt() * if (mirrored) -1 else 1
                    val dr = (travel.y / env.cellPx).roundToInt()
                    val next = room.fit(place.copy(width = place.width + dc, height = place.height + dr))
                    if (next != panelPreview) panelPreview = next
                }
            },
    )
    // Where the panel will land while it is dragged.
    panelPreview?.let { next ->
        Box(Modifier.cell(next.column, next.row, next.width, if (rolled) 2 else next.height).ruleEdges(env.rules.group, env.colours.ink, top = true))
    }
}

/** The panel's place on the screen's grid, in cells. */
data class PanelPlace(val column: Int, val row: Int, val width: Int, val height: Int)

/** The cells the panel may take, and its least size. Pure, for the tests. */
data class PanelRoom(val firstColumn: Int, val lastColumn: Int, val firstRow: Int, val lastRow: Int, val minWidth: Int, val minHeight: Int) {
    /** [place] made no smaller than the least and no larger than the room, then moved inside it. */
    fun fit(place: PanelPlace): PanelPlace {
        val columns = lastColumn - firstColumn + 1
        val rows = lastRow - firstRow + 1
        val width = place.width.coerceIn(minOf(minWidth, columns), columns)
        val height = place.height.coerceIn(minOf(minHeight, rows), rows)
        return PanelPlace(
            column = place.column.coerceIn(firstColumn, lastColumn - width + 1),
            row = place.row.coerceIn(firstRow, lastRow - height + 1),
            width = width,
            height = height,
        )
    }
}

/**
 * The panel's top strip, in ink: the panel's title, then a triangle that rolls the panel up to
 * this strip (pointing down when rolled up, to bring it back) and a cross that closes it.
 * [onDrag] gets the cells moved so far.
 */
@Composable
private fun PanelHandle(
    title: String,
    rolled: Boolean,
    onRoll: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier,
    onDrag: (Int, Int) -> Unit,
    onEnd: () -> Unit,
) {
    val env = LocalLauncher.current
    val text = env.settings.text
    Row(
        modifier
            .background(env.colours.ink)
            .pointerInput(Unit) {
                var travel = Offset.Zero
                detectDragGestures(
                    onDragStart = { travel = Offset.Zero },
                    onDragEnd = onEnd,
                    onDragCancel = onEnd,
                ) { change, amount ->
                    change.consume()
                    travel += amount
                    onDrag((travel.x / env.cellPx).roundToInt(), (travel.y / env.cellPx).roundToInt())
                }
            }
            .padding(start = cellsDp(0.5)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LText(title, role = "label", color = env.colours.paper, modifier = Modifier.weight(1f))
        // Drawn, not typed: the font has no triangles or cross of its own, and the fallback's
        // differ in size. Each mark fills the same square (owner, 22 Dec 2026).
        for ((mark, action) in listOf(
            (if (rolled) "down" else "up") to onRoll,
            "close" to onClose,
        )) {
            val words = text.get("dashboard", when (mark) { "down" -> "panel_restore"; "up" -> "panel_roll_up"; else -> "panel_close" })
            Box(
                Modifier.width(cellsDp(2)).fillMaxHeight().tap(action).semantics { contentDescription = words },
                contentAlignment = Alignment.Center,
            ) {
                PanelMark(mark, env.colours.paper, env.rules.frame.widthPx.toFloat(), Modifier.size(cellsDp(PANEL_MARK)))
            }
        }
    }
}

/** A solid triangle pointing "up" or "down", or a "close" cross, filling [modifier]'s square. */
@Composable
private fun PanelMark(mark: String, colour: androidx.compose.ui.graphics.Color, strokePx: Float, modifier: Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val w = size.width
        val h = size.height
        when (mark) {
            "close" -> {
                drawLine(colour, Offset(0f, 0f), Offset(w, h), strokePx)
                drawLine(colour, Offset(w, 0f), Offset(0f, h), strokePx)
            }
            else -> {
                val path = androidx.compose.ui.graphics.Path().apply {
                    if (mark == "up") {
                        moveTo(w / 2, 0f); lineTo(w, h); lineTo(0f, h)
                    } else {
                        moveTo(0f, 0f); lineTo(w, 0f); lineTo(w / 2, h)
                    }
                    close()
                }
                drawPath(path, colour)
            }
        }
    }
}

// The square each mark on the panel's top strip fills, in cells.
private const val PANEL_MARK = 0.9

@Composable
internal fun PanelTitle(words: String) {
    val env = LocalLauncher.current
    Box(Modifier.fillMaxWidth().height(cellsDp(2)).ruleBottom(env.rules.row, env.colours.ink), contentAlignment = Alignment.CenterStart) {
        LText(words, role = "heading")
    }
}

/**
 * Every kind of widget, in as many columns as the panel's width takes and a page at a time, since
 * nothing scrolls: with every kind listed one a row, the list ran past the panel's foot and the
 * kinds added last (the indicators, the header) could not be reached. A tap adds one in the first
 * place it fits.
 */
@Composable
private fun AddPanel(text: TextCatalogue, widthCells: Double, heightCells: Double, onAdd: (String) -> Unit) {
    val rowCells = LocalLauncher.current.settings.launcher.dashboard.panel.row + PANEL_BUTTON_GAP
    val layout = addPanelLayout(widgetKinds.size, widthCells, heightCells, rowCells)
    var page by remember { mutableStateOf(0) }
    val shown = page.coerceIn(0, layout.pages - 1)
    val onPage = widgetKinds.drop(shown * layout.perPage).take(layout.perPage)
    // Down the first column, then down the next, so the list reads in the order widgetKinds gives it.
    val down = (onPage.size + layout.columns - 1) / layout.columns
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(cellsDp(0.5))) {
            for (column in onPage.chunked(maxOf(1, down))) {
                Column(Modifier.weight(1f)) {
                    for (kind in column) PanelButton(text.get("dashboard_widgets", kind), onClick = { onAdd(kind) })
                }
            }
            repeat(layout.columns - onPage.chunked(maxOf(1, down)).size) { Spacer(Modifier.weight(1f)) }
        }
        // The pager at the foot, so it stays in one place from page to page.
        Spacer(Modifier.weight(1f))
        if (layout.pages > 1) {
            Row(Modifier.fillMaxWidth().height(panelRow()), verticalAlignment = Alignment.CenterVertically) {
                TabButton(text.get("dashboard", "add_previous"), selected = false, onClick = { page = (shown - 1 + layout.pages) % layout.pages }, modifier = Modifier.weight(1f).fillMaxHeight())
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    LText(text.get("dashboard", "add_page", mapOf("page" to "${shown + 1}", "pages" to "${layout.pages}")), role = "label")
                }
                TabButton(text.get("dashboard", "add_next"), selected = false, onClick = { page = (shown + 1) % layout.pages }, modifier = Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

/** The gap under each of the panel's buttons, in cells (PanelButton's spacer). */
private const val PANEL_BUTTON_GAP = 0.25

/** The height of a row of buttons in the panel (dashboard.panel.row). */
@Composable
internal fun panelRow(): Dp = cellsDp(LocalLauncher.current.settings.launcher.dashboard.panel.row)

/** A row of the panel that does one thing when tapped. */
@Composable
private fun PanelButton(label: String, onClick: () -> Unit) {
    TabButton(label = label, selected = false, onClick = onClick, modifier = Modifier.fillMaxWidth().height(panelRow()))
    Spacer(Modifier.height(cellsDp(PANEL_BUTTON_GAP)))
}

/** What text.yaml dashboard_help says [key] does, or "" when it says nothing or the explanations are off. */
@Composable
internal fun helpFor(key: String): String {
    val settings = LocalLauncher.current.settings
    if (!settings.launcher.dashboard.panel.help || key !in settings.text.keys("dashboard_help")) return ""
    return settings.text.get("dashboard_help", key, mapOf("cap" to "${(settings.launcher.patterns.textCap * 100).roundToInt()}"))
}

/**
 * One setting: its name, and under it what it does ([help]), in a column on the left; its
 * controls on the right, one row under another. A gap (dashboard.panel.gap) follows it.
 */
@Composable
internal fun SettingGroup(label: String, help: String = "", content: @Composable () -> Unit) {
    val config = LocalLauncher.current.settings.launcher.dashboard.panel
    Row(Modifier.fillMaxWidth().padding(bottom = cellsDp(config.gap)), verticalAlignment = Alignment.Top) {
        Column(Modifier.width(cellsDp(config.label)).padding(end = cellsDp(0.5), top = cellsDp(0.25))) {
            if (label.isNotEmpty()) LText(label, role = "label")
            if (help.isNotEmpty()) LText(help, role = "meta", modifier = Modifier.padding(top = cellsDp(0.2)), maxLines = 4)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(cellsDp(0.25))) { content() }
    }
}

/** A setting's values side by side: the one in use is black. */
@Composable
internal fun ChoiceButtons(values: List<Pair<String, String>>, chosen: String, onPick: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().height(panelRow()), horizontalArrangement = Arrangement.spacedBy(cellsDp(0.25))) {
        for ((value, words) in values) {
            TabButton(label = words, selected = value == chosen, onClick = { onPick(value) }, modifier = Modifier.weight(1f).fillMaxHeight())
        }
    }
}

/** A setting with its values side by side, under its name and explanation. */
@Composable
internal fun ChoiceRow(label: String, values: List<Pair<String, String>>, chosen: String, help: String = "", onPick: (String) -> Unit) {
    SettingGroup(label, help) { ChoiceButtons(values, chosen, onPick) }
}

/** A line of text the owner types: the widget's title or the dashboard's name. */
@Composable
private fun TextRow(label: String, value: String, hint: String, help: String, onValue: (String) -> Unit) {
    val env = LocalLauncher.current
    SettingGroup(label, help) {
        Box(Modifier.fillMaxWidth().height(panelRow()).ruleBottom(env.rules.row, env.colours.ink), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) LText(hint, role = "body", color = env.colours.divider)
            BasicTextField(
                value = value,
                onValueChange = onValue,
                singleLine = true,
                textStyle = env.type.style("title").copy(color = env.colours.ink),
                cursorBrush = SolidColor(env.colours.ink),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Four arrows laid out as on a keyboard: up over left, down and right. Each moves the widget one
 * cell, when there is room for it there.
 */
@Composable
private fun ArrowPad(onMove: (Int, Int) -> Unit) {
    val text = LocalLauncher.current.settings.text
    val row = panelRow()
    @Composable
    fun Key(key: String, dc: Int, dr: Int) = TabButton(
        label = text.get("dashboard", "arrow_$key"),
        selected = false,
        onClick = { onMove(dc, dr) },
        modifier = Modifier.width(cellsDp(3.5)).height(row).semantics { contentDescription = text.get("dashboard", "move_$key") },
    )
    Column(verticalArrangement = Arrangement.spacedBy(cellsDp(0.25))) {
        Row(horizontalArrangement = Arrangement.spacedBy(cellsDp(0.25))) {
            Spacer(Modifier.width(cellsDp(3.5)))
            Key("up", 0, -1)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(cellsDp(0.25))) {
            Key("left", -1, 0)
            Key("down", 0, 1)
            Key("right", 1, 0)
        }
    }
}

/** The selected widget's panel, in tabs: its place and size, its header, its lines, its own options, and its patterns. */
@Composable
private fun WidgetPanel(p: Placement, others: List<Placement>, grid: Area, onChange: (Placement) -> Unit, onRemove: () -> Unit) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val dashboard = env.settings.launcher.dashboard
    var tab by remember { mutableStateOf("place") }
    val defaults = styleDefaults(p.widget, dashboard.style)
    val look = widgetLook(defaults, p.style, env.rules, env.cellPx)
    val min = minSize(env.settings, p.widget)
    val style = p.style
    fun restyle(change: StyleChoice) = onChange(p.copy(style = change))

    val tabs = buildList {
        add("place"); add("header"); add("lines")
        if (widgetOptions(p.widget, emptyList()).isNotEmpty()) add("options")
        add("colour")
        add("pattern")
    }
    Row(Modifier.fillMaxWidth().height(panelRow()).padding(top = cellsDp(0.25))) {
        for (key in tabs) {
            TabButton(label = text.get("dashboard", "tab_$key"), selected = tab == key, onClick = { tab = key }, modifier = Modifier.weight(1f).fillMaxHeight())
        }
    }
    Spacer(Modifier.height(cellsDp(dashboard.panel.gap)))

    // The pattern tab pages its own kinds; every other tab is paged by PagedRows when it is too tall.
    if (tab == "pattern") {
        WidgetPatternTab(p, look, onChange)
        return
    }
    PagedRows(key = "${p.id}/$tab", modifier = Modifier.fillMaxSize()) {
        when (tab) {
            "place" -> {
                SettingGroup(text.get("dashboard", "move"), helpFor("move")) {
                    ArrowPad { dc, dr -> onChange(moved(p, dc, dr, others, grid)) }
                }
                val (newWidth, newHeight) = newSize(env.settings, p.widget)
                SettingGroup(text.get("dashboard", "width_name"), helpFor("width")) {
                    SliderControl(
                        value = p.width.toDouble(),
                        default = newWidth.toDouble(),
                        config = SliderConfig(min.width.toDouble(), maxOf(min.width, grid.columns - p.column + 1).toDouble(), 1.0, 1.0),
                        onChange = { onChange(resized(p, it.roundToInt(), p.height, min, others, grid)) },
                        rowHeight = panelRow(),
                        unit = text.get("controls", "cells"),
                    )
                }
                SettingGroup(text.get("dashboard", "height_name"), helpFor("height")) {
                    SliderControl(
                        value = p.height.toDouble(),
                        default = newHeight.toDouble(),
                        config = SliderConfig(min.height.toDouble(), maxOf(min.height, grid.rows - p.row + 1).toDouble(), 1.0, 1.0),
                        onChange = { onChange(resized(p, p.width, it.roundToInt(), min, others, grid)) },
                        rowHeight = panelRow(),
                        unit = text.get("controls", "cells"),
                    )
                }
                PanelButton(text.get("dashboard", "remove"), onClick = onRemove)
            }
            "header" -> {
                ChoiceRow(
                    text.get("dashboard", "header"),
                    listOf("strip", "open", "none").map { it to text.get("dashboard", "header_$it") },
                    look.header,
                    helpFor("header"),
                ) { restyle(style.copy(header = it)) }
                TextRow(text.get("dashboard", "title"), p.title, text.get("dashboard_widgets", p.widget), helpFor("title")) { onChange(p.copy(title = it)) }
                if (look.header == "open") LineRows(text.get("dashboard", "header_rule"), helpFor("header_rule"), style.headerRule, look.headerRule) { restyle(style.copy(headerRule = it)) }
            }
            "lines" -> {
                LineRows(text.get("dashboard", "border"), helpFor("border"), style.border, look.border) { restyle(style.copy(border = it)) }
                // Only a widget made of rows has row lines, empty rows and a margin to set.
                if (p.widget in rowKinds) {
                    LineRows(text.get("dashboard", "dividers"), helpFor("dividers"), style.dividers, look.dividers) { restyle(style.copy(dividers = it)) }
                    LineRows(text.get("dashboard", "empty_rows"), helpFor("empty_rows"), style.emptyRows, look.emptyRows) { restyle(style.copy(emptyRows = it)) }
                    ChoiceRow(
                        text.get("dashboard", "inset"),
                        dashboard.insets.map { cellsWords(it) to cellsWords(it) },
                        cellsWords(style.inset ?: defaults.inset),
                        helpFor("inset"),
                    ) { picked -> restyle(style.copy(inset = dashboard.insets.first { cellsWords(it) == picked })) }
                }
                if (p.widget !in unpaddedKinds) {
                    SettingGroup(text.get("dashboard", "padding"), helpFor("padding")) {
                        SliderControl(
                            value = style.padding ?: defaults.padding,
                            default = defaults.padding,
                            config = env.settings.launcher.controls.padding,
                            onChange = { restyle(style.copy(padding = it)) },
                            rowHeight = panelRow(),
                            unit = text.get("controls", "cells"),
                        )
                    }
                }
                PanelButton(text.get("dashboard", "look_reset")) { restyle(StyleChoice()) }
            }
            "options" -> {
                for (option in widgetOptions(p.widget, muxListKeys(), env.settings.launcher.dashboard.lists)) {
                    // A help written for this kind of widget comes first; the option's own help is the fallback.
                    val help = helpFor("option_${option.key}_${p.widget}").ifEmpty { helpFor("option_${option.key}") }
                    val chosen = p.options[option.key] ?: optionStart(env.settings, p, option.key) ?: option.values.first()
                    fun pick(value: String) = onChange(p.copy(options = p.options + (option.key to value)))
                    if (p.widget == "indicator" && option.key == "item") {
                        IndicatorPicker(chosen, help, ::pick)
                    } else {
                        ChoiceRow(
                            text.get("dashboard_options", option.key),
                            option.values.map { it to optionWords(text, p.widget, option.key, it) },
                            chosen,
                            help,
                            ::pick,
                        )
                    }
                }
                if (p.widget == "date" && p.option("form", "header") == "lines") DateLineRows(p, onChange)
                if (p.widget == "indicators") IndicatorRows(p, onChange)
            }
            "colour" -> {
                ColourRows(text.get("dashboard", "fill"), helpFor("fill"), style.fill, text.get("dashboard", "colour_none")) { restyle(style.copy(fill = it)) }
                ColourRows(text.get("dashboard", "border_colour"), helpFor("border_colour"), style.borderColour, text.get("dashboard", "colour_default")) { restyle(style.copy(borderColour = it)) }
            }
        }
    }
}

/** "0.5" for half a cell, "1" for one: how the panel writes a number of cells. */
internal fun cellsWords(cells: Double): String = if (cells == cells.toInt().toDouble()) "${cells.toInt()}" else "$cells"

/** A value's words from text.yaml dashboard_options, or the value itself (a μx list's key is shown by its name). */
private fun optionWords(text: TextCatalogue, kind: String, option: String, value: String): String = when {
    option == "list" -> listName(text, value)
    // Some words differ by kind of widget: "lines" is "Your lines" on the Date widget and "Two lines" on the indicators.
    "${option}_${value}_$kind" in text.keys("dashboard_options") -> text.get("dashboard_options", "${option}_${value}_$kind")
    "${option}_$value" in text.keys("dashboard_options") -> text.get("dashboard_options", "${option}_$value")
    else -> value
}

/** One line's setting: shown or hidden, then, when shown, its type and its width. */
@Composable
private fun LineRows(label: String, help: String, choice: LineChoice, drawn: com.tifunction.xo.muxlauncher.ui.Rule?, onChange: (LineChoice) -> Unit) {
    val env = LocalLauncher.current
    val text = env.settings.text
    SettingGroup(label, help) {
        ChoiceButtons(listOf("show" to text.get("dashboard", "show"), "hide" to text.get("dashboard", "hide")), if (drawn != null) "show" else "hide") {
            onChange(choice.copy(show = it == "show"))
        }
        if (drawn != null) {
            val type = drawn.line.name.lowercase()
            ChoiceButtons(listOf("solid", "dashed", "dots").map { it to text.get("dashboard", "line_$it") }, type) { onChange(choice.copy(line = it)) }
            ChoiceButtons(env.settings.launcher.dashboard.lineWidths.map { "$it" to "$it" }, "${drawn.widthPx}") { onChange(choice.copy(width = it.toInt())) }
        }
    }
}

/** The dashboard's panel: its name, whether it keeps the header and the rail, starting again or deleting it, and its background pattern. */
@Composable
private fun BoardPanel(dashboard: Dashboard, home: Boolean, onChange: (Dashboard) -> Unit, onReset: () -> Unit, onDelete: () -> Unit) {
    val text = LocalLauncher.current.settings.text
    Spacer(Modifier.height(cellsDp(0.5)))
    TextRow(text.get("dashboard", "name"), dashboard.name, "", helpFor("name")) { onChange(dashboard.copy(name = it)) }
    ChoiceRow(
        text.get("dashboard", "chrome"),
        listOf("full" to text.get("dashboard", "chrome_full"), "none" to text.get("dashboard", "chrome_none")),
        dashboard.chrome,
        helpFor("chrome"),
    ) { onChange(dashboard.copy(chrome = it)) }
    if (home) {
        PanelButton(text.get("dashboard", "home_reset"), onClick = onReset)
    } else {
        // A dashboard the launcher came with (a D board) can go back to its first layout, in this orientation.
        if (boardPreset(dashboard.id) != null) PanelButton(text.get("dashboard", "preset_reset"), onClick = onReset)
        var sure by remember { mutableStateOf(false) }
        PanelButton(text.get("dashboard", if (sure) "delete_sure" else "delete")) { if (sure) onDelete() else sure = true }
    }
    ColourRows(text.get("dashboard", "fill"), helpFor("board_fill"), dashboard.fill, text.get("dashboard", "colour_none")) { onChange(dashboard.copy(fill = it)) }
    BoardPatternRows(dashboard, onChange)
}

/**
 * The Date widget's lines, for its "lines" form: which line to change (or add one, up to
 * date_lines.max), then that line's format, type role, weight, alignment and colour, and
 * removing it. A widget that has no lines of its own shows config.yaml's starting lines, and the
 * first change copies them into the widget.
 */
@Composable
private fun DateLineRows(p: Placement, onChange: (Placement) -> Unit) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val config = env.settings.launcher.dashboard.dateLines
    val lines = p.lines.ifEmpty { config.start }
    var at by remember(p.id) { mutableStateOf(0) }
    val index = at.coerceIn(0, lines.size - 1)
    val line = lines[index]
    fun save(list: List<DateLine>) = onChange(p.copy(lines = list))
    fun change(new: DateLine) = save(lines.toMutableList().also { it[index] = new })
    val picks = lines.indices.map { "$it" to "${it + 1}" } +
        if (lines.size < config.max) listOf("add" to text.get("dashboard", "date_line_add")) else emptyList()
    ChoiceRow(text.get("dashboard", "date_line"), picks, "$index", helpFor("date_line")) { picked ->
        if (picked == "add") {
            save(lines + line)
            at = lines.size
        } else {
            at = picked.toInt()
        }
    }
    TextRow(text.get("dashboard", "date_format"), line.format, "", helpFor("date_format")) { change(line.copy(format = it)) }
    ChoiceRow(
        text.get("dashboard", "date_font"),
        config.roles.keys.map { it to text.get("dashboard", "role_$it") },
        line.role,
        helpFor("date_font"),
    ) { change(line.copy(role = it)) }
    ChoiceRow(text.get("dashboard", "date_weight"), config.weights.map { "$it" to "$it" }, "${line.weight}", helpFor("date_weight")) {
        change(line.copy(weight = it.toInt()))
    }
    ChoiceRow(
        text.get("dashboard", "date_align"),
        listOf("start", "centre", "end").map { it to text.get("dashboard", "date_align_$it") },
        line.align,
    ) { change(line.copy(align = it)) }
    ColourRows(text.get("dashboard", "date_colour"), helpFor("date_colour"), line.colour, text.get("dashboard", "colour_default")) {
        change(line.copy(colour = it))
    }
    if (lines.size > 1) {
        PanelButton(text.get("dashboard", "date_line_remove")) {
            save(lines.filterIndexed { i, _ -> i != index })
            at = (index - 1).coerceAtLeast(0)
        }
    }
}

// Buttons per row where a long list of choices is laid out in rows (the indicators, their groups and slots).
private const val CHOICES_PER_ROW = 3

/** Choices in rows of [CHOICES_PER_ROW], the one in use black. A short last row leaves its end empty, so every button is one width. */
@Composable
private fun ChoiceGrid(values: List<Pair<String, String>>, chosen: String, onPick: (String) -> Unit) {
    for (row in values.chunked(CHOICES_PER_ROW)) {
        Row(Modifier.fillMaxWidth().height(panelRow()), horizontalArrangement = Arrangement.spacedBy(cellsDp(0.25))) {
            for ((value, words) in row) {
                TabButton(label = words, selected = value == chosen, onClick = { onPick(value) }, modifier = Modifier.weight(1f).fillMaxHeight())
            }
            repeat(CHOICES_PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/**
 * Chooses one indicator from the catalogue: the group first (Time, Power, Network and so on),
 * then the indicators of that group, so 46 names do not stand in one list. The group opens at
 * the chosen indicator's.
 */
@Composable
private fun IndicatorPicker(chosen: String, help: String, onPick: (String) -> Unit) {
    val text = LocalLauncher.current.settings.text
    var group by remember(chosen) { mutableStateOf(Indicators.spec(chosen)?.group ?: IndicatorGroup.entries.first()) }
    SettingGroup(text.get("dashboard", "indicator_group"), helpFor("indicator_group")) {
        ChoiceGrid(IndicatorGroup.entries.map { it.key to text.get("indicator_groups", it.key) }, group.key) { picked ->
            group = IndicatorGroup.entries.first { it.key == picked }
        }
    }
    SettingGroup(text.get("dashboard_options", "item"), help) {
        ChoiceGrid(
            Indicators.all.filter { it.group == group }.map { it.key to text.get("indicators", "${it.key}_name") },
            chosen,
            onPick,
        )
    }
}

/**
 * The Indicators widget's run: which slot to change (or add one), which indicator stands in it,
 * moving it earlier or later, and removing it. A widget with no run of its own shows
 * config.yaml's starting run, and the first change copies it into the widget.
 */
@Composable
private fun IndicatorRows(p: Placement, onChange: (Placement) -> Unit) {
    val text = LocalLauncher.current.settings.text
    val config = LocalLauncher.current.settings.launcher.dashboard.indicators
    val items = p.items.ifEmpty { config.start }
    var at by remember(p.id) { mutableStateOf(0) }
    val index = at.coerceIn(0, items.size - 1)
    fun save(list: List<String>) = onChange(p.copy(items = list))

    SettingGroup(text.get("dashboard", "indicator_slot"), helpFor("indicator_slot")) {
        val picks = items.indices.map { "$it" to "${it + 1}" } + ("add" to text.get("dashboard", "indicator_slot_add"))
        ChoiceGrid(picks, "$index") { picked ->
            if (picked == "add") {
                // The first indicator in catalogue order that the run does not have yet, or the chosen one again.
                save(items + (Indicators.all.map { it.key }.firstOrNull { it !in items } ?: items[index]))
                at = items.size
            } else {
                at = picked.toInt()
            }
        }
    }
    IndicatorPicker(items[index], helpFor("option_item")) { picked -> save(items.toMutableList().also { it[index] = picked }) }
    SettingGroup("", helpFor("indicator_move")) {
        ChoiceButtons(
            listOf("earlier" to text.get("dashboard", "indicator_earlier"), "later" to text.get("dashboard", "indicator_later")),
            "",
        ) { picked ->
            val to = if (picked == "earlier") index - 1 else index + 1
            if (to in items.indices) {
                save(items.toMutableList().also { it[index] = it[to]; it[to] = items[index] })
                at = to
            }
        }
    }
    if (items.size > 1) {
        PanelButton(text.get("dashboard", "indicator_remove")) {
            save(items.filterIndexed { i, _ -> i != index })
            at = (index - 1).coerceAtLeast(0)
        }
    }
}
