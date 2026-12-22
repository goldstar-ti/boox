package com.tifunction.xo.muxlauncher.dashboard

import kotlinx.serialization.Serializable

// A dashboard is a page the owner builds on the tablet from widgets. The same classes are read
// from config.yaml (the presets, launcher.dashboard.presets) and written to the app's folder as
// JSON when the owner edits a dashboard, so the two never drift apart.
//
// Everything here is plain data and pure functions, so the unit tests can check it without a
// screen. The screen that draws a dashboard is ui/dashboard/DashboardScreen.kt.

/**
 * One dashboard: its [id], the [name] shown in its title, whether it keeps the header and the
 * rail ([chrome] "full") or fills the screen alone ("none"), and its widgets in each orientation.
 * Portrait and landscape are laid out apart, since a widget that suits one rarely fits the other.
 */
@Serializable
data class Dashboard(
    val id: String,
    val name: String,
    val chrome: String = "full",
    val portrait: List<Placement> = emptyList(),
    val landscape: List<Placement> = emptyList(),
) {
    fun placements(landscape: Boolean): List<Placement> = if (landscape) this.landscape else portrait

    fun withPlacements(landscape: Boolean, placements: List<Placement>): Dashboard =
        if (landscape) copy(landscape = placements) else copy(portrait = placements)
}

/**
 * A widget on a dashboard. [widget] is its kind, a key of launcher.dashboard.widgets in
 * config.yaml. [column] and [row] count from 1 at the top left of the dashboard's area, not of
 * the screen, so a dashboard keeps its shape when the header is hidden. [options] are the
 * kind's own choices, such as which μx list or which form of timeline. [title] replaces the
 * kind's title when it is not empty. [style] is what the owner changed from the default look.
 */
@Serializable
data class Placement(
    val id: String,
    val widget: String,
    val column: Int,
    val row: Int,
    val width: Int,
    val height: Int,
    val title: String = "",
    val options: Map<String, String> = emptyMap(),
    val style: StyleChoice = StyleChoice(),
) {
    val lastColumn get() = column + width - 1
    val lastRow get() = row + height - 1

    fun option(key: String, default: String): String = options[key] ?: default
}

/**
 * A line the owner changed: whether it shows, its type (solid, dashed or dots) and its width in
 * device pixels. A field left null keeps the default from config.yaml.
 */
@Serializable
data class LineChoice(
    val show: Boolean? = null,
    val line: String? = null,
    val width: Int? = null,
)

/**
 * What the owner changed of a widget's look. Null and empty keep config.yaml's
 * launcher.dashboard.style.
 *
 * - [border]: the edge of the widget.
 * - [header]: strip (a black strip with the title in white), open (the title in black over a
 *   rule) or none.
 * - [headerRule]: the rule under an open header.
 * - [dividers]: the line over each row that holds something.
 * - [emptyRows]: the line over each row with nothing in it.
 * - [inset]: cells between the border and the ends of the divider lines. 0 runs them to the border.
 * - [padding]: cells between the border and the words.
 */
@Serializable
data class StyleChoice(
    val border: LineChoice = LineChoice(),
    val header: String? = null,
    val headerRule: LineChoice = LineChoice(),
    val dividers: LineChoice = LineChoice(),
    val emptyRows: LineChoice = LineChoice(),
    val inset: Double? = null,
    val padding: Double? = null,
)

/** Every dashboard the owner has, in the order the title's arrows step through them. */
@Serializable
data class DashboardSet(
    val dashboards: List<Dashboard> = emptyList(),
    // The ids of the presets (BoardPresets.kt) already added once, so one the owner deletes stays deleted.
    val seeded: List<String> = emptyList(),
) {
    fun find(id: String): Dashboard? = dashboards.firstOrNull { it.id == id }

    /** The set with [dashboard] in place of the one with its id, or added at the end. */
    fun put(dashboard: Dashboard): DashboardSet {
        val at = dashboards.indexOfFirst { it.id == dashboard.id }
        return if (at < 0) copy(dashboards = dashboards + dashboard) else copy(dashboards = dashboards.toMutableList().also { it[at] = dashboard })
    }

    fun remove(id: String): DashboardSet = copy(dashboards = dashboards.filterNot { it.id == id })
}
