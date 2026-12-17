package com.tifunction.xo.muxlauncher.notes

import com.tifunction.xo.muxlauncher.settings.NamePreset
import com.tifunction.xo.muxlauncher.settings.StampEntry
import com.tifunction.xo.muxlauncher.settings.TaxonomyConfig
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// The New notebook screen's name, built from taxonomy.yaml: one pick per level (Area, Topic,
// Kind, Stamp), joined by the pattern. Pure, so the unit tests can check every rule.

/** What the owner has picked on each level. Null is a level left unpicked. */
data class NamePicks(
    val area: String? = null,
    val topic: String? = null,
    val kind: String? = null,
    // A stamp id from taxonomy.yaml. Null means the stamp level's default.
    val stamp: String? = null,
)

private val numberField = Regex("""\{n:(\d+)\}""")

/**
 * A stamp written for [now]: the entry's date format, with {n:02} replaced by [number]
 * padded to that many digits. "none" has an empty format and writes nothing.
 */
fun stampText(entry: StampEntry, now: LocalDateTime, number: Int): String {
    if (entry.format.isEmpty()) return ""
    val withNumber = numberField.replace(entry.format) { match -> "$number".padStart(match.groupValues[1].toInt(), '0') }
    // A format of only {n:02} has no date letters left: it is the number as it stands.
    if (withNumber.none { it.isLetter() }) return withNumber
    return DateTimeFormatter.ofPattern(withNumber, Locale.ENGLISH).format(now)
}

/** The stamp entry the picks use: the one picked, or the stamp level's default. */
fun stampOf(taxonomy: TaxonomyConfig, picks: NamePicks): StampEntry? {
    val stamps = taxonomy.levels.stamp.entries
    return stamps.firstOrNull { it.id == (picks.stamp ?: taxonomy.levels.stamp.default) }
}

/**
 * The name the pattern makes from [picks]. The pattern is cut at each {sep}; a part whose
 * levels are all unpicked drops out with its separator when skip_empty_levels is on.
 * [number] fills a stamp of {n:02}.
 */
fun buildName(taxonomy: TaxonomyConfig, picks: NamePicks, now: LocalDateTime, number: Int = 1): String {
    val stamp = stampOf(taxonomy, picks)?.let { stampText(it, now, number) }.orEmpty()
    val parts = taxonomy.pattern.split("{sep}").map { part ->
        part.replace("{area}", picks.area.orEmpty())
            .replace("{topic}", picks.topic.orEmpty())
            .replace("{kind}", picks.kind.orEmpty())
            .replace("{stamp}", stamp)
            .replace(Regex("""\s+"""), " ")
            .trim()
    }
    val kept = if (taxonomy.skipEmptyLevels) parts.filter { it.isNotEmpty() } else parts
    return kept.joinToString(taxonomy.separator)
}

/** The folder names a notebook is filed under, from folders_follow: such as [Study, Kotlin course]. */
fun folderNames(taxonomy: TaxonomyConfig, picks: NamePicks): List<String> =
    taxonomy.foldersFollow.mapNotNull { level ->
        when (level) {
            "area" -> picks.area
            "topic" -> picks.topic
            "kind" -> picks.kind
            else -> null
        }
    }

/**
 * The id of the Notes folder at [names], each inside the one before, starting at the root.
 * Null when [names] is empty or a folder on the way is missing: the launcher cannot make
 * folders in Notes, so the notebook then goes in the root folder.
 */
fun folderAt(rows: List<Notebook>, names: List<String>): String? {
    if (names.isEmpty()) return null
    var parent: String? = null
    for (name in names) {
        val folder = rows.firstOrNull {
            it.type == FOLDER_TYPE && it.status == STATUS_IN_USE && it.title == name && it.parentId == parent
        } ?: return null
        parent = folder.id
    }
    return parent
}

/** Notebooks and folders in the folder [folderId] (null is the root), sorted by name. */
fun folderListing(rows: List<Notebook>, folderId: String?): List<Notebook> =
    rows.filter { it.status == STATUS_IN_USE && it.parentId == folderId }.sortedBy { it.title.lowercase() }

/**
 * The next free number for a stamp of {n:02}: one more than the notebooks in the folder
 * whose names start with [prefix], the name without its stamp.
 */
fun nextNumber(rows: List<Notebook>, folderId: String?, prefix: String): Int =
    folderListing(rows, folderId).count { it.type == NOTEBOOK_TYPE && it.title.startsWith(prefix) } + 1

/**
 * The picks after a preset: each level the preset names replaces the pick, "@last" takes
 * the level from [last] (the last notebook made), and a level the preset leaves out is cleared.
 */
fun applyPreset(preset: NamePreset, last: NamePicks): NamePicks {
    fun pick(value: String?, lastValue: String?) = if (value == "@last") lastValue else value
    return NamePicks(
        area = pick(preset.area, last.area),
        topic = pick(preset.topic, last.topic),
        kind = pick(preset.kind, last.kind),
        stamp = preset.stamp,
    )
}
