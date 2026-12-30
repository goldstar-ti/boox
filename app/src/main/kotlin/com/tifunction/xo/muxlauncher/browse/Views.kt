package com.tifunction.xo.muxlauncher.browse

import kotlinx.serialization.Serializable

/** How the Browse page lays out a view. Their words are in text.yaml under browse.layouts. */
val LAYOUTS = listOf("groups", "columns", "table")

/** The facet that marks an item hidden by hand, and the facet that marks it pinned. Both hold "yes". */
const val FACET_HIDDEN = "hidden"
const val FACET_PINNED = "pinned"
const val YES = "yes"

/**
 * A view of the Browse page: a saved set of choices. Views in config.yaml under
 * launcher.browse.views ship with the app; views saved on the tablet are kept by [BrowseStore].
 * Both have the same shape, so a view saved on the tablet can be copied into config.yaml.
 *
 * [layout] is one of [LAYOUTS]. [facets] are facet keys in order: "groups" groups by the first,
 * "columns" shows one column for each, "table" puts the first down the side and the second
 * across. [picks] are the values chosen so far, by facet. [sort] is one of [SORT_ORDERS].
 * [tiles] shows items as pictures in place of rows.
 *
 * There are no default values, as in the other settings classes: a view in config.yaml that
 * leaves out a key stops loading and says which.
 */
@Serializable
data class BrowseView(
    val name: String,
    val layout: String,
    val facets: List<String>,
    val picks: Map<String, List<String>>,
    val sort: String,
    val tiles: Boolean,
)

/**
 * The items a view lists, in its order. Hidden items are left out unless the view picks
 * hidden items itself, as the Hidden view does.
 */
fun itemsFor(items: List<Item>, view: BrowseView, reader: FacetReader): List<Item> {
    val showHidden = view.picks[FACET_HIDDEN].orEmpty().contains(YES)
    val base = if (showHidden) items else items.filter { YES !in it.fields[FACET_HIDDEN].orEmpty() }
    return sortItems(reader.narrow(base, view.picks.mapValues { it.value.toSet() }), view.sort)
}

/** [view] with [value] of [facet] picked, or unpicked if it was picked. */
fun togglePick(view: BrowseView, facet: String, value: String): BrowseView {
    val now = view.picks[facet].orEmpty()
    val next = if (value in now) now - value else now + value
    val picks = if (next.isEmpty()) view.picks - facet else view.picks + (facet to next)
    return view.copy(picks = picks)
}

/** [view] with every pick of [facet] removed: one step back along the trail. */
fun removePicks(view: BrowseView, facet: String): BrowseView = view.copy(picks = view.picks - facet)

/** [view] with the facet at [index] moved one place left ([by] -1) or right (+1). Out of range does nothing. */
fun moveFacet(view: BrowseView, index: Int, by: Int): BrowseView {
    val to = index + by
    if (index !in view.facets.indices || to !in view.facets.indices) return view
    val facets = view.facets.toMutableList()
    facets[index] = facets[to].also { facets[to] = facets[index] }
    return view.copy(facets = facets)
}

/** Every facet the page knows. config.yaml browse.facets and the views may name only these. */
val KNOWN_FACETS = listOf(
    FACET_KIND, FACET_SOURCE, FACET_WHEN, FACET_AREA, FACET_TOPIC, FACET_TAG, FACET_FOLDER,
    FACET_PINNED, FACET_HIDDEN, FACET_APP_GROUP, FACET_MUX_LIST, FACET_MUX_KIND, FACET_MUX_STATUS,
)

/** Every source the page can read. */
val KNOWN_SOURCES = listOf("notebooks", "apps", "pictures", "mux", "calendar", "diary")

/**
 * The values of [facet] with their counts, among the items [view] would list if [facet] itself
 * had no picks. So a second value picked in the same facet adds to the list ("or"), and each
 * count is what a tap on that value would add. A value that is picked but that no item has any
 * more is kept, with 0, so it can be unpicked.
 */
fun facetCounts(items: List<Item>, view: BrowseView, facet: String, reader: FacetReader): List<Pair<String, Int>> {
    val others = removePicks(view, facet)
    // The Hidden facet counts every item, hidden or not, or it would only ever count "no".
    val base = if (facet == FACET_HIDDEN) reader.narrow(items, others.picks.mapValues { it.value.toSet() }) else itemsFor(items, others, reader)
    val counts = reader.countsFor(base, facet)
    val gone = view.picks[facet].orEmpty().filter { picked -> counts.none { it.first == picked } }
    return counts + gone.map { it to 0 }
}

/** The table of counts for a view in the Table layout: its first facet down the side, its second across. */
fun tableFor(items: List<Item>, view: BrowseView, reader: FacetReader): CrossTable {
    val rowFacet = view.facets[0]
    val columnFacet = view.facets[1]
    val base = itemsFor(items, removePicks(removePicks(view, rowFacet), columnFacet), reader)
    return reader.crossCounts(base, rowFacet, columnFacet)
}

/** [view] with [rowValue] picked down the side and [columnValue] across, or with both cleared if that cell was already picked. */
fun pickCell(view: BrowseView, rowValue: String, columnValue: String): BrowseView {
    val rowFacet = view.facets[0]
    val columnFacet = view.facets[1]
    val already = view.picks[rowFacet] == listOf(rowValue) && view.picks[columnFacet] == listOf(columnValue)
    val cleared = removePicks(removePicks(view, rowFacet), columnFacet)
    return if (already) cleared else cleared.copy(picks = cleared.picks + (rowFacet to listOf(rowValue)) + (columnFacet to listOf(columnValue)))
}

/**
 * [view] with [facet] made its first facet, or added first if it was not in the view. The
 * Groups layout groups by the first facet, and the Table puts it down the side.
 */
fun putFirst(view: BrowseView, facet: String): BrowseView = view.copy(facets = listOf(facet) + (view.facets - facet))

/** [view] without [facet] and its picks. The last facet stays, since every layout needs one. */
fun dropFacet(view: BrowseView, facet: String): BrowseView =
    if (view.facets.size <= 1) view else removePicks(view.copy(facets = view.facets - facet), facet)

/** [view] with [facet] added at the end. */
fun addFacet(view: BrowseView, facet: String): BrowseView = if (facet in view.facets) view else view.copy(facets = view.facets + facet)
