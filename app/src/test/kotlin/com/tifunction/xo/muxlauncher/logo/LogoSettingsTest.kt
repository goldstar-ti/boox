package com.tifunction.xo.muxlauncher.logo

import com.tifunction.xo.muxlauncher.settings.Settings
import com.tifunction.xo.muxlauncher.settings.SettingsParser
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// The logo editor's settings and words, read from the YAML files the app ships. The editor
// builds many text keys from names (guard_<key>, part_<name>, mode_<tab>), so this checks each
// one has its words, before a missing one shows as an error on the tablet.
class LogoSettingsTest {

    private val yamlDir = File("../design/launcher/yaml")

    private val settings: Settings by lazy {
        fun read(name: String) = File(yamlDir, name).readText()
        SettingsParser.parse(read("text.yaml"), read("config.yaml"), read("type.yaml"), read("taxonomy.yaml"))
    }

    @Test
    fun guardLimitsAreMuxs() {
        val g = settings.launcher.logoEditor.guards
        assertEquals(GuardLimits(), GuardLimits(g.gapWarn, g.gapStop, g.angleWarn, g.contrastMark, g.contrastMu))
    }

    @Test
    fun everyNameHasWords() {
        val words = settings.text.keys("logo_editor")
        val needed = listOf("rising", "gap", "grid", "points", "gap_warn", "clear", "angle", "contrast", "mu_touch").map { "guard_$it" } +
            PART_NAMES.flatMap { listOf("part_$it", "tab_$it") } + "part_mu" +
            DesignKey.entries.map { "design_" + it.name.lowercase() } +
            listOf("versions", "x", "mu", "tile", "background").map { "mode_$it" } +
            LogoTokens.all.map { "paint_$it" } +
            LogoGlyphs.weights.keys.map { "weight_$it" } +
            listOf("select", "pathedit", "rect", "ellipse", "line", "path").map { "tool_$it" }
        val missing = needed.filter { it !in words }
        assertTrue("missing in text.yaml logo_editor: $missing", missing.isEmpty())
    }

    @Test
    fun editLogoIsOnTheToolsMenu() {
        assertTrue("edit_logo" in settings.launcher.rail.menus.getValue("tools").items)
        assertEquals("edit_logo", settings.launcher.shortcuts.getValue("edit_logo").screen)
    }
}
