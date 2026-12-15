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
    private val columns = if (landscape) grid.landscape.columns else grid.portrait.columns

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
}
