package com.tifunction.xo.muxlauncher.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.widgets.SplitRule

/**
 * Home under the header: the Notebooks view on the left and, beyond a rule, the canvas of
 * widgets. The apps under the notebooks and the canvas widgets come in later steps.
 */
@Composable
fun HomeScreen(area: ScreenArea) {
    val body = HomeBody(area)
    NotebooksView(body)
    SplitRule(Modifier.cell(body.ruleColumn, area.firstRow, 1, area.rows))
}
