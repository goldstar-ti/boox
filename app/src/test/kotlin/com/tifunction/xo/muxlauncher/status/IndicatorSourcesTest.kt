package com.tifunction.xo.muxlauncher.status

import com.tifunction.xo.muxlauncher.mux.MuxItem
import com.tifunction.xo.muxlauncher.settings.Settings
import com.tifunction.xo.muxlauncher.settings.SettingsParser
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IndicatorSourcesTest {
    private fun read(name: String) = File("../design/launcher/yaml/$name").readText()

    private val settings: Settings =
        SettingsParser.parse(read("text.yaml"), read("config.yaml"), read("type.yaml"), read("taxonomy.yaml"))
    private val text = settings.text

    @Test
    fun countsOnlyClearableNotificationsThatAreNotGroupSummariesOrOurOwn() {
        val records = listOf(
            NotificationRecord("mail", ongoing = false, groupSummary = false),
            NotificationRecord("mail", ongoing = false, groupSummary = false),
            NotificationRecord("mail", ongoing = false, groupSummary = true),
            NotificationRecord("music", ongoing = true, groupSummary = false),
            NotificationRecord("chat", ongoing = false, groupSummary = false),
            NotificationRecord("self", ongoing = false, groupSummary = false),
        )
        val counted = countedPackages(records, ownPackage = "self")
        assertEquals(3, counted.size)
        assertEquals(listOf("chat", "mail"), counted.distinct().sorted())
        assertEquals(0, countedPackages(emptyList(), "self").size)
    }

    @Test
    fun ssidLosesItsQuotesAndTheUnknownNameIsNone() {
        assertEquals("Home", cleanSsid("\"Home\""))
        assertEquals("Home", cleanSsid("Home"))
        assertEquals("a\"b", cleanSsid("\"a\"b\""))
        assertNull(cleanSsid("<unknown ssid>"))
        assertNull(cleanSsid("\"\""))
        assertNull(cleanSsid(null))
        assertEquals("\"", cleanSsid("\""))
    }

    @Test
    fun linkSpeedIsRoundedToTens() {
        assertEquals(430, roundedSpeed(433))
        assertEquals(870, roundedSpeed(866))
        assertEquals(10, roundedSpeed(5))
        assertNull(roundedSpeed(-1))
    }

    @Test
    fun inboxCountsLinesAndSaysNothingWithoutAList() {
        assertNull(inboxCount(null))
        assertEquals(0, inboxCount(emptyList()))
        assertEquals(2, inboxCount(listOf(MuxItem(id = 1), MuxItem(id = 2), MuxItem(id = null, title = "Heading"))))
    }

    @Test
    fun whenWordsGivesTheTimeTheWeekdayOrTheDate() {
        val today = LocalDate.of(2026, 12, 23)
        assertEquals("08:05", whenWords(LocalDateTime.of(2026, 12, 23, 8, 5), today, text, weekdays = false))
        assertEquals("Sat", whenWords(LocalDateTime.of(2026, 12, 19, 8, 5), today, text, weekdays = true))
        assertEquals("19 Dec", whenWords(LocalDateTime.of(2026, 12, 19, 8, 5), today, text, weekdays = false))
        assertEquals("8 Dec", whenWords(LocalDateTime.of(2026, 12, 8, 8, 5), today, text, weekdays = true))
    }

    @Test
    fun batteryLinesKeepTheHeadersFormsAndSecondLines() {
        val form = { f: String, s: String -> batteryLines(text, f, s, 82, 3030, -212) }
        assertEquals(BatteryLines("82%", "3,030 mAh", icon = true), form("icon_and_percent", "charge_mah"))
        assertEquals(BatteryLines("82%", "-212 mA", icon = false), form("percent", "current_ma"))
        assertEquals(BatteryLines("Battery 82%", "", icon = false), form("words", "none"))
        assertEquals("", batteryLines(text, "percent", "charge_mah", 82, null, null).second)
    }

    @Test
    fun screenTimeoutIsInSecondsThenMinutes() {
        assertEquals("30 s", timeoutWords(30_000, text))
        assertEquals("1 min", timeoutWords(60_000, text))
        assertEquals("2 min", timeoutWords(120_000, text))
        assertEquals("1 h 30 min", timeoutWords(5_400_000, text))
    }
}
