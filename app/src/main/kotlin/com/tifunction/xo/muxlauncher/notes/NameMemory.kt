package com.tifunction.xo.muxlauncher.notes

import android.content.Context

// What the New notebook screen remembers between visits: the names made with it, for the
// Recent names list, and the entries typed on the screen (taxonomy.yaml allow_new_on_screen).
// taxonomy.yaml ships inside the app and cannot be written, so typed entries are kept in the
// app's preferences and shown after the entries the file lists.

/** [picks] at the top of [recent], once, with at most [keep] kept. Pure, for the tests. */
fun rememberPicks(recent: List<NamePicks>, picks: NamePicks, keep: Int): List<NamePicks> =
    (listOf(picks) + recent.filter { it != picks }).take(keep)

/** [listed] with [added] after it, leaving out an added entry the list already has, whatever its case. */
fun withAdded(listed: List<String>, added: List<String>): List<String> {
    val seen = listed.map { it.lowercase() }.toMutableSet()
    return listed + added.filter { seen.add(it.lowercase()) }
}

// One field separator and one record separator, which no typed name will hold.
private const val FIELD = '\u001F'
private const val RECORD = '\u001E'

/** The picks as one line, for the preferences file. An unpicked level is empty. */
fun encodePicks(picks: NamePicks): String =
    listOf(picks.area, picks.topic, picks.kind, picks.stamp).joinToString(FIELD.toString()) { it.orEmpty() }

/** The picks back from [encodePicks], or null for a line that is not one. */
fun decodePicks(line: String): NamePicks? {
    val fields = line.split(FIELD)
    if (fields.size != 4) return null
    fun field(i: Int) = fields[i].takeIf { it.isNotEmpty() }
    return NamePicks(field(0), field(1), field(2), field(3))
}

/** The launcher's store for both, in its own preferences file. */
class NameMemory(context: Context) {
    private val prefs = context.getSharedPreferences("new_notebook_memory", Context.MODE_PRIVATE)

    fun recent(): List<NamePicks> = split(prefs.getString(RECENT, null)).mapNotNull { decodePicks(it) }

    fun saveRecent(picks: NamePicks, keep: Int) {
        val list = rememberPicks(recent(), picks, keep)
        prefs.edit().putString(RECENT, list.joinToString(RECORD.toString()) { encodePicks(it) }).apply()
    }

    /** Entries typed for [level]: "area", "kind", or "topic" with the area they belong to. */
    fun added(level: String, area: String? = null): List<String> = split(prefs.getString(key(level, area), null))

    fun add(level: String, entry: String, area: String? = null) {
        val list = withAdded(added(level, area), listOf(entry.trim()))
        prefs.edit().putString(key(level, area), list.joinToString(RECORD.toString())).apply()
    }

    private fun key(level: String, area: String?) = if (level == "topic") "added.topic.$area" else "added.$level"

    private fun split(value: String?): List<String> = value?.split(RECORD)?.filter { it.isNotEmpty() }.orEmpty()

    private companion object {
        const val RECENT = "recent"
    }
}
