package com.tifunction.xo.muxlauncher.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class AppOrderTest {

    // Generic sample apps.
    private val atlas = AppEntry("Atlas", "org.example.atlas", "Main")
    private val books = AppEntry("books", "org.example.books", "Main")
    private val clock = AppEntry("Clock", "org.example.clock", "Main")
    private val draw = AppEntry("Draw", "org.example.draw", "Main")
    private val apps = listOf(draw, clock, books, atlas)

    // Clock opened most, Draw opened last.
    private val uses = mapOf(
        useKey(clock) to AppUse(count = 9, lastAt = 100),
        useKey(draw) to AppUse(count = 2, lastAt = 300),
        useKey(books) to AppUse(count = 2, lastAt = 200),
    )

    private fun labels(list: List<AppEntry>) = list.map { it.label }

    @Test
    fun sortAllByNameIgnoresCase() {
        assertEquals(listOf("Atlas", "books", "Clock", "Draw"), labels(sortApps(apps, "name", uses)))
    }

    @Test
    fun recentPutsTheLastOpenedFirstAndTheNeverOpenedLastByName() {
        assertEquals(listOf("Draw", "books", "Clock", "Atlas"), labels(sortApps(apps, "recent", uses)))
    }

    @Test
    fun mostUsedBreaksATieByName() {
        assertEquals(listOf("Clock", "books", "Draw", "Atlas"), labels(sortApps(apps, "most_used", uses)))
    }

    @Test
    fun aGroupThatFitsShowsEveryAppByName() {
        assertEquals(listOf("Atlas", "books", "Clock", "Draw"), labels(cutGroup(apps, 4, "pinned", listOf("org.example.draw"), uses)))
    }

    @Test
    fun aCutGroupShowsThePinnedAppsFirstThenTheMostUsed() {
        val shown = cutGroup(apps, 3, "pinned", listOf("org.example.atlas", "org.example.missing"), uses)
        assertEquals(listOf("Atlas", "Clock", "books"), labels(shown))
    }

    @Test
    fun aCutGroupByMostUsedIgnoresThePinnedList() {
        assertEquals(listOf("Clock", "books"), labels(cutGroup(apps, 2, "most_used", listOf("org.example.atlas"), uses)))
    }

    @Test
    fun aSettingsEntryIsKeptUnderItsAction() {
        assertEquals("/android.settings.HOME_SETTINGS", useKey(AppEntry("Launcher", "", action = "android.settings.HOME_SETTINGS")))
    }

    @Test
    fun pinnedByHandComeAfterTheConfigListOnce() {
        assertEquals(listOf("a", "b", "c"), allPinned(listOf("a", "b"), listOf("b", "c")))
    }

    @Test
    fun anAppIsListedUnderItsFirstLetterInCapitals() {
        assertEquals("B", appLetter("books"))
        assertEquals("#", appLetter("2048"))
        assertEquals("#", appLetter(""))
    }

    @Test
    fun aLetterIsMarkedWhereItStartsAndAtTheTopOfEachColumn() {
        val labels = listOf("Atlas", "Alarm", "Books", "Bread", "Bus", "Clock")
        assertEquals(listOf("A", null, "B", "B", null, "C"), letterMarks(labels, perColumn = 3))
    }
}
