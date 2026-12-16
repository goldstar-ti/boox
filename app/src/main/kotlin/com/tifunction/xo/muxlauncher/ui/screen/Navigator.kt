package com.tifunction.xo.muxlauncher.ui.screen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.tifunction.xo.muxlauncher.ui.home.RailScreen

/** A screen the rail has no button for. It opens over a rail screen and Back closes it. */
sealed interface ExtraScreen {
    /** Every app, or the apps of one group by its id in config.yaml. */
    data class Apps(val group: String?) : ExtraScreen

    /** The name builder for a new notebook of [kind] (pen, text or infinite). */
    data class NewNotebook(val kind: String) : ExtraScreen
}

/**
 * Which screen shows. A handful of screens and one level of depth need no navigation
 * library: two values, kept as Compose state so the screen redraws when either changes.
 */
class Navigator {
    var screen by mutableStateOf(RailScreen.Home)
        private set
    var extra by mutableStateOf<ExtraScreen?>(null)
        private set

    /** A rail button: go to that screen, closing any extra screen. */
    fun go(to: RailScreen) {
        screen = to
        extra = null
    }

    fun open(to: ExtraScreen) {
        extra = to
    }

    /** Back closes an extra screen first, then returns to Home. */
    fun back() {
        if (extra != null) extra = null else screen = RailScreen.Home
    }

    val canGoBack: Boolean get() = extra != null || screen != RailScreen.Home
}

val LocalNavigator = staticCompositionLocalOf<Navigator> { error("Navigator is missing above this component") }
