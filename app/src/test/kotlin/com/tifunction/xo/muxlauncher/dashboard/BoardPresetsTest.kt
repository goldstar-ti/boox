package com.tifunction.xo.muxlauncher.dashboard

import com.tifunction.xo.muxlauncher.settings.Settings
import com.tifunction.xo.muxlauncher.settings.SettingsParser
import com.tifunction.xo.muxlauncher.ui.dashboard.minSize
import com.tifunction.xo.muxlauncher.ui.dashboard.widgetKinds
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardPresetsTest {

    private val settings: Settings by lazy {
        fun read(name: String) = File("../design/launcher/yaml", name).readText()
        SettingsParser.parse(read("text.yaml"), read("config.yaml"), read("type.yaml"), read("taxonomy.yaml"))
    }

    // A full-screen dashboard has the whole grid: 60 x 80 cells in portrait, 80 x 60 in landscape.
    private fun check(id: String, placements: List<Placement>, columns: Int, rows: Int) {
        val where = "$id ${columns}x$rows"
        assertEquals("$where: ids repeat", placements.size, placements.map { it.id }.toSet().size)
        for (p in placements) {
            assertTrue("$where: ${p.id} is not a widget kind", p.widget in widgetKinds)
            assertTrue("$where: ${p.id} starts off the grid", p.column >= 1 && p.row >= 1)
            assertTrue("$where: ${p.id} runs past column $columns", p.column + p.width - 1 <= columns)
            assertTrue("$where: ${p.id} runs past row $rows", p.row + p.height - 1 <= rows)
            val min = minSize(settings, p.widget)
            assertTrue("$where: ${p.id} is narrower than ${min.width}", p.width >= min.width)
            assertTrue("$where: ${p.id} is shorter than ${min.height}", p.height >= min.height)
        }
        for ((i, a) in placements.withIndex()) for (b in placements.drop(i + 1)) {
            assertFalse("$where: ${a.id} and ${b.id} overlap", overlaps(a, b))
        }
    }

    @Test
    fun everyPresetFitsTheWholeGridInBothOrientations() {
        assertEquals(listOf("d1", "d2", "d3", "d4", "d4b", "d5", "d6", "d6b"), boardPresets.map { it.id })
        for (preset in boardPresets) {
            assertTrue(preset.portrait.isNotEmpty() && preset.landscape.isNotEmpty())
            check(preset.id, preset.portrait, 60, 80)
            check(preset.id, preset.landscape, 80, 60)
        }
    }

    @Test
    fun everyPresetHasANameInTextYaml() {
        for (preset in boardPresets) {
            assertTrue(settings.text.get("board_widgets", "preset_${preset.id}").isNotBlank())
        }
    }

    @Test
    fun presetsAreFullScreen() {
        for (preset in boardPresets) assertEquals("none", presetDashboard(preset, "x").chrome)
    }

    @Test
    fun mirroringFlipsAcrossTheGrid() {
        val p = Placement(id = "a", widget = "clock", column = 1, row = 3, width = 10, height = 4)
        val m = mirrored(listOf(p), 60).single()
        assertEquals(51, m.column)
        assertEquals(3, m.row)
        assertEquals(p, mirrored(listOf(m), 60).single())
    }

    @Test
    fun seedingAddsMissingPresetsOnceAndKeepsADeletedOneDeleted() {
        val home = Dashboard(id = "home", name = "Home")
        val first = seedPresets(DashboardSet(dashboards = listOf(home))) { "Board $it" }
        assertEquals(listOf("home") + boardPresets.map { it.id }, first.dashboards.map { it.id })
        assertEquals("Board d3", first.find("d3")?.name)
        assertEquals(boardPresets.map { it.id }, first.seeded)
        // Seeding again changes nothing.
        assertEquals(first, seedPresets(first) { "other" })
        // The owner deletes D3: it does not come back.
        val deleted = first.remove("d3")
        assertNull(seedPresets(deleted) { "x" }.find("d3"))
        // A preset the owner has edited is kept as it is.
        val edited = first.put(first.find("d1")!!.copy(name = "Mine"))
        assertEquals("Mine", seedPresets(edited) { "x" }.find("d1")?.name)
    }

    @Test
    fun aPresetIsFoundByIdAndAnOwnDashboardIsNot() {
        assertNotNull(boardPreset("d4b"))
        assertNull(boardPreset("home"))
    }

    @Test
    fun theWheelHidesTheCornerArrow() {
        assertTrue(hasWheel(boardPreset("d1")!!.portrait))
        assertFalse(hasWheel(listOf(Placement(id = "c", widget = "clock", column = 1, row = 1, width = 6, height = 3))))
    }

    @Test
    fun wheelSlotsParse() {
        val menus = setOf("light", "refresh", "tools")
        val shortcuts = setOf("claude", "duet")
        assertEquals(WheelSlot.Empty, wheelSlot("", menus, shortcuts))
        assertEquals(WheelSlot.Page(-1), wheelSlot("back", menus, shortcuts))
        assertEquals(WheelSlot.Page(0), wheelSlot("page", menus, shortcuts))
        assertEquals(WheelSlot.Page(1), wheelSlot("next", menus, shortcuts))
        assertEquals(WheelSlot.New, wheelSlot("new", menus, shortcuts))
        assertEquals(WheelSlot.Chrome, wheelSlot("chrome", menus, shortcuts))
        assertEquals(WheelSlot.Screen("today"), wheelSlot("today", menus, shortcuts))
        assertEquals(WheelSlot.Menu("light"), wheelSlot("light", menus, shortcuts))
        assertEquals(WheelSlot.Shortcut("claude"), wheelSlot("claude", menus, shortcuts))
        assertNull(wheelSlot("nothing", menus, shortcuts))
        // A word of the wheel wins over a shortcut of the same name.
        assertEquals(WheelSlot.Page(1), wheelSlot("next", menus, shortcuts + "next"))
    }

    @Test
    fun theShippedWheelSlotsAllParse() {
        val wheel = settings.launcher.dashboard.wheel
        val menus = settings.launcher.rail.menus.keys
        val shortcuts = settings.launcher.shortcuts.keys
        assertEquals(15, wheel.ring.size)
        assertEquals(2, wheel.ends.size)
        for (key in wheel.ring + wheel.bar + wheel.ends) assertNotNull(key, wheelSlot(key, menus, shortcuts))
    }

    @Test
    fun ringPlacesShareTheCircle() {
        assertEquals(listOf(0.0, 90.0, 180.0, 270.0), ringAngles(4, 0.0))
        assertEquals(listOf(270.0, 0.0, 90.0, 180.0), ringAngles(4, 270.0))
        assertEquals(24.0, ringAngles(15, 0.0)[1], 1e-9)
    }
}
