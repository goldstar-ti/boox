package com.tifunction.xo.muxlauncher.dashboard

import com.tifunction.xo.muxlauncher.settings.Settings
import com.tifunction.xo.muxlauncher.settings.SettingsParser
import com.tifunction.xo.muxlauncher.ui.dashboard.indicatorRun
import com.tifunction.xo.muxlauncher.ui.dashboard.itemCells
import com.tifunction.xo.muxlauncher.ui.dashboard.itemForm
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

class IndicatorRunTest {

    private val settings: Settings by lazy {
        fun read(name: String) = File("../design/launcher/yaml", name).readText()
        SettingsParser.parse(read("text.yaml"), read("config.yaml"), read("type.yaml"), read("taxonomy.yaml"))
    }

    private val sizes = mapOf("a" to 3, "b" to 3, "c" to 3, "date" to 4)

    @Test
    fun everythingThatFitsStaysAndStandsWhereAlignSays() {
        val keys = listOf("a", "b", "c")
        assertEquals(listOf("a" to 0, "b" to 3, "c" to 6), indicatorRun(keys, sizes, 9, "start"))
        assertEquals(listOf("a" to 2, "b" to 5, "c" to 8), indicatorRun(keys, sizes, 11, "end"))
        assertEquals(listOf("a" to 1, "b" to 4, "c" to 7), indicatorRun(keys, sizes, 11, "centre"))
    }

    @Test
    fun itemsThatDoNotFitAreLeftOutFromTheStart() {
        val keys = listOf("a", "b", "c")
        assertEquals(listOf("b" to 0, "c" to 3), indicatorRun(keys, sizes, 7, "start"))
        assertEquals(listOf("c" to 0), indicatorRun(keys, sizes, 4, "start"))
        // The date stays, as in the header, so the first item that is not the date goes.
        assertEquals(listOf("date" to 0, "c" to 4), indicatorRun(listOf("date", "a", "b", "c"), sizes, 8, "start"))
        assertEquals(emptyList<Pair<String, Int>>(), indicatorRun(emptyList(), sizes, 8, "start"))
    }

    @Test
    fun anItemTakesTheCellsItsFormNeeds() {
        val config = settings.launcher.dashboard.indicators
        val widths = settings.launcher.header.widths
        // Wi-Fi is an icon in the header and in the "header" form, words otherwise.
        assertEquals("icon", itemForm("wifi", "header"))
        assertEquals("lines", itemForm("battery", "header"))
        assertEquals("icon", itemForm("battery", "icon"))
        assertEquals(config.iconCells, itemCells("wifi", "header", false, widths, config))
        assertEquals(config.iconRows, itemCells("wifi", "header", true, widths, config))
        // Words: the header's width, but never narrower than the words' cells.
        assertEquals(maxOf(widths.getValue("storage"), config.wordsCells), itemCells("storage", "header", false, widths, config))
        assertEquals(config.wordsCells, itemCells("wifi", "lines", false, widths, config))
        assertEquals(config.wordsRows, itemCells("wifi", "lines", true, widths, config))
    }
}
