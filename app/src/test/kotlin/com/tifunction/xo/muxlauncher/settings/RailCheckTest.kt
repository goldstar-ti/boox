package com.tifunction.xo.muxlauncher.settings

import com.tifunction.xo.muxlauncher.eink.lightIndex
import com.tifunction.xo.muxlauncher.ui.home.menuFirstRow
import com.tifunction.xo.muxlauncher.ui.home.shortcutLabel
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.screen.railFirstRow
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RailCheckTest {
    private fun read(name: String) = File("../design/launcher/yaml/$name").readText()

    private fun parse(config: String = read("config.yaml"), text: String = read("text.yaml")) =
        SettingsParser.parse(text, config, read("type.yaml"), read("taxonomy.yaml"))

    @Test
    fun theShippedRailAndShortcutsPassTheCheck() {
        val settings = parse()
        val rail = settings.launcher.rail
        // Tune, Light and Clean left the rail on 17 Dec 2026; these stand there now.
        assertEquals(listOf("light", "refresh", "calendar_memo", "claude", "duet", "apps", "tools", "mux"), rail.top)
        assertTrue("calendar_memo" in settings.launcher.shortcuts)
        // Every row of every menu has words.
        for (menu in rail.menus.values) for (item in menu.items) {
            assertTrue(shortcutLabel(settings.text, item, settings.launcher.shortcuts.getValue(item)).isNotEmpty())
        }
    }

    @Test
    fun theTopOfTheRailFitsBothOrientations() {
        val settings = parse()
        val grid = settings.grid
        val fixed = 4 * grid.rail.button[1] + 2 * grid.rail.button[1] + grid.rail.pageCount[1] + grid.rail.newNote[1]
        val top = settings.launcher.rail.top.size * grid.rail.button[1]
        // The Boox taskbar takes the bottom rows: 55 are left in landscape, and the rail starts under the system bar.
        val landscapeRows = 55 - grid.systemBarRows
        assertTrue("the rail needs ${top + fixed} rows and landscape has $landscapeRows", top + fixed <= landscapeRows)
    }

    @Test
    fun theRailStartsLevelWithTheStripsOrOneRowHigher() {
        // The view title takes the screen's first two rows; the widgets' strips start under it.
        assertEquals(10, railFirstRow("strips", 8))
        assertEquals(9, railFirstRow("title", 8))
        // A title at the right of the screen ends at titleLastColumn: the screen's edge or before the rail.
        assertEquals(31, ScreenArea(false, 2, 56, 8, 75, titleLastColumn = 60).titleWidth(30))
        assertEquals(27, ScreenArea(false, 2, 56, 8, 75).titleWidth(30))
    }

    @Test
    fun aRailStartThatIsNotStripsOrTitleStopsTheLoad() {
        val broken = read("config.yaml").replace("start: \"strips\"", "start: \"middle\"")
        val error = assertThrows(IllegalArgumentException::class.java) { parse(config = broken) }
        assertTrue(error.message!!.contains("middle"))
    }

    @Test
    fun aMenuRowThatIsNotAShortcutStopsTheLoad() {
        val broken = read("config.yaml").replace("\"light_bright\", \"light_soft\"", "\"light_bright\", \"light_dim\"")
        val error = assertThrows(IllegalArgumentException::class.java) { parse(config = broken) }
        assertTrue(error.message!!.contains("light_dim"))
    }

    @Test
    fun aShortcutOfAnUnknownKindStopsTheLoad() {
        val broken = read("config.yaml").replace("claude_open: { open: \"app\"", "claude_open: { open: \"teleport\"")
        val error = assertThrows(IllegalArgumentException::class.java) { parse(config = broken) }
        assertTrue(error.message!!.contains("teleport"))
    }

    @Test
    fun aShortcutWithNoWordsStopsTheLoad() {
        val broken = read("text.yaml").replace("    naviball: \"NaviBall\"\n", "")
        val error = assertThrows(IllegalArgumentException::class.java) { parse(text = broken) }
        assertTrue(error.message!!.contains("naviball"))
    }

    @Test
    fun theMuxMenuListsTheNativeModulesInOrder() {
        val launcher = parse().launcher
        assertEquals(listOf("capture_inbox", "mux_today", "mux_tasks", "mux_diary"), launcher.rail.menus.getValue("mux").items)
        // A web module is in the list, and has no row until its page can open.
        assertEquals("web", launcher.muxModules.getValue("notes").open)
        // Other menus keep their own rows.
        assertEquals(listOf("apps_pinned", "apps_all"), launcher.rail.menus.getValue("apps").items)
    }

    @Test
    fun aModuleThatCannotOpenStopsTheLoad() {
        fun messageFor(from: String, to: String): String {
            val config = read("config.yaml")
            assertTrue(from in config)
            return assertThrows(IllegalArgumentException::class.java) { parse(config = config.replace(from, to)) }.message!!
        }
        val today = "today: { open: \"native\", shortcut: \"mux_today\" }"
        assertTrue(messageFor(today, "today: { open: \"app\" }").contains("mux_modules.today"))
        assertTrue(messageFor(today, "today: { open: \"native\" }").contains("not a shortcut"))
        assertTrue(messageFor(today, "today: { open: \"native\", shortcut: \"mux_diary\" }").contains("same shortcut"))
        assertTrue(messageFor("notes: { open: \"web\" }", "notes: { open: \"web\", shortcut: \"mux_today\" }").contains("mux_modules.notes"))
        assertTrue(messageFor("modules: true }", "modules: true, items: [\"new_task\"] }").contains("menus.mux"))
    }

    @Test
    fun aLightPercentBecomesAStepOfTheLight() {
        assertEquals(0, lightIndex(0, 32))
        assertEquals(32, lightIndex(100, 32))
        assertEquals(22, lightIndex(70, 32))
        // Out of range is pulled in.
        assertEquals(32, lightIndex(140, 32))
        assertEquals(0, lightIndex(-5, 32))
    }

    @Test
    fun aMenuStartsBesideItsButtonAndStaysOnTheScreen() {
        // Room below the button: starts level with it.
        assertEquals(9, menuFirstRow(buttonRow = 9, menuRows = 10, firstRow = 3, lastRow = 55))
        // No room: moved up so its last row is the screen's last.
        assertEquals(46, menuFirstRow(buttonRow = 50, menuRows = 10, firstRow = 3, lastRow = 55))
        // Taller than the screen: starts at the top.
        assertEquals(3, menuFirstRow(buttonRow = 9, menuRows = 80, firstRow = 3, lastRow = 55))
    }

    // The control wheel's slots, the status buttons, the week's first day and the timer are checked as the files load.
    @Test
    fun aWheelSlotThatNamesNothingStopsTheLoad() {
        val broken = read("config.yaml").replace("\"calendar_memo\", \"\", \"claude\"]", "\"calendar_memo\", \"\", \"nothing_at_all\"]")
        val error = assertThrows(IllegalArgumentException::class.java) { parse(config = broken) }
        assertTrue(error.message!!, error.message!!.contains("nothing_at_all"))
    }

    @Test
    fun aWeekStartThatIsNotMondayOrSundayStopsTheLoad() {
        val broken = read("config.yaml").replace("week_start: \"monday\"", "week_start: \"friday\"")
        val error = assertThrows(IllegalArgumentException::class.java) { parse(config = broken) }
        assertTrue(error.message!!, error.message!!.contains("friday"))
    }
}
