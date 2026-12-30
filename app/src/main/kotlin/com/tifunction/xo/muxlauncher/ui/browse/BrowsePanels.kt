package com.tifunction.xo.muxlauncher.ui.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.browse.BrowseView
import com.tifunction.xo.muxlauncher.browse.FACET_AREA
import com.tifunction.xo.muxlauncher.browse.FACET_HIDDEN
import com.tifunction.xo.muxlauncher.browse.FACET_KIND
import com.tifunction.xo.muxlauncher.browse.FACET_SOURCE
import com.tifunction.xo.muxlauncher.browse.FACET_PINNED
import com.tifunction.xo.muxlauncher.browse.FACET_TAG
import com.tifunction.xo.muxlauncher.browse.FACET_TOPIC
import com.tifunction.xo.muxlauncher.browse.FacetReader
import com.tifunction.xo.muxlauncher.browse.HandTags
import com.tifunction.xo.muxlauncher.browse.Item
import com.tifunction.xo.muxlauncher.browse.NONE
import com.tifunction.xo.muxlauncher.browse.Open
import com.tifunction.xo.muxlauncher.browse.YES
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.ruleBottom
import com.tifunction.xo.muxlauncher.ui.ruleBox
import com.tifunction.xo.muxlauncher.ui.ruleTop
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.screen.turnPage
import com.tifunction.xo.muxlauncher.ui.widgets.TabButton
import com.tifunction.xo.muxlauncher.ui.widgets.ViewTitle
import com.tifunction.xo.muxlauncher.ui.widgets.pageOf
import com.tifunction.xo.muxlauncher.ui.widgets.tap

// The panels the Browse page opens over its body: the views, Save view, and the menu of a held
// item. Each is a box with a frame rule, at the right of the body, PANEL_CELLS wide. Behind it a
// clear layer over the whole body takes the taps that miss the panel and closes it.

private const val PANEL_CELLS = 26

/** Where a panel stands in [area], [rows] cells tall at most: at the right, under the body's top. */
private data class PanelPlace(val column: Int, val row: Int, val width: Int, val height: Int)

private fun place(area: ScreenArea, rows: Int): PanelPlace {
    val width = minOf(PANEL_CELLS, area.columns)
    return PanelPlace(area.lastColumn - width + 1, area.firstRow, width, minOf(rows, area.rows))
}

// The clear layer that closes the panel, then the panel's paper and frame.
@Composable
private fun PanelFrame(area: ScreenArea, at: PanelPlace, onClose: () -> Unit) {
    val env = LocalLauncher.current
    Box(Modifier.cell(area.firstColumn, area.firstRow, area.columns, area.rows).tap(onClose))
    Box(
        Modifier
            .cell(at.column, at.row, at.width, at.height)
            .background(env.colours.paper)
            .ruleBox(env.rules.frame, env.colours.ink)
            // Taps on the panel's paper stay on the panel.
            .tap {},
    )
}

// A row of a panel: words, in ink when [on], a row rule over it.
@Composable
private fun PanelRow(words: String, on: Boolean, onClick: (() -> Unit)?, modifier: Modifier, note: String = "") {
    val env = LocalLauncher.current
    val ink = if (on) env.colours.paper else env.colours.ink
    Row(
        modifier
            .then(if (on) Modifier.background(env.colours.ink) else Modifier)
            .ruleTop(env.rules.row, env.colours.ink)
            .tap(onClick)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LText(words, role = "body", color = ink, modifier = Modifier.weight(1f))
        if (note.isNotEmpty()) LText(note, role = "meta", color = ink)
    }
}

/** Every view, the shipped ones then those saved on the tablet. A tap shows it. */
@Composable
internal fun ViewsPanel(area: ScreenArea, views: List<BrowseView>, current: String, onPick: (BrowseView) -> Unit, onClose: () -> Unit) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val at = place(area, 2 + 2 * views.size + 2)
    var page by remember { mutableIntStateOf(1) }
    val shown = pageOf(views, page, maxOf(1, (at.height - 4) / 2))
    val wrap = env.settings.launcher.paging.wrap
    PanelFrame(area, at, onClose)
    ViewTitle(
        title = text.get("browse", "views"),
        right = if (shown.pages > 1) text.get("browse", "page", mapOf("page" to "${shown.page}", "pages" to "${shown.pages}")) else "",
        previousLabel = text.get("browse", "previous"),
        nextLabel = text.get("browse", "next"),
        onPrevious = if (shown.pages > 1) ({ page = turnPage(shown.page, shown.pages, -1, wrap) }) else null,
        onNext = if (shown.pages > 1) ({ page = turnPage(shown.page, shown.pages, 1, wrap) }) else null,
        modifier = Modifier.cell(at.column + 1, at.row + 1, at.width - 2, 2),
    )
    shown.items.forEachIndexed { index, view ->
        PanelRow(
            words = view.name,
            on = view.name == current,
            onClick = { onPick(view) },
            note = text.get("browse_layouts", view.layout),
            modifier = Modifier.cell(at.column + 1, at.row + 3 + 2 * index, at.width - 2, 2),
        )
    }
}

