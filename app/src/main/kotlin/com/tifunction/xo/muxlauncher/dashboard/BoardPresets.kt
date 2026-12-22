package com.tifunction.xo.muxlauncher.dashboard

// The eight D boards of the canvas (22 Dec 2026) as dashboards the launcher ships with: full
// screen (no header, no rail, no system bars), each laid out for portrait (60 x 80 cells) and
// for landscape (80 x 60). The portrait layouts follow the boards: a board pixel is about a
// sixteenth of a cell across, and the rows are spread by about a ninth so the boards' 70 rows
// of content use the screen's 80. The landscape layouts are new: the same widgets in three
// columns. Pure data and functions, so the tests can check that every layout fits its grid.
//
// They live here rather than in config.yaml for the reason Home's first layout does
// (HomePreset.kt): they are where a dashboard starts, not settings, and once seeded the owner
// changes them on the tablet. "Start again from the preset" on the dashboard's panel brings
// one back.

/** One preset: its dashboard id, and its widgets in each orientation. Its name is text.yaml board_widgets.preset_<id>. */
data class BoardPreset(val id: String, val portrait: List<Placement>, val landscape: List<Placement>)

// A placement written short: kind, column, row, width, height, then its options. The id is the
// kind, with a number after it for a kind used more than once (the blank panels).
private class Layout {
    val placements = mutableListOf<Placement>()

    fun w(kind: String, column: Int, row: Int, width: Int, height: Int, vararg options: Pair<String, String>) {
        val taken = placements.map { it.id }
        val id = if (kind in taken) freeId(kind, taken) else kind
        placements += Placement(id = id, widget = kind, column = column, row = row, width = width, height = height, options = options.toMap())
    }
}

private fun layout(build: Layout.() -> Unit): List<Placement> = Layout().apply(build).placements

private val ink = "tone" to "ink"
private val pill = "form" to "pill"
private val longDate = "form" to "long"
private val shortDate = "form" to "short"
private val across = "orientation" to "horizontal"
private val daysAcross = "days" to "across"
private val grid = "layout" to "grid"

/** [placements] mirrored left to right on a grid [columns] wide: D2 is D1 the other way round. */
fun mirrored(placements: List<Placement>, columns: Int): List<Placement> =
    placements.map { it.copy(column = columns + 1 - it.lastColumn) }

// D1, portrait: the clock, date, capture and status along the top; tasks, waiting, important
// dates and the wheel down the left; the timeline, habits, routine and notebooks on the right.
private val d1Body = layout {
    w("tasks_due", 3, 11, 19, 14)
    w("waiting", 3, 26, 19, 11)
    w("important_dates", 3, 38, 19, 9)
    w("wheel", 3, 57, 19, 19)
    w("timeline", 23, 11, 36, 41)
    w("habits", 23, 54, 12, 11)
    w("routine", 38, 54, 21, 11)
    w("notebook_strip", 23, 67, 36, 12)
}

private val d1Top = layout {
    w("clock", 3, 3, 19, 7, pill)
    w("date", 23, 3, 17, 7, longDate)
    w("capture", 41, 3, 18, 3)
    w("status", 41, 7, 18, 3)
}

// D1, landscape: the left column as in portrait, the timeline the height of the screen in
// the middle, and the date, capture, status, routine, habits and notebooks on the right.
private val d1Landscape = layout {
    w("clock", 3, 2, 19, 6, pill)
    w("tasks_due", 3, 9, 19, 12)
    w("waiting", 3, 22, 19, 9)
    w("important_dates", 3, 32, 19, 7)
    w("wheel", 3, 40, 19, 19)
    w("timeline", 23, 2, 30, 57)
    w("date", 55, 2, 24, 7, longDate)
    w("capture", 55, 10, 24, 3)
    w("status", 55, 14, 24, 3)
    w("routine", 55, 18, 24, 10)
    w("habits", 55, 29, 12, 11)
    w("notebook_strip", 55, 46, 24, 13)
}

private val d2Top = layout {
    w("date", 3, 3, 17, 7, longDate)
    w("capture", 21, 3, 18, 3)
    w("status", 21, 7, 18, 3)
    w("clock", 40, 3, 19, 7, pill)
}

// D3, portrait: the timeline across the page under the top row, the three lists under it.
private val d3Portrait = d1Top + layout {
    w("timeline", 3, 11, 56, 17, across)
    w("tasks_due", 3, 30, 19, 14)
    w("waiting", 23, 30, 17, 13)
    w("important_dates", 41, 30, 18, 13)
    w("habits", 23, 47, 12, 11)
    w("routine", 38, 47, 21, 11)
    w("wheel", 3, 55, 19, 19)
    w("notebook_strip", 23, 64, 36, 12)
}

