package com.tifunction.xo.muxlauncher.ui

import com.tifunction.xo.muxlauncher.settings.Settings
import com.tifunction.xo.muxlauncher.settings.SettingsParser
import com.tifunction.xo.muxlauncher.ui.home.FramedHeaderLayout
import com.tifunction.xo.muxlauncher.ui.home.HomeBody
import com.tifunction.xo.muxlauncher.ui.home.LightHeaderLayout
import com.tifunction.xo.muxlauncher.ui.home.headerKeysFor
import com.tifunction.xo.muxlauncher.ui.tasks.weightedHeights
import com.tifunction.xo.muxlauncher.ui.widgets.rowsThatFit
import com.tifunction.xo.muxlauncher.ui.home.HomeLayout
import com.tifunction.xo.muxlauncher.ui.home.RailScreen
import com.tifunction.xo.muxlauncher.ui.home.TileGrid
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.home.packHeaderRun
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
        val layout = HomeLayout(landscape = false, grid = settings.grid, searchShare = settings.launcher.header.searchWidth)
        assertEquals(3, layout.bandRow)
        assertEquals(56, layout.bandLastColumn)
        assertEquals(58, layout.railColumn)
        assertEquals(8, layout.runFirstColumn)
        assertEquals(6, layout.clearRow)
        assertEquals(7, layout.searchRow)
        assertEquals(13, layout.searchWidth)
    }

    @Test
    fun landscapeCellsMatchTheDesign() {
        val layout = HomeLayout(landscape = true, grid = settings.grid, searchShare = settings.launcher.header.searchWidth)
        assertEquals(3, layout.bandRow)
        assertEquals(76, layout.bandLastColumn)
        assertEquals(78, layout.railColumn)
        assertEquals(7, layout.searchRow)
        assertEquals(18, layout.searchWidth)
    }

    // The tablet has 75 rows in portrait and 55 in landscape: the Boox taskbar takes the rest.
    private fun area(landscape: Boolean): ScreenArea {
        val layout = HomeLayout(landscape, settings.grid, settings.launcher.header.searchWidth)
        val framed = settings.launcher.header.style == "framed"
        return ScreenArea(landscape, layout.bandFirstColumn, layout.bandLastColumn, layout.contentRow(framed, settings.launcher.header.frameRows), if (landscape) 55 else 75)
    }

    @Test
    fun contentStartsUnderTheFramedHeader() {
        assertEquals(8, area(false).firstRow)
        assertEquals(8, area(true).firstRow)
    }

    @Test
    fun notebooksFitInPortrait() {
        val body = HomeBody(area(false))
        assertEquals(TileGrid(4, 11), body.tiles)
        assertTrue(body.newRow + 1 <= 75)
        assertEquals(56, body.canvasColumn + body.canvasWidth - 1)
    }

    @Test
    fun notebooksFitInLandscape() {
        val body = HomeBody(area(true))
        assertEquals(TileGrid(4, 10), body.tiles)
        assertTrue(body.newRow + 1 <= 55)
    }

    // Each canvas column lies right of the rule, inside the screen, one gutter cell from the next.
    @Test
    fun canvasFitsBothWays() {
        for (landscape in listOf(false, true)) {
            val body = HomeBody(area(landscape))
            var left = body.ruleColumn + 1
            for (column in body.canvas) {
                assertTrue("column at ${column.column} starts before $left", column.column >= left)
                left = column.column + column.width + 1
            }
            assertEquals(body.area.lastColumn, body.canvas.last().let { it.column + it.width - 1 })
            for (column in body.canvas) {
                val heights = weightedHeights(body.area.lastRow - body.canvasRow + 1, column.widgets.map { it.weight })
                val cells = heights.sumOf { 2 + 2 * it }
                assertTrue(cells <= body.area.lastRow - body.canvasRow + 1)
                assertTrue(heights.all { it >= 1 })
            }
        }
    }

    // In landscape the apps column stands between the notebooks and the rule, as on the board.
    @Test
    fun appsPlaceFitsBothWays() {
        val portrait = HomeBody(area(false))
        assertTrue(portrait.apps.titleRow > portrait.newRow + 1)
        assertTrue(portrait.apps.lastRow - portrait.apps.firstRow + 1 >= 12)
        assertTrue(portrait.apps.columns.all { (c, w) -> c + w - 1 < portrait.ruleColumn })
        val landscape = HomeBody(area(true))
        assertEquals(31, landscape.ruleColumn)
        assertEquals(32, landscape.canvasColumn)
        assertEquals(23 to 8, landscape.apps.columns.single())
    }

    @Test
    fun weightedHeightsFollowTheWeights() {
        val heights = weightedHeights(66, listOf(10, 7, 5))
        assertEquals(rowsThatFit(66) - 2, heights.sum())
        assertTrue(heights[0] > heights[1] && heights[1] > heights[2])
        assertEquals(listOf(1, 1), weightedHeights(8, listOf(10, 1)))
    }

    // The top buttons, the screens, Back, the page count, Next and New, from the rail's first row
    // to the screen's last. In full screen (immersive.system_bars) landscape has 60 rows and none
    // kept clear at the top; with the bars shown it has 55, which the Boards button no longer fits.
    @Test
    fun railFitsInLandscape() {
        val rail = settings.grid.rail
        val cells = (settings.launcher.rail.top.size + RailScreen.entries.size + 2) * rail.button[1] + rail.pageCount[1] + rail.newNote[1]
        val immersive = settings.launcher.immersive.systemBars
        val grid = if (immersive) settings.grid.copy(systemBarRows = 0) else settings.grid
        val layout = HomeLayout(landscape = true, grid = grid, searchShare = settings.launcher.header.searchWidth)
        val framed = settings.launcher.header.style == "framed"
        val railRow = com.tifunction.xo.muxlauncher.ui.screen.railFirstRow(settings.launcher.rail.start, layout.contentRow(framed, settings.launcher.header.frameRows))
        val rows = if (immersive) 60 else 55
        assertTrue("the rail needs $cells rows and has ${rows - railRow + 1}", cells <= rows - railRow + 1)
    }

    // The "C3 Header as chosen" boards, with Wi-Fi and Bluetooth narrowed to 3-cell icons.
    @Test
    fun fullRunPacksToTheRightInPortrait() {
        val header = settings.launcher.header
        val run = packHeaderRun(header.itemsPortrait, header.widths, lastColumn = 56, firstColumn = 8)
        assertEquals(
            listOf("date" to 16, "next" to 24, "tasks" to 31, "wifi" to 37, "bluetooth" to 40, "battery" to 43, "clock" to 48),
            run,
        )
    }

    @Test
    fun fullRunPacksToTheRightInLandscape() {
        val header = settings.launcher.header
        val run = packHeaderRun(header.itemsLandscape, header.widths, lastColumn = 76, firstColumn = 8)
        assertEquals(16, run.first().second)
        assertEquals("clock" to 68, run.last())
    }

    @Test
    fun aShortRunStaysPackedToTheRight() {
        val header = settings.launcher.header
        val run = packHeaderRun(listOf("date", "wifi", "battery", "clock"), header.widths, lastColumn = 56, firstColumn = 8)
        assertEquals(listOf("date" to 32, "wifi" to 40, "battery" to 43, "clock" to 48), run)
    }

    @Test
    fun aRunTooWideDropsItemsFromTheLeftButKeepsDateAndClock() {
        val widths = mapOf("date" to 8, "a" to 10, "b" to 10, "c" to 10, "clock" to 9)
        // The run is 47 cells and there are 43 (columns 8 to 50), so "a" goes, the first after the date.
        val run = packHeaderRun(listOf("date", "a", "b", "c", "clock"), widths, lastColumn = 50, firstColumn = 8)
        assertEquals(listOf("date", "b", "c", "clock"), run.map { it.first })
        assertEquals(50, run.last().second + 9 - 1)
        assertTrue(run.first().second >= 8)
    }

    @Test
    fun headerItemListsHoldOnlyKnownKeys() {
        val known = setOf(
            "date", "next", "notebook", "storage", "wifi", "bluetooth", "light", "refresh",
            "battery", "tasks", "inbox", "timer", "sync", "clock",
        )
        val header = settings.launcher.header
        assertTrue(known.containsAll(header.itemsPortrait))
        assertTrue(known.containsAll(header.itemsLandscape))
        assertTrue(header.widths.keys.containsAll(header.itemsPortrait + header.itemsLandscape))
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
        for (key in listOf("wifi_on", "wifi_off", "wifi_connected", "wifi_not_connected", "bluetooth_on", "bluetooth_off")) {
            text.get("header", key)
        }
        text.get("header", "battery_charge", mapOf("mah" to "3,030"))
        text.get("header", "battery_current", mapOf("ma" to "-212"))
        text.get("header", "storage_free", mapOf("free" to "41"))
        text.get("header", "storage_total", mapOf("total" to "64"))
        for (key in listOf("menu_close", "back", "next", "previous_page", "next_page", "new_note", "new_note_short")) {
            text.get("rail", key)
        }
        text.get("rail", "page", mapOf("page" to "1", "pages" to "1"))
        for (key in listOf("nav_home", "nav_today", "nav_diary")) text.get("mux", key)
        // The page written on the Diary screen, and the buttons under it.
        for (key in listOf("todays_page", "not_written", "undo", "clear_page", "clear_page_confirm", "today", "open_in_notes", "written_here")) {
            text.get("mux", key)
        }
        assertTrue(settings.launcher.diary.writeIn in listOf("launcher", "notes"))
        // The Regal button shows the name of the refresh mode set in config.yaml.
        text.get("refresh_modes", settings.launcher.eink.homeRefresh)
        // The Refresh menu lists these by name.
        for (mode in com.tifunction.xo.muxlauncher.eink.refreshModes) text.get("refresh_modes", mode)
        text.get("rail", "menu_open", mapOf("menu" to "Light"))
        text.get("rail", "shortcut_failed", mapOf("name" to "Claude"))
        text.get("apps", "pinned_tab")
    }

    @Test
    fun everyIconTheScreenUsesExists() {
        val used = listOf(
            "tune", "light", "regal", "apps", "calendar", "microphone", "settings", "spark", "home", "today", "diary", "back", "next", "new", "search", "battery",
            "wifi", "wifinone", "wifioff", "bluetooth", "bluetoothoff",
        )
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

    // The framed header: logo block 2-6, white part, clock block of 10 cells ending on the screen's last column, over the rail.
    @Test
    fun framedHeaderCellsInPortrait() {
        val header = settings.launcher.header
        val layout = HomeLayout(landscape = false, grid = settings.grid, searchShare = header.searchWidth)
        val frame = FramedHeaderLayout(layout, header.frameRows, header.widths.getValue("clock"))
        assertEquals(2, frame.logoColumn)
        assertEquals(7, frame.panelColumn)
        assertEquals(51, frame.clockColumn)
        assertEquals(10, frame.clockWidth)
        assertEquals(8, frame.searchColumn)
        assertEquals(22, frame.runFirstColumn)
        assertEquals(50, frame.runLastColumn)
    }

    // Every item the app can draw today fits between the search field and the clock, in both orientations.
    @Test
    fun framedRunKeepsEveryBuiltItem() {
        val header = settings.launcher.header
        val built = setOf("date", "storage", "wifi", "bluetooth", "battery")
        for (landscape in listOf(false, true)) {
            val layout = HomeLayout(landscape, settings.grid, header.searchWidth)
            val frame = FramedHeaderLayout(layout, header.frameRows, header.widths.getValue("clock"))
            val items = (if (landscape) header.itemsLandscape else header.itemsPortrait).filter { it in built }
            val run = packHeaderRun(items, header.widths, frame.runLastColumn, frame.runFirstColumn)
            assertEquals(items, run.map { it.first })
            assertTrue(run.first().second >= frame.runFirstColumn)
        }
    }

    // The layouts made from explicit bounds are the screen header's, for the screen's bounds.
    @Test
    fun boundedFramedLayoutMatchesTheScreenHeader() {
        val header = settings.launcher.header
        for (landscape in listOf(false, true)) {
            val layout = HomeLayout(landscape, settings.grid, header.searchWidth)
            val screen = FramedHeaderLayout(layout, header.frameRows, header.widths.getValue("clock"))
            val bounded = FramedHeaderLayout.inBounds(layout.bandFirstColumn, layout.columns, layout.bandRow, header.frameRows, header, layout.columns)
            assertEquals(screen.row, bounded.row)
            assertEquals(screen.rows, bounded.rows)
            assertEquals(screen.firstColumn, bounded.firstColumn)
            assertEquals(screen.lastColumn, bounded.lastColumn)
            assertEquals(screen.logoColumn, bounded.logoColumn)
            assertEquals(screen.logoWidth, bounded.logoWidth)
            assertEquals(screen.clockColumn, bounded.clockColumn)
            assertEquals(screen.clockWidth, bounded.clockWidth)
            assertEquals(screen.panelColumn, bounded.panelColumn)
            assertEquals(screen.panelWidth, bounded.panelWidth)
            assertEquals(screen.searchColumn, bounded.searchColumn)
            assertEquals(screen.searchWidth, bounded.searchWidth)
            assertEquals(screen.runFirstColumn, bounded.runFirstColumn)
            assertEquals(screen.runLastColumn, bounded.runLastColumn)
            assertEquals(screen.runRows, bounded.runRows)
        }
    }

    @Test
    fun boundedLightLayoutMatchesTheScreenHeader() {
        val header = settings.launcher.header
        for (landscape in listOf(false, true)) {
            val layout = HomeLayout(landscape, settings.grid, header.searchWidth)
            val bounded = LightHeaderLayout.inBounds(layout.bandFirstColumn, layout.bandLastColumn, layout.bandRow, header, layout.columns)
            assertEquals(layout.bandRow, bounded.bandRow)
            assertEquals(layout.bandRows, bounded.bandRows)
            assertEquals(layout.bandFirstColumn, bounded.bandFirstColumn)
            assertEquals(layout.bandLastColumn, bounded.bandLastColumn)
            assertEquals(layout.logoColumn, bounded.logoColumn)
            assertEquals(layout.logoWidth, bounded.logoWidth)
            assertEquals(layout.logoRows, bounded.logoRows)
            assertEquals(layout.runFirstColumn, bounded.runFirstColumn)
            assertEquals(layout.clearRow, bounded.clearRow)
            assertEquals(layout.searchRow, bounded.searchRow)
            assertEquals(layout.searchColumn, bounded.searchColumn)
            assertEquals(layout.searchWidth, bounded.searchWidth)
            // The layout the screen draws with is the same.
            val fromScreen = layout.lightHeader()
            assertEquals(layout.searchWidth, fromScreen.searchWidth)
            assertEquals(layout.runFirstColumn, fromScreen.runFirstColumn)
        }
    }

    // A narrower block drops items from the left after the date, and keeps the date and the clock.
    @Test
    fun aNarrowerHeaderBlockDropsItemsFromTheLeftAfterTheDate() {
        val header = settings.launcher.header
        val keys = header.itemsLandscape
        val wide = FramedHeaderLayout.inBounds(2, 80, 1, header.frameRows, header, 80)
        val narrow = FramedHeaderLayout.inBounds(2, 50, 1, header.frameRows, header, 49)
        val wideRun = com.tifunction.xo.muxlauncher.ui.home.framedRun(wide, keys, header.widths).map { it.first }
        val narrowRun = com.tifunction.xo.muxlauncher.ui.home.framedRun(narrow, keys, header.widths)
        assertTrue(narrowRun.size < wideRun.size)
        assertEquals("date", narrowRun.first().first)
        // What stays is the tail of the wide run, in order.
        assertEquals(wideRun.takeLast(narrowRun.size - 1), narrowRun.drop(1).map { it.first })
        assertTrue(narrowRun.first().second >= narrow.runFirstColumn)
        assertTrue(narrowRun.all { it.first != "clock" })
    }

    @Test
    fun headerKeysKeepLightAndRefreshAndDropUnknownKeys() {
        val listed = listOf("date", "light", "refresh", "timer", "nonsense", "tasks", "sync", "battery", "clock")
        assertEquals(
            listOf("date", "light", "refresh", "tasks", "sync", "battery", "clock"),
            headerKeysFor(listed, muxOn = true, statusShow = true, clockOn = true, batteryOn = true),
        )
        assertEquals(
            listOf("date", "light", "refresh", "clock"),
            headerKeysFor(listed, muxOn = false, statusShow = true, clockOn = true, batteryOn = false),
        )
        assertEquals(
            listOf("date", "light", "refresh", "tasks", "sync"),
            headerKeysFor(listed, muxOn = true, statusShow = false, clockOn = true, batteryOn = true),
        )
    }
}
