package com.tifunction.xo.muxlauncher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.logo.LogoColours
import com.tifunction.xo.muxlauncher.ui.logo.MuxLogo
import com.tifunction.xo.muxlauncher.ui.parseColour
import com.tifunction.xo.muxlauncher.ui.status.rememberClockTime

// The framed header, from the owner's mock-up of 16 Dec 2026. Everything here is placed
// on the cell grid by the caller, as children of the same CellGrid as the rest of Home:
// a composable that emits several layouts in a row adds each one to the grid.

// The digits of Roboto Flex stand about 0.71 em tall. The clock is centred on half of that.
private const val DIGIT_HEIGHT_EM = 0.71

/**
 * The frame, its two black blocks and the white part between them, then the logo, the run,
 * the clock and the search field. [run] is the run without the clock, already packed.
 * [showClock] is false when the clock is switched off or not in the list.
 */
@Composable
fun FramedHeader(frame: FramedHeaderLayout, run: List<Pair<String, Int>>, showClock: Boolean) {
    val env = LocalLauncher.current
    val header = env.settings.launcher.header

    // One black box under the whole frame, then the white part on top of it, inset by the
    // frame's line at the top and bottom. The blocks at the ends are what stays black.
    Box(Modifier.cell(frame.firstColumn, frame.row, frame.lastColumn - frame.firstColumn + 1, frame.rows).background(Color.Black))
    Box(
        Modifier
            .cell(frame.panelColumn, frame.row, frame.panelWidth, frame.rows)
            .padding(vertical = header.frameStroke.dp)
            .background(Color.White),
    )

    FramedLogo(Modifier.cell(frame.logoColumn, frame.row, frame.logoWidth, frame.rows))

    run.forEachIndexed { index, (key, column) ->
        HeaderItem(
            key = key,
            first = index == 0,
            modifier = Modifier.cell(column, frame.row, header.widths.getValue(key), frame.runRows),
        )
    }

    if (showClock) {
        FramedClock(Modifier.cell(frame.clockColumn, frame.row, frame.clockWidth, frame.rows))
    }

    // The field's line stands half a cell above the frame's line.
    val lift = header.frameStroke.dp + with(LocalDensity.current) { (env.cellPx / 2).toDp() }
    SearchField(Modifier.cell(frame.searchColumn, frame.searchRow, frame.searchWidth, 2).padding(bottom = lift))
}

// The logo in white, centred in its black block. With the three-colour logo the colours stay.
@Composable
private fun FramedLogo(modifier: Modifier) {
    val env = LocalLauncher.current
    val logo = env.settings.type.logo
    val colours = if (logo.colour == "full") {
        LogoColours(parseColour(logo.full.mu), parseColour(logo.full.arms), parseColour(logo.full.bar))
    } else {
        LogoColours.ink(Color.White)
    }
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        MuxLogo(
            heightPx = (logo.heightCells * env.cellPx).toInt(),
            colours = colours,
            muWeight = logo.muWeight.toFloat(),
        )
    }
}

/**
 * The clock in white, centred in its black block. A custom Layout places it by its baseline,
 * so the digits, not the text's line box, sit in the middle of the block.
 */
@Composable
private fun FramedClock(modifier: Modifier) {
    val env = LocalLauncher.current
    val header = env.settings.launcher.header
    val now = rememberClockTime(env.settings.launcher.status.clockUpdate)
    val sizePx = with(LocalDensity.current) { header.clockSize.dp.toPx() }

    Layout(
        modifier = modifier.fillMaxSize(),
        content = {
            LText(
                text = env.settings.text.get("header", "clock", clockValues(now, env.settings.launcher.status.clock24h)),
                role = "clock",
                color = Color.White,
                sizeDp = header.clockSize,
                weight = header.clockWeight.toDouble(),
                trackingEm = header.clockTracking,
                lineHeight = 1.0,
            )
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val clock = measurables[0].measure(Constraints(maxWidth = width))
        val baseline = (height / 2 + sizePx * DIGIT_HEIGHT_EM / 2).toInt()
        layout(width, height) {
            clock.place((width - clock.width) / 2, baseline - clock[FirstBaseline])
        }
    }
}