private val d3Landscape = layout {
    w("clock", 3, 2, 19, 7, pill)
    w("date", 23, 2, 17, 7, longDate)
    w("capture", 41, 2, 19, 3)
    w("status", 41, 6, 19, 3)
    w("wheel", 61, 2, 18, 18)
    w("timeline", 3, 10, 57, 15, across)
    w("tasks_due", 3, 27, 19, 14)
    w("important_dates", 3, 43, 19, 9)
    w("waiting", 23, 27, 17, 11)
    w("habits", 61, 22, 12, 11)
    w("routine", 41, 40, 38, 10)
    w("notebook_strip", 23, 51, 36, 9)
}

// D4: an ink column down the left. Its widgets are set on ink one under the other, and blank
// ink panels fill the rows between them, so the column reads as one block.
private fun Layout.d4Column(lastRow: Int) {
    w("clock", 3, 3, 19, 8, ink)
    w("date", 3, 11, 19, 7, longDate, "align" to "end", ink)
    w("panel", 3, 18, 19, 1, ink)
    w("status", 3, 19, 19, 3, ink)
    w("panel", 3, 22, 19, 1, ink)
    w("important_dates", 3, 23, 19, 9, ink)
    w("panel", 3, 32, 19, 1, ink)
    w("waiting", 3, 33, 19, 12, ink)
    w("panel", 3, 45, 19, 12, ink)
    w("wheel", 3, 57, 19, 19, ink)
    w("panel", 3, 76, 19, lastRow - 75, ink)
}

private fun Layout.d4ColumnLandscape() {
    w("clock", 3, 2, 19, 7, ink)
    w("date", 3, 9, 19, 7, longDate, "align" to "end", ink)
    w("panel", 3, 16, 19, 1, ink)
    w("status", 3, 17, 19, 3, ink)
    w("panel", 3, 20, 19, 1, ink)
    w("important_dates", 3, 21, 19, 8, ink)
    w("panel", 3, 29, 19, 1, ink)
    w("waiting", 3, 30, 19, 10, ink)
    w("wheel", 3, 40, 19, 19, ink)
}

private val d4Portrait = layout {
    d4Column(lastRow = 78)
    w("capture", 23, 3, 36, 3)
    w("timeline", 23, 7, 36, 38)
    w("tasks_due", 23, 47, 17, 14)
    w("habits", 41, 47, 12, 11)
    w("routine", 41, 58, 18, 10)
    w("notebook_strip", 23, 68, 36, 11)
}

private val d4Landscape = layout {
    d4ColumnLandscape()
    w("capture", 23, 2, 30, 3)
    w("timeline", 23, 6, 30, 53)
    w("tasks_due", 55, 2, 24, 14)
    w("habits", 55, 17, 12, 11)
    w("routine", 55, 29, 24, 10)
    w("notebook_strip", 55, 46, 24, 13)
}

// D4 as the owner changed it: the timeline at the top, the habits with the days across, the
// capture field low down over the notebooks.
private val d4bPortrait = layout {
    d4Column(lastRow = 78)
    w("timeline", 23, 3, 36, 38)
    w("tasks_due", 23, 42, 17, 14)
    w("habits", 41, 42, 18, 7, daysAcross)
    w("routine", 41, 49, 18, 10)
    w("capture", 23, 61, 36, 3)
    w("notebook_strip", 23, 66, 36, 13)
}

private val d4bLandscape = layout {
    d4ColumnLandscape()
    w("timeline", 23, 2, 30, 50)
    w("capture", 23, 54, 30, 3)
    w("tasks_due", 55, 2, 24, 14)
    w("habits", 55, 17, 24, 7, daysAcross)
    w("routine", 55, 25, 24, 10)
    w("notebook_strip", 55, 46, 24, 13)
}

// D5: the wheel at the top left, beside a large clock.
private val d5Portrait = layout {
    w("wheel", 3, 3, 19, 19)
    w("clock", 23, 3, 36, 10, pill)
    w("date", 23, 14, 17, 7, longDate)
    w("capture", 41, 14, 18, 3)
    w("status", 41, 18, 18, 3)
    w("tasks_due", 3, 24, 19, 14)
    w("waiting", 3, 39, 19, 11)
    w("important_dates", 3, 51, 19, 9)
    w("habits", 3, 61, 16, 8, daysAcross)
    w("routine", 3, 70, 19, 9)
    w("timeline", 23, 24, 36, 41)
    w("notebook_strip", 23, 67, 36, 12)
}

