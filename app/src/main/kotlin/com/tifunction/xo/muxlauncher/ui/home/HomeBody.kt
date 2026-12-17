package com.tifunction.xo.muxlauncher.ui.home

import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea

// Where the parts of Home sit under the header, in cells, from the C3 Home boards: the
// Notebooks view on the left with the apps under it (portrait) or beside it (landscape),
// a clear cell, then the canvas of μx widgets on the right. Pure, so the unit tests can check
// every part stays inside the rows the tablet has.

/** Rows of notebook tiles and the pitch from one row to the next, in cells. */
data class TileGrid(val rows: Int, val pitch: Int)

// A tile is a thumbnail of 8 cells over a caption of 2. With a pitch of 11 a clear cell
// stands over each thumbnail, as on the boards; 10 drops it to fit a shorter screen.
private const val TILE_CELLS = 10
private const val TILE_GAP = 1

// Portrait keeps this many cells under the New group for the apps: a clear cell, the Apps
// title and six rows of 2.
private const val PORTRAIT_APPS_CELLS = 1 + 2 + 12

/** Up to [wanted] rows of tiles in [available] rows of cells: with the clear cell if they fit, without it if not. */
fun tileGrid(available: Int, wanted: Int): TileGrid {
    if (wanted * (TILE_CELLS + TILE_GAP) <= available) return TileGrid(wanted, TILE_CELLS + TILE_GAP)
    return TileGrid(minOf(wanted, available / TILE_CELLS), TILE_CELLS)
}

/** A column of μx widgets on the canvas: where it starts, how wide it is, and its widgets top to bottom. */
data class CanvasColumn(val column: Int, val width: Int, val widgets: List<CanvasWidget>)

/** A widget by its key, and its share of the column's height (the row counts on the boards). */
data class CanvasWidget(val key: String, val weight: Int)

/** Where the app groups go: one or two columns of groups, from [firstRow] to [lastRow]. */
data class AppsPlace(val titleRow: Int, val firstRow: Int, val lastRow: Int, val columns: List<Pair<Int, Int>>)

class HomeBody(val area: ScreenArea) {
    // Notebooks: 20 columns, 3 tiles of 6 with a cell between them.
    val notebooksColumn = area.firstColumn
    val notebooksWidth = 20
    val titleRow = area.firstRow
    val tabsRow = titleRow + 2
    val tilesRow = tabsRow + 2

    // Four rows of three tiles, 12 a page, as on both C3 Home boards. The New group sits
    // under them, and in portrait the apps under that.
    val tiles = tileGrid(
        available = area.lastRow - tilesRow + 1 - 2 - if (area.landscape) 0 else PORTRAIT_APPS_CELLS,
        wanted = 4,
    )
    val newRow = tilesRow + tiles.rows * tiles.pitch

    // Apps. Portrait: under the New group, in two columns of 9 (Boox on the left, the other
    // groups on the right). Landscape: a column of 8 between the notebooks and the rule,
    // with the All apps button where the view title goes.
    val apps: AppsPlace = if (area.landscape) {
        val column = notebooksColumn + notebooksWidth + 1
        AppsPlace(titleRow = titleRow, firstRow = tabsRow, lastRow = area.lastRow, columns = listOf(column to 8))
    } else {
        val title = newRow + 3
        AppsPlace(
            titleRow = title,
            firstRow = title + 2,
            lastRow = area.lastRow,
            columns = listOf(notebooksColumn to 9, notebooksColumn + 11 to 9),
        )
    }

    // One clear gutter cell between the left side and the canvas. No rule is drawn in it:
    // the widgets' own frames mark where the canvas starts. The name is from the rule that stood here.
    val ruleColumn = if (area.landscape) apps.columns.last().let { it.first + it.second } else notebooksColumn + notebooksWidth
    val canvasColumn = ruleColumn + 1
    val canvasWidth = area.lastColumn - canvasColumn + 1

    /**
     * The canvas, from the C3 Home boards, cut to the widgets that have a source. Portrait:
     * Day, Waiting and Duties beside Tasks, Projects and This week. Landscape: three columns.
     * The weights are the row counts the boards give each widget.
     */
    val canvas: List<CanvasColumn> = if (area.landscape) {
        listOf(
            CanvasColumn(canvasColumn, 13, listOf(CanvasWidget("day", 10), CanvasWidget("duties", 5))),
            CanvasColumn(canvasColumn + 14, 17, listOf(CanvasWidget("tasks", 13), CanvasWidget("projects", 4))),
            CanvasColumn(canvasColumn + 32, canvasWidth - 32, listOf(CanvasWidget("waiting", 7), CanvasWidget("week", 7))),
        )
    } else {
        listOf(
            CanvasColumn(canvasColumn, 14, listOf(CanvasWidget("day", 10), CanvasWidget("waiting", 7), CanvasWidget("duties", 5))),
            CanvasColumn(canvasColumn + 15, canvasWidth - 15, listOf(CanvasWidget("tasks", 16), CanvasWidget("projects", 6), CanvasWidget("week", 4))),
        )
    }
    val canvasRow = titleRow + 2
}
