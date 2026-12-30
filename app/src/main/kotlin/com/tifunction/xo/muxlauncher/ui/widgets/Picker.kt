package com.tifunction.xo.muxlauncher.ui.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.inCapitals
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.ruleBox
import kotlin.math.ceil

// A picker: a framed button with the chosen item's name and a down triangle. A tap opens the
// list of every item under it; a tap on an item chooses it and closes the list. Compose has a
// drop-down menu, but it is a popup that animates and scrolls, and this launcher does neither,
// so the list is drawn on the cell grid like the rail menus.

/**
 * The cells a picker needs so the longest of [names] fits with two characters to spare, and the
 * 2 cells of its triangle. Measured in the button type role, as the picker draws its words.
 */
@Composable
fun pickerCells(names: List<String>): Int {
    val env = LocalLauncher.current
    val measurer = rememberTextMeasurer()
    val style = env.type.style("button", null, null, null, null)
    val caps = env.type.caps("button")
    return remember(names, style) {
        val widest = names.maxOfOrNull { name ->
            val words = if (caps) inCapitals(name) else name
            // Two characters of room: one each side of the words.
            measurer.measure("0${words}0", style).size.width
        } ?: 0
        ceil(widest.toDouble() / env.cellPx).toInt() + TRIANGLE_CELLS
    }
}

/** The picker's button at [column], [row], [width] cells wide and 2 cells tall. */
@Composable
fun PickerButton(name: String, open: Boolean, description: String, column: Int, row: Int, width: Int, onClick: () -> Unit) {
    val env = LocalLauncher.current
    val ink = env.colours.ink
    val paper = env.colours.paper
    Row(
        Modifier
            .cell(column, row, width, 2)
            .background(if (open) ink else paper)
            .ruleBox(env.rules.frame, ink)
            .tap(onClick)
            .semantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).fillMaxHeight().padding(start = cellsDp(0.5)), contentAlignment = Alignment.CenterStart) {
            LText(name, role = "button", color = if (open) paper else ink)
        }
        Box(Modifier.width(cellsDp(TRIANGLE_CELLS.toDouble())).fillMaxHeight(), contentAlignment = Alignment.Center) {
            LText(env.settings.text.get("controls", "picker_open"), role = "button", color = if (open) paper else ink)
        }
    }
}

/**
 * The open list under a picker: a catch over [screenColumns] by [screenRows] that closes it, then
 * a row of 2 cells for each of [names] from [column], [row], the chosen one in ink. Draw it last,
 * so it lies over the screen.
 */
@Composable
fun PickerList(
    names: List<String>,
    chosen: Int,
    column: Int,
    row: Int,
    width: Int,
    screenColumns: Int,
    screenRows: Int,
    onPick: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val env = LocalLauncher.current
    Box(Modifier.cell(1, 1, screenColumns, screenRows).tap(onClose))
    // As many rows as fit under the button; nothing scrolls.
    val fit = ((screenRows - row + 1) / 2).coerceAtLeast(1)
    names.take(fit).forEachIndexed { index, name ->
        val on = index == chosen
        Box(
            Modifier
                .cell(column, row + 2 * index, width, 2)
                .background(if (on) env.colours.ink else env.colours.paper)
                .ruleBox(env.rules.frame, env.colours.ink)
                .tap { onPick(index) }
                .padding(start = cellsDp(0.5)),
            contentAlignment = Alignment.CenterStart,
        ) {
            LText(name, role = "button", color = if (on) env.colours.paper else env.colours.ink)
        }
    }
}

// The down triangle at the right of the button, in cells.
private const val TRIANGLE_CELLS = 2
