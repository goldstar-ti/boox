package com.tifunction.xo.muxlauncher.ui.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.pattern.patternBehind
import com.tifunction.xo.muxlauncher.ui.ruleBottom
import com.tifunction.xo.muxlauncher.ui.ruleBox
import com.tifunction.xo.muxlauncher.ui.ruleEdges
import com.tifunction.xo.muxlauncher.ui.ruleTop

// The look below (border, header, lines and margins) comes from LocalWidgetLook (WidgetLook.kt):
// the default is this board look; a widget on a dashboard takes the owner's choices.
//
// A widget, as the C3 boards draw it (widget() and ROW in tools/build_boards.py): a black
// strip 2 cells tall with the title in white, then rows of 2 cells, each with a rule along
// its top: the light row rule over a row that holds something, and the dotted empty rule
// over a row that holds nothing. The widget has the frame rule down each side and along the
// bottom, and no rule of its own on top, so widgets stacked with no cells between them
// share their lines.

/** How a row is laid out. The names follow the row kinds on the boards. */
enum class RowKind {
    /** Title, with a note on the right. */
    Pair,

    /** A tick box, the title, and a note on the right. */
    Tick,

    /** A time, the title, and a note on the right. Used by the Day widget. */
    Day,
}

/** One row of a widget. Fields a row kind does not use are left empty. */
data class WidgetRow(
    val title: String,
    val note: String = "",
    val time: String = "",
    // Tick rows: the box is filled.
    val done: Boolean = false,
    // Day rows: drawn in reverse, paper on ink, for the row that is happening now.
    val inverted: Boolean = false,
    val onClick: (() -> Unit)? = null,
    // Tick rows: a tap on the box. Kept apart from onClick so the row can open something else.
    val onTick: (() -> Unit)? = null,
)

/**
 * A widget that fills the cells [modifier] gives it. [rowCount] rows are drawn whatever the
 * number of [rows], so the lines meet those of the widgets beside it. With no rows, [empty]
 * is written in the first one. Tapping the strip calls [onStrip], which a widget with more
 * than one page uses to turn the page.
 */
@Composable
fun Widget(
    title: String,
    right: String,
    rows: List<WidgetRow>,
    rowCount: Int,
    kind: RowKind,
    modifier: Modifier = Modifier,
    empty: String? = null,
    onStrip: (() -> Unit)? = null,
) {
    val env = LocalLauncher.current
    val look = currentWidgetLook()
    val ink = env.colours.ink
    val rowHeight = cellsDp(2)
    val padding = cellsDp(look.paddingCells)

    // The border goes down each side and along the bottom, inside the widget's own cells, over
    // the rows so a row's own background does not hide it. A black strip closes the top; with
    // an open header or none the border closes it too.
    val edged = look.border?.let { modifier.ruleEdges(it, ink, top = look.header != "strip") } ?: modifier
    Column(edged) {
        when (look.header) {
            "strip" -> Row(
                Modifier
                    .fillMaxWidth()
                    .height(rowHeight)
                    .background(env.colours.ink)
                    .patternBehind(look.headerPattern)
                    .tap(onStrip)
                    .padding(horizontal = padding.coerceAtLeast(4.dp)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LText(title, role = "subheading", color = env.colours.paper, modifier = Modifier.weight(1f))
                if (right.isNotEmpty()) LText(right, role = "subheading", color = env.colours.paper)
            }
            "open" -> Row(
                Modifier
                    .fillMaxWidth()
                    .height(rowHeight)
                    .patternBehind(look.headerPattern)
                    .then(look.headerRule?.let { Modifier.ruleBottom(it, ink) } ?: Modifier)
                    .tap(onStrip)
                    .padding(horizontal = padding.coerceAtLeast(4.dp)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LText(title, role = "subheading", modifier = Modifier.weight(1f))
                if (right.isNotEmpty()) LText(right, role = "subheading")
            }
            // No header: nothing to tap to turn a page, so a widget with more than one page shows its first.
            else -> {}
        }

        for (index in 0 until rowCount) {
            val row = rows.getOrNull(index)
            // With no header, the first row's top line would lie on the border; it is left off.
            val first = index == 0 && look.header != "strip"
            when {
                row != null -> WidgetRowView(row, kind, look, lineOff = first, Modifier.fillMaxWidth().height(rowHeight))
                index == 0 && empty != null -> WidgetRowView(WidgetRow(empty), RowKind.Pair, look, lineOff = first, Modifier.fillMaxWidth().height(rowHeight))
                else -> BlankRow(look, lineOff = first, Modifier.fillMaxWidth().height(rowHeight))
            }
        }
    }
}

@Composable
private fun WidgetRowView(row: WidgetRow, kind: RowKind, look: WidgetLook, lineOff: Boolean, modifier: Modifier) {
    val env = LocalLauncher.current
    val ink = if (row.inverted) env.colours.paper else env.colours.ink
    val paper = if (row.inverted) env.colours.ink else env.colours.paper
    val line = look.dividers?.takeUnless { lineOff }
    Row(
        modifier
            // Only a row drawn in reverse fills itself: the others are on the screen's paper
            // already, and leaving them clear lets a widget's background pattern show behind them.
            .then(if (row.inverted) Modifier.background(paper) else Modifier)
            .then(line?.let { Modifier.ruleTop(it, env.colours.ink, look.insetPx) } ?: Modifier)
            .tap(row.onClick)
            .padding(horizontal = cellsDp(look.paddingCells)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (kind) {
            // The box takes taps over 2 cells by the row's height, which is easier to hit with a finger than the box.
            RowKind.Tick -> Box(
                Modifier.width(cellsDp(2)).fillMaxHeight().tap(row.onTick),
                contentAlignment = Alignment.CenterStart,
            ) { TickBox(row.done) }
            RowKind.Day -> LText(row.time, role = "numeral", color = ink, modifier = Modifier.width(cellsDp(2.5)))
            RowKind.Pair -> {}
        }
        LText(row.title, role = "title", color = ink, modifier = Modifier.weight(1f))
        if (row.note.isNotEmpty()) LText(row.note, role = "meta", color = ink)
    }
}

@Composable
private fun BlankRow(look: WidgetLook, lineOff: Boolean, modifier: Modifier) {
    val env = LocalLauncher.current
    val line = look.emptyRows?.takeUnless { lineOff }
    Box(modifier.then(line?.let { Modifier.ruleTop(it, env.colours.ink, look.insetPx) } ?: Modifier))
}

// A box of one cell with a rule round it, filled when the task is done.
@Composable
private fun TickBox(done: Boolean) {
    val env = LocalLauncher.current
    Box(
        Modifier
            .size(cellsDp(1))
            .background(if (done) env.colours.ink else env.colours.paper)
            .ruleBox(env.rules.frame, env.colours.ink),
    )
}

/** A tap with no ripple: e-ink shows no animation, and a ripple would only leave a ghost. */
@Composable
fun Modifier.tap(onClick: (() -> Unit)?): Modifier {
    if (onClick == null) return this
    val source = remember { MutableInteractionSource() }
    return clickable(interactionSource = source, indication = null, onClick = onClick)
}

/** [cells] grid cells as dp, for sizes inside a component. */
@Composable
fun cellsDp(cells: Number): Dp = with(LocalDensity.current) { (LocalLauncher.current.cellPx * cells.toFloat()).toDp() }
