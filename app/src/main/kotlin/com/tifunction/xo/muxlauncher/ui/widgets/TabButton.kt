package com.tifunction.xo.muxlauncher.ui.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.ruleBox

/**
 * A button of any width and 2 cells, boxed. Ink with paper text when selected. A button that
 * is not [enabled] stays in its place, drawn in the divider grey, and takes no taps.
 */
@Composable
fun TabButton(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier, enabled: Boolean = true) {
    val env = LocalLauncher.current
    val ink = if (enabled) env.colours.ink else env.colours.divider
    Box(
        modifier
            .background(if (selected) ink else env.colours.paper)
            .ruleBox(env.rules.frame, ink)
            .tap(if (enabled) onClick else null),
        contentAlignment = Alignment.Center,
    ) {
        LText(label, role = "button", color = if (selected) env.colours.paper else ink)
    }
}
