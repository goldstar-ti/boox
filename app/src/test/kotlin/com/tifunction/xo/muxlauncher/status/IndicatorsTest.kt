package com.tifunction.xo.muxlauncher.status

import com.tifunction.xo.muxlauncher.settings.Settings
import com.tifunction.xo.muxlauncher.settings.SettingsParser
import com.tifunction.xo.muxlauncher.ui.icons.ChromeIcons
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IndicatorsTest {
    private fun read(name: String) = File("../design/launcher/yaml/$name").readText()

    private val settings: Settings =
        SettingsParser.parse(read("text.yaml"), read("config.yaml"), read("type.yaml"), read("taxonomy.yaml"))

    @Test
    fun everyKeyIsOnceAndHasItsGroupIconWidthAndWords() {
        val specs = Indicators.all
        assertEquals(specs.size, specs.map { it.key }.toSet().size)
        assertEquals(46, specs.size)
        for (spec in specs) {
            assertTrue("tabler ${spec.key}", spec.icon in ChromeIcons.tabler)
            // An icon in strokeOnly (the globe) has no Phosphor shape and is drawn as strokes in either set.
            if (spec.icon !in ChromeIcons.strokeOnly) {
                for ((weight, icons) in ChromeIcons.phosphor) assertTrue("phosphor $weight ${spec.icon}", spec.icon in icons)
            }
            assertTrue("width ${spec.key}", spec.key in settings.launcher.header.widths)
            for (part in listOf("name", "line1", "line2", "short", "description")) {
                assertTrue("${spec.key}_$part", "${spec.key}_$part" in settings.text.keys("indicators"))
            }
            assertTrue(settings.text.get("indicators", "${spec.key}_name").isNotBlank())
            assertTrue(spec.group.key in settings.text.keys("indicator_groups"))
        }
    }

    @Test
    fun theOffStateIconsExist() {
        for (key in listOf("wifinone", "wifioff", "wifi1", "wifi2", "bluetoothoff", "ringeroff", "vibrate", "volumeoff", "locationoff")) {
            assertTrue("tabler $key", key in ChromeIcons.tabler)
            for ((weight, icons) in ChromeIcons.phosphor) assertTrue("phosphor $weight $key", key in icons)
        }
    }

    @Test
    fun permissionsAndFormsAreAsPlanned() {
        assertEquals("android.permission.ACCESS_FINE_LOCATION", Indicators.spec("wifi_name")?.permission)
        assertEquals("android.permission.BLUETOOTH_CONNECT", Indicators.spec("bluetooth_devices")?.permission)
        assertEquals(NOTIFICATION_ACCESS, Indicators.spec("notifications")?.permission)
        assertEquals(3, Indicators.all.count { it.permission != null })
        assertEquals(IndicatorForm.ICON, Indicators.spec("wifi")?.headerForm)
        assertEquals(IndicatorForm.ICON, Indicators.spec("bluetooth")?.headerForm)
        assertEquals(IndicatorForm.LINES, Indicators.spec("battery")?.headerForm)
        assertNotNull(Indicators.spec("storage"))
        assertNull(Indicators.spec("timer"))
    }

    @Test
    fun theWifiIconFollowsTheLevel() {
        assertEquals(listOf("wifinone", "wifi1", "wifi2", "wifi", "wifi"), (0..4).map { wifiSignalIcon(it) })
    }

    @Test
    fun signalLevelChangesAtEachThreshold() {
        val dbm = settings.launcher.indicators.signalDbm
        assertEquals(listOf(-88, -77, -66, -55), dbm)
        assertEquals(0, signalLevel(-100, dbm))
        assertEquals(0, signalLevel(-89, dbm))
        assertEquals(1, signalLevel(-88, dbm))
        assertEquals(1, signalLevel(-78, dbm))
        assertEquals(2, signalLevel(-77, dbm))
        assertEquals(3, signalLevel(-66, dbm))
        assertEquals(3, signalLevel(-56, dbm))
        assertEquals(4, signalLevel(-55, dbm))
        assertEquals(4, signalLevel(-30, dbm))
    }

    @Test
    fun durationsReadInHoursAndMinutes() {
        val text = settings.text
        val hours = text.get("indicators", "duration", mapOf("h" to "{h}", "m" to "{m}"))
        assertEquals("{h} h {m} min", hours)
        assertEquals("1 h 5 min", durationWords(65, "{h} h {m} min"))
        assertEquals("0 h 40 min", durationWords(40, "{h} h {m} min"))
        assertEquals("40 min", durationWords(40, "{h} h {m} min", underHour = "{m} min"))
        assertEquals("26 h 0 min", durationWords(26 * 60, "{h} h {m} min", underHour = "{m} min"))
    }

    @Test
    fun temperatureVoltageAndMemoryWords() {
        assertEquals("31.5", temperatureWords(315))
        assertEquals("30.0", temperatureWords(300))
        assertEquals("3.87", voltageWords(3870))
        assertEquals("4.20", voltageWords(4200))
        val memory = memoryWords(2_340_000_000L, 5_900_000_000L)
        assertEquals("2.3", memory["free"])
        assertEquals("5.9", memory["total"])
        assertEquals("2.3 GB free", fill("{free} GB free", memory))
    }

    @Test
    fun templatesFillFromTheRealText() {
        val text = settings.text
        assertEquals("82%", text.get("indicators", "battery_line1", mapOf("percent" to "82")))
        assertEquals("31.5 °C", text.get("indicators", "battery_temp_line1", mapOf("degrees" to temperatureWords(315))))
        assertEquals("2.3 GB free", text.get("indicators", "memory_line1", memoryWords(2_340_000_000L, 5_900_000_000L)))
    }
}
