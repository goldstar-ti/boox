package com.tifunction.xo.muxlauncher.ui.home

import com.tifunction.xo.muxlauncher.settings.GridConfig

/**
 * Where the fixed parts of Home sit, in cells. The numbers are the table under "C3: the
 * cell grid" in the design README. The size of the grid and the rail come from config.yaml.
 * Columns and rows count from 1.
 */
class HomeLayout(
    val landscape: Boolean,
    grid: GridConfig,
) {
    private val columns = if (landscape) grid.landscape.columns else grid.portrait.columns

    // The first row the app may use. The rows above it are kept clear for the system bar.
    val firstRow = grid.systemBarRows + 1

    // The identity block (logo, date and, in landscape, the clock) is 3 rows tall.
    val identityColumn = 2
    val identityRow = firstRow
    val identityRows = 3
    val identityWidth = if (landscape) 30 else 21

    // In portrait the clock has its own block beside the identity block.
    val clockColumn = 23
    val clockWidth = 12

    val searchColumn = if (landscape) 32 else 2
    val searchRow = if (landscape) 4 else 7
    val searchWidth = if (landscape) 13 else 20

    val ruleRow = if (landscape) 6 else 9
    val railColumn = columns - grid.rail.width + 1
    val railWidth = grid.rail.width

    // The header rule stops one gutter cell short of the rail.
    val ruleWidth = railColumn - 3
}
