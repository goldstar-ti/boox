package com.tifunction.xo.muxlauncher.ui.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.apps.AppPins
import com.tifunction.xo.muxlauncher.browse.BrowseStore
import com.tifunction.xo.muxlauncher.browse.BrowseView
import com.tifunction.xo.muxlauncher.browse.FACET_HIDDEN
import com.tifunction.xo.muxlauncher.browse.FACET_KIND
import com.tifunction.xo.muxlauncher.browse.FACET_PINNED
import com.tifunction.xo.muxlauncher.browse.FACET_SOURCE
import com.tifunction.xo.muxlauncher.browse.FACET_WHEN
import com.tifunction.xo.muxlauncher.browse.FacetReader
import com.tifunction.xo.muxlauncher.browse.HandTags
import com.tifunction.xo.muxlauncher.browse.Item
import com.tifunction.xo.muxlauncher.browse.LAYOUTS
import com.tifunction.xo.muxlauncher.browse.NONE
import com.tifunction.xo.muxlauncher.browse.Open
import com.tifunction.xo.muxlauncher.browse.SORT_ORDERS
import com.tifunction.xo.muxlauncher.browse.YES
import com.tifunction.xo.muxlauncher.browse.addFacet
import com.tifunction.xo.muxlauncher.browse.applyTags
import com.tifunction.xo.muxlauncher.browse.dropFacet
import com.tifunction.xo.muxlauncher.browse.facetCounts
import com.tifunction.xo.muxlauncher.browse.itemsFor
import com.tifunction.xo.muxlauncher.browse.matchWords
import com.tifunction.xo.muxlauncher.browse.moveFacet
import com.tifunction.xo.muxlauncher.browse.pickCell
import com.tifunction.xo.muxlauncher.browse.putFirst
import com.tifunction.xo.muxlauncher.browse.removePicks
import com.tifunction.xo.muxlauncher.browse.tableFor
import com.tifunction.xo.muxlauncher.browse.togglePick
import com.tifunction.xo.muxlauncher.settings.SettingsParser
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.ruleTop
import com.tifunction.xo.muxlauncher.ui.screen.LocalNavigator
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.screen.ShowOnRail
import com.tifunction.xo.muxlauncher.ui.screen.turnPage
import com.tifunction.xo.muxlauncher.ui.widgets.ArrowButton
import com.tifunction.xo.muxlauncher.ui.widgets.TabButton
import com.tifunction.xo.muxlauncher.ui.widgets.ViewTitle
import com.tifunction.xo.muxlauncher.ui.widgets.longPress
import com.tifunction.xo.muxlauncher.ui.widgets.pageOf
import com.tifunction.xo.muxlauncher.settings.TextCatalogue
import com.tifunction.xo.muxlauncher.ui.widgets.tap
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

/** What is open over the page: nothing, the views, Save view, or the menu of a held item. */
internal sealed interface BrowsePanel {
    data object Views : BrowsePanel
    data object Save : BrowsePanel
    data class Hold(val itemId: String) : BrowsePanel
}

/**
 * The Browse page: everything on the tablet in one list, grouped, filtered and sorted by the
 * view on screen. The button left of the header's search field opens it, and what is typed in
 * the search field narrows it.
 *
 * From the top: the view's name with the item count or pager; a row of buttons (Views, the
 * three layouts, the sort, rows or tiles, Save view); the facets the view uses, then the others
 * worth offering; the trail of picks, each removed by a tap; then the layout itself. Nothing
 * scrolls: the values and the items page, and the rail turns the items.
 */
