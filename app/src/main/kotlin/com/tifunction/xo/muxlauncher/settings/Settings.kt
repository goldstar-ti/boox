package com.tifunction.xo.muxlauncher.settings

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
        checkRail(settings)
        return settings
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
}
