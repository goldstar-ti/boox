package com.tifunction.xo.muxlauncher.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.ruleBottom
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
// panels: Add, Widget (its place, header, lines and options), Dashboard, and Done.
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

    var selectedId by remember { mutableStateOf<String?>(null) }
    var panel by remember { mutableStateOf("") }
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
        val outline = if (isSelected) env.rules.group else env.rules.part
        Box(
            Modifier
                .cell(col(p.column), row(p.row), p.width, p.height)
                .ruleEdges(outline, env.colours.ink, top = true)
                .pointerInput(p.id) { detectTapGestures(onTap = { selectedId = p.id }) }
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
    val labels = listOf("add", "widget", "board", "done")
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
            selected = panel == key,
            onClick = {
                when {
                    key == "done" -> onDone()
                    !enabled -> {}
                    else -> panel = if (panel == key) "" else key
                }
            },
            modifier = Modifier.cell(area.firstColumn + index * (buttonWidth + 1), barRow, buttonWidth, 2),
        )
    }

    if (panel.isEmpty()) return

    // The panel takes the side away from the selected widget, above or below the bar.
    val panelWidth = minOf(28, area.columns)
    val onRight = selected == null || (selected.column + selected.width / 2) <= grid.columns / 2
    val panelColumn = if (onRight) area.lastColumn - panelWidth + 1 else area.firstColumn
    val panelRow = if (barAtTop) area.firstRow + 2 else area.firstRow
    val panelRows = area.rows - 2
    Column(
        Modifier
            .cell(panelColumn, panelRow, panelWidth, panelRows)
            .background(env.colours.paper)
            .ruleEdges(env.rules.frame, env.colours.ink, top = true)
            .pointerInput(Unit) { detectTapGestures { } }
            .padding(horizontal = cellsDp(0.5)),
    ) {
        when (panel) {
            "add" -> AddPanel(text, onAdd = { kind ->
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
}

@Composable
internal fun PanelTitle(words: String) {
    val env = LocalLauncher.current
    Box(Modifier.fillMaxWidth().height(cellsDp(2)).ruleBottom(env.rules.row, env.colours.ink), contentAlignment = Alignment.CenterStart) {
        LText(words, role = "heading")
    }
}

/** Every kind of widget, one a row. A tap adds one in the first place it fits. */
@Composable
private fun AddPanel(text: TextCatalogue, onAdd: (String) -> Unit) {
    PanelTitle(text.get("dashboard", "add_title"))
    for (kind in widgetKinds) {
        PanelButton(text.get("dashboard_widgets", kind), onClick = { onAdd(kind) })
    }
}

/** A row of the panel that does one thing when tapped. */
@Composable
private fun PanelButton(label: String, onClick: () -> Unit) {
    TabButton(label = label, selected = false, onClick = onClick, modifier = Modifier.fillMaxWidth().height(cellsDp(2)))
}

/** A setting with its values side by side: the one in use is black. */
@Composable
internal fun ChoiceRow(label: String, values: List<Pair<String, String>>, chosen: String, onPick: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().height(cellsDp(2)), verticalAlignment = Alignment.CenterVertically) {
        LText(label, role = "label", modifier = Modifier.width(cellsDp(7)))
        for ((value, words) in values) {
            TabButton(label = words, selected = value == chosen, onClick = { onPick(value) }, modifier = Modifier.weight(1f).fillMaxHeight())
        }
    }
}

/** A row of buttons that each do one thing. */
@Composable
private fun ActionRow(label: String, actions: List<Pair<String, () -> Unit>>) {
    Row(Modifier.fillMaxWidth().height(cellsDp(2)), verticalAlignment = Alignment.CenterVertically) {
        LText(label, role = "label", modifier = Modifier.width(cellsDp(7)))
        for ((words, action) in actions) {
            TabButton(label = words, selected = false, onClick = action, modifier = Modifier.weight(1f).fillMaxHeight())
        }
    }
}

/** A line of text the owner types: the widget's title or the dashboard's name. */
@Composable
private fun TextRow(label: String, value: String, hint: String, onValue: (String) -> Unit) {
    val env = LocalLauncher.current
    Row(Modifier.fillMaxWidth().height(cellsDp(2)), verticalAlignment = Alignment.CenterVertically) {
        LText(label, role = "label", modifier = Modifier.width(cellsDp(7)))
        Box(Modifier.weight(1f).fillMaxHeight().ruleBottom(env.rules.row, env.colours.ink), contentAlignment = Alignment.CenterStart) {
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

/** The selected widget's panel, in tabs: its place and size, its header, its lines, its own options, and its patterns. */
@Composable
private fun WidgetPanel(p: Placement, others: List<Placement>, grid: Area, onChange: (Placement) -> Unit, onRemove: () -> Unit) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val dashboard = env.settings.launcher.dashboard
    var tab by remember { mutableStateOf("place") }
    val look = widgetLook(dashboard.style, p.style, env.rules, env.cellPx)
    val min = minSize(env.settings, p.widget)
    val style = p.style
    fun restyle(change: StyleChoice) = onChange(p.copy(style = change))

    PanelTitle(p.title.ifEmpty { text.get("dashboard_widgets", p.widget) })
    val tabs = buildList {
        add("place"); add("header"); add("lines")
        if (widgetOptions(p.widget, emptyList()).isNotEmpty()) add("options")
        add("pattern")
    }
    Row(Modifier.fillMaxWidth().height(cellsDp(2))) {
        for (key in tabs) {
            TabButton(label = text.get("dashboard", "tab_$key"), selected = tab == key, onClick = { tab = key }, modifier = Modifier.weight(1f).fillMaxHeight())
        }
    }

    when (tab) {
        "place" -> {
            ActionRow(
                text.get("dashboard", "move"),
                listOf(
                    text.get("dashboard", "left") to { onChange(moved(p, -1, 0, others, grid)) },
                    text.get("dashboard", "up") to { onChange(moved(p, 0, -1, others, grid)) },
                    text.get("dashboard", "down") to { onChange(moved(p, 0, 1, others, grid)) },
                    text.get("dashboard", "right") to { onChange(moved(p, 1, 0, others, grid)) },
                ),
            )
            ActionRow(
                text.get("dashboard", "width", mapOf("cells" to "${p.width}")),
                listOf(
                    text.get("dashboard", "less") to { onChange(resized(p, p.width - 1, p.height, min, others, grid)) },
                    text.get("dashboard", "more") to { onChange(resized(p, p.width + 1, p.height, min, others, grid)) },
                ),
            )
            ActionRow(
                text.get("dashboard", "height", mapOf("cells" to "${p.height}")),
                listOf(
                    text.get("dashboard", "less") to { onChange(resized(p, p.width, p.height - 1, min, others, grid)) },
                    text.get("dashboard", "more") to { onChange(resized(p, p.width, p.height + 1, min, others, grid)) },
                ),
            )
            PanelButton(text.get("dashboard", "remove"), onClick = onRemove)
        }
        "header" -> {
            ChoiceRow(
                text.get("dashboard", "header"),
                listOf("strip", "open", "none").map { it to text.get("dashboard", "header_$it") },
                look.header,
            ) { restyle(style.copy(header = it)) }
            TextRow(text.get("dashboard", "title"), p.title, text.get("dashboard_widgets", p.widget)) { onChange(p.copy(title = it)) }
            if (look.header == "open") LineRows(text.get("dashboard", "header_rule"), style.headerRule, look.headerRule) { restyle(style.copy(headerRule = it)) }
        }
        "lines" -> {
            LineRows(text.get("dashboard", "border"), style.border, look.border) { restyle(style.copy(border = it)) }
            LineRows(text.get("dashboard", "dividers"), style.dividers, look.dividers) { restyle(style.copy(dividers = it)) }
            LineRows(text.get("dashboard", "empty_rows"), style.emptyRows, look.emptyRows) { restyle(style.copy(emptyRows = it)) }
            ChoiceRow(
                text.get("dashboard", "inset"),
                dashboard.insets.map { cellsWords(it) to cellsWords(it) },
                cellsWords(style.inset ?: dashboard.style.inset),
            ) { picked -> restyle(style.copy(inset = dashboard.insets.first { cellsWords(it) == picked })) }
            ChoiceRow(
                text.get("dashboard", "padding"),
                dashboard.paddings.map { cellsWords(it) to cellsWords(it) },
                cellsWords(style.padding ?: dashboard.style.padding),
            ) { picked -> restyle(style.copy(padding = dashboard.paddings.first { cellsWords(it) == picked })) }
            PanelButton(text.get("dashboard", "look_reset")) { restyle(StyleChoice()) }
        }
        "options" -> {
            for (option in widgetOptions(p.widget, muxListKeys(), env.settings.launcher.dashboard.lists)) {
                ChoiceRow(
                    text.get("dashboard_options", option.key),
                    option.values.map { it to optionWords(text, option.key, it) },
                    p.option(option.key, option.values.first()),
                ) { onChange(p.copy(options = p.options + (option.key to it))) }
            }
        }
        "pattern" -> WidgetPatternTab(p, look, onChange)
    }
}

/** "0.5" for half a cell, "1" for one: how the panel writes a number of cells. */
internal fun cellsWords(cells: Double): String = if (cells == cells.toInt().toDouble()) "${cells.toInt()}" else "$cells"

/** A value's words from text.yaml dashboard_options, or the value itself (a μx list's key is shown by its name). */
private fun optionWords(text: TextCatalogue, option: String, value: String): String = when {
    option == "list" -> listName(text, value)
    "${option}_$value" in text.keys("dashboard_options") -> text.get("dashboard_options", "${option}_$value")
    else -> value
}

/** Three rows for one line: shown or hidden, its type, and its width. */
@Composable
private fun LineRows(label: String, choice: LineChoice, drawn: com.tifunction.xo.muxlauncher.ui.Rule?, onChange: (LineChoice) -> Unit) {
    val env = LocalLauncher.current
    val text = env.settings.text
    ChoiceRow(label, listOf("show" to text.get("dashboard", "show"), "hide" to text.get("dashboard", "hide")), if (drawn != null) "show" else "hide") {
        onChange(choice.copy(show = it == "show"))
    }
    if (drawn == null) return
    val type = drawn.line.name.lowercase()
    ChoiceRow("", listOf("solid", "dashed", "dots").map { it to text.get("dashboard", "line_$it") }, type) { onChange(choice.copy(line = it)) }
    ChoiceRow("", env.settings.launcher.dashboard.lineWidths.map { "$it" to "$it" }, "${drawn.widthPx}") { onChange(choice.copy(width = it.toInt())) }
}

/** The dashboard's panel: its name, whether it keeps the header and the rail, starting again or deleting it, and its background pattern. */
@Composable
private fun BoardPanel(dashboard: Dashboard, home: Boolean, onChange: (Dashboard) -> Unit, onReset: () -> Unit, onDelete: () -> Unit) {
    val text = LocalLauncher.current.settings.text
    PanelTitle(text.get("dashboard", "board_title"))
    TextRow(text.get("dashboard", "name"), dashboard.name, "") { onChange(dashboard.copy(name = it)) }
    ChoiceRow(
        text.get("dashboard", "chrome"),
        listOf("full" to text.get("dashboard", "chrome_full"), "none" to text.get("dashboard", "chrome_none")),
        dashboard.chrome,
    ) { onChange(dashboard.copy(chrome = it)) }
    if (home) {
        PanelButton(text.get("dashboard", "home_reset"), onClick = onReset)
    } else {
        // A dashboard the launcher came with (a D board) can go back to its first layout, in this orientation.
        if (boardPreset(dashboard.id) != null) PanelButton(text.get("dashboard", "preset_reset"), onClick = onReset)
        var sure by remember { mutableStateOf(false) }
        PanelButton(text.get("dashboard", if (sure) "delete_sure" else "delete")) { if (sure) onDelete() else sure = true }
    }
    BoardPatternRows(dashboard, onChange)
}