@Composable
fun BrowseScreen(area: ScreenArea, query: String) {
    val env = LocalLauncher.current
    val config = env.settings.launcher.browse
    val text = env.settings.text
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val wrap = env.settings.launcher.paging.wrap
    val zone = ZoneId.systemDefault()
    val reader = remember { FacetReader(LocalDate.now(zone), zone) }

    // Views saved on the tablet and tags set by hand live in the app's own folder, which a
    // reinstall over the top keeps.
    val store = remember { BrowseStore(File(context.filesDir, "browse")) }
    // A saved view that the files of a newer launcher no longer accept is left out, not shown broken.
    var saved by remember { mutableStateOf(store.views().filter { runCatching { SettingsParser.checkBrowseView(it, it.name) }.isSuccess }) }
    var hand by remember { mutableStateOf(store.tags()) }
    var pinsChanged by remember { mutableIntStateOf(0) }
    val views = config.views.filter { shipped -> saved.none { it.name == shipped.name } } + saved
    var view by remember { mutableStateOf(views.first { it.name == config.defaultView }) }
    var panel by remember { mutableStateOf<BrowsePanel?>(null) }

    val load = rememberBrowseItems(pinsChanged)
    val all = remember(load.items, hand) { applyTags(load.items, env.settings.taxonomy.assign, hand) }
    // Typed words narrow what the view lists and what its counts count; the picks stay.
    val typed = if (query.isBlank()) all else matchWords(all, query) { listOf(kindWord(text, it.kind), sourceWord(text, it.source)) }
    val listed = remember(typed, view) { itemsFor(typed, view, reader) }

    fun setView(next: BrowseView) {
        view = next
    }

    // Rows of the page, from the top.
    val controlsRow = area.firstRow + 2
    val facetsRow = area.firstRow + 4
    val offered = reader.offered(itemsFor(typed, view.copy(picks = emptyMap()), reader), config.facets, config.maxValues)
    val facetChoices = view.facets + (offered - view.facets.toSet())
    val chipWidth = 7
    val labelWidth = 6
    val chipsPerLine = maxOf(1, (area.columns - labelWidth) / (chipWidth + 1))
    val facetLines = if (facetChoices.size > chipsPerLine) 2 else 1
    val trailRow = facetsRow + 2 * facetLines
    val bodyRow = trailRow + 3

    // The items' place, which each layout sets, and their page.
    var itemPage by remember(view, query) { mutableIntStateOf(1) }
    val itemBox = itemBox(area, view, config.valueCells, config.itemMinCells, bodyRow, typed, reader)
    val perPage = if (view.tiles) {
        maxOf(1, itemBox.width / config.tile[0]) * maxOf(1, itemBox.height / config.tile[1])
    } else {
        maxOf(1, itemBox.height / 2)
    }
    val shown = pageOf(listed, itemPage, perPage)
    ShowOnRail(shown.page, shown.pages) { itemPage = it }

    ViewTitle(
        title = text.get("browse", "title", mapOf("view" to view.name)),
        right = if (shown.pages > 1) text.get("browse", "page", mapOf("page" to "${shown.page}", "pages" to "${shown.pages}"))
        else text.get("browse", "count", mapOf("count" to "${listed.size}")),
        previousLabel = text.get("browse", "previous"),
        nextLabel = text.get("browse", "next"),
        onPrevious = if (shown.pages > 1) ({ itemPage = turnPage(shown.page, shown.pages, -1, wrap) }) else null,
        onNext = if (shown.pages > 1) ({ itemPage = turnPage(shown.page, shown.pages, 1, wrap) }) else null,
        modifier = Modifier.cell(area.firstColumn, area.firstRow, area.titleWidth(area.firstColumn), 2),
    )

    // The buttons: Views, the three layouts, the sort, rows or tiles, Save view. Each the same width.
    val buttons = listOf<Triple<String, Boolean, () -> Unit>>(
        Triple(text.get("browse", "views"), panel == BrowsePanel.Views) { panel = if (panel == BrowsePanel.Views) null else BrowsePanel.Views },
    ) + LAYOUTS.map { layout ->
        Triple(text.get("browse_layouts", layout), view.layout == layout) {
            // A table needs two facets: the next one offered is added.
            val next = view.copy(layout = layout)
            setView(if (layout == "table" && next.facets.size < 2) addFacet(next, facetChoices.firstOrNull { it !in next.facets } ?: FACET_WHEN) else next)
        }
    } + listOf(
        Triple(text.get("browse", "sort", mapOf("sort" to text.get("browse_sort", view.sort))), false) {
            setView(view.copy(sort = SORT_ORDERS[(SORT_ORDERS.indexOf(view.sort) + 1) % SORT_ORDERS.size]))
        },
        Triple(text.get("browse", if (view.tiles) "tiles" else "rows"), view.tiles) { setView(view.copy(tiles = !view.tiles)) },
        Triple(text.get("browse", "save"), panel == BrowsePanel.Save) { panel = if (panel == BrowsePanel.Save) null else BrowsePanel.Save },
    )
    val buttonWidth = (area.columns - (buttons.size - 1)) / buttons.size
    buttons.forEachIndexed { index, (label, selected, onClick) ->
        TabButton(label, selected, onClick, Modifier.cell(area.firstColumn + index * (buttonWidth + 1), controlsRow, buttonWidth, 2))
    }

    // The facets: those the view uses first, drawn in ink, then the others worth offering.
    // A tap on one in use makes it the first (what Groups groups by); a tap on another adds it;
    // press and hold on one in use takes it out.
    LText(text.get("browse", "facets"), role = "label", modifier = Modifier.cell(area.firstColumn, facetsRow, labelWidth, 2).padding(top = 8.dp))
    facetChoices.take(chipsPerLine * facetLines).forEachIndexed { index, facet ->
        val line = index / chipsPerLine
        val place = index % chipsPerLine
        val inView = facet in view.facets
        TabButton(
            label = facetWord(text, facet),
            selected = inView,
            onClick = { setView(if (inView) putFirst(view, facet) else addFacet(view, facet)) },
            modifier = Modifier
                .cell(area.firstColumn + labelWidth + place * (chipWidth + 1), facetsRow + 2 * line, chipWidth, 2)
                .then(if (inView) Modifier.holdToDrop { setView(dropFacet(view, facet)) } else Modifier),
        )
    }

    Trail(area, trailRow, view, onRemove = { setView(removePicks(view, it)) }, onClear = { setView(view.copy(picks = emptyMap())) })

    // The layout.
    val bodyHeight = area.lastRow - bodyRow + 1
    when (view.layout) {
        "groups" -> {
            val facet = view.facets.first()
            ValueColumn(
                facet = facet,
                counts = facetCounts(typed, view, facet, reader),
                picked = view.picks[facet].orEmpty(),
                onPick = { setView(togglePick(view, facet, it)) },
                column = area.firstColumn,
                row = bodyRow,
                width = config.valueCells,
                height = bodyHeight,
                pagerKey = view,
            )
        }
        "columns" -> {
            val count = columnsShown(area, view, config.valueCells, config.itemMinCells)
            view.facets.take(count).forEachIndexed { index, facet ->
                ValueColumn(
                    facet = facet,
                    counts = facetCounts(typed, view, facet, reader),
                    picked = view.picks[facet].orEmpty(),
                    onPick = { setView(togglePick(view, facet, it)) },
                    column = area.firstColumn + index * (config.valueCells + 1),
                    row = bodyRow,
                    width = config.valueCells,
                    height = bodyHeight,
                    pagerKey = view,
                    onMoveLeft = if (index > 0) ({ setView(moveFacet(view, index, -1)) }) else null,
                    onMoveRight = if (index < count - 1) ({ setView(moveFacet(view, index, 1)) }) else null,
                )
            }
        }
        "table" -> CountTable(
            table = tableFor(typed, view, reader),
            view = view,
            column = area.firstColumn,
            row = bodyRow,
            width = area.columns,
            height = tableHeight(bodyHeight),
            cellWidth = config.tableValueCells,
            labelWidth = config.valueCells,
            onPickRow = { setView(togglePick(view, view.facets[0], it)) },
            onPickColumn = { setView(togglePick(view, view.facets[1], it)) },
            onPickCell = { r, c -> setView(pickCell(view, r, c)) },
        )
    }

    // The items.
    when {
        load.reading && listed.isEmpty() -> LText(text.get("browse", "reading"), role = "body", modifier = Modifier.cell(itemBox.column, itemBox.row, itemBox.width, 2))
        listed.isEmpty() && query.isNotBlank() ->
            LText(text.get("browse", "nothing_matches", mapOf("query" to query.trim())), role = "body", modifier = Modifier.cell(itemBox.column, itemBox.row, itemBox.width, 2))
        listed.isEmpty() -> LText(text.get("browse", "empty"), role = "body", modifier = Modifier.cell(itemBox.column, itemBox.row, itemBox.width, 2))
    }
    val open = { item: Item ->
        navigator.query = ""
        openItem(context, navigator, item, load.notebooks)
    }
    val hold = { item: Item -> panel = BrowsePanel.Hold(item.id) }
    if (view.tiles) {
        val across = maxOf(1, itemBox.width / config.tile[0])
        shown.items.forEachIndexed { index, item ->
            ItemTile(
                item = item,
                notebooks = load.notebooks,
                onOpen = { open(item) },
                onHold = { hold(item) },
                modifier = Modifier.cell(
                    itemBox.column + (index % across) * config.tile[0],
                    itemBox.row + (index / across) * config.tile[1],
                    config.tile[0] - 1,
                    config.tile[1] - 1,
                ),
            )
        }
    } else {
        shown.items.forEachIndexed { index, item ->
            ItemRow(item, onOpen = { open(item) }, onHold = { hold(item) }, modifier = Modifier.cell(itemBox.column, itemBox.row + 2 * index, itemBox.width, 2))
        }
    }

    // What is open over the page. A tap outside it closes it.
    val bodyArea = ScreenArea(area.landscape, area.firstColumn, area.lastColumn, bodyRow, area.lastRow)
    when (val current = panel) {
        null -> {}
        BrowsePanel.Views -> ViewsPanel(
            area = bodyArea,
            views = views,
            current = view.name,
            onPick = { setView(it); panel = null },
            onClose = { panel = null },
        )
        BrowsePanel.Save -> SavePanel(
            area = bodyArea,
            name = view.name,
            canDelete = saved.any { it.name == view.name },
            onSave = { name ->
                val next = view.copy(name = name)
                saved = saved.filter { it.name != name } + next
                store.saveViews(saved)
                setView(next)
                panel = null
            },
            onDelete = {
                saved = saved.filter { it.name != view.name }
                store.saveViews(saved)
                setView(config.views.firstOrNull { it.name == view.name } ?: config.views.first { it.name == config.defaultView })
                panel = null
            },
            onClose = { panel = null },
        )
        is BrowsePanel.Hold -> {
            // An item that went while its menu was open (a notebook deleted in Notes) shows no menu.
            val item = all.firstOrNull { it.id == current.itemId }
            if (item != null) {
                HoldPanel(
                    area = bodyArea,
                    item = item,
                    all = all,
                    reader = reader,
                    onOpen = { panel = null; open(item) },
                    onChange = { change ->
                        hand = (hand + (item.id to change(hand[item.id] ?: HandTags()))).filterValues { it != HandTags() }
                        store.saveTags(hand)
                    },
                    onPinApp = {
                        // An app is pinned the launcher's own way, so it is pinned on Home too.
                        (item.open as? Open.App)?.let { AppPins.toggle(context, it.packageName) }
                        pinsChanged += 1
                    },
                    onClose = { panel = null },
                )
            }
        }
    }
}

