package com.tifunction.xo.muxlauncher.ui.home

import com.tifunction.xo.muxlauncher.settings.GridConfig

/**
 * Where the fixed parts of Home sit, in cells. The numbers follow "Header, as chosen" in the
 * design README; the size of the grid and the rail come from config.yaml.
 * Columns and rows count from 1. Both orientations use the same rows.
 */
class HomeLayout(
    val landscape: Boolean,
    grid: GridConfig,
    // The search field's width as a share of the screen's width, from config.yaml.
    searchShare: Double,
) {
    val columns = if (landscape) grid.landscape.columns else grid.portrait.columns

    // The first row the app may use. The rows above it are kept clear for the system bar.
    val firstRow = grid.systemBarRows + 1

    val railColumn = columns - grid.rail.width + 1
    val railWidth = grid.rail.width

    // The header band: logo, date, items and clock, 3 rows tall. It ends one gutter cell
    // before the rail.
    val bandRow = firstRow
    val bandRows = 3
    val bandFirstColumn = 2
    val bandLastColumn = railColumn - 2

    // The logo is 3.5 cells tall and hangs half a cell under the band, so its box is 4 rows.
    // It is a little over 4 cells wide, so its box is 5 cells, and one column stays clear.
    val logoColumn = bandFirstColumn
    val logoWidth = 5
    val logoRows = 4
    val runFirstColumn = logoColumn + logoWidth + 1

    // The clear row under the band. The light rule stands on its top edge.
    val clearRow = bandRow + bandRows

    // The search field, then one clear row.
    val searchRow = clearRow + 1
    val searchColumn = 2
    val searchWidth = Math.round(columns * searchShare).toInt().coerceIn(1, bandLastColumn - searchColumn + 1)

    /**
     * The first row a screen's own content may use: one clear row under the header. The
     * framed header is [frameRows] tall; the light header ends with the search field.
     */
    fun contentRow(framed: Boolean, frameRows: Int): Int =
        if (framed) bandRow + frameRows + 1 else searchRow + 2 + 1
}

/**
 * Where the parts of the framed header sit, in cells: the owner's mock-up of 16 Dec 2026.
 * A black frame spans the screen from the band's first column to the last column, over the
 * rail, which starts lower down (owner, 17 Dec 2026). The logo stands on a black block at its
 * left end and the clock on a black block at its right end. Between them, on white, come the search field
 * and then the run of items, packed to the right against the clock's block.
 */
class FramedHeaderLayout(
    layout: HomeLayout,
    // From config.yaml: the frame's height in rows, and the clock's width in cells.
    frameRows: Int,
    clockWidth: Int,
) {
    val row = layout.bandRow
    val rows = frameRows
    val firstColumn = layout.bandFirstColumn
    val lastColumn = layout.columns

    // The logo's block is as wide as the logo's box in the light header.
    val logoColumn = firstColumn
    val logoWidth = layout.logoWidth

    // The clock's block is one cell wider than the clock, so the digits have room on each side.
    val clockWidth = clockWidth + 1
    val clockColumn = lastColumn - this.clockWidth + 1

    // The white part between the two blocks.
    val panelColumn = logoColumn + logoWidth
    val panelWidth = clockColumn - panelColumn

    // The search field starts one clear cell after the logo's block, in the same rows as the run.
    val searchColumn = panelColumn + 1
    val searchWidth = layout.searchWidth

    // The run of items takes the top three rows, between the search field and the clock's block.
    val runFirstColumn = searchColumn + searchWidth + 1
    val runLastColumn = clockColumn - 1
    val runRows = 3
}