/** Saves the view on screen under a name. A name a view already has replaces that view; a saved view can be deleted. */
@Composable
internal fun SavePanel(area: ScreenArea, name: String, canDelete: Boolean, onSave: (String) -> Unit, onDelete: () -> Unit, onClose: () -> Unit) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val at = place(area, 10)
    var typed by remember { mutableStateOf(name) }
    PanelFrame(area, at, onClose)
    LText(text.get("browse", "save_title"), role = "heading", modifier = Modifier.cell(at.column + 1, at.row + 1, at.width - 2, 2).padding(horizontal = 4.dp))
    NameField(
        label = text.get("browse", "save_name"),
        value = typed,
        onValue = { typed = it },
        onDone = { if (typed.isNotBlank()) onSave(typed.trim()) },
        modifier = Modifier.cell(at.column + 1, at.row + 3, at.width - 2, 2),
    )
    val buttons = listOfNotNull(
        Triple(text.get("browse", "save_done"), typed.isNotBlank()) { onSave(typed.trim()) },
        Triple(text.get("browse", "cancel"), true, onClose),
        if (canDelete) Triple(text.get("browse", "delete"), true, onDelete) else null,
    )
    val each = (at.width - 2 - (buttons.size - 1)) / buttons.size
    buttons.forEachIndexed { index, (label, enabled, onClick) ->
        TabButton(label, selected = false, onClick = onClick, enabled = enabled, modifier = Modifier.cell(at.column + 1 + index * (each + 1), at.row + 6, each, 2))
    }
}

// A line to type in: its label, then the field, a row rule under it.
@Composable
private fun NameField(label: String, value: String, onValue: (String) -> Unit, onDone: () -> Unit, modifier: Modifier) {
    val env = LocalLauncher.current
    val focus = LocalFocusManager.current
    Row(modifier.ruleBottom(env.rules.row, env.colours.ink).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        LText(label, role = "label", modifier = Modifier.padding(end = 8.dp))
        BasicTextField(
            value = value,
            onValueChange = onValue,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus(); onDone() }),
            textStyle = env.type.style("body").copy(color = env.colours.ink),
            cursorBrush = SolidColor(env.colours.ink),
            modifier = Modifier.weight(1f),
        )
    }
}

/** What the menu of a held item shows: the menu, one facet to set by hand, or the details. */
private sealed interface HoldMode {
    data object Menu : HoldMode
    data class Edit(val facet: String) : HoldMode
    data object Details : HoldMode
}

/**
 * The menu of a held item: Open, Area, Topic, Tags, Pin, Hide and Details. Area, Topic and
 * Tags list the values other items have, to pick from, and a line to type a new one. What is
 * set here is kept by hand against the item and wins over the rules in taxonomy.yaml.
 */
@Composable
internal fun HoldPanel(
    area: ScreenArea,
    item: Item,
    all: List<Item>,
    reader: FacetReader,
    onOpen: () -> Unit,
    onChange: ((HandTags) -> HandTags) -> Unit,
    onPinApp: () -> Unit,
    onClose: () -> Unit,
) {
    val env = LocalLauncher.current
    val text = env.settings.text
    var mode by remember(item.id) { mutableStateOf<HoldMode>(HoldMode.Menu) }
    val at = place(area, area.rows)
    PanelFrame(area, at, onClose)
    LText(item.title, role = "heading", modifier = Modifier.cell(at.column + 1, at.row + 1, at.width - 2, 2).padding(horizontal = 4.dp))
    val firstRow = at.row + 3

    when (val now = mode) {
        HoldMode.Menu -> {
            val pinned = YES in item.fields[FACET_PINNED].orEmpty()
            val hidden = YES in item.fields[FACET_HIDDEN].orEmpty()
            val rows = listOf<Triple<String, String, () -> Unit>>(
                Triple(text.get("browse", "hold_open"), "", onOpen),
                Triple(text.get("browse", "hold_area"), item.fields[FACET_AREA]?.firstOrNull().orEmpty()) { mode = HoldMode.Edit(FACET_AREA) },
                Triple(text.get("browse", "hold_topic"), item.fields[FACET_TOPIC]?.firstOrNull().orEmpty()) { mode = HoldMode.Edit(FACET_TOPIC) },
                Triple(text.get("browse", "hold_tags"), item.fields[FACET_TAG].orEmpty().joinToString(text.get("browse", "trail_join"))) { mode = HoldMode.Edit(FACET_TAG) },
                Triple(text.get("browse", if (pinned) "hold_unpin" else "hold_pin"), "") {
                    if (item.open is Open.App) onPinApp() else onChange { it.copy(pinned = !pinned) }
                },
                Triple(text.get("browse", if (hidden) "hold_unhide" else "hold_hide"), "") {
                    onChange { it.copy(hidden = !hidden) }
                    onClose()
                },
                Triple(text.get("browse", "hold_details"), "") { mode = HoldMode.Details },
            )
            rows.forEachIndexed { index, (words, note, onClick) ->
                PanelRow(words, on = false, onClick = onClick, note = note, modifier = Modifier.cell(at.column + 1, firstRow + 2 * index, at.width - 2, 2))
            }
        }
        is HoldMode.Edit -> EditFacet(at, firstRow, item, all, reader, now.facet, onChange, onBack = { mode = HoldMode.Menu })
        HoldMode.Details -> {
            val changed = item.changedAt?.let { itemDate(text, it) } ?: text.get("browse", "details_never")
            val lines = listOf(
                facetWord(text, FACET_KIND) to kindWord(text, item.kind),
                facetWord(text, FACET_SOURCE) to sourceWord(text, item.source),
                text.get("browse", "details_changed") to changed,
            ) + item.fields.map { (facet, values) ->
                val name = if (facet in text.keys("browse_facets")) facetWord(text, facet) else facet
                name to values.joinToString(text.get("browse", "trail_join")) { valueWord(text, facet, it) }
            } + listOf(text.get("browse", "details_id") to item.id)
            val fits = maxOf(1, (at.height - 6) / 2)
            lines.take(fits).forEachIndexed { index, (name, value) ->
                PanelRow(name, on = false, onClick = null, note = value, modifier = Modifier.cell(at.column + 1, firstRow + 2 * index, at.width - 2, 2))
            }
            TabButton(text.get("browse", "edit_done"), selected = false, onClick = { mode = HoldMode.Menu }, modifier = Modifier.cell(at.column + 1, at.row + at.height - 3, 8, 2))
        }
    }
}

