package com.tifunction.xo.muxlauncher.browse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class BrowseTest {

    private val zone: ZoneId = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 24)
    private val reader = FacetReader(today, zone)

    private fun at(daysAgo: Long) = today.minusDays(daysAgo).atStartOfDay(zone).toInstant().toEpochMilli() + 3_600_000

    private fun item(id: String, kind: String, daysAgo: Long?, vararg fields: Pair<String, List<String>>) = Item(
        id = id,
        title = id,
        kind = kind,
        source = if (kind == "app") "apps" else "notes",
        changedAt = daysAgo?.let { at(it) },
        fields = mapOf(*fields),
        open = Open.DiaryDay("2026-12-24"),
    )

    private val items = listOf(
        item("Garden plan", "notebook", 0, FACET_AREA to listOf("Home"), FACET_TAG to listOf("outside", "spring")),
        item("Kotlin notes", "notebook", 3, FACET_AREA to listOf("Study")),
        item("Bills", "notebook", 40, FACET_AREA to listOf("Home")),
        item("Reader", "app", 200),
        item("Calculator", "app", null),
    )

    @Test
    fun whenGroupsByDaysBeforeToday() {
        assertEquals("coming", whenGroup(at(-1), today, zone))
        assertEquals("today", whenGroup(at(0), today, zone))
        assertEquals("week", whenGroup(at(6), today, zone))
        assertEquals("month", whenGroup(at(7), today, zone))
        assertEquals("year", whenGroup(at(31), today, zone))
        assertEquals("older", whenGroup(at(366), today, zone))
        assertEquals(NONE, whenGroup(null, today, zone))
    }

    @Test
    fun countsListOnlyValuesSomeItemHasLargestFirstAndUnfiledLast() {
        assertEquals(listOf("Home" to 2, "Study" to 1, NONE to 2), reader.countsFor(items, FACET_AREA))
        assertEquals(listOf("app" to 2, "notebook" to 3).sortedByDescending { it.second }, reader.countsFor(items, FACET_KIND))
    }

    @Test
    fun theWhenFacetKeepsItsOwnOrder() {
        assertEquals(listOf("today" to 1, "week" to 1, "year" to 2, NONE to 1), reader.countsFor(items, FACET_WHEN))
    }

    @Test
    fun anItemWithTwoTagsIsCountedUnderBoth() {
        assertEquals(listOf("outside" to 1, "spring" to 1, NONE to 4), reader.countsFor(items, FACET_TAG))
    }

    @Test
    fun picksAreOrInsideAFacetAndAndAcross() {
        val homeOrStudy = reader.narrow(items, mapOf(FACET_AREA to setOf("Home", "Study")))
        assertEquals(listOf("Garden plan", "Kotlin notes", "Bills"), homeOrStudy.map { it.id })
        val homeThisWeek = reader.narrow(items, mapOf(FACET_AREA to setOf("Home"), FACET_WHEN to setOf("today", "week")))
        assertEquals(listOf("Garden plan"), homeThisWeek.map { it.id })
        assertEquals(items, reader.narrow(items, mapOf(FACET_AREA to emptySet())))
    }

    @Test
    fun everyCountMatchesWhatPickingItLists() {
        for (facet in listOf(FACET_KIND, FACET_WHEN, FACET_AREA, FACET_TAG)) {
            for ((value, count) in reader.countsFor(items, facet)) {
                assertEquals("$facet=$value", count, reader.narrow(items, mapOf(facet to setOf(value))).size)
            }
        }
    }

    @Test
    fun theTableCountsEachPairAndZeroForTheRest() {
        val table = reader.crossCounts(items, FACET_KIND, FACET_AREA)
        assertEquals(2, table.count("notebook", "Home"))
        assertEquals(2, table.count("app", NONE))
        assertEquals(0, table.count("app", "Home"))
        assertEquals(listOf("notebook", "app"), table.rows.map { it.first })
    }

    @Test
    fun onlyFacetsWithTwoToMaxValuesAreOffered() {
        assertEquals(listOf(FACET_KIND, FACET_AREA), reader.offered(items, listOf(FACET_KIND, FACET_SOURCE, FACET_AREA, "folder"), 3).filter { it != FACET_SOURCE })
        assertEquals(emptyList<String>(), reader.offered(items, listOf("folder"), 30))
        assertEquals(emptyList<String>(), reader.offered(items, listOf(FACET_WHEN), 3))
    }

    @Test
    fun sortsNewestFirstWithUndatedLast() {
        assertEquals(listOf("Garden plan", "Kotlin notes", "Bills", "Reader", "Calculator"), sortItems(items, "newest").map { it.id })
        assertEquals(listOf("Reader", "Bills", "Kotlin notes", "Garden plan", "Calculator"), sortItems(items, "oldest").map { it.id })
        assertEquals(listOf("Bills", "Calculator", "Garden plan", "Kotlin notes", "Reader"), sortItems(items, "title").map { it.id })
    }

    @Test
    fun typedWordsMatchTitlesFieldsAndKindWords() {
        assertEquals(listOf("Garden plan"), matchWords(items, "spring").map { it.id })
        assertEquals(listOf("Reader", "Calculator"), matchWords(items, "application") { if (it.kind == "app") listOf("Application") else emptyList() }.map { it.id })
    }

    @Test
    fun hiddenItemsLeaveEveryViewButOneThatPicksThem() {
        val tagged = applyTags(items, emptyList(), mapOf("Bills" to HandTags(hidden = true)))
        val all = BrowseView("All", "groups", listOf(FACET_KIND), emptyMap(), "title", false)
        assertEquals(listOf("Calculator", "Garden plan", "Kotlin notes", "Reader"), itemsFor(tagged, all, reader).map { it.id })
        val hidden = all.copy(picks = mapOf(FACET_HIDDEN to listOf(YES)))
        assertEquals(listOf("Bills"), itemsFor(tagged, hidden, reader).map { it.id })
    }

    @Test
    fun aHandTagWinsOverTheItemAndARuleAndTheFirstRuleWins() {
        val rules = listOf(
            AssignRule(facet = FACET_KIND, value = "app", area = "Admin", tags = listOf("tool")),
            AssignRule(facet = FACET_KIND, value = "app", area = "Work", topic = "Launcher", tags = listOf("device")),
            AssignRule(facet = FACET_AREA, value = "Home", area = "Ignored"),
        )
        val tagged = applyTags(items, rules, mapOf("Reader" to HandTags(area = "Study", tags = listOf("books"), pinned = true)))
            .associateBy { it.id }
        assertEquals(listOf("Admin"), tagged.getValue("Calculator").fields[FACET_AREA])
        assertEquals(listOf("Launcher"), tagged.getValue("Calculator").fields[FACET_TOPIC])
        assertEquals(listOf("tool", "device"), tagged.getValue("Calculator").fields[FACET_TAG])
        assertEquals(listOf("Study"), tagged.getValue("Reader").fields[FACET_AREA])
        assertEquals(listOf("tool", "device", "books"), tagged.getValue("Reader").fields[FACET_TAG])
        assertEquals(listOf(YES), tagged.getValue("Reader").fields[FACET_PINNED])
        assertEquals(listOf("Home"), tagged.getValue("Bills").fields[FACET_AREA])
    }

    @Test
    fun aFolderRuleMatchesTheStartOfAPath() {
        val shot = item("shot", "screenshot", 0, FACET_FOLDER to listOf("Pictures/Screenshots/"))
        val tagged = applyTags(listOf(shot), listOf(AssignRule(facet = FACET_FOLDER, value = "Pictures/", area = "Admin")), emptyMap())
        assertEquals(listOf("Admin"), tagged.single().fields[FACET_AREA])
    }

    @Test
    fun picksToggleAndFacetsMove() {
        val view = BrowseView("V", "columns", listOf("a", "b", "c"), emptyMap(), "newest", false)
        val picked = togglePick(togglePick(view, "a", "x"), "a", "y")
        assertEquals(mapOf("a" to listOf("x", "y")), picked.picks)
        assertEquals(mapOf("a" to listOf("y")), togglePick(picked, "a", "x").picks)
        assertEquals(emptyMap<String, List<String>>(), removePicks(picked, "a").picks)
        assertEquals(listOf("b", "a", "c"), moveFacet(view, 0, 1).facets)
        assertEquals(view, moveFacet(view, 0, -1))
    }

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun viewsAndTagsSurviveASaveAndAReload() {
        val store = BrowseStore(folder.root)
        assertTrue(store.views().isEmpty())
        val view = BrowseView("Mine", "table", listOf(FACET_KIND, FACET_WHEN), mapOf(FACET_AREA to listOf("Home")), "newest", true)
        store.saveViews(listOf(view))
        store.saveTags(mapOf("a" to HandTags(area = "Home"), "b" to HandTags()))
        val again = BrowseStore(folder.root)
        assertEquals(listOf(view), again.views())
        assertEquals(mapOf("a" to HandTags(area = "Home")), again.tags())
    }

    @Test
    fun aDamagedFileCountsAsEmpty() {
        folder.root.resolve("views.json").writeText("{ not json")
        assertTrue(BrowseStore(folder.root).views().isEmpty())
    }

    private val plain = BrowseView("Test", "groups", listOf(FACET_AREA, FACET_KIND), emptyMap(), "newest", false)

    @Test
    fun facetCountsLeaveOutTheFacetsOwnPicksSoASecondValueAdds() {
        val picked = togglePick(plain, FACET_AREA, "Home")
        // Area still counts Study, since picking it too would add Kotlin notes.
        assertEquals(listOf("Home" to 2, "Study" to 1, NONE to 2), facetCounts(items, picked, FACET_AREA, reader))
        // Kind counts only what is in Home.
        assertEquals(listOf("notebook" to 2), facetCounts(items, picked, FACET_KIND, reader))
    }

    @Test
    fun aPickedValueNoItemHasIsKeptWithNothing() {
        val picked = togglePick(togglePick(plain, FACET_AREA, "Study"), FACET_KIND, "app")
        assertEquals(listOf("notebook" to 1, "app" to 0), facetCounts(items, picked, FACET_KIND, reader))
    }

    @Test
    fun aTablePicksOneCellAndATapOnItAgainClearsIt() {
        val table = plain.copy(layout = "table")
        assertEquals(1, tableFor(items, table, reader).count("Study", "notebook"))
        val picked = pickCell(table, "Home", "notebook")
        assertEquals(listOf("Bills", "Garden plan"), itemsFor(items, picked, reader).map { it.title }.sorted())
        assertEquals(emptyMap<String, List<String>>(), pickCell(picked, "Home", "notebook").picks)
    }

    @Test
    fun facetsCanBePutFirstDroppedAndAddedButTheLastStays() {
        assertEquals(listOf(FACET_KIND, FACET_AREA), putFirst(plain, FACET_KIND).facets)
        assertEquals(listOf(FACET_WHEN, FACET_AREA, FACET_KIND), putFirst(plain, FACET_WHEN).facets)
        val one = dropFacet(togglePick(plain, FACET_AREA, "Home"), FACET_AREA)
        assertEquals(listOf(FACET_KIND), one.facets)
        assertEquals(emptyMap<String, List<String>>(), one.picks)
        assertEquals(one, dropFacet(one, FACET_KIND))
        assertEquals(listOf(FACET_KIND, FACET_TAG), addFacet(one, FACET_TAG).facets)
    }
}