/** Where a layout puts the items, in cells. */
internal data class ItemBox(val column: Int, val row: Int, val width: Int, val height: Int)

// Groups: the items right of the values. Columns: right of the columns shown. Table: under the table.
private fun itemBox(area: ScreenArea, view: BrowseView, valueCells: Int, itemMin: Int, bodyRow: Int, items: List<Item>, reader: FacetReader): ItemBox {
    val bodyHeight = area.lastRow - bodyRow + 1
    return when (view.layout) {
        "groups" -> {
            val column = area.firstColumn + valueCells + 1
            ItemBox(column, bodyRow, area.lastColumn - column + 1, bodyHeight)
        }
        "columns" -> {
            val column = area.firstColumn + columnsShown(area, view, valueCells, itemMin) * (valueCells + 1)
            ItemBox(column, bodyRow, area.lastColumn - column + 1, bodyHeight)
        }
        else -> {
            val tableRows = tableHeight(bodyHeight)
            ItemBox(area.firstColumn, bodyRow + tableRows + 1, area.columns, bodyHeight - tableRows - 1)
        }
    }
}

// How many of the view's facets the Columns layout shows: as many as leave the items itemMin wide.
private fun columnsShown(area: ScreenArea, view: BrowseView, valueCells: Int, itemMin: Int): Int =
    minOf(view.facets.size, maxOf(1, (area.columns - itemMin) / (valueCells + 1)))

