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
        val layout = HomeLayout(landscape, settings.grid, settings.launcher.header.searchWidth)
        // Rows the screen really has. The Boox taskbar takes a few rows off the bottom.
        val rows = constraints.maxHeight / env.cellPx

        val header = settings.launcher.header
        val framed = header.style == "framed"
        val keys = headerRunKeys(landscape)
        val frame = FramedHeaderLayout(layout, header.frameRows, header.widths.getValue("clock"))

        // Where each item of the header run starts, packed to the right. In the framed header
        // the clock has its own block, so it leaves the run and the run ends before that block.
        val run = if (framed) {
            packHeaderRun(keys - "clock", header.widths, lastColumn = frame.runLastColumn, firstColumn = frame.runFirstColumn)
        } else {
            packHeaderRun(keys, header.widths, lastColumn = layout.bandLastColumn, firstColumn = layout.runFirstColumn)
        }

        CellGrid(
            cellPx = env.cellPx,
            modifier = Modifier.fillMaxSize(),
            mirrored = settings.launcher.look.hand == "left",
        ) {
            if (framed) {
                FramedHeader(frame, run, showClock = "clock" in keys)
            } else {
                LightHeader(layout, run)
            }

            Rail(
                selected = RailScreen.Home,
                modifier = Modifier.cell(layout.railColumn, layout.firstRow, layout.railWidth, rows - layout.firstRow + 1),
            )
        }
    }
}

// The band the owner drew on 15 Dec 2026: the logo, the run with the clock at its end, the
// light rule under the run, and the search field under the logo.
@Composable
private fun LightHeader(layout: HomeLayout, run: List<Pair<String, Int>>) {
    val header = LocalLauncher.current.settings.launcher.header

    HeaderLogo(Modifier.cell(layout.logoColumn, layout.bandRow, layout.logoWidth, layout.logoRows))

    run.forEachIndexed { index, (key, column) ->
        HeaderItem(
            key = key,
            first = index == 0,
            modifier = Modifier.cell(column, layout.bandRow, header.widths.getValue(key), layout.bandRows),
        )
    }

    when (header.rule) {
        "items" -> {
            // From the first item to the end of the band, so the rule runs under the clock too.
            val start = run.firstOrNull()?.second
            val end = layout.bandLastColumn + 1
            if (start != null && end > start) {
                ItemsRule(Modifier.cell(start, layout.clearRow, end - start, 1))
            }
        }
        "band" -> BandRule(
            Modifier.cell(layout.bandFirstColumn, layout.clearRow, layout.bandLastColumn - layout.bandFirstColumn + 1, 1),
        )
    }

    SearchField(Modifier.cell(layout.searchColumn, layout.searchRow, layout.searchWidth, 2))
}
