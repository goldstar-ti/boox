package com.tifunction.xo.muxlauncher.settings

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class IndicatorCheckTest {
    private fun read(name: String) = File("../design/launcher/yaml/$name").readText()

    private fun parse(config: String = read("config.yaml"), text: String = read("text.yaml")) =
        SettingsParser.parse(text, config, read("type.yaml"), read("taxonomy.yaml"))

    private fun refused(config: String = read("config.yaml"), text: String = read("text.yaml"), mention: String) {
        val error = assertThrows(IllegalArgumentException::class.java) { parse(config, text) }
        assertTrue(error.message, error.message!!.contains(mention))
    }

    @Test
    fun theShippedFilesPassTheCheck() {
        val settings = parse()
        assertEquals(listOf("wifi", "bluetooth", "battery", "light", "refresh", "storage"), settings.launcher.dashboard.indicators.start)
        assertEquals("light", settings.launcher.indicators.taps["light"])
        assertEquals(listOf(-88, -77, -66, -55), settings.launcher.indicators.signalDbm)
        // The three new widgets have sizes.
        for (kind in listOf("indicator", "indicators", "header")) assertTrue(kind in settings.launcher.dashboard.widgets)
    }

    @Test
    fun anUnknownKeyInTheHeaderItemsStopsTheLoad() {
        refused(config = read("config.yaml").replace("items_portrait: [\"date\", \"next\"", "items_portrait: [\"date\", \"sunshine\", \"next\""), mention = "sunshine")
    }

    @Test
    fun theTimerIsStillAHeaderItem() {
        parse(config = read("config.yaml").replace("items_portrait: [\"date\", \"next\"", "items_portrait: [\"date\", \"timer\", \"next\""))
    }

    @Test
    fun anUnknownKeyInTheTapsStopsTheLoad() {
        refused(config = read("config.yaml").replace("      alarm: \"alarms_show\"", "      moonphase: \"alarms_show\""), mention = "moonphase")
    }

    @Test
    fun aTapThatRunsNothingStopsTheLoad() {
        refused(config = read("config.yaml").replace("alarm: \"alarms_show\"", "alarm: \"alarms_nowhere\""), mention = "alarms_nowhere")
    }

    @Test
    fun anUnknownKeyInTheWidgetsStartingRunStopsTheLoad() {
        refused(config = read("config.yaml").replace("start: [\"wifi\", \"bluetooth\"", "start: [\"wifi\", \"teleport\""), mention = "teleport")
    }

    @Test
    fun aMissingWidthStopsTheLoad() {
        refused(config = read("config.yaml").replace(" ip_address: 9,", ""), mention = "ip_address")
    }

    @Test
    fun anIndicatorWithoutWordsStopsTheLoad() {
        refused(text = read("text.yaml").replace("    uptime_description:", "    uptime_describe:"), mention = "uptime_description")
    }

    @Test
    fun signalLevelsOutOfOrderStopTheLoad() {
        refused(config = read("config.yaml").replace("signal_dbm: [-88, -77, -66, -55]", "signal_dbm: [-88, -66, -77, -55]"), mention = "signal_dbm")
    }
}
