package com.tifunction.xo.muxlauncher.search

// The search in the header: what matches a query, best first. Pure, for the tests.

private val spaces = Regex("""\s+""")

/**
 * The items whose [label] holds every word of [query], ignoring case. Labels that start with
 * the whole query come first, then labels where every word starts a word of the label, then
 * the rest. Inside each of those the items keep the order they came in, so notebooks stay
 * most recent first and apps stay by name. An empty query matches nothing.
 */
fun <T> searchFor(items: List<T>, query: String, label: (T) -> String): List<T> {
    val whole = query.trim().lowercase()
    val words = whole.split(spaces).filter { it.isNotEmpty() }
    if (words.isEmpty()) return emptyList()
    val ranked = items.mapNotNull { item ->
        val text = label(item).lowercase()
        if (!words.all { it in text }) return@mapNotNull null
        val labelWords = text.split(spaces)
        val rank = when {
            text.startsWith(whole) -> 0
            words.all { word -> labelWords.any { it.startsWith(word) } } -> 1
            else -> 2
        }
        rank to item
    }
    // sortedBy is stable, so items of one rank keep their order.
    return ranked.sortedBy { it.first }.map { it.second }
}
