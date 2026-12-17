package com.tifunction.xo.muxlauncher.ui.widgets

// Lists page; nothing scrolls. These functions are pure, so the unit tests can check them
// without a screen.

/** One page of a list: its items, which page it is (from 1) and how many pages there are. */
data class Page<T>(val items: List<T>, val page: Int, val pages: Int)

/**
 * The [page]th page (from 1) of [items], [perPage] to a page. A page past the end shows the
 * last page, and an empty list is one empty page, so "1 / 1" is always a sensible label.
 */
fun <T> pageOf(items: List<T>, page: Int, perPage: Int): Page<T> {
    require(perPage > 0) { "perPage must be at least 1" }
    val pages = maxOf(1, (items.size + perPage - 1) / perPage)
    val shown = page.coerceIn(1, pages)
    val from = (shown - 1) * perPage
    return Page(items.subList(from, minOf(from + perPage, items.size)), shown, pages)
}

/**
 * How many rows a list shows, from a paging setting in config.yaml: "fit" uses every row
 * there is room for, and a number asks for that many, but never more than fit.
 */
fun perPage(setting: String, fits: Int): Int {
    if (setting == "fit") return maxOf(1, fits)
    val asked = setting.toIntOrNull() ?: error("paging setting must be \"fit\" or a number, not \"$setting\"")
    return asked.coerceIn(1, maxOf(1, fits))
}

/** Rows of 2 cells that fit in [cells] cells of a widget, after its 2-cell strip. */
fun rowsThatFit(cells: Int): Int = maxOf(0, (cells - 2) / 2)

/** A widget's height in cells: its strip and its rows, each 2 cells. */
fun widgetCells(rows: Int): Int = 2 + 2 * rows
