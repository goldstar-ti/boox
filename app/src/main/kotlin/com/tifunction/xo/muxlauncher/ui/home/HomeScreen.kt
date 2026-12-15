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
 * Home: the header and the rail on the cell grid. The notebooks, apps and Mux widgets that
 * fill the space between them come in later steps.
 */
@Composable
fun HomeScreen() {
    val env = LocalLauncher.current
    val grid = env.settings.grid

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White)) {
        // Wider than tall means landscape: 80 x 60 cells instead of 60 x 80.
        val landscape = constraints.maxWidth > constraints.maxHeight
        val layout = HomeLayout(landscape, grid)
        // Rows the screen really has. The Boox taskbar takes a few rows off the bottom.
        val rows = constraints.maxHeight / env.cellPx

        CellGrid(
            cellPx = env.cellPx,
            modifier = Modifier.fillMaxSize(),
            mirrored = env.settings.launcher.look.hand == "left",
        ) {
            IdentityBlock(
                showClockHere = landscape,
                modifier = Modifier.cell(layout.identityColumn, layout.identityRow, layout.identityWidth, layout.identityRows),
            )
            if (!landscape && env.settings.launcher.status.show) {
                ClockBlock(
                    modifier = Modifier.cell(layout.clockColumn, layout.identityRow, layout.clockWidth, layout.identityRows),
                )
            }
            SearchField(Modifier.cell(layout.searchColumn, layout.searchRow, layout.searchWidth, 2))
            HeaderRule(Modifier.cell(layout.identityColumn, layout.ruleRow, layout.ruleWidth, 1))
            Rail(
                selected = RailScreen.Home,
                modifier = Modifier.cell(layout.railColumn, layout.firstRow, layout.railWidth, rows - layout.firstRow + 1),
            )
        }
    }
}
