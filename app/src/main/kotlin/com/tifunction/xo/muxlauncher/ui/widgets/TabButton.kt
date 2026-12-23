package com.tifunction.xo.muxlauncher.ui.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.ruleBox

/** A button of any width and 2 cells, boxed. Ink with paper text when selected. */
@Composable
fun TabButton(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val env = LocalLauncher.current
    Box(
        modifier
            .background(if (selected) env.colours.ink else env.colours.paper)
            .ruleBox(env.rules.frame, env.colours.ink)
            .tap(onClick),
        contentAlignment = Alignment.Center,
    ) {
        LText(label, role = "button", color = if (selected) env.colours.paper else env.colours.ink)
    }
}
