package com.tifunction.xo.muxlauncher.settings

import com.tifunction.xo.muxlauncher.browse.BrowseView
import com.tifunction.xo.muxlauncher.browse.KNOWN_FACETS
import com.tifunction.xo.muxlauncher.browse.KNOWN_SOURCES
import com.tifunction.xo.muxlauncher.browse.LAYOUTS
import com.tifunction.xo.muxlauncher.browse.SORT_ORDERS
import com.tifunction.xo.muxlauncher.ui.icons.ChromeIcons
import com.tifunction.xo.muxlauncher.logo.Svg
import com.tifunction.xo.muxlauncher.logo.SvgAllow
import com.charleskorn.kaml.Yaml
import com.charleskorn.kaml.YamlConfiguration
import com.charleskorn.kaml.YamlNamingStrategy

// Everything the four YAML files say, as typed values.
class Settings(
    val text: TextCatalogue,
    val launcher: LauncherConfig,
    val grid: GridConfig,
    val type: TypeConfig,
    val taxonomy: TaxonomyConfig,
) {
    // The colour system, ready to turn a swatch name into the colour to draw.
    val palette = Palette(launcher.colours, launcher.eink.colour)
}

/** The line types a rule in config.yaml may name. */
val ruleLines = listOf("solid", "dashed", "dots")

/** What may stand at the top of a widget: a black strip, an open title over a rule, or nothing. */
val widgetHeaders = listOf("strip", "open", "none")

/** The background patterns the launcher can draw (pattern/Pattern.kt), by GeoPattern's names. */
val patternKinds = listOf("plusSigns", "xes", "sineWaves", "hexagons", "triangles", "squares", "diamonds", "chevrons", "lines", "dots")

/** The directions the lines pattern can run in. */
val patternAngles = listOf("horizontal", "vertical", "rising", "falling")

object SettingsParser {
    // strictMode makes an unknown key an error. A key the classes do not know about means the
    // YAML and the Kotlin have drifted apart, and it is better to hear that at once.
    // The naming strategy maps a Kotlin name such as railWidthDp to the YAML key rail_width_dp.
    private val yaml = Yaml(
        configuration = YamlConfiguration(
            strictMode = true,
            yamlNamingStrategy = YamlNamingStrategy.SnakeCase,
        ),
    )

    // Takes the text of each file, not a path, so a test and the app can both call it.
    fun parse(textYaml: String, configYaml: String, typeYaml: String, taxonomyYaml: String): Settings {
        val text = yaml.decodeFromString(TextFile.serializer(), textYaml)
        val config = yaml.decodeFromString(ConfigFile.serializer(), configYaml)
        val type = yaml.decodeFromString(TypeFile.serializer(), typeYaml)
        val taxonomy = yaml.decodeFromString(TaxonomyFile.serializer(), taxonomyYaml)
        val settings = Settings(
            text = TextCatalogue(text.launcher),
            launcher = config.launcher,
            grid = config.grid,
            type = type.type,
            taxonomy = taxonomy.taxonomy,
        )
        checkColours(settings)
        checkRules(settings.launcher.rules)
        checkDashboard(settings.launcher.dashboard, settings.launcher.controls)
        checkPatterns(settings)
        checkRail(settings)
        checkIndicators(settings)
        checkLogoEditor(settings)
        checkBrowse(settings)
        return settings
    }

