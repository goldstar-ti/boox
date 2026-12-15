package com.tifunction.xo.muxlauncher.ui

import com.tifunction.xo.muxlauncher.settings.Settings
import com.tifunction.xo.muxlauncher.settings.SettingsParser
import com.tifunction.xo.muxlauncher.ui.home.HomeLayout
import com.tifunction.xo.muxlauncher.ui.icons.ChromeIcons
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Checks that the header and rail have everything they draw: the cell positions from the
// design README, every string in text.yaml and every icon.
class HomeScreenTest {

    private val yamlDir = File("../design/launcher/yaml")

    private val settings: Settings by lazy {
        fun read(name: String) = File(yamlDir, name).readText()
        SettingsParser.parse(read("text.yaml"), read("config.yaml"), read("type.yaml"), read("taxonomy.yaml"))
    }

    @Test
    fun portraitCellsMatchTheDesign() {
        val layout = HomeLayout(landscape = false, grid = settings.grid)
        assertEquals(3, layout.firstRow)
        assertEquals(58, layout.railColumn)
        assertEquals(9, layout.ruleRow)
        assertEquals(55, layout.ruleWidth)
        assertEquals(7, layout.searchRow)
    }

    @Test
    fun landscapeCellsMatchTheDesign() {
        val layout = HomeLayout(landscape = true, grid = settings.grid)
        assertEquals(78, layout.railColumn)
        assertEquals(6, layout.ruleRow)
        assertEquals(75, layout.ruleWidth)
        assertEquals(4, layout.searchRow)
    }

    @Test
    fun headerAndRailStringsExist() {
        val text = settings.text
        val date = mapOf("weekday" to "Sun", "day" to "13", "month" to "Dec", "week" to "50", "day_of_year" to "347")
        text.get("header", "date_bold", date)
        text.get("header", "week_day_line", date)
        text.get("header", "clock", mapOf("hour" to "08", "minute" to "14"))
        text.get("header", "battery", mapOf("percent" to "82"))
        text.get("header", "battery_words", mapOf("percent" to "82"))
        text.get("header", "battery_label")
        text.get("header", "search_label")
        text.get("header", "search_placeholder_local")
        for (key in listOf("tune", "light", "clean", "back", "next", "previous_page", "next_page", "new_note", "new_note_short")) {
            text.get("rail", key)
        }
        text.get("rail", "page", mapOf("page" to "1", "pages" to "1"))
        for (key in listOf("nav_home", "nav_today", "nav_diary")) text.get("mux", key)
        // The Regal button shows the name of the refresh mode set in config.yaml.
        text.get("refresh_modes", settings.launcher.eink.homeRefresh)
    }

    @Test
    fun everyIconTheScreenUsesExists() {
        val used = listOf("tune", "light", "regal", "clean", "home", "today", "diary", "back", "next", "new", "search", "battery")
        assertTrue(ChromeIcons.tabler.keys.containsAll(used))
    }

    @Test
    fun railButtonsAreTheSizeTheDesignSays() {
        val rail = settings.grid.rail
        assertEquals(3, rail.width)
        assertEquals(listOf(3, 3), rail.button)
        assertEquals(listOf(3, 5), rail.newNote)
        assertEquals(listOf(3, 2), rail.pageCount)
    }
}
