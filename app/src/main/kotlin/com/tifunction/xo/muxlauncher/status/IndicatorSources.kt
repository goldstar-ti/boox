package com.tifunction.xo.muxlauncher.status

import com.tifunction.xo.muxlauncher.mux.MuxItem
import com.tifunction.xo.muxlauncher.settings.TextCatalogue
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale

// The pure parts of reading the indicators: the rules that turn what Android reports into the
// numbers and words the indicators show. They use no Android classes, so unit tests run them.
// The readers that ask Android are in ui/status/.

/** One notification as the counter sees it: who posted it, and the three facts the count rule uses. */
data class NotificationRecord(val packageName: String, val ongoing: Boolean, val groupSummary: Boolean)

/**
 * The notifications the Notifications indicator counts: those the owner can clear, so not an
 * ongoing one (music playing, a download), not a group's summary line (its members are counted
 * instead) and not one this app posted. Returns the packages, one entry for each counted
 * notification, so the count is the list's size and the apps are its distinct values.
 */
fun countedPackages(records: List<NotificationRecord>, ownPackage: String): List<String> =
    records
        .filter { !it.ongoing && !it.groupSummary && it.packageName != ownPackage }
        .map { it.packageName }

/** What Android gives for a Wi-Fi name it will not reveal (WifiManager.UNKNOWN_SSID, API 31). */
const val UNKNOWN_SSID = "<unknown ssid>"

/**
 * A Wi-Fi name as the owner reads it. Android hands the name back inside double quotes, and as
 * "<unknown ssid>" without the location permission or while location is off. Null for the
 * second and for an empty name.
 */
fun cleanSsid(raw: String?): String? {
    if (raw == null || raw == UNKNOWN_SSID) return null
    val name = if (raw.length >= 2 && raw.startsWith("\"") && raw.endsWith("\"")) raw.substring(1, raw.length - 1) else raw
    return name.ifEmpty { null }
}

/** A link speed in Mbps rounded to the nearest 10, or null when Android reports none (below 1). The speed drifts, so a round figure changes less often. */
fun roundedSpeed(mbps: Int): Int? = if (mbps < 1) null else (mbps + 5) / 10 * 10

/**
 * The number of lines in the Inbox list, or null when mux.local.yaml names no Inbox list
 * ([items] is null), so the indicator says the figure is not reported. A heading, which has
 * no id, is not a line.
 */
fun inboxCount(items: List<MuxItem>?): Int? = items?.count { it.id != null }

/**
 * When something last happened, in a few words from text.yaml: the time today, then (with
 * [weekdays]) the weekday within the last week, and otherwise the day and month. The sync
 * indicator and the last notebook use it. English names whatever the tablet's language is.
 */
fun whenWords(at: LocalDateTime, today: LocalDate, text: TextCatalogue, weekdays: Boolean): String {
    val days = today.toEpochDay() - at.toLocalDate().toEpochDay()
    return when {
        days <= 0L -> text.get("header", "sync_at_time", mapOf("time" to "%02d:%02d".format(at.hour, at.minute)))
        weekdays && days < 7L -> at.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
        else -> text.get(
            "header",
            "sync_at_day",
            mapOf("day" to "${at.dayOfMonth}", "month" to at.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)),
        )
    }
}

/** The two lines of the battery indicator, and whether the header draws its icon beside them. */
data class BatteryLines(val first: String, val second: String, val icon: Boolean)

/**
 * The battery's lines as config.yaml asks: [form] is status.battery_form (icon_and_percent,
 * percent or words) and [second] is header.battery_second (charge_mah, current_ma or none).
 * The same words and rules as the header's battery item, which step D will hand over to this.
 */
fun batteryLines(text: TextCatalogue, form: String, second: String, percent: Int, chargeMah: Int?, currentMa: Int?): BatteryLines {
    val secondLine = when (second) {
        "charge_mah" -> chargeMah?.let { text.get("header", "battery_charge", mapOf("mah" to thousands(it))) }
        "current_ma" -> currentMa?.let { text.get("header", "battery_current", mapOf("ma" to thousands(it))) }
        else -> null
    } ?: ""
    val values = mapOf("percent" to "$percent")
    return when (form) {
        "words" -> BatteryLines(text.get("header", "battery_words", values), secondLine, icon = false)
        "percent" -> BatteryLines(text.get("header", "battery", values), secondLine, icon = false)
        else -> BatteryLines(text.get("header", "battery", values), secondLine, icon = true)
    }
}

/** A whole number with a comma between thousands, as the header writes 3,030 mAh. */
fun thousands(value: Int): String = "%,d".format(Locale.ENGLISH, value)

/** The screen timeout in words: seconds under a minute, otherwise hours and minutes, all from text.yaml's duration strings. */
fun timeoutWords(milliseconds: Int, text: TextCatalogue): String {
    val seconds = milliseconds / 1000
    return if (seconds < 60) {
        text.get("indicators", "duration_seconds", mapOf("s" to "$seconds"))
    } else {
        durationWords((seconds / 60).toLong(), text.template("indicators", "duration"), text.template("indicators", "duration_minutes"))
    }
}
