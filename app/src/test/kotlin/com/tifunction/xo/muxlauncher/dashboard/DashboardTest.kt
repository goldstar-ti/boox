package com.tifunction.xo.muxlauncher.dashboard

import com.tifunction.xo.muxlauncher.settings.Settings
import com.tifunction.xo.muxlauncher.settings.SettingsParser
import com.tifunction.xo.muxlauncher.ui.LauncherRules
import com.tifunction.xo.muxlauncher.ui.RuleLine
import com.tifunction.xo.muxlauncher.ui.dashboard.minSize
import com.tifunction.xo.muxlauncher.ui.dashboard.widgetKinds
import com.tifunction.xo.muxlauncher.ui.dashboard.widgetOptions
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.widgets.widgetLook
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardTest {

    private val settings: Settings by lazy {
        fun read(name: String) = File("../design/launcher/yaml", name).readText()
        SettingsParser.parse(read("text.yaml"), read("config.yaml"), read("type.yaml"), read("taxonomy.yaml"))
    }

    private fun widget(id: String, column: Int, row: Int, width: Int, height: Int) =
        Placement(id = id, widget = "mux_list", column = column, row = row, width = width, height = height)

    private val area = Area(columns = 20, rows = 20)

    @Test
    fun overlapsWhenTheyShareACell() {
        assertTrue(overlaps(widget("a", 1, 1, 4, 4), widget("b", 4, 4, 2, 2)))
        assertFalse(overlaps(widget("a", 1, 1, 4, 4), widget("b", 5, 1, 2, 2)))
        assertFalse(overlaps(widget("a", 1, 1, 4, 4), widget("b", 1, 5, 2, 2)))
    }

    @Test
    fun aMoveThatLeavesTheAreaOrLandsOnAnotherIsRefused() {
        val a = widget("a", 1, 1, 4, 4)
        val b = widget("b", 6, 1, 4, 4)
        assertEquals(a, moved(a, -1, 0, listOf(a, b), area))
        assertEquals(a, moved(a, 2, 0, listOf(a, b), area))
        assertEquals(2, moved(a, 1, 0, listOf(a, b), area).column)
        assertEquals(17, moved(widget("c", 16, 1, 4, 4), 1, 0, emptyList(), area).column)
        assertEquals(16, moved(widget("c", 16, 1, 5, 4), 1, 0, emptyList(), area).column)
    }

    @Test
    fun resizingKeepsTheSmallestSize() {
        val a = widget("a", 1, 1, 10, 10)
        val smaller = resized(a, 2, 2, MinSize(8, 4), listOf(a), area)
        assertEquals(8, smaller.width)
        assertEquals(4, smaller.height)
        assertEquals(a, resized(a, 30, 10, MinSize(1, 1), listOf(a), area))
    }

    @Test
    fun aNewWidgetGoesInTheFirstFreePlace() {
        val a = widget("a", 1, 1, 10, 4)
        assertEquals(11 to 1, firstFreeSpot(10, 4, listOf(a), area))
        assertEquals(1 to 5, firstFreeSpot(11, 4, listOf(a), area))
        assertNull(firstFreeSpot(21, 1, emptyList(), area))
    }

    @Test
    fun drawableCutsToTheAreaAndDropsWhatNoLongerFits() {
        val list = listOf(widget("a", 1, 1, 10, 30), widget("b", 1, 25, 10, 4), widget("c", 15, 18, 10, 10))
        val shown = drawable(list, area) { MinSize(8, 4) }
        assertEquals(listOf("a"), shown.map { it.id })
        assertEquals(20, shown[0].height)
    }

    @Test
    fun freeIdCountsOn() {
        assertEquals("day3", freeId("day", listOf("day1", "day2")))
    }

    @Test
    fun dashboardsRoundTripThroughJson() {
        val set = DashboardSet(
            listOf(
                Dashboard(
                    id = "board1",
                    name = "Morning",
                    chrome = "none",
                    portrait = listOf(
                        widget("a", 1, 1, 10, 4).copy(
                            options = mapOf("list" to "tasks"),
                            style = StyleChoice(border = LineChoice(line = "dots", width = 3), header = "open", inset = 1.0),
                        ),
                    ),
                ),
            ),
        )
        assertEquals(set, decodeDashboards(encodeDashboards(set)))
        // A key from a newer launcher is skipped, not an error.
        val newer = encodeDashboards(set).replaceFirst("\"name\"", "\"colour\": \"red\", \"name\"")
        assertEquals(set, decodeDashboards(newer))
    }

    // Home as a dashboard starts as the Home drawn before: every widget inside the area, none over another.
    @Test
    fun homePresetFitsInBothOrientations() {
        for ((landscape, rows) in listOf(false to 75, true to 55)) {
            val area = ScreenArea(landscape, 2, if (landscape) 76 else 56, 6, if (landscape) 60 else 80)
            val placements = homePlacements(area, mux = true)
            val grid = Area(area.columns, area.rows)
            assertTrue(placements.size > 4)
            for (p in placements) assertTrue("${p.id} in $landscape", fits(p, placements, grid))
            assertEquals(placements.size, drawable(placements, grid) { minSize(settings, it) }.size)
            assertTrue(rows > 0)
        }
        assertEquals(1, homePlacements(ScreenArea(false, 2, 56, 6, 80), mux = false).size)
    }

    @Test
    fun everyKindHasASizeANameAndWordsForItsOptions() {
        val text = settings.text
        for (kind in widgetKinds) {
            val size = settings.launcher.dashboard.widgets[kind]
            assertTrue("$kind has a size in config.yaml", size != null)
            text.get("dashboard_widgets", kind)
            for (option in widgetOptions(kind, listOf("tasks"))) {
                text.get("dashboard_options", option.key)
                if (option.key != "list") for (value in option.values) text.get("dashboard_options", "${option.key}_$value")
            }
        }
    }

    // With nothing changed, a widget looks as the launcher always drew it: the frame, the row rule and the dotted empty rule.
    @Test
    fun theDefaultLookIsTheBoardsLook() {
        val rules = LauncherRules(settings.launcher.rules, settings.grid.cellPx)
        val look = widgetLook(settings.launcher.dashboard.style, StyleChoice(), rules, settings.grid.cellPx)
        assertEquals(rules.frame, look.border)
        assertEquals(rules.row, look.dividers)
        assertEquals(rules.empty, look.emptyRows)
        assertEquals("strip", look.header)
        assertEquals(0f, look.insetPx)

        val changed = widgetLook(
            settings.launcher.dashboard.style,
            StyleChoice(dividers = LineChoice(line = "dots", width = 6), emptyRows = LineChoice(show = false), header = "none", inset = 1.0),
            rules,
            settings.grid.cellPx,
        )
        assertEquals(RuleLine.Dots, changed.dividers?.line)
        assertEquals(6, changed.dividers?.widthPx)
        assertTrue((changed.dividers?.pitchPx ?: 0f) > 0f)
        assertNull(changed.emptyRows)
        assertEquals(0, changed.headerCells)
        assertEquals(settings.grid.cellPx.toFloat(), changed.insetPx)
        assertEquals(10, changed.rowsIn(20))
    }
}
