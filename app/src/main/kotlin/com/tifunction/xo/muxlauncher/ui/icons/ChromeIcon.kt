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
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import com.tifunction.xo.muxlauncher.ui.LocalLauncher

/**
 * Draws one of the launcher's own icons [sizePx] pixels square, in the set config.yaml
 * icons.set names.
 *
 * Tabler: the path data is on a 24-unit square, drawn as strokes [strokeUnits] wide with
 * round ends, so the drawing is scaled by sizePx / 24 and the stroke scales with it. That is
 * how the boards draw the same icons.
 *
 * Phosphor: filled shapes on a 256-unit square, in the weight icons.phosphor_weight names.
 * [strokeUnits] does not apply, since the weight is drawn into the shape.
 */
@Composable
fun ChromeIcon(
    name: String,
    sizePx: Int,
    strokeUnits: Double,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val icons = LocalLauncher.current.settings.launcher.icons
    // An icon the Phosphor maps do not hold (one drawn for this launcher) is drawn from its
    // stroke path in either set, so a new icon needs one path, not four.
    val weight = icons.phosphorWeight.takeIf { it in ChromeIcons.phosphor } ?: "regular"
    val phosphor = icons.set == "phosphor" && name in ChromeIcons.phosphor.getValue(weight)
    val path = remember(name, phosphor, weight) {
        val data = (if (phosphor) ChromeIcons.phosphor.getValue(weight)[name] else ChromeIcons.tabler[name])
            ?: error("No icon called $name in ChromeIcons")
        PathParser().parsePathString(data).toPath()
    }
    val sizeDp = with(LocalDensity.current) { sizePx.toDp() }
    Canvas(modifier.size(sizeDp)) {
        if (phosphor) {
            scale(sizePx / 256f, pivot = Offset.Zero) {
                drawPath(path = path, color = color, style = Fill)
            }
        } else {
            scale(sizePx / 24f, pivot = Offset.Zero) {
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(width = strokeUnits.toFloat(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
    }
}
