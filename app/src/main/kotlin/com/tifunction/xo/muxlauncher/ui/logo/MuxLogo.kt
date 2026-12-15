package com.tifunction.xo.muxlauncher.ui.logo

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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity

// The Mux wordmark: a light micro sign (mu), then the switch mark (two arms and a bar).
// The shapes are the vector drawing from the owner's identity canvas, as on the design
// boards. The drawing spans x 0 to 56.5 and y 7.5 to 56.5.
private const val MU = "M0.005 39.244V26.033H0.935V31.945Q0.935 33.326 1.658 34.017Q2.381 34.708 3.593 34.708Q4.512 34.708 5.254 34.3Q5.996 33.891 6.434 33.118Q6.873 32.344 6.873 31.258V26.033H7.803V35.336H7.021L6.952 33.376Q6.557 34.352 5.643 34.937Q4.73 35.522 3.528 35.522Q2.672 35.522 1.985 35.168Q1.298 34.814 0.935 34.111V39.244Z"
private const val ARM_TOP = "M17.43 28.32 L9.76 20.64 A7.7 7.7 0 0 1 20.64 9.76 L28.32 17.43 Z"
private const val ARM_BOTTOM = "M35.68 46.57 L43.36 54.24 A7.7 7.7 0 0 0 54.24 43.36 L46.57 35.68 Z"
private const val BAR = "M15.2 48.8 L48.8 15.2"
private const val BAR_WIDTH = 15.4f

private const val VIEW_TOP = 7.5f
private const val VIEW_WIDTH = 56.5f
private const val VIEW_HEIGHT = 49f

/** The logo's colours: one ink, or the identity's three colours. */
class LogoColours(val mu: Color, val arms: Color, val bar: Color) {
    companion object {
        fun ink(ink: Color) = LogoColours(ink, ink, ink)
    }
}

/**
 * Draws the wordmark [heightPx] tall. Its width follows from the drawing's shape.
 * [muWeight] makes the micro sign heavier: its outline is also stroked that wide, in the
 * drawing's units, which thickens every stem by the same amount.
 */
@Composable
fun MuxLogo(heightPx: Int, colours: LogoColours, modifier: Modifier = Modifier, muWeight: Float = 0f) {
    val paths = remember {
        listOf(MU, ARM_TOP, ARM_BOTTOM).map { PathParser().parsePathString(it).toPath() }
    }
    val barPath = remember { PathParser().parsePathString(BAR).toPath() }
    val widthPx = heightPx * VIEW_WIDTH / VIEW_HEIGHT
    val density = LocalDensity.current
    val size = with(density) { androidx.compose.ui.unit.DpSize(widthPx.toDp(), heightPx.toDp()) }

    Canvas(modifier.size(size)) {
        scale(heightPx / VIEW_HEIGHT, pivot = Offset.Zero) {
            translate(top = -VIEW_TOP) {
                drawPath(paths[0], colours.mu)
                if (muWeight > 0f) {
                    drawPath(paths[0], colours.mu, style = Stroke(width = muWeight, join = StrokeJoin.Round))
                }
                drawPath(paths[1], colours.arms)
                drawPath(paths[2], colours.arms)
                drawPath(barPath, colours.bar, style = Stroke(width = BAR_WIDTH, cap = StrokeCap.Round))
            }
        }
    }
}
