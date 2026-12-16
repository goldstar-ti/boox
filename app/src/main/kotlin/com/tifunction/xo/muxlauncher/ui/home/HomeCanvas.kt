package com.tifunction.xo.muxlauncher.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.tifunction.xo.muxlauncher.calendar.rememberEvents
import com.tifunction.xo.muxlauncher.mux.LocalMux
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.status.rememberNow
import com.tifunction.xo.muxlauncher.ui.tasks.weightedHeights
import com.tifunction.xo.muxlauncher.ui.widgets.DayWidget
import com.tifunction.xo.muxlauncher.ui.widgets.MuxListWidget
import com.tifunction.xo.muxlauncher.ui.widgets.ViewTitle
import com.tifunction.xo.muxlauncher.ui.widgets.muxSyncWords

/**
 * The canvas on Home: the μx widgets right of the rule, under a view title with the sync
 * time. The same widgets as on Today and Tasks, so a tick here shows there too.
 */
@Composable
fun HomeCanvas(body: HomeBody) {
    val text = LocalLauncher.current.settings.text
    val mux = LocalMux.current
    val today = rememberNow().value.toLocalDate()
    val calendar = rememberEvents(today, today)

    ViewTitle(
        title = text.get("mux", "view_canvas"),
        right = muxSyncWords(),
        modifier = Modifier.cell(body.canvasColumn, body.titleRow, body.canvasWidth, 2),
    )
    for (column in body.canvas) {
        val heights = weightedHeights(body.area.lastRow - body.canvasRow + 1, column.widgets.map { it.weight })
        var row = body.canvasRow
        column.widgets.forEachIndexed { index, widget ->
            val rows = heights[index]
            val place = Modifier.cell(column.column, row, column.width, 2 + 2 * rows)
            when (widget.key) {
                "day" -> DayWidget(
                    title = text.get("mux", "day"),
                    right = "",
                    day = today,
                    calendar = calendar,
                    tasks = mux.list("picked").orEmpty() + mux.list("due_today").orEmpty(),
                    rows = rows,
                    modifier = place,
                )
                "week" -> MuxListWidget(text.get("mux", "this_week"), "week", rows, place)
                else -> MuxListWidget(text.get("mux", widget.key), widget.key, rows, place)
            }
            row += 2 + 2 * rows
        }
    }
}
