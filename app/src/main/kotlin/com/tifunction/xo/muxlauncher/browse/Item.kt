package com.tifunction.xo.muxlauncher.browse

// The Browse page lists everything on the tablet in one list: notebooks, apps, pictures,
// files, μx items, events and diary pages. Every source turns what it reads into [Item]s, so
// the grouping, counting and sorting below need to know nothing about where an item came from.
// Nothing in this file touches Android, so the unit tests can check it on the computer.

/**
 * One thing on the tablet.
 *
 * [id] is unique across every source, such as "notebook:<Notes id>" or "app:<package>/<activity>",
 * so hand tags can be kept against it. [kind] and [source] are keys: their words come from
 * text.yaml (browse.kinds and browse.sources). [changedAt] is when it was last changed or used,
 * in milliseconds since 1970, or null when the source does not say. [fields] holds the values of
 * the other facets, by facet key (folder, area, topic, tag, app_group, mux_list and so on); an
 * item can have more than one value for a facet, such as two tags.
 */
data class Item(
    val id: String,
    val title: String,
    val kind: String,
    val source: String,
    val changedAt: Long?,
    val fields: Map<String, List<String>> = emptyMap(),
    val thumbnail: Thumbnail? = null,
    val open: Open,
)

/** Where an item's picture comes from, for tiles. */
sealed interface Thumbnail {
    /** A Boox Notes notebook's page image, by its Notes id. */
    data class Notebook(val notesId: String) : Thumbnail

    /** A picture Android's media store knows, by its content address. */
    data class Media(val uri: String) : Thumbnail

    /** An app's icon. */
    data class AppIcon(val packageName: String, val activity: String) : Thumbnail
}

/**
 * How an item opens. Plain data, so this file stays free of Android; `ui/browse` turns it
 * into an intent.
 */
sealed interface Open {
    data class Notebook(val notesId: String) : Open

    /** An app's launcher screen, or a settings screen by its action when [activity] is empty. */
    data class App(val packageName: String, val activity: String, val action: String) : Open

    /** A file or picture, by its content address and type. */
    data class File(val uri: String, val mime: String) : Open

    /** The calendar app at a time, through the calendar provider's documented time address. */
    data class CalendarTime(val millis: Long) : Open

    /** A μx item. It opens the launcher's Tasks screen, since μx has no page on the tablet. */
    data class MuxItem(val itemId: Long) : Open

    /** A day of the launcher's own diary, as "2026-12-17". */
    data class DiaryDay(val date: String) : Open
}