// The table takes the top half of the body, in whole rows of 2 cells; the items the rest.
private fun tableHeight(bodyHeight: Int): Int = (bodyHeight / 2) / 2 * 2

/** A press held on a facet in use takes it out of the view. */
private fun Modifier.holdToDrop(onHold: () -> Unit): Modifier = longPress(onHold)

/** The picks so far, one button for each facet picked; a tap removes that facet's picks. Then Clear. */
@Composable
private fun Trail(area: ScreenArea, row: Int, view: BrowseView, onRemove: (String) -> Unit, onClear: () -> Unit) {
    val text = LocalLauncher.current.settings.text
    val picked = view.facets.filter { view.picks.containsKey(it) } + view.picks.keys.filter { it !in view.facets }
    if (picked.isEmpty()) {
        LText(text.get("browse", "trail_none"), role = "meta", modifier = Modifier.cell(area.firstColumn, row, area.columns, 2).padding(top = 8.dp))
        return
    }
    val clearWidth = 6
    val each = minOf(16, (area.columns - clearWidth - picked.size) / picked.size)
    picked.forEachIndexed { index, facet ->
        val values = view.picks[facet].orEmpty().joinToString(text.get("browse", "trail_join")) { valueWord(text, facet, it) }
        TabButton(
            label = text.get("browse", "trail_pick", mapOf("facet" to facetWord(text, facet), "values" to values)),
            selected = true,
            onClick = { onRemove(facet) },
            modifier = Modifier.cell(area.firstColumn + index * (each + 1), row, each, 2),
        )
    }
    TabButton(text.get("browse", "clear"), selected = false, onClick = onClear, modifier = Modifier.cell(area.lastColumn - clearWidth + 1, row, clearWidth, 2))
}

