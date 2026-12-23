package com.tifunction.xo.muxlauncher.apps

import com.tifunction.xo.muxlauncher.settings.AppGroupConfig

/**
 * One thing the app list can open: an installed app's launcher screen ([activity] set), or
 * a system settings screen ([action] set), such as the keyboard settings in the System group.
 */
data class AppEntry(
    val label: String,
    val packageName: String,
    val activity: String = "",
    val action: String = "",
)

/** A group of apps as config.yaml names it, with its apps sorted by label. */
data class AppGroup(
    val id: String,
    val label: String,
    val apps: List<AppEntry>,
    val rowsPortrait: Int,
    val rowsLandscape: Int,
)

/**
 * Sorts [apps] into the groups config.yaml lists (apps.groups). An app goes to the group
 * that names it under members, whatever the rules say. Otherwise it goes to the first group
 * whose rule it meets: a package prefix, or a role ([roles] maps a role such as "home" to
 * the packages that hold it). A group with `rest: true` takes what no other group claimed,
 * wherever it stands in the list. Apps in [hidden] are left out, and [labels] replaces an
 * app's own label. [fixed] adds entries to a group by role, such as the keyboard settings to
 * the group that holds the "input_method" role.
 *
 * Pure, so the unit tests can check the rules without a tablet.
 */
fun groupApps(
    apps: List<AppEntry>,
    groups: List<AppGroupConfig>,
    roles: Map<String, Set<String>>,
    hidden: Collection<String> = emptyList(),
    labels: Map<String, String> = emptyMap(),
    fixed: Map<String, AppEntry> = emptyMap(),
): List<AppGroup> {
    val shown = apps
        .filter { it.packageName !in hidden }
        .map { app -> labels[app.packageName]?.let { app.copy(label = it) } ?: app }
    val claimed = HashMap<AppEntry, String>()

    // 1. Members named by hand.
    for (app in shown) {
        groups.firstOrNull { app.packageName in it.members }?.let { claimed[app] = it.id }
    }
    // 2. The rules, in the order the groups are listed, for groups that are not the rest.
    for (app in shown) {
        if (app in claimed) continue
        val group = groups.firstOrNull { group ->
            !group.match.rest && (
                group.match.packagePrefix.any { app.packageName.startsWith(it) } ||
                    group.match.roles.any { role -> app.packageName in roles[role].orEmpty() }
                )
        }
        if (group != null) claimed[app] = group.id
    }
    // 3. What is left goes to the first rest group, if there is one.
    val rest = groups.firstOrNull { it.match.rest }
    if (rest != null) for (app in shown) if (app !in claimed) claimed[app] = rest.id

    return groups.map { group ->
        val own = shown.filter { claimed[it] == group.id }
        val extra = group.match.roles.mapNotNull { fixed[it] }
        AppGroup(
            id = group.id,
            label = group.label,
            apps = (own + extra).sortedBy { it.label.lowercase() },
            rowsPortrait = group.rowsPortrait,
            rowsLandscape = group.rowsLandscape,
        )
    }
}

/**
 * How many app rows each group gets in a column of [cells] cells, top to bottom. Each group
 * has a title row of 2 cells and rows of 2. A group gets the rows it [wanted] while they fit;
 * a group whose title no longer fits is left off (null). A group may get 0 rows: its title
 * still opens the whole group.
 */
fun fitGroups(cells: Int, wanted: List<Int>): List<Int?> {
    var left = cells
    return wanted.map { rows ->
        if (left < 2) {
            null
        } else {
            left -= 2
            val given = minOf(rows, left / 2)
            left -= 2 * given
            given
        }
    }
}
