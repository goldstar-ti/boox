package com.tifunction.xo.muxlauncher.dashboard

import com.tifunction.xo.muxlauncher.ui.home.HomeBody
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.tasks.weightedHeights

/**
 * Home as it was drawn before dashboards, as widgets: the notebooks with the apps, the Canvas
 * title, and the μx widgets in their columns, each where HomeBody put it. Home starts from this
 * in each orientation until the owner edits it, so turning Home into a dashboard changes nothing
 * on the screen. [mux] false leaves the μx widgets off, as Home did with μx turned off. Pure, for the tests.
 */
fun homePlacements(area: ScreenArea, mux: Boolean): List<Placement> {
    val body = HomeBody(area)
    // Placements count from the area's top left cell.
    fun col(c: Int) = c - area.firstColumn + 1
    fun row(r: Int) = r - area.firstRow + 1

    val notebooksWidth = if (area.landscape) {
        body.apps.columns.last().let { it.first + it.second } - body.notebooksColumn
    } else {
        body.notebooksWidth
    }
    val placements = mutableListOf(
        Placement(id = "notebooks", widget = "notebooks", column = 1, row = 1, width = notebooksWidth, height = area.rows),
    )
    if (!mux) return placements

    placements += Placement(
        id = "canvas",
        widget = "view_title",
        column = col(body.canvasColumn),
        row = row(body.titleRow),
        width = area.lastColumn - body.canvasColumn + 1,
        height = 2,
        options = mapOf("text" to "view_canvas", "right" to "sync"),
    )
    for (column in body.canvas) {
        val heights = weightedHeights(area.lastRow - body.canvasRow + 1, column.widgets.map { it.weight })
        var at = body.canvasRow
        column.widgets.forEachIndexed { index, widget ->
            val cells = 2 + 2 * heights[index]
            placements += when (widget.key) {
                "day" -> Placement(id = "day", widget = "day", column = col(column.column), row = row(at), width = column.width, height = cells)
                "week" -> Placement(id = "week", widget = "coming", column = col(column.column), row = row(at), width = column.width, height = cells)
                else -> Placement(
                    id = widget.key,
                    widget = "mux_list",
                    column = col(column.column),
                    row = row(at),
                    width = column.width,
                    height = cells,
                    options = mapOf("list" to widget.key),
                )
            }
            at += cells
        }
    }
    return placements
}
