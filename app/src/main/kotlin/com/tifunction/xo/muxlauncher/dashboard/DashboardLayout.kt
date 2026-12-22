package com.tifunction.xo.muxlauncher.dashboard

// The rules for placing widgets on a dashboard, as pure functions over cells. A widget takes
// whole cells, stays inside the dashboard's area and never lies over another, so the e-ink
// panel never has to draw two things in one place.

/** A dashboard's area in cells, counted from 1 at its top left. */
data class Area(val columns: Int, val rows: Int)

/** A smallest size in cells, from launcher.dashboard.widgets in config.yaml. */
data class MinSize(val width: Int, val height: Int)

/** True when [a] and [b] share at least one cell. */
fun overlaps(a: Placement, b: Placement): Boolean =
    a.column <= b.lastColumn && b.column <= a.lastColumn && a.row <= b.lastRow && b.row <= a.lastRow

/** True when [p] lies inside [area] and over none of [others] (a placement with its own id is not counted). */
fun fits(p: Placement, others: List<Placement>, area: Area): Boolean =
    p.column >= 1 && p.row >= 1 && p.width >= 1 && p.height >= 1 &&
        p.lastColumn <= area.columns && p.lastRow <= area.rows &&
        others.none { it.id != p.id && overlaps(it, p) }

/**
 * [p] moved by [dColumns] and [dRows], or [p] where it was if the move would leave the area or
 * lie over another widget.
 */
fun moved(p: Placement, dColumns: Int, dRows: Int, others: List<Placement>, area: Area): Placement {
    val next = p.copy(column = p.column + dColumns, row = p.row + dRows)
    return if (fits(next, others, area)) next else p
}

/** [p] moved so that its top left cell is at [column], [row], or [p] where it was if it does not fit there. */
fun movedTo(p: Placement, column: Int, row: Int, others: List<Placement>, area: Area): Placement {
    val next = p.copy(column = column, row = row)
    return if (fits(next, others, area)) next else p
}

/**
 * [p] with its size set to [width] by [height] from its top left cell, kept to at least [min],
 * or [p] as it was if the new size leaves the area or lies over another widget.
 */
fun resized(p: Placement, width: Int, height: Int, min: MinSize, others: List<Placement>, area: Area): Placement {
    val next = p.copy(width = maxOf(width, min.width), height = maxOf(height, min.height))
    return if (fits(next, others, area)) next else p
}

/**
 * The first top left cell, reading across then down, where a widget of [width] by [height]
 * fits among [others], or null when the area has no room for it.
 */
fun firstFreeSpot(width: Int, height: Int, others: List<Placement>, area: Area): Pair<Int, Int>? {
    for (row in 1..area.rows - height + 1) {
        for (column in 1..area.columns - width + 1) {
            val probe = Placement(id = "", widget = "", column = column, row = row, width = width, height = height)
            if (others.none { overlaps(it, probe) }) return column to row
        }
    }
    return null
}

/**
 * The placements that can be drawn in [area]: each one cut back to the area's edge, and one
 * that would then be smaller than its smallest size, or lie over one drawn before it, left out.
 * A dashboard laid out with the header hidden, or on a screen with fewer rows, still draws
 * what fits.
 */
fun drawable(placements: List<Placement>, area: Area, min: (String) -> MinSize): List<Placement> {
    val kept = mutableListOf<Placement>()
    for (p in placements) {
        if (p.column > area.columns || p.row > area.rows) continue
        val cut = p.copy(
            width = minOf(p.width, area.columns - p.column + 1),
            height = minOf(p.height, area.rows - p.row + 1),
        )
        val smallest = min(p.widget)
        if (cut.width < smallest.width || cut.height < smallest.height) continue
        if (kept.any { overlaps(it, cut) }) continue
        kept += cut
    }
    return kept
}

/** An id no placement in [taken] has: the [prefix] and the first free number from 1. */
fun freeId(prefix: String, taken: Collection<String>): String {
    var n = 1
    while ("$prefix$n" in taken) n++
    return "$prefix$n"
}
