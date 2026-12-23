package com.tifunction.xo.muxlauncher.dashboard

import com.tifunction.xo.muxlauncher.settings.SettingsParser
import com.tifunction.xo.muxlauncher.ui.dashboard.addPanelLayout
import com.tifunction.xo.muxlauncher.ui.dashboard.widgetKinds
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AddPanelLayoutTest {

    @Test
    fun everyKindIsOnSomePageAtTheDefaultPanelSize() {
        fun read(name: String) = File("../design/launcher/yaml", name).readText()
        val settings = SettingsParser.parse(read("text.yaml"), read("config.yaml"), read("type.yaml"), read("taxonomy.yaml"))
        val panel = settings.launcher.dashboard.panel
        // The panel's list area: its width less the half cell each side, its height less the top strip.
        val layout = addPanelLayout(widgetKinds.size, panel.width - 1.0, panel.height - 2.0, panel.row + 0.25)
        assertTrue(layout.perPage * layout.pages >= widgetKinds.size)
        // The words for the pager are in text.yaml.
        for (key in listOf("add_previous", "add_next", "add_page")) assertTrue(key in settings.text.keys("dashboard"))
    }

    @Test
    fun aListThatFitsHasNoPager() {
        assertEquals(1, addPanelLayout(10, 31.0, 42.0, 2.75).pages)
    }

    @Test
    fun aShortPanelPagesAndKeepsARowForThePager() {
        // 14 rows of 1 cell, one column: 13 to a page.
        val layout = addPanelLayout(33, 14.0, 14.0, 1.0)
        assertEquals(1, layout.columns)
        assertEquals(13, layout.perPage)
        assertEquals(3, layout.pages)
    }

    @Test
    fun aWidePanelTakesTwoColumns() {
        assertEquals(2, addPanelLayout(33, 31.0, 42.0, 2.75).columns)
        assertEquals(1, addPanelLayout(33, 23.0, 42.0, 2.75).columns)
    }
}
