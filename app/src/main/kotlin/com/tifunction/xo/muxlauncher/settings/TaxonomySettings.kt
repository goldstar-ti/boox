package com.tifunction.xo.muxlauncher.settings

import com.tifunction.xo.muxlauncher.browse.AssignRule
import kotlinx.serialization.Serializable

// These classes mirror taxonomy.yaml: the parts a notebook name is built from.
// Each level has its own shape in the YAML, so each has its own class.

@Serializable
data class TaxonomyFile(
    val taxonomy: TaxonomyConfig,
)

@Serializable
data class TaxonomyConfig(
    val separator: String,
    // Text with {area}, {topic}, {kind}, {stamp} and {sep} to fill in.
    val pattern: String,
    val quickPattern: String,
    // Level names, in order. The notebook is filed under a folder made from them.
    val foldersFollow: List<String>,
    val skipEmptyLevels: Boolean,
    val rememberLast: Boolean,
    val allowNewOnScreen: Boolean,
    val listPageSize: Int,
    val levels: TaxonomyLevels,
    val types: List<NotebookType>,
    val templates: List<String>,
    val then: AfterCreate,
    val presets: List<NamePreset>,
    val unfiled: UnfiledConfig,
    // Rules that give an Area, Topic and tags to items on the Browse page.
    val assign: List<AssignRule>,
)

@Serializable
data class TaxonomyLevels(
    val area: AreaLevel,
    val topic: TopicLevel,
    val kind: KindLevel,
    val stamp: StampLevel,
)

@Serializable
data class AreaLevel(
    val label: String,
    val entries: List<String>,
)

// Topics hang off an area: the map goes from an area name to that area's topics.
@Serializable
data class TopicLevel(
    val label: String,
    val entries: Map<String, List<String>>,
)

@Serializable
data class KindLevel(
    val label: String,
    val entries: List<KindEntry>,
)

// A kind may set the notebook type and template. Leave them out to keep the defaults.
@Serializable
data class KindEntry(
    val name: String,
    val type: String? = null,
    val template: String? = null,
)

@Serializable
data class StampLevel(
    val label: String,
    // The id of the stamp chosen when the owner picks none.
    val default: String,
    val entries: List<StampEntry>,
)

// The format is a date pattern, or {n:02} for the next free number in the folder.
@Serializable
data class StampEntry(
    val id: String,
    val label: String,
    val format: String,
)

@Serializable
data class NotebookType(
    val id: String,
    val label: String,
    val note: String,
)

@Serializable
data class AfterCreate(
    val default: String,
)

// One tap fills the levels it names. A value of "@last" means the last one picked.
@Serializable
data class NamePreset(
    val label: String,
    val area: String? = null,
    val topic: String? = null,
    val kind: String? = null,
    val stamp: String? = null,
    val type: String? = null,
    val template: String? = null,
)

@Serializable
data class UnfiledConfig(
    val showCount: Boolean,
)
