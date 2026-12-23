package com.tifunction.xo.muxlauncher.settings

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

// These tests read the YAML files that ship with the app, so a change to a file that the
// classes cannot read fails here, before it reaches the tablet.
class SettingsParserTest {

    // Gradle runs unit tests with the app folder as the working directory.
    private val yamlDir = File("../design/launcher/yaml")

    private fun read(name: String) = File(yamlDir, name).readText()

    private val settings: Settings by lazy {
        SettingsParser.parse(read("text.yaml"), read("config.yaml"), read("type.yaml"), read("taxonomy.yaml"))
    }

    @Test
    fun shippedFilesParse() {
        // Reading the lazy value is the test: it throws if any file does not parse.
        assertEquals("Roboto Flex", settings.type.family)
    }

    @Test
    fun gridMatchesTheDesign() {
        val grid = settings.grid
        assertEquals(31, grid.cellPx)
        assertEquals(GridSize(columns = 60, rows = 80), grid.portrait)
        assertEquals(GridSize(columns = 80, rows = 60), grid.landscape)
    }

    @Test
    fun hasTheTenTypeRoles() {
        val expected = setOf("clock", "heading", "subheading", "title", "body", "meta", "label", "numeral", "menu", "button")
        assertEquals(expected, settings.type.roles.keys)
    }

    @Test
    fun everyAxisAThemeRoleUsesIsDeclared() {
        val declared = settings.type.axes.keys
        for ((name, role) in settings.type.roles) {
            assertTrue("role $name uses an axis that is not declared", declared.containsAll(role.axes.keys))
        }
        assertEquals(declared, settings.type.defaults.keys)
    }

    @Test
    fun headerBandLoads() {
        val header = settings.launcher.header
        assertEquals("date", header.itemsPortrait.first())
        assertEquals("clock", header.itemsPortrait.last())
        // Every item in either list has a width.
        assertTrue(header.widths.keys.containsAll(header.itemsPortrait + header.itemsLandscape))
    }

    @Test
    fun appGroupsAreBooxAppsSystem() {
        assertEquals(listOf("boox", "apps", "system"), settings.launcher.apps.groups.map { it.id })
    }

    @Test
    fun muxUrlStaysAPlaceholder() {
        // The repo is public. The real address is set on the device, never in this file.
        assertEquals("[YOUR MUX URL]", settings.launcher.mux.url)
    }

    @Test
    fun taxonomyLoads() {
        val taxonomy = settings.taxonomy
        assertEquals(" / ", taxonomy.separator)
        assertEquals(listOf("pen", "text", "infinite", "quick"), taxonomy.types.map { it.id })
        // Every topic list belongs to an area that exists.
        assertTrue(taxonomy.levels.area.entries.containsAll(taxonomy.levels.topic.entries.keys))
        // The default stamp is one of the stamps.
        assertTrue(taxonomy.levels.stamp.entries.any { it.id == taxonomy.levels.stamp.default })
        // The New group in config.yaml names only types that exist.
        assertTrue(taxonomy.types.map { it.id }.containsAll(settings.launcher.notebooks.newGroup))
    }

    @Test
    fun textFillsPlaceholders() {
        val text = settings.text
        val values = mapOf("weekday" to "Sun", "day" to "13", "month" to "Dec")
        assertEquals("Sun 13 Dec", text.get("header", "date", values))
        assertEquals("w50 • d347", text.get("header", "week_day_line", mapOf("week" to "50", "day_of_year" to "347")))
        assertEquals("Notebooks", text.get("notebooks", "title"))
    }

    @Test
    fun textFailsLoudlyOnAMistake() {
        val text = settings.text
        try {
            text.get("header", "no_such_key")
            fail("a missing key should throw")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("launcher.header.no_such_key"))
        }
        try {
            text.get("header", "date", mapOf("weekday" to "Sun"))
            fail("a missing value should throw")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("{day}"))
        }
    }

    @Test
    fun anUnknownKeyIsAnError() {
        val withExtraKey = read("config.yaml").replace("  home:\n", "  home:\n    not_a_setting: 1\n")
        try {
            SettingsParser.parse(read("text.yaml"), withExtraKey, read("type.yaml"), read("taxonomy.yaml"))
            fail("an unknown key should throw")
        } catch (expected: Exception) {
            assertTrue(expected.message!!.contains("not_a_setting"))
        }
    }

    @Test
    fun inkStandsOutOnPaper() {
        // Loading has checked that every colour setting names a swatch. Text must also be easy to
        // read: 7 to 1 is the highest grade WCAG gives text. Carbon ink on canvas white is about 17.
        val palette = settings.palette
        val colours = settings.launcher.colours
        assertTrue(contrast(palette.hex(colours.ink), palette.hex(colours.paper)) >= 7.0)
    }

    @Test
    fun aColourThatIsNotASwatchIsAnError() {
        val original = read("config.yaml")
        val withTypo = original.replace("accent: \"carbon_ink\"", "accent: \"carbon_inc\"")
        assertTrue("the test's replace found nothing to change", withTypo != original)
        try {
            SettingsParser.parse(read("text.yaml"), withTypo, read("type.yaml"), read("taxonomy.yaml"))
            fail("a colour that is not a swatch should throw")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("launcher.look.accent"))
        }
    }

    @Test
    fun rulesKeepTheirOrderOfWeight() {
        // The weight says how much a line holds together: a group's rule is the heaviest,
        // a frame's is next, and a row's is the lightest and never under 2 device pixels.
        val rules = settings.launcher.rules
        assertTrue(rules.group.width > rules.frame.width)
        assertTrue(rules.frame.width > rules.row.width)
        assertTrue(rules.row.width >= 2)
    }

    @Test
    fun aLineTypeTheLauncherCannotDrawIsAnError() {
        val original = read("config.yaml")
        val withTypo = original.replace("line: \"dots\"", "line: \"dotty\"")
        assertTrue("the test's replace found nothing to change", withTypo != original)
        try {
            SettingsParser.parse(read("text.yaml"), withTypo, read("type.yaml"), read("taxonomy.yaml"))
            fail("a line type that is not solid, dashed or dots should throw")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("launcher.rules.empty"))
        }
    }
}