/**
 * Sets one facet of a held item by hand: the values other items have, a tap to choose one (for
 * tags, a tap adds or takes away), a line to type a new one, Clear, and Done back to the menu.
 */
@Composable
private fun EditFacet(
    at: PanelPlace,
    firstRow: Int,
    item: Item,
    all: List<Item>,
    reader: FacetReader,
    facet: String,
    onChange: ((HandTags) -> HandTags) -> Unit,
    onBack: () -> Unit,
) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val wrap = env.settings.launcher.paging.wrap
    val mine = item.fields[facet].orEmpty()
    val values = remember(all, facet) { reader.countsFor(all, facet).map { it.first }.filter { it != NONE } }
    fun choose(value: String) = onChange { hand ->
        when (facet) {
            FACET_AREA -> hand.copy(area = value)
            FACET_TOPIC -> hand.copy(topic = value)
            else -> hand.copy(tags = if (value in hand.tags) hand.tags - value else hand.tags + value)
        }
    }
    var typed by remember(facet) { mutableStateOf("") }
    var page by remember(facet) { mutableIntStateOf(1) }
    // Room for the heading, the line to type in and the buttons.
    val shown = pageOf(values, page, maxOf(1, (at.height - 12) / 2))

    ViewTitle(
        title = facetWord(text, facet),
        right = if (shown.pages > 1) text.get("browse", "page", mapOf("page" to "${shown.page}", "pages" to "${shown.pages}")) else "",
        previousLabel = text.get("browse", "previous"),
        nextLabel = text.get("browse", "next"),
        onPrevious = if (shown.pages > 1) ({ page = turnPage(shown.page, shown.pages, -1, wrap) }) else null,
        onNext = if (shown.pages > 1) ({ page = turnPage(shown.page, shown.pages, 1, wrap) }) else null,
        modifier = Modifier.cell(at.column + 1, firstRow, at.width - 2, 2),
    )
    shown.items.forEachIndexed { index, value ->
        PanelRow(value, on = value in mine, onClick = { choose(value) }, modifier = Modifier.cell(at.column + 1, firstRow + 2 + 2 * index, at.width - 2, 2))
    }
    val footRow = at.row + at.height - 7
    NameField(
        label = text.get("browse", "edit_new"),
        value = typed,
        onValue = { typed = it },
        onDone = { if (typed.isNotBlank()) { choose(typed.trim()); typed = "" } },
        modifier = Modifier.cell(at.column + 1, footRow, at.width - 2, 2),
    )
    val each = (at.width - 2 - 1) / 2
    TabButton(
        text.get("browse", "edit_clear"),
        selected = false,
        onClick = {
            onChange { hand ->
                when (facet) {
                    FACET_AREA -> hand.copy(area = null)
                    FACET_TOPIC -> hand.copy(topic = null)
                    else -> hand.copy(tags = emptyList())
                }
            }
        },
        modifier = Modifier.cell(at.column + 1, footRow + 3, each, 2),
    )
    TabButton(text.get("browse", "edit_done"), selected = false, onClick = onBack, modifier = Modifier.cell(at.column + 2 + each, footRow + 3, each, 2))
}
