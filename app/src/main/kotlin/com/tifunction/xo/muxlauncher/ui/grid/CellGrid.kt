package com.tifunction.xo.muxlauncher.ui.grid

import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.ParentDataModifierNode
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density

// Where a component sits on the grid, counted in cells. Columns and rows start at 1,
// the same way the design boards number them.
class CellPlacement(
    val column: Int,
    val row: Int,
    val widthCells: Int,
    val heightCells: Int,
)

/**
 * Puts each child at the column and row its [cell] modifier names, and makes it exactly
 * its width and height in cells. A child with no [cell] modifier is an error, so a
 * component cannot land somewhere by accident.
 *
 * A custom Layout is used because the grid needs no scrolling, no wrapping and no
 * guessing: every size is a whole number of cells, and every position is too.
 *
 * [mirrored] flips the grid so column 1 is on the right. That is how the rail moves to
 * the left for a left-handed stylus.
 *
 * [overlay] is the colour of the cell lines drawn over everything (grid.show_overlay). Null draws none.
 */
@Composable
fun CellGrid(
    cellPx: Int,
    modifier: Modifier = Modifier,
    mirrored: Boolean = false,
    overlay: Color? = null,
    content: @Composable () -> Unit,
) {
    // grid.show_overlay in config.yaml: the cells drawn over the screen, as the boards' Grid tweak does.
    val lines = if (overlay != null) {
        Modifier.drawWithContent {
            drawContent()
            var x = 0f
            while (x <= size.width) { drawLine(overlay, Offset(x, 0f), Offset(x, size.height)); x += cellPx }
            var y = 0f
            while (y <= size.height) { drawLine(overlay, Offset(0f, y), Offset(size.width, y)); y += cellPx }
        }
    } else {
        Modifier
    }
    Layout(content = content, modifier = modifier.then(lines)) { measurables, constraints ->
        val gridWidth = constraints.maxWidth
        val gridHeight = constraints.maxHeight

        val placed = measurables.map { measurable ->
            val cell = measurable.parentData as? CellPlacement
                ?: error("Every child of CellGrid needs a Modifier.cell(...)")
            // A component squeezed to no cells (a page drawn in a widget narrower than its
            // layout) is measured as empty rather than stopping the app.
            val size = Constraints.fixed(maxOf(0, cell.widthCells) * cellPx, maxOf(0, cell.heightCells) * cellPx)
            cell to measurable.measure(size)
        }

        layout(gridWidth, gridHeight) {
            for ((cell, placeable) in placed) {
                val left = (cell.column - 1) * cellPx
                val x = if (mirrored) gridWidth - left - placeable.width else left
                placeable.place(x, (cell.row - 1) * cellPx)
            }
        }
    }
}

/** Places a component on the grid: [column] and [row] of its top-left cell, then its size in cells. */
fun Modifier.cell(column: Int, row: Int, width: Int, height: Int): Modifier =
    this then CellElement(CellPlacement(column, row, width, height))

// A modifier that attaches a CellPlacement to the child, for CellGrid to read as parentData.
private data class CellElement(val placement: CellPlacement) : ModifierNodeElement<CellNode>() {
    override fun create() = CellNode(placement)

    override fun update(node: CellNode) {
        node.placement = placement
    }
}

private class CellNode(var placement: CellPlacement) : Modifier.Node(), ParentDataModifierNode {
    override fun Density.modifyParentData(parentData: Any?): Any = placement
}
