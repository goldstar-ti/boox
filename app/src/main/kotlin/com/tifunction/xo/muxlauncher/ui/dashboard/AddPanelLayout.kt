package com.tifunction.xo.muxlauncher.ui.dashboard

/** How the Add panel lays out its kinds: [columns] across, [perPage] to a page, [pages] in all. */
data class AddPanelLayout(val columns: Int, val perPage: Int, val pages: Int)

/** The narrowest a column of the Add panel's buttons can be, in cells, so "Header: black panel" fits. */
const val ADD_COLUMN_MIN = 14.0

/**
 * The Add panel's layout for [count] kinds in a panel [widthCells] by [heightCells], each button
 * row [rowCells] tall. Columns as many as fit at ADD_COLUMN_MIN with half a cell between them;
 * rows as many as fit, keeping one row for the pager when the kinds take more than one page.
 * A plain function so the unit tests can check it.
 */
fun addPanelLayout(count: Int, widthCells: Double, heightCells: Double, rowCells: Double): AddPanelLayout {
    val columns = maxOf(1, ((widthCells + 0.5) / (ADD_COLUMN_MIN + 0.5)).toInt())
    val fitRows = maxOf(1, (heightCells / rowCells).toInt())
    if (count <= fitRows * columns) return AddPanelLayout(columns, maxOf(1, count), 1)
    val rows = maxOf(1, fitRows - 1)
    val perPage = rows * columns
    return AddPanelLayout(columns, perPage, (count + perPage - 1) / perPage)
}
