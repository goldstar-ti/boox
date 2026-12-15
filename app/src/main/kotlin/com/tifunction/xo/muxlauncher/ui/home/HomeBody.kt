package com.tifunction.xo.muxlauncher.ui.home

import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea

// Where the parts of Home sit under the header, in cells, from the C3 Home boards: the
// Notebooks view on the left, a rule, then the canvas of widgets on the right. Pure, so the
// unit tests can check every part stays inside the rows the tablet has.

/** Rows of notebook tiles and the pitch from one row to the next, in cells. */
data class TileGrid(val rows: Int, val pitch: Int)

// A tile is a thumbnail of 8 cells over a caption of 2. With a pitch of 11 a clear cell
// stands over each thumbnail, as on the boards; 10 drops it to fit a shorter screen.
private const val TILE_CELLS = 10
private const val TILE_GAP = 1

/** Up to [wanted] rows of tiles in [available] rows of cells: with the clear cell if they fit, without it if not. */
fun tileGrid(available: Int, wanted: Int): TileGrid {
    if (wanted * (TILE_CELLS + TILE_GAP) <= available) return TileGrid(wanted, TILE_CELLS + TILE_GAP)
    return TileGrid(minOf(wanted, available / TILE_CELLS), TILE_CELLS)
}

class HomeBody(val area: ScreenArea) {
    // Notebooks: 20 columns, 3 tiles of 6 with a cell between them.
    val notebooksColumn = area.firstColumn
    val notebooksWidth = 20
    val titleRow = area.firstRow
    val tabsRow = titleRow + 2
    val tilesRow = tabsRow + 2

    // Four rows of three tiles, 12 a page, as on both C3 Home boards. The New group sits
    // under them.
    val tiles = tileGrid(available = area.lastRow - tilesRow + 1 - 2, wanted = 4)
    val newRow = tilesRow + tiles.rows * tiles.pitch

    // The rule between the notebooks and the canvas stands in a gutter cell.
    val ruleColumn = notebooksColumn + notebooksWidth
    val canvasColumn = ruleColumn + 1
    val canvasWidth = area.lastColumn - canvasColumn + 1
}