private val d5Landscape = layout {
    w("wheel", 3, 2, 19, 19)
    w("clock", 23, 2, 30, 8, pill)
    w("date", 23, 11, 15, 7, longDate)
    w("capture", 39, 11, 14, 3)
    w("status", 39, 15, 14, 3)
    w("tasks_due", 3, 22, 19, 14)
    w("waiting", 3, 37, 19, 9)
    w("important_dates", 3, 47, 19, 7)
    w("timeline", 23, 19, 30, 41)
    w("routine", 55, 2, 24, 10)
    w("habits", 55, 13, 24, 7, daysAcross)
    w("notebook_strip", 55, 22, 24, 13)
}

// D6: the three lists as cards in a row under the top, the routine as a grid of two by two.
private fun Layout.d6Lower() {
    w("routine", 3, 29, 19, 17, grid)
    w("habits", 7, 47, 12, 10)
    w("wheel", 3, 58, 19, 19)
    w("timeline", 23, 29, 36, 38)
    w("notebook_strip", 23, 68, 36, 11)
}

private val d6Portrait = d1Top + layout {
    w("tasks_due", 3, 11, 18, 16)
    w("waiting", 22, 11, 18, 16)
    w("important_dates", 41, 11, 18, 16)
    d6Lower()
}

private fun Layout.d6Landscape(dateForm: Pair<String, String>) {
    w("clock", 3, 2, 19, 7, pill)
    w("date", 23, 2, 17, 7, dateForm)
    w("capture", 41, 2, 19, 3)
    w("status", 41, 6, 19, 3)
    w("wheel", 61, 2, 18, 18)
    w("tasks_due", 3, 10, 19, 15)
    w("waiting", 23, 10, 17, 15)
    w("important_dates", 41, 10, 19, 15)
    w("routine", 3, 27, 19, 17, grid)
    w("habits", 3, 46, 12, 11)
    w("timeline", 23, 27, 30, 33)
    // Under the three cards, beside the timeline.
    w("notebook_strip", 55, 27, 24, 13)
}

// D6 as the owner changed it: the short date, the status buttons at the top right, the
// important dates shorter and the capture field under them.
private val d6bPortrait = layout {
    w("clock", 3, 3, 19, 7, pill)
    w("date", 23, 3, 17, 7, shortDate)
    w("status", 41, 3, 18, 3)
    w("tasks_due", 3, 11, 18, 16)
    w("waiting", 22, 11, 18, 16)
    w("important_dates", 41, 11, 18, 11)
    w("capture", 41, 23, 18, 3)
    d6Lower()
}

/** The eight presets, in the order Boards steps through them. */
val boardPresets: List<BoardPreset> = listOf(
    BoardPreset("d1", d1Top + d1Body, d1Landscape),
    BoardPreset("d2", d2Top + mirrored(d1Body, 60), mirrored(d1Landscape, 80)),
    BoardPreset("d3", d3Portrait, d3Landscape),
    BoardPreset("d4", d4Portrait, d4Landscape),
    BoardPreset("d4b", d4bPortrait, d4bLandscape),
    BoardPreset("d5", d5Portrait, d5Landscape),
    BoardPreset("d6", d6Portrait, layout { d6Landscape(longDate) }),
    BoardPreset("d6b", d6bPortrait, layout { d6Landscape(shortDate) }),
)

/** The preset with [id], or null for a dashboard the owner made. */
fun boardPreset(id: String): BoardPreset? = boardPresets.firstOrNull { it.id == id }

/** [preset] as a full-screen dashboard called [name]. */
fun presetDashboard(preset: BoardPreset, name: String): Dashboard =
    Dashboard(id = preset.id, name = name, chrome = "none", portrait = preset.portrait, landscape = preset.landscape)

/**
 * [set] with each preset it has never had added at the end, named by [name]. A preset the
 * owner deleted is not added again: [DashboardSet.seeded] remembers every preset once added.
 */
fun seedPresets(set: DashboardSet, name: (String) -> String): DashboardSet {
    var out = set
    for (preset in boardPresets) {
        if (preset.id in out.seeded) continue
        if (out.find(preset.id) == null) out = out.put(presetDashboard(preset, name(preset.id)))
        out = out.copy(seeded = out.seeded + preset.id)
    }
    return out
}
