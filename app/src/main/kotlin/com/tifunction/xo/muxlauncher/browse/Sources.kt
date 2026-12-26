package com.tifunction.xo.muxlauncher.browse

import com.tifunction.xo.muxlauncher.apps.AppGroup
import com.tifunction.xo.muxlauncher.apps.AppUse
import com.tifunction.xo.muxlauncher.apps.useKey
import com.tifunction.xo.muxlauncher.calendar.Event
import com.tifunction.xo.muxlauncher.media.PictureRow
import com.tifunction.xo.muxlauncher.mux.MuxItem
import com.tifunction.xo.muxlauncher.notes.Notebook
import com.tifunction.xo.muxlauncher.notes.STATUS_IN_USE
import com.tifunction.xo.muxlauncher.notes.NOTEBOOK_TYPE
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.serialization.Serializable

// Each source's own records turned into Items. These functions are pure: the screen reads the
// records (ui/browse/BrowseSources.kt) and hands them here, so the tests can check the mapping.

/** The facets the sources fill, besides Area, Topic, Folder, Tag, Pinned and Hidden. */
const val FACET_APP_GROUP = "app_group"
const val FACET_MUX_LIST = "mux_list"
const val FACET_MUX_KIND = "mux_kind"
const val FACET_MUX_STATUS = "mux_status"

/**
 * The notebooks in use (not folders, not in the recycle bin). A notebook's folder is its Notes
 * folder path, such as "Study / Kotlin course". Its Area and Topic come from the folders
 * [foldersFollow] names (taxonomy.yaml folders_follow: the first folder is the area, the second
 * the topic), or, in the root folder, from a name built by the New notebook screen, whose first
 * two parts split by [separator] are the area and topic. A Notes favourite is pinned. Folders
 * are not items of their own: they are the Folder facet of what is in them.
 */
fun notebookItems(rows: List<Notebook>, separator: String, foldersFollow: List<String>): List<Item> {
    val byId = rows.associateBy { it.id }
    fun path(folderId: String?): List<String> {
        val names = ArrayList<String>()
        var id = folderId
        // A folder can only hold so many levels; the limit stops a damaged table looping.
        while (id != null && names.size < 16) {
            val folder = byId[id] ?: break
            names.add(0, folder.title)
            id = folder.parentId
        }
        return names
    }
    return rows.filter { it.type == NOTEBOOK_TYPE && it.status == STATUS_IN_USE }.map { notebook ->
        val folders = path(notebook.parentId)
        val nameParts = notebook.title.split(separator)
        fun level(name: String): String? {
            val index = foldersFollow.indexOf(name)
            if (index < 0) return null
            return folders.getOrNull(index) ?: if (folders.isEmpty() && nameParts.size >= 3) nameParts.getOrNull(index) else null
        }
        val fields = buildMap {
            if (folders.isNotEmpty()) put(FACET_FOLDER, listOf(folders.joinToString(separator)))
            level("area")?.let { put(FACET_AREA, listOf(it.trim())) }
            level("topic")?.let { put(FACET_TOPIC, listOf(it.trim())) }
            if (notebook.favorite == 1) put(FACET_PINNED, listOf(YES))
        }
        Item(
            id = "notebook:${notebook.id}",
            title = notebook.title,
            kind = "notebook",
            source = "notes",
            changedAt = notebook.updatedAt,
            fields = fields,
            thumbnail = Thumbnail.Notebook(notebook.id),
            open = Open.Notebook(notebook.id),
        )
    }
}

/**
 * Every app once, in the group config.yaml puts it in. Its time is when it was last opened
 * from the launcher, the only use the launcher knows without a permission granted by hand.
 */
fun appItems(groups: List<AppGroup>, pinned: List<String>, uses: Map<String, AppUse>): List<Item> =
    groups.flatMap { group -> group.apps.map { group to it } }
        .distinctBy { (_, app) -> useKey(app) }
        .map { (group, app) ->
            Item(
                id = "app:${useKey(app)}",
                title = app.label,
                kind = if (app.activity.isEmpty()) "setting" else "app",
                source = "apps",
                changedAt = uses[useKey(app)]?.lastAt,
                fields = buildMap {
                    put(FACET_APP_GROUP, listOf(group.label))
                    if (app.packageName in pinned) put(FACET_PINNED, listOf(YES))
                },
                thumbnail = if (app.activity.isEmpty()) null else Thumbnail.AppIcon(app.packageName, app.activity),
                open = Open.App(app.packageName, app.activity, app.action),
            )
        }

