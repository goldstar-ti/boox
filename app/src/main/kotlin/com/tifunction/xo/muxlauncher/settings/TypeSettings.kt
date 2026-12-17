package com.tifunction.xo.muxlauncher.settings

import kotlinx.serialization.Serializable

// These classes mirror type.yaml. See ConfigSettings.kt for how the names map.
//
// An axis value is a String because it is a number, or the word "auto" for opsz.
// Step 5 turns these into Roboto Flex variation settings.

@Serializable
data class TypeFile(
    val type: TypeConfig,
)

@Serializable
data class TypeConfig(
    val family: String,
    val fontFile: String,
    val fallback: String,
    val textScale: Double,
    val gradeOffset: Int,
    // "tabular" or "proportional".
    val figures: String,
    val logo: LogoConfig,
    val catalogue: CatalogueConfig,
    // Axis tag (wght, wdth, ...) to its name, range and step on the Type screen.
    val axes: Map<String, AxisRange>,
    // Axis tag to the value a role uses when it does not list that axis.
    val defaults: Map<String, String>,
    // Role name (clock, heading, ...) to its settings.
    val roles: Map<String, TypeRole>,
    // Preset name to what it changes.
    val presets: Map<String, TypePreset>,
)

@Serializable
data class LogoConfig(
    val form: String,
    // May be a half cell, such as 3.5.
    val heightCells: Double,
    val colour: String,
    // A swatch name from colours in config.yaml.
    val ink: String,
    // Extra weight for the micro sign, in the drawing's units.
    val muWeight: Double,
    // The identity's own colours, written "#RRGGBB". They are not swatches.
    val full: LogoColours,
)

@Serializable
data class LogoColours(
    val mu: String,
    val arms: String,
    val bar: String,
)

@Serializable
data class CatalogueConfig(
    val source: String,
    val refreshDays: Int,
    val wifiOnly: Boolean,
    val variableOnly: Boolean,
    val groupBy: String,
    val groups: List<CatalogueGroup>,
    val sort: String,
    val tieBreak: String,
    val axisFilters: List<String>,
    val minAxes: Int,
    val latinOnly: Boolean,
    val hideColour: Boolean,
    val hideSymbols: Boolean,
    val hideEmptyTypes: Boolean,
    val maxFileMb: Int,
    val axisNames: String,
    val nameInOwnFace: Boolean,
    val familiesPerPage: Int,
    val pinned: List<String>,
    val hidden: List<String>,
    val fontFolder: String,
)

@Serializable
data class CatalogueGroup(
    val category: String,
    val label: String,
)

@Serializable
data class AxisRange(
    val name: String,
    val min: Int,
    val max: Int,
    val step: Int,
)

@Serializable
data class TypeRole(
    // Only set when a role uses a different family from the one above.
    val family: String? = null,
    // dp, before textScale.
    val size: Double,
    // A multiple of the size.
    val lineHeight: Double,
    // em.
    val tracking: Double,
    val caps: Boolean,
    // Axis tag to value. A role may list only some axes.
    val axes: Map<String, String> = emptyMap(),
)

// A preset lists only what it changes, so every field may be missing.
@Serializable
data class TypePreset(
    val textScale: Double? = null,
    val gradeOffset: Int? = null,
    val roles: Map<String, TypeRoleChange> = emptyMap(),
)

@Serializable
data class TypeRoleChange(
    val family: String? = null,
    val size: Double? = null,
    val lineHeight: Double? = null,
    val tracking: Double? = null,
    val caps: Boolean? = null,
    val axes: Map<String, String> = emptyMap(),
)
