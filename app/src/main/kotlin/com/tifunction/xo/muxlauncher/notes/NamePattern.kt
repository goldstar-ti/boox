package com.tifunction.xo.muxlauncher.notes

import com.tifunction.xo.muxlauncher.settings.StampEntry
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

// Notebook names built from a pattern, such as taxonomy.yaml's quick_pattern
// "Quick {stamp_datetime}". {stamp_<id>} is replaced by the time, written with the format of
// the stamp entry with that id in taxonomy.yaml.

private val stampField = Regex("""\{stamp_([a-z_]+)\}""")

/** [pattern] with every {stamp_<id>} filled in from [now]. An unknown id is an error. */
fun fillStamps(pattern: String, now: LocalDateTime, stamps: List<StampEntry>): String =
    stampField.replace(pattern) { match -> formatter(match.groupValues[1], stamps).format(now) }

/**
 * The date a name was made from, if [name] fits [pattern], which holds exactly one stamp
 * with a date in it (such as "Diary {stamp_date}"). Null for a name that does not fit.
 * This is how the Diary finds its pages among all the notebooks.
 */
fun dateFromName(name: String, pattern: String, stamps: List<StampEntry>): LocalDate? {
    val match = stampField.find(pattern) ?: error("\"$pattern\" has no {stamp_...} in it")
    val before = pattern.substring(0, match.range.first)
    val after = pattern.substring(match.range.last + 1)
    if (!name.startsWith(before) || !name.endsWith(after) || name.length < before.length + after.length) return null
    val stamp = name.substring(before.length, name.length - after.length)
    return try {
        LocalDate.parse(stamp, formatter(match.groupValues[1], stamps))
    } catch (e: DateTimeParseException) {
        null
    }
}

private fun formatter(id: String, stamps: List<StampEntry>): DateTimeFormatter {
    val entry = stamps.firstOrNull { it.id == id } ?: error("taxonomy.yaml has no stamp with id $id")
    return DateTimeFormatter.ofPattern(entry.format, Locale.ENGLISH)
}
