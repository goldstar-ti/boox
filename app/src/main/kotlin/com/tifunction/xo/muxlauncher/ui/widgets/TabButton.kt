package com.tifunction.xo.muxlauncher.ui.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.ruleBox

/** A button of any width and 2 cells, boxed. Black with white text when selected. */
@Composable
fun TabButton(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val env = LocalLauncher.current
    Box(
        modifier
            .background(if (selected) Color.Black else Color.White)
            .ruleBox(env.rulePx)
            .tap(onClick),
        contentAlignment = Alignment.Center,
    ) {
        LText(label, role = "button", color = if (selected) Color.White else Color.Black)
    }
}
