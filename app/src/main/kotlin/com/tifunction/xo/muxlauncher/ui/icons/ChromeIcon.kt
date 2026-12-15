package com.tifunction.xo.muxlauncher.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity

/**
 * Draws one of the launcher's own icons [sizePx] pixels square.
 * The path data is on a 24-unit square, so the drawing is scaled by sizePx / 24, and the
 * stroke width scales with it. That is how the boards draw the same icons.
 */
@Composable
fun ChromeIcon(
    name: String,
    sizePx: Int,
    strokeUnits: Double,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val path = remember(name) {
        val data = ChromeIcons.tabler[name] ?: error("No icon called $name in ChromeIcons")
        PathParser().parsePathString(data).toPath()
    }
    val sizeDp = with(LocalDensity.current) { sizePx.toDp() }
    Canvas(modifier.size(sizeDp)) {
        scale(sizePx / 24f, pivot = Offset.Zero) {
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = strokeUnits.toFloat(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}
