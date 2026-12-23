package com.tifunction.xo.muxlauncher.status

import com.tifunction.xo.muxlauncher.settings.fillPlaceholders
import java.util.Locale

// Plain functions that turn a reading into the words and numbers the indicators' templates in
// text.yaml (indicators section) ask for. They take the template as an argument and fill it
// with the same helper as the rest of the app's text, fillPlaceholders, so they need no
// Android classes and are unit tested. Numbers use Locale.ENGLISH so a comma never stands for a point.

/**
 * Wi-Fi signal from the signal strength in dBm to a level from 0 to 4. [thresholds] are the dBm
 * at which levels 1, 2, 3 and 4 begin, in rising order (config.yaml indicators.signal_dbm).
 * Android's own WifiManager.calculateSignalLevel gives the same five levels from a formula; fixed
 * numbers are used here so they can be set in config.yaml and tested without Android. A level
 * changes far less often than the figure, so the panel redraws less.
 */
fun signalLevel(rssiDbm: Int, thresholds: List<Int>): Int = thresholds.count { rssiDbm >= it }

/**
 * Hours and minutes in words, for the charge time left and for uptime. [template] reads
 * "{h} h {m} min". With [underHour] given, a time under an hour uses that one, "{m} min".
 */
fun durationWords(minutes: Long, template: String, underHour: String? = null): String {
    val h = minutes / 60
    val m = minutes % 60
    val chosen = if (h == 0L && underHour != null) underHour else template
    return fillPlaceholders(chosen, mapOf("h" to "$h", "m" to "$m"))
}

/** Battery temperature in degrees Celsius to one decimal. BatteryManager.EXTRA_TEMPERATURE is in tenths of a degree. */
fun temperatureWords(tenthsC: Int): String = String.format(Locale.ENGLISH, "%.1f", tenthsC / 10.0)

/** Battery voltage in volts to two decimals. BatteryManager.EXTRA_VOLTAGE is in millivolts. */
fun voltageWords(millivolts: Int): String = String.format(Locale.ENGLISH, "%.2f", millivolts / 1000.0)

/** A size in gigabytes to one decimal, a gigabyte being 1,000,000,000 bytes as the storage item counts it. */
fun gigabyteWords(bytes: Long): String = String.format(Locale.ENGLISH, "%.1f", bytes / 1_000_000_000.0)

/** The values {free} and {total} of the memory indicator's templates, in gigabytes to one decimal. */
fun memoryWords(availBytes: Long, totalBytes: Long): Map<String, String> =
    mapOf("free" to gigabyteWords(availBytes), "total" to gigabyteWords(totalBytes))

/** Fills a template from text.yaml with [values]; the same helper the rest of the text uses. */
fun fill(template: String, values: Map<String, String>): String =
    fillPlaceholders(template, values)
