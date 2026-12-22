package com.tifunction.xo.muxlauncher.apps

import android.content.Context

/** How often an app has been opened from the launcher, and when it was last opened (ms since 1970). */
data class AppUse(val count: Int, val lastAt: Long)

/**
 * The key an app's use is kept under: its package and screen, since one package can have two
 * screens. A settings entry has neither, so its settings action stands in for them.
 */
fun useKey(entry: AppEntry): String = "${entry.packageName}/${entry.activity.ifEmpty { entry.action }}"

/**
 * [apps] in the order config.yaml apps.sort_all names: "name" by label, "recent" the last
 * opened first, "most_used" the most opened first. Apps never opened from the launcher
 * follow, by label. Pure, for the tests.
 */
fun sortApps(apps: List<AppEntry>, order: String, uses: Map<String, AppUse>): List<AppEntry> {
    val byName = apps.sortedBy { it.label.lowercase() }
    return when (order) {
        "recent" -> byName.sortedByDescending { uses[useKey(it)]?.lastAt ?: 0L }
        "most_used" -> byName.sortedByDescending { uses[useKey(it)]?.count ?: 0 }
        else -> byName
    }
}

/**
 * The [rows] apps of a group that show on Home when the group has more apps than rows,
 * in the order config.yaml apps.group_order_when_cut names. "pinned": the apps in
 * apps.pinned first, in that order, then the most used. "most_used": the most used first.
 * Apps never opened follow by label. A group that is not cut shows every app by label.
 * Pure, for the tests.
 */
fun cutGroup(apps: List<AppEntry>, rows: Int, order: String, pinned: List<String>, uses: Map<String, AppUse>): List<AppEntry> {
    if (apps.size <= rows) return apps.sortedBy { it.label.lowercase() }
    val used = sortApps(apps, "most_used", uses)
    val ordered = if (order == "pinned") {
        val first = pinned.flatMap { name -> used.filter { it.packageName == name } }
        first + (used - first.toSet())
    } else {
        used
    }
    return ordered.take(rows)
}

/**
 * The launcher's own record of the apps opened from it, kept in its preferences file. It is
 * what "recent" and "most used" mean here: Android keeps its own usage figures, but reading
 * them needs a permission the owner has to grant by hand in Settings, and an app opened from
 * the launcher is the use that matters for the launcher's lists.
 */
object AppUses {
    private const val PREFS = "app_uses"

    fun read(context: Context): Map<String, AppUse> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // Each value is "count,lastAt". Anything else is skipped.
        return prefs.all.mapNotNull { (key, value) ->
            val parts = (value as? String)?.split(",") ?: return@mapNotNull null
            val count = parts.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
            val lastAt = parts.getOrNull(1)?.toLongOrNull() ?: return@mapNotNull null
            key to AppUse(count, lastAt)
        }.toMap()
    }

    fun record(context: Context, entry: AppEntry) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val key = useKey(entry)
        val count = prefs.getString(key, null)?.substringBefore(",")?.toIntOrNull() ?: 0
        prefs.edit().putString(key, "${count + 1},${System.currentTimeMillis()}").apply()
    }
}

/** The letter an app is listed under: the first letter of its label in capitals, or "#" for a label that starts with anything else. */
fun appLetter(label: String): String {
    val first = label.trim().firstOrNull() ?: return "#"
    return if (first.isLetter()) first.uppercaseChar().toString() else "#"
}

/**
 * The letter beside each of [labels], listed down columns of [perColumn]: the letter where a new
 * letter starts and at the top of each column (so a column that starts partway through a letter
 * still says which), null elsewhere. Pure, for the tests.
 */
fun letterMarks(labels: List<String>, perColumn: Int): List<String?> = labels.mapIndexed { index, label ->
    val letter = appLetter(label)
    if (index % perColumn == 0 || appLetter(labels[index - 1]) != letter) letter else null
}
