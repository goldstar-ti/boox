package com.tifunction.xo.muxlauncher.ui.home

import androidx.compose.runtime.Composable
import com.tifunction.xo.muxlauncher.ui.LocalLauncher

/**
 * Where each item of the framed header's run starts, packed to the right. The clock has its
 * own block, so it leaves the run and the run ends before that block.
 */
fun framedRun(frame: FramedHeaderLayout, keys: List<String>, widths: Map<String, Int>): List<Pair<String, Int>> =
    packHeaderRun(keys - "clock", widths, lastColumn = frame.runLastColumn, firstColumn = frame.runFirstColumn)

/** Where each item of the light header's run starts: the clock is the run's last item. */
fun lightRun(light: LightHeaderLayout, keys: List<String>, widths: Map<String, Int>): List<Pair<String, Int>> =
    packHeaderRun(keys, widths, lastColumn = light.bandLastColumn, firstColumn = light.runFirstColumn)

/**
 * The real header (the logo, the search glass, the run of items and the clock) drawn inside
 * the cells [firstColumn] to [lastColumn] from [firstRow]. [style] is "framed" or "light"
 * (config.yaml header.style). [rows] is the framed header's height; the light header has a
 * fixed height. [shareOf] is the number of columns the search field's width is a share of:
 * the screen's columns for the screen's header, the block's own for a widget.
 *
 * It must stand inside a CellGrid, as the rest of Home does. The screen's frame calls it with
 * the screen's bounds, and the Header widget with its own, so one drawing serves both.
 */
@Composable
fun HeaderBlock(
    style: String,
    firstColumn: Int,
    lastColumn: Int,
    firstRow: Int,
    rows: Int,
    landscape: Boolean,
    shareOf: Int = lastColumn - firstColumn + 1,
) {
    val header = LocalLauncher.current.settings.launcher.header
    val keys = headerRunKeys(landscape)
    if (style == "framed") {
        val frame = FramedHeaderLayout.inBounds(firstColumn, lastColumn, firstRow, rows, header, shareOf)
        FramedHeader(frame, framedRun(frame, keys, header.widths), showClock = "clock" in keys)
    } else {
        val light = LightHeaderLayout.inBounds(firstColumn, lastColumn, firstRow, header, shareOf)
        LightHeader(light, lightRun(light, keys, header.widths))
    }
}
