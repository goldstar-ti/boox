package com.tifunction.xo.muxlauncher.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.widgets.SplitRule

/**
 * Home under the header: the Notebooks view on the left with the app groups under or beside
 * it, and, beyond a rule, the canvas of
 * μx widgets. The canvas is left off when config.yaml turns μx off.
 */
@Composable
fun HomeScreen(area: ScreenArea) {
    val body = HomeBody(area)
    NotebooksView(body)
    HomeApps(body)
    SplitRule(Modifier.cell(body.ruleColumn, area.firstRow, 1, area.rows))
    if (LocalLauncher.current.settings.launcher.mux.enabled) HomeCanvas(body)
}
