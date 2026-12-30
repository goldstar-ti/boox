package com.tifunction.xo.muxlauncher.browse

import com.tifunction.xo.muxlauncher.search.searchFor
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

// Faceted browsing: every item has a value (or several) for each facet, such as its kind,
// when it was changed, or its area. The page shows each value of a facet with how many items
// have it, and a tap on a value narrows the list to those items. These functions do that work
// with Kotlin's own collection functions (filter, groupingBy, sortedWith): a tablet holds a few
// hundred things, so a database or a data-frame library would add weight and teach nothing new.

/** The facets every item has, worked out from the item itself rather than from its fields. */
const val FACET_KIND = "kind"
const val FACET_SOURCE = "source"
const val FACET_WHEN = "when"

/**
 * The value an item has for a facet it has nothing for. It is shown as "Unfiled" (text.yaml
 * browse.none), so every item is counted in some group of every facet and no item goes missing
 * when the list is grouped.
 */
const val NONE = ""

/** The groups of the When facet, newest first. Their words are in text.yaml under browse.when. */
val WHEN_ORDER = listOf("coming", "today", "week", "month", "year", "older", NONE)

/**
 * Which group of the When facet a time falls in: a later day (coming, for events and due
 * dates), today, the six days before (week), the 30 days before (month), the year before
 * (year), or older. Null is [NONE].
 */
fun whenGroup(changedAt: Long?, today: LocalDate, zone: ZoneId): String {
    if (changedAt == null) return NONE
    val day = Instant.ofEpochMilli(changedAt).atZone(zone).toLocalDate()
    val days = ChronoUnit.DAYS.between(day, today)
    return when {
        days < 0L -> "coming"
        days == 0L -> "today"
        days < 7L -> "week"
        days < 31L -> "month"
        days < 366L -> "year"
        else -> "older"
    }
}

/**
 * What a facet reads from items. It holds today's date and the time zone because the When
 * facet needs them; everything else comes from the item.
 */
class FacetReader(private val today: LocalDate, private val zone: ZoneId) {

    /** The values [item] has for [facet], never empty: an item with none has [NONE]. */
    fun valuesOf(item: Item, facet: String): List<String> {
        val values = when (facet) {
            FACET_KIND -> listOf(item.kind)
            FACET_SOURCE -> listOf(item.source)
            FACET_WHEN -> listOf(whenGroup(item.changedAt, today, zone))
            else -> item.fields[facet].orEmpty().filter { it.isNotBlank() }.distinct()
        }
        return values.ifEmpty { listOf(NONE) }
    }

    /**
     * Each value of [facet] among [items], with how many items have it. Only values some item
     * has are listed, so no choice leads to an empty list. The When facet keeps its own order
     * (newest first); other facets list the largest group first, then by name, with [NONE] last.
     * An item with two values (two tags) is counted under both.
     */
    fun countsFor(items: List<Item>, facet: String): List<Pair<String, Int>> {
        val counts = items.flatMap { valuesOf(it, facet) }.groupingBy { it }.eachCount()
        return if (facet == FACET_WHEN) {
            WHEN_ORDER.mapNotNull { value -> counts[value]?.let { value to it } }
        } else {
            counts.entries
                .sortedWith(
                    compareBy<Map.Entry<String, Int>> { it.key == NONE }
                        .thenByDescending { it.value }
                        .thenBy { it.key.lowercase() },
                )
                .map { it.key to it.value }
        }
    }

    /**
     * The items that fit every pick. [picks] maps a facet to the values chosen in it: an item
     * fits a facet when it has any one of those values ("or" inside a facet), and it must fit
     * every facet picked ("and" across facets). A facet with no values picked narrows nothing.
     */
    fun narrow(items: List<Item>, picks: Map<String, Set<String>>): List<Item> =
        items.filter { item ->
            picks.all { (facet, chosen) -> chosen.isEmpty() || valuesOf(item, facet).any { it in chosen } }
        }

    /**
     * The table of counts: for each value of [rowFacet] (down the side) and each value of
     * [columnFacet] (across the top), how many items have both. Rows and columns are in the
     * order [countsFor] gives, and a cell no item falls in is 0.
     */
    fun crossCounts(items: List<Item>, rowFacet: String, columnFacet: String): CrossTable {
        val rows = countsFor(items, rowFacet)
        val columns = countsFor(items, columnFacet)
        val cells = mutableMapOf<Pair<String, String>, Int>()
        for (item in items) {
            for (row in valuesOf(item, rowFacet)) {
                for (column in valuesOf(item, columnFacet)) {
                    cells[row to column] = (cells[row to column] ?: 0) + 1
                }
            }
        }
        return CrossTable(rows, columns, cells)
    }

    /**
     * The facets worth offering for [items]: those in [facets] with at least two values and no
     * more than [maxValues], since a facet with one value narrows nothing and one with hundreds
     * cannot be read on a page. Datasette uses the same rule, with 30.
     */
    fun offered(items: List<Item>, facets: List<String>, maxValues: Int): List<String> =
        facets.filter { facet -> countsFor(items, facet).size in 2..maxValues }
}

/** A table of counts. [cells] holds only the cells some item falls in; [count] gives 0 for the rest. */
data class CrossTable(
    val rows: List<Pair<String, Int>>,
    val columns: List<Pair<String, Int>>,
    val cells: Map<Pair<String, String>, Int>,
) {
    fun count(row: String, column: String): Int = cells[row to column] ?: 0
}

/** The orders a list can take. Their words are in text.yaml under browse.sort. */
val SORT_ORDERS = listOf("newest", "oldest", "title", "kind")

/**
 * [items] in [order]: newest or oldest change first, by title, or by kind and then newest.
 * Items with no time go last in both time orders. An unknown order is an error, which the
 * settings check at load catches first.
 */
fun sortItems(items: List<Item>, order: String): List<Item> {
    val byTitle = compareBy<Item> { it.title.lowercase() }
    return when (order) {
        "newest" -> items.sortedWith(compareBy<Item> { it.changedAt == null }.thenByDescending { it.changedAt }.then(byTitle))
        "oldest" -> items.sortedWith(compareBy<Item> { it.changedAt == null }.thenBy { it.changedAt }.then(byTitle))
        "title" -> items.sortedWith(byTitle)
        "kind" -> items.sortedWith(compareBy<Item> { it.kind }.thenByDescending { it.changedAt ?: Long.MIN_VALUE }.then(byTitle))
        else -> error("browse sort must be one of $SORT_ORDERS, not \"$order\"")
    }
}

/**
 * The items that match typed words, in their present order. A word can match the title or any
 * field value (folder, area, topic, tags), and [words] adds the item's kind and source in the
 * owner's language so "screenshot" finds screenshots. The header search's own rules apply:
 * every word must match, and a title that starts with the words comes first.
 */
fun matchWords(items: List<Item>, query: String, words: (Item) -> List<String> = { emptyList() }): List<Item> =
    searchFor(items, query) { item -> (listOf(item.title) + item.fields.values.flatten() + words(item)).joinToString(" ") }
