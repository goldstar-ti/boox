package com.tifunction.xo.muxlauncher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.CellGrid
import com.tifunction.xo.muxlauncher.ui.grid.cell

/**
 * Home: the header band, the search field and the rail on the cell grid. The notebooks,
 * apps and Mux widgets that fill the space between them come in later steps.
 */
@Composable
fun HomeScreen() {
    val env = LocalLauncher.current
    val settings = env.settings

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White)) {
        // Wider than tall means landscape: 80 x 60 cells instead of 60 x 80.
        val landscape = constraints.maxWidth > constraints.maxHeight
        val layout = HomeLayout(landscape, settings.grid)
        // Rows the screen really has. The Boox taskbar takes a few rows off the bottom.
        val rows = constraints.maxHeight / env.cellPx

        // Where each item of the header run starts, packed to the right of the band.
        val run = packHeaderRun(
            keys = headerRunKeys(landscape),
            widths = settings.launcher.header.widths,
            lastColumn = layout.bandLastColumn,
            firstColumn = layout.runFirstColumn,
        )
        val widths = settings.launcher.header.widths

        CellGrid(
            cellPx = env.cellPx,
            modifier = Modifier.fillMaxSize(),
            mirrored = settings.launcher.look.hand == "left",
        ) {
            HeaderLogo(Modifier.cell(layout.logoColumn, layout.bandRow, layout.logoWidth, layout.logoRows))

            run.forEachIndexed { index, (key, column) ->
                HeaderItem(
                    key = key,
                    first = index == 0,
                    modifier = Modifier.cell(column, layout.bandRow, widths.getValue(key), layout.bandRows),
                )
            }

            when (settings.launcher.header.rule) {
                "items" -> {
                    // From the first item to the left edge of the clock, or to the band's end with no clock.
                    val start = run.firstOrNull()?.second
                    val end = run.firstOrNull { it.first == "clock" }?.second ?: (layout.bandLastColumn + 1)
                    if (start != null && end > start) {
                        ItemsRule(Modifier.cell(start, layout.clearRow, end - start, 1))
                    }
                }
                "band" -> BandRule(
                    Modifier.cell(layout.bandFirstColumn, layout.clearRow, layout.bandLastColumn - layout.bandFirstColumn + 1, 1),
                )
            }

            SearchField(Modifier.cell(layout.searchColumn, layout.searchRow, layout.searchWidth, 2))

            Rail(
                selected = RailScreen.Home,
                modifier = Modifier.cell(layout.railColumn, layout.firstRow, layout.railWidth, rows - layout.firstRow + 1),
            )
        }
    }
}
