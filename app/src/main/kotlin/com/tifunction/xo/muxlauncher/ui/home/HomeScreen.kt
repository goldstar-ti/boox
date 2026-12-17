package com.tifunction.xo.muxlauncher.ui.home

import androidx.compose.runtime.Composable
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea

/**
 * Home under the header: the Notebooks view on the left with the app groups under or beside
 * it, and, one clear cell on, the canvas of μx widgets. No rule stands between them: the
 * widgets' frames do that. The canvas is left off when config.yaml turns μx off.
 */
@Composable
fun HomeScreen(area: ScreenArea) {
    val body = HomeBody(area)
    NotebooksView(body)
    HomeApps(body)
    if (LocalLauncher.current.settings.launcher.mux.enabled) HomeCanvas(body)
}