    // Dashboard settings that would draw nothing sensible stop the app as the files load.
    private fun checkDashboard(dashboard: DashboardConfig, controls: ControlsConfig) {
        val at = "launcher.dashboard"
        val kinds = listOf("frame", "group", "row", "empty", "part")
        val style = dashboard.style
        for ((name, kind) in listOf("border" to style.border, "header_rule" to style.headerRule, "dividers" to style.dividers, "empty_rows" to style.emptyRows)) {
            require(kind in kinds) { "$at.style.$name: \"$kind\" is not one of $kinds" }
        }
        require(style.header in widgetHeaders) { "$at.style.header: \"${style.header}\" is not one of $widgetHeaders" }
        require(dashboard.lineWidths.isNotEmpty() && dashboard.lineWidths.all { it in 2..8 }) { "$at.line_widths: each must be from 2 to 8" }
        for ((key, size) in dashboard.widgets) {
            require(size.size.size == 2 && size.min.size == 2) { "$at.widgets.$key: size and min are each [width, height]" }
            require(size.min.all { it >= 1 } && size.size[0] >= size.min[0] && size.size[1] >= size.min[1]) { "$at.widgets.$key: size must be at least min" }
        }
        val t = dashboard.timeline
        require(t.firstHour in 0..23 && t.lastHour in (t.firstHour + 1)..24) { "$at.timeline: first_hour and last_hour must be 0 to 24, first before last" }
        val lines = dashboard.dateLines
        require(lines.max in 1..8 && lines.start.size in 1..lines.max) { "$at.date_lines: max must be 1 to 8, and start must list 1 to max lines" }
        require(lines.roles.isNotEmpty() && lines.roles.values.all { it > 0 } && lines.fill in 0.1..1.0) { "$at.date_lines: each role's share must be above 0, and fill from 0.1 to 1" }
        require(lines.weights.isNotEmpty() && lines.weights.all { it in 100..1000 }) { "$at.date_lines.weights: each must be from 100 to 1000" }
        for (line in lines.start) require(line.role in lines.roles) { "$at.date_lines.start: role \"${line.role}\" is not one of roles" }
        val panel = dashboard.panel
        require(panel.minWidth in 8..panel.width && panel.minHeight in 8..panel.height) { "$at.panel: min_width and min_height must be from 8 to width and height" }
        require(panel.row >= 1.5 && panel.gap >= 0 && panel.label >= 4) { "$at.panel: row must be at least 1.5 cells, gap at least 0 and label at least 4" }
        require(panel.tint in 0.0..1.0) { "$at.panel.tint: must be from 0 to 1" }
        for ((name, slider) in listOf("opacity" to controls.opacity, "padding" to controls.padding)) {
            require(slider.min < slider.max && slider.step > 0 && slider.buttonStep > 0) { "launcher.controls.$name: min must be below max, and step and button_step above 0" }
        }
    }

    // Pattern settings that would draw nothing, or a pattern the panel could not name, stop the
    // app as the files load, with the key in the message.
    private fun checkPatterns(settings: Settings) {
        val at = "launcher.patterns"
        val p = settings.launcher.patterns
        require(p.kinds.isNotEmpty()) { "$at.kinds: list at least one kind" }
        for (kind in p.kinds) {
            require(kind in patternKinds) { "$at.kinds: \"$kind\" is not one of $patternKinds" }
            require("kind_$kind" in settings.text.keys("patterns")) { "text.yaml launcher.patterns has no kind_$kind" }
        }
        for ((key, name) in mapOf("colour" to p.colour, "colour_on_ink" to p.colourOnInk)) {
            require(settings.palette.has(name)) { "$at.$key is \"$name\", which is not a swatch under launcher.colours in config.yaml" }
        }
        val share = 0.0..1.0
        require(p.strength in share) { "$at.strength: must be from 0 to 1" }
        require(p.textCap > 0 && p.textCap in share) { "$at.text_cap: must be above 0 and at most 1" }
        require(p.previewStrength > 0 && p.previewStrength in share) { "$at.preview_strength: must be above 0 and at most 1" }
        require(p.scales.isNotEmpty() && p.scales.all { it > 0 }) { "$at.scales: each must be above 0 cells" }
        require(p.scale in p.scales) { "$at.scale: ${p.scale} is not one of scales" }
        require(p.angles.isNotEmpty() && p.angles.all { it in patternAngles }) { "$at.angles: each must be one of $patternAngles" }
        require(p.angle in p.angles) { "$at.angle: \"${p.angle}\" is not one of angles" }
        require(p.linePx in 2..8) { "$at.line_px: ${p.linePx} is not from 2 to 8" }
        require(p.dotPx >= 2) { "$at.dot_px: ${p.dotPx} is below 2" }
    }

