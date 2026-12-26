package com.tifunction.xo.muxlauncher.browse

import kotlinx.serialization.Serializable

// Every item can have an Area and a Topic, as notebook names do, so everything on the tablet can
// be grouped the same way. They come from three places, the later winning:
//   1. the item itself (a notebook's folder and name),
//   2. the rules in taxonomy.yaml under assign (a folder, an app group, a μx project...),
//   3. what the owner set by hand on the tablet, kept by BrowseStore.

/** The facets Area and Topic, and free tags. */
const val FACET_AREA = "area"
const val FACET_TOPIC = "topic"
const val FACET_TAG = "tag"
const val FACET_FOLDER = "folder"

/**
 * One rule of taxonomy.yaml's assign list: an item whose [facet] has [value] gets [area],
 * [topic] and [tags]. For the folder facet [value] is the start of a path, so "Pictures/" also
 * covers "Pictures/Screenshots/". The first rule that matches sets the area and topic; tags
 * from every matching rule are added.
 */
@Serializable
data class AssignRule(
    val facet: String,
    val value: String,
    val area: String? = null,
    val topic: String? = null,
    val tags: List<String> = emptyList(),
)

/** What the owner set on one item by hand. Null area or topic leaves the rule's or the item's own. */
@Serializable
data class HandTags(
    val area: String? = null,
    val topic: String? = null,
    val tags: List<String> = emptyList(),
    val pinned: Boolean = false,
    val hidden: Boolean = false,
)

private fun ruleMatches(rule: AssignRule, item: Item): Boolean {
    val values = when (rule.facet) {
        FACET_KIND -> listOf(item.kind)
        FACET_SOURCE -> listOf(item.source)
        else -> item.fields[rule.facet].orEmpty()
    }
    return if (rule.facet == FACET_FOLDER) values.any { it.startsWith(rule.value) } else rule.value in values
}

/** [items] with their Area, Topic, tags, pinned and hidden worked out from [rules] and [hand]. */
fun applyTags(items: List<Item>, rules: List<AssignRule>, hand: Map<String, HandTags>): List<Item> =
    items.map { item ->
        val matching = rules.filter { ruleMatches(it, item) }
        val mine = hand[item.id]
        val fields = item.fields.toMutableMap()
        fun set(facet: String, own: List<String>?, fromRule: String?, byHand: String?) {
            val value = byHand ?: own?.firstOrNull()?.takeIf { it.isNotBlank() } ?: fromRule
            if (value != null) fields[facet] = listOf(value)
        }
        set(FACET_AREA, item.fields[FACET_AREA], matching.firstNotNullOfOrNull { it.area }, mine?.area)
        set(FACET_TOPIC, item.fields[FACET_TOPIC], matching.firstNotNullOfOrNull { it.topic }, mine?.topic)
        val tags = (item.fields[FACET_TAG].orEmpty() + matching.flatMap { it.tags } + mine?.tags.orEmpty()).distinct()
        if (tags.isNotEmpty()) fields[FACET_TAG] = tags
        if (mine?.pinned == true) fields[FACET_PINNED] = listOf(YES)
        if (mine?.hidden == true) fields[FACET_HIDDEN] = listOf(YES)
        item.copy(fields = fields)
    }