/**
 * The μx items of every saved list, once each, with the lists each is on. Its time is when it
 * was closed, or else its planned or due day; a day ahead falls in the Coming group.
 */
fun muxItems(lists: Map<String, List<MuxItem>>, zone: ZoneId): List<Item> {
    val onLists = LinkedHashMap<Long, Pair<MuxItem, MutableList<String>>>()
    for ((key, items) in lists) {
        for (item in items) {
            val id = item.id ?: continue
            onLists.getOrPut(id) { item to mutableListOf() }.second += key
        }
    }
    return onLists.values.map { (item, keys) ->
        val day = item.closedAt?.take(10) ?: item.plannedOn ?: item.dueOn
        val changedAt = day?.let { runCatching { LocalDate.parse(it.take(10)).atTime(12, 0).atZone(zone).toInstant().toEpochMilli() }.getOrNull() }
        Item(
            id = "mux:${item.id}",
            title = item.title,
            kind = "mux_item",
            source = "mux",
            changedAt = changedAt,
            fields = buildMap {
                put(FACET_MUX_LIST, keys.toList())
                if (item.kind.isNotBlank()) put(FACET_MUX_KIND, listOf(item.kind))
                if (item.status.isNotBlank()) put(FACET_MUX_STATUS, listOf(item.status))
            },
            open = Open.MuxItem(item.id!!),
        )
    }
}

/** A rule from config.yaml (browse.picture_kinds): a picture in [folder] is of [kind]. */
@Serializable
data class PictureKind(val folder: String, val kind: String)

/**
 * The pictures, less those in a folder that starts with one of [leaveOut] (templates and
 * screensavers, which the owner did not make). A picture's kind is the first of [kinds] whose
 * folder it is in, or else "picture". Its folder facet is its folder without the last "/", and
 * its time is when it was taken, or else when it was last changed.
 */
fun pictureItems(rows: List<PictureRow>, leaveOut: List<String>, kinds: List<PictureKind>): List<Item> =
    rows.filter { row -> leaveOut.none { row.folder.startsWith(it, ignoreCase = true) } }.map { row ->
        Item(
            id = "picture:${row.id}",
            title = row.name.substringBeforeLast('.').ifBlank { row.name },
            kind = kinds.firstOrNull { row.folder.startsWith(it.folder, ignoreCase = true) }?.kind ?: "picture",
            source = "pictures",
            changedAt = row.takenAt ?: row.modifiedAt,
            fields = buildMap {
                val folder = row.folder.trimEnd('/')
                if (folder.isNotEmpty()) put(FACET_FOLDER, listOf(folder))
            },
            thumbnail = Thumbnail.Media(row.uri),
            open = Open.File(row.uri, row.mime),
        )
    }

/** Calendar events, each at its start. */
fun eventItems(events: List<Event>, zone: ZoneId): List<Item> = events.map { event ->
    val millis = event.start.atZone(if (event.allDay) ZoneId.of("UTC") else zone).toInstant().toEpochMilli()
    Item(
        id = "event:${event.title}@${event.start}",
        title = event.title,
        kind = "event",
        source = "calendar",
        changedAt = millis,
        open = Open.CalendarTime(millis),
    )
}

/** The diary pages written in the launcher, one a day, titled by [title] from the date. */
fun diaryItems(dates: Set<LocalDate>, zone: ZoneId, title: (LocalDate) -> String): List<Item> = dates.map { date ->
    Item(
        id = "diary:$date",
        title = title(date),
        kind = "diary_page",
        source = "launcher",
        changedAt = LocalDateTime.of(date, LocalTime.NOON).atZone(zone).toInstant().toEpochMilli(),
        open = Open.DiaryDay(date.toString()),
    )
}
