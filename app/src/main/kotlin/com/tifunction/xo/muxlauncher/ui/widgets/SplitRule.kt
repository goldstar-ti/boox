package com.tifunction.xo.muxlauncher.ui.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import com.tifunction.xo.muxlauncher.ui.LocalLauncher

/** The upright rule between two views, centred in its gutter cell (split_rule() on the boards). */
@Composable
fun SplitRule(modifier: Modifier) {
    val width = with(LocalDensity.current) { LocalLauncher.current.rulePx.toDp() }
    Box(modifier, contentAlignment = Alignment.TopCenter) {
        Box(Modifier.width(width).fillMaxHeight().background(Color.Black))
    }
}