    // A line type the launcher cannot draw, or a dashed or dotted line with no pitch, stops
    // the app as the files load, with the key in the message.
    private fun checkRules(rules: RulesConfig) {
        val all = mapOf("frame" to rules.frame, "group" to rules.group, "row" to rules.row, "empty" to rules.empty, "part" to rules.part)
        for ((name, rule) in all) {
            val at = "launcher.rules.$name"
            require(rule.line in ruleLines) { "$at: line is \"${rule.line}\", which is not one of $ruleLines" }
            require(rule.width in 2..8) { "$at: width is ${rule.width}, which is not from 2 to 8" }
            require(rule.line == "solid" || rule.pitch > 0) { "$at: a ${rule.line} line needs a pitch above 0" }
        }
    }

    private val hexColour = Regex("#[0-9A-Fa-f]{6}")

    // Every swatch and every logo colour must be written "#RRGGBB", and every colour setting
    // must name a swatch.
    // This is checked as the files load, like an unknown key, so a mistyped name stops the app
    // at once with the key in the message, instead of when some screen first draws that colour.
    private fun checkColours(settings: Settings) {
        val colours = settings.launcher.colours
        for ((name, hex) in colours.greys + colours.accents) {
            require(hexColour.matches(hex)) { "launcher.colours: $name is \"$hex\", which is not written #RRGGBB" }
        }
        val logo = settings.type.logo.full
        for ((key, hex) in mapOf("mu" to logo.mu, "arms" to logo.arms, "bar" to logo.bar)) {
            require(hexColour.matches(hex)) { "type.logo.full.$key is \"$hex\", which is not written #RRGGBB" }
        }
        val inBoth = colours.greys.keys intersect colours.accents.keys
        require(inBoth.isEmpty()) { "launcher.colours: $inBoth is both a grey and an accent" }

        val named = mapOf(
            "launcher.colours.ink" to colours.ink,
            "launcher.colours.paper" to colours.paper,
            "launcher.look.accent" to settings.launcher.look.accent,
            "launcher.header.divider_colour" to settings.launcher.header.dividerColour,
            "launcher.header.rule_colour" to settings.launcher.header.ruleColour,
            "launcher.rail.menu_title_colour" to settings.launcher.rail.menuTitleColour,
            "grid.overlay_colour" to settings.grid.overlayColour,
            "type.logo.ink" to settings.type.logo.ink,
        )
        for ((key, name) in named) {
            require(settings.palette.has(name)) { "$key is \"$name\", which is not a swatch under launcher.colours in config.yaml" }
        }
    }

    // The logo editor's limits must make sense, its start shapes must be SVG the editor keeps,
    // and every name it shows must have words in text.yaml.
    private fun checkLogoEditor(settings: Settings) {
        val at = "launcher.logo_editor"
        val e = settings.launcher.logoEditor
        val g = e.guards
        require(g.gapStop >= 0 && g.gapWarn > g.gapStop) { "$at.guards: gap_warn must be above gap_stop, and gap_stop 0 or more" }
        require(g.angleWarn in 0.0..45.0) { "$at.guards.angle_warn: must be from 0 to 45" }
        require(g.contrastMark in 1.0..21.0 && g.contrastMu in 1.0..21.0) { "$at.guards: a contrast ratio is from 1 to 21" }
        require(e.undoSteps >= 1) { "$at.undo_steps: must be 1 or more" }
        require(e.snap in 0.0..8.0 && e.nudge > 0 && e.nudge <= 8) { "$at: snap is from 0 to 8, nudge above 0 and at most 8" }
        require(e.sizeStep > 0 && e.sizeStep <= 8 && e.percentStep in 1..50) { "$at: size_step is above 0 and at most 8, percent_step from 1 to 50" }
        require(e.importMaxKb in 1..1024) { "$at.import_max_kb: must be from 1 to 1024" }
        require(e.thickenMax in 0.0..8.0) { "$at.thicken_max: must be from 0 to 8" }
        require(e.penTolerance > 0) { "$at.pen_tolerance: must be above 0" }
        require(settings.palette.has(e.shapeFill)) { "$at.shape_fill is \"${e.shapeFill}\", which is not a swatch under launcher.colours" }
        require(e.lineWidth > 0 && e.lineWidth <= 30) { "$at.line_width: must be above 0 and at most 30" }
        require(e.shapeOpacity in 0..100) { "$at.shape_opacity: must be from 0 to 100" }
        val words = settings.text.keys("logo_editor")
        for ((name, cells) in e.sizes) {
            require(cells > 0) { "$at.sizes.$name: must be above 0" }
            require("size_$name" in words) { "$at.sizes.$name has no words: add size_$name under logo_editor in text.yaml" }
        }
        for ((name, svg) in e.startShapes) {
            val el = runCatching { Svg.parse(svg) }.getOrNull()?.singleOrNull()
            require(el != null && SvgAllow.clean(el) == el && el.children.isEmpty()) {
                "$at.start_shapes.$name: must be one SVG shape element the editor keeps"
            }
            require("start_$name" in words) { "$at.start_shapes.$name has no words: add start_$name under logo_editor in text.yaml" }
        }
    }

