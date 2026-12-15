package com.tifunction.xo.muxlauncher.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.tifunction.xo.muxlauncher.mux.LocalMux
import com.tifunction.xo.muxlauncher.mux.MuxStatus
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.widgets.MuxListWidget
import com.tifunction.xo.muxlauncher.ui.widgets.ViewTitle
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp
import com.tifunction.xo.muxlauncher.ui.widgets.muxSyncWords
import com.tifunction.xo.muxlauncher.ui.widgets.rowsThatFit

/** One column of widgets on a screen: its first column and width, and the widgets top to bottom. */
data class WidgetColumn(val column: Int, val width: Int, val widgets: List<String>)

/**
 * The Tasks screen's columns: Tasks the full height on the left, then Waiting and Someday,
 * Projects and Duties. Columns are 1 cell apart. Pure, so a test can check they fit.
 */
fun tasksColumns(area: ScreenArea): List<WidgetColumn> {
    val first = area.firstColumn
    return if (area.landscape) {
        // 75 columns: 20, then three of 17 or 18.
        listOf(
            WidgetColumn(first, 20, listOf("tasks")),
            WidgetColumn(first + 21, 17, listOf("waiting")),
            WidgetColumn(first + 39, 17, listOf("projects")),
            WidgetColumn(first + 57, area.lastColumn - (first + 57) + 1, listOf("duties", "someday")),
        )
    } else {
        // 55 columns: 20, 17 and 16.
        listOf(
            WidgetColumn(first, 20, listOf("tasks")),
            WidgetColumn(first + 21, 17, listOf("waiting", "someday")),
            WidgetColumn(first + 39, area.lastColumn - (first + 39) + 1, listOf("projects", "duties")),
        )
    }
}

/**
 * Splits [cells] rows among [count] widgets stacked with nothing between them, each a strip
 * and whole rows of 2 cells. The first widgets get any rows left over.
 */
fun stackHeights(cells: Int, count: Int): List<Int> {
    val rows = rowsThatFit(cells) - (count - 1)
    return List(count) { index -> rows / count + if (index < rows % count) 1 else 0 }
}

/** The Tasks screen: the Mux lists, or the sign-in when Mux wants one. */
@Composable
fun TasksScreen(area: ScreenArea) {
    val text = LocalLauncher.current.settings.text
    val mux = LocalMux.current

    ViewTitle(
        title = text.get("mux", "tasks"),
        right = muxSyncWords(),
        modifier = Modifier.cell(area.firstColumn, area.firstRow, area.columns, 2),
    )
    val top = area.firstRow + 2

    when (mux.status) {
        MuxStatus.NotSetUp -> Column(
            Modifier.cell(area.firstColumn, top, area.columns, 6),
            verticalArrangement = Arrangement.spacedBy(cellsDp(1)),
        ) {
            LText(text.get("mux", "not_set_up"), role = "title")
            LText(text.get("mux", "not_set_up_hint"), role = "body")
        }
        MuxStatus.SignedOut -> SignInPanel(Modifier.cell(area.firstColumn, top, 24, 20))
        else -> WidgetColumns(tasksColumns(area), top, area.lastRow)
    }
}

/** Draws each column's widgets stacked from [top] down to [lastRow]. */
@Composable
fun WidgetColumns(columns: List<WidgetColumn>, top: Int, lastRow: Int) {
    val text = LocalLauncher.current.settings.text
    for (column in columns) {
        val heights = stackHeights(lastRow - top + 1, column.widgets.size)
        var row = top
        column.widgets.forEachIndexed { index, key ->
            val rows = heights[index]
            MuxListWidget(
                title = text.get("mux", key),
                key = key,
                rows = rows,
                modifier = Modifier.cell(column.column, row, column.width, 2 + 2 * rows),
            )
            row += 2 + 2 * rows
        }
    }
}