/**
 * One facet's values with their counts, a row of 2 cells each, picked values drawn in ink. Its
 * heading has the facet's name and, in the Columns layout, arrows that move it; a pager when
 * the values are more than fit.
 */
@Composable
private fun ValueColumn(
    facet: String,
    counts: List<Pair<String, Int>>,
    picked: List<String>,
    onPick: (String) -> Unit,
    column: Int,
    row: Int,
    width: Int,
    height: Int,
    pagerKey: Any,
    onMoveLeft: (() -> Unit)? = null,
    onMoveRight: (() -> Unit)? = null,
) {
    val env = LocalLauncher.current
    val text = env.settings.text
    var page by remember(facet, pagerKey) { mutableIntStateOf(1) }
    val perPage = maxOf(1, (height - 2) / 2)
    val shown = pageOf(counts, page, perPage)
    val wrap = env.settings.launcher.paging.wrap

    Row(Modifier.cell(column, row, width, 2), verticalAlignment = Alignment.CenterVertically) {
        if (onMoveLeft != null || onMoveRight != null) {
            ArrowButton("prev", text.get("browse", "move_left"), onMoveLeft)
        }
        LText(facetWord(text, facet), role = "subheading", modifier = Modifier.weight(1f).padding(horizontal = 4.dp))
        if (shown.pages > 1) {
            ArrowButton("back", text.get("browse", "previous")) { page = turnPage(shown.page, shown.pages, -1, wrap) }
            ArrowButton("next", text.get("browse", "next")) { page = turnPage(shown.page, shown.pages, 1, wrap) }
        }
        if (onMoveLeft != null || onMoveRight != null) {
            ArrowButton("fwd", text.get("browse", "move_right"), onMoveRight)
        }
    }
    shown.items.forEachIndexed { index, (value, count) ->
        val on = value in picked
        val ink = if (on) env.colours.paper else env.colours.ink
        Row(
            Modifier
                .cell(column, row + 2 + 2 * index, width, 2)
                .then(if (on) Modifier.background(env.colours.ink) else Modifier)
                .ruleTop(env.rules.row, env.colours.ink)
                .tap { onPick(value) }
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LText(valueWord(text, facet, value), role = "body", color = ink, modifier = Modifier.weight(1f))
            LText("$count", role = "numeral", color = ink)
        }
    }
}

/** The words for a facet, from text.yaml browse_facets. */
internal fun facetWord(text: TextCatalogue, facet: String): String = text.get("browse_facets", facet)

/**
 * The words for one value of a facet: a kind, a source or a When group from text.yaml, Yes for
 * pinned and hidden, Unfiled for an item with none, and anything else as it is (an area, a folder).
 */
internal fun valueWord(text: TextCatalogue, facet: String, value: String): String = when {
    facet == FACET_WHEN -> text.get("browse_when", value.ifEmpty { "none" })
    value == NONE -> text.get("browse_facets", "none")
    facet == FACET_KIND -> kindWord(text, value)
    facet == FACET_SOURCE -> sourceWord(text, value)
    (facet == FACET_PINNED || facet == FACET_HIDDEN) && value == YES -> text.get("browse_facets", "yes")
    else -> value
}

/** A kind's words, or the key itself for a kind text.yaml has no words for. */
internal fun kindWord(text: TextCatalogue, kind: String): String =
    if (kind in text.keys("browse_kinds")) text.get("browse_kinds", kind) else kind

internal fun sourceWord(text: TextCatalogue, source: String): String =
    if (source in text.keys("browse_sources")) text.get("browse_sources", source) else source