    // The Browse page's settings and views, and the rules in taxonomy.yaml assign, must name
    // facets, layouts and sorts the page knows, and every facet must have words in text.yaml.
    private fun checkBrowse(settings: Settings) {
        val at = "launcher.browse"
        val b = settings.launcher.browse
        require(b.icon in ChromeIcons.tabler) { "$at.icon is \"${b.icon}\", which is not an icon in the set" }
        for (source in b.sources) require(source in KNOWN_SOURCES) { "$at.sources: \"$source\" is not one of ${KNOWN_SOURCES.joinToString()}" }
        val words = settings.text.keys("browse_facets")
        for (facet in b.facets) {
            require(facet in KNOWN_FACETS) { "$at.facets: \"$facet\" is not one of ${KNOWN_FACETS.joinToString()}" }
            require(facet in words) { "$at.facets: \"$facet\" has no words: add it under browse_facets in text.yaml" }
        }
        val kinds = settings.text.keys("browse_kinds")
        for (rule in b.pictureKinds) {
            require(rule.folder.endsWith("/")) { "$at.picture_kinds: the folder \"${rule.folder}\" must end in \"/\"" }
            require(rule.kind in kinds) { "$at.picture_kinds: \"${rule.kind}\" has no words: add it under browse_kinds in text.yaml" }
        }
        for (folder in b.leaveOut) require(folder.endsWith("/")) { "$at.leave_out: the folder \"$folder\" must end in \"/\"" }
        require(b.maxValues >= 2) { "$at.max_values: must be 2 or more" }
        require(b.calendarDaysBack >= 0 && b.calendarDaysAhead >= 0) { "$at: calendar_days_back and calendar_days_ahead must be 0 or more" }
        require(b.valueCells >= 4 && b.itemMinCells >= 8 && b.tableValueCells >= 3) { "$at: value_cells must be 4 or more, item_min_cells 8 or more, table_value_cells 3 or more" }
        require(b.tile.size == 2 && b.tile.all { it >= 4 }) { "$at.tile: must be a width and a height of 4 cells or more" }
        require(b.views.any { it.name == b.defaultView }) { "$at.default_view: no view is called \"${b.defaultView}\"" }
        require(b.views.map { it.name }.toSet().size == b.views.size) { "$at.views: two views have the same name" }
        for (view in b.views) checkBrowseView(view, "$at.views \"${view.name}\"")
        for (rule in settings.taxonomy.assign) {
            require(rule.facet in KNOWN_FACETS) { "taxonomy.assign: \"${rule.facet}\" is not one of ${KNOWN_FACETS.joinToString()}" }
        }
    }

    /** Throws if [view] names a layout, sort or facet the page does not know. Saved views are checked as they load too. */
    fun checkBrowseView(view: BrowseView, at: String) {
        require(view.layout in LAYOUTS) { "$at: layout \"${view.layout}\" is not one of ${LAYOUTS.joinToString()}" }
        require(view.sort in SORT_ORDERS) { "$at: sort \"${view.sort}\" is not one of ${SORT_ORDERS.joinToString()}" }
        require(view.facets.isNotEmpty()) { "$at: name one facet or more" }
        require(view.layout != "table" || view.facets.size >= 2) { "$at: a table needs two facets" }
        for (facet in view.facets + view.picks.keys) require(facet in KNOWN_FACETS) { "$at: \"$facet\" is not one of ${KNOWN_FACETS.joinToString()}" }
    }
}
