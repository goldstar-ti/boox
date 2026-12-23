package com.tifunction.xo.muxlauncher.ui.status

import android.app.NotificationManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import androidx.compose.runtime.Composable
import com.tifunction.xo.muxlauncher.calendar.CalendarLoad
import com.tifunction.xo.muxlauncher.calendar.rememberEvents
import com.tifunction.xo.muxlauncher.mux.LocalMux
import com.tifunction.xo.muxlauncher.mux.MuxStatus
import com.tifunction.xo.muxlauncher.notes.recentFirst
import com.tifunction.xo.muxlauncher.status.Indicators
import com.tifunction.xo.muxlauncher.status.batteryLines
import com.tifunction.xo.muxlauncher.status.durationWords
import com.tifunction.xo.muxlauncher.status.inboxCount
import com.tifunction.xo.muxlauncher.status.memoryWords
import com.tifunction.xo.muxlauncher.status.temperatureWords
import com.tifunction.xo.muxlauncher.status.thousands
import com.tifunction.xo.muxlauncher.status.timeoutWords
import com.tifunction.xo.muxlauncher.status.voltageWords
import com.tifunction.xo.muxlauncher.status.whenWords
import com.tifunction.xo.muxlauncher.status.wifiSignalIcon
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.home.NotebookLoad
import com.tifunction.xo.muxlauncher.ui.home.clockValues
import com.tifunction.xo.muxlauncher.ui.home.dateValues
import com.tifunction.xo.muxlauncher.ui.home.hhmm
import com.tifunction.xo.muxlauncher.ui.home.nextUp
import com.tifunction.xo.muxlauncher.ui.home.rememberNotebooks
import com.tifunction.xo.muxlauncher.ui.home.shortName
import com.tifunction.xo.muxlauncher.ui.home.taskCounts
import com.tifunction.xo.muxlauncher.ui.dashboard.rememberKeyRunner
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * What a tap on an indicator does. [column] and [row] are where a rail menu opens (the top
 * left of the indicator, in cells), for the indicators that open one (Light, Refresh). The
 * caller knows where it drew the indicator, and indicatorView cannot, so it takes the position
 * when the tap happens and not when the view is made: that keeps the view free of any layout.
 */
typealias IndicatorTap = (column: Int, row: Int) -> Unit

/**
 * One indicator ready to draw: its words and icon, whether it is on, and its tap. The caller
 * draws it (the header as two lines or an icon, a widget as a tile) and picks the colours:
 * an indicator that is [on] is drawn in ink, one that is off in the grey swatch.
 *
 * [needsPermission] is true while the permission its spec names is not granted. Then [line1]
 * is the indicator's name, [line2] and [short] say "Tap to allow", and [tap] asks for it.
 */
data class IndicatorView(
    val key: String,
    val icon: String,
    val line1: String,
    val line2: String,
    val short: String,
    val description: String,
    val on: Boolean,
    val needsPermission: Boolean,
    val tap: IndicatorTap?,
)

/**
 * What one key's reader found. [values] fills the {placeholders} of the key's templates in
 * text.yaml (every one of the five templates must find its values here). A line the template
 * cannot say, such as the lines for "nothing today", is given in [line1], [line2], [short] or
 * [description] and used in place of the template. [unavailable] is for a figure the tablet does
 * not report. [askAgain] makes the tap ask for a permission already granted, for the Wi-Fi name
 * that stays hidden while Location is off.
 */
private class Reading(
    val values: Map<String, String> = emptyMap(),
    val on: Boolean = true,
    val icon: String? = null,
    val unavailable: Boolean = false,
    val askAgain: Boolean = false,
    val line1: String? = null,
    val line2: String? = null,
    val short: String? = null,
    val description: String? = null,
)

/**
 * The reading of the indicator [key], ready to draw. Only the readers [key] needs are called,
 * so a widget that shows three indicators registers three readers and no more.
 */
@Composable
fun indicatorView(key: String): IndicatorView {
    val env = LocalLauncher.current
    val text = env.settings.text
    val spec = Indicators.spec(key) ?: error("There is no indicator called $key")
    val name = text.get("indicators", "${key}_name")
    val tapToAllow = text.get("indicators", "tap_to_allow")

    val permission = spec.permission
    val granted = permission == null || rememberGranted(permission)
    // A launcher for the permission dialog is made only for the three indicators that need one.
    val ask = if (permission != null) rememberAskFor(permission) else null
    val run = rememberKeyRunner()

    if (!granted) {
        return IndicatorView(
            key = key,
            icon = spec.icon,
            line1 = name,
            line2 = tapToAllow,
            short = tapToAllow,
            description = "$name $tapToAllow",
            on = false,
            needsPermission = true,
            tap = { _, _ -> ask?.invoke() },
        )
    }

    val reading = readingFor(key)
    val unavailable = text.get("indicators", "unavailable")
    val target = env.settings.launcher.indicators.taps[key]
    val tap: IndicatorTap? = when {
        reading.askAgain && ask != null -> { _, _ -> ask() }
        target != null -> { column, row -> run(target, column, row) }
        else -> null
    }
    fun words(part: String) = text.get("indicators", "${key}_$part", reading.values)
    return if (reading.unavailable) {
        IndicatorView(key, reading.icon ?: spec.icon, unavailable, name, unavailable, "$name $unavailable", reading.on, false, tap)
    } else {
        IndicatorView(
            key = key,
            icon = reading.icon ?: spec.icon,
            line1 = reading.line1 ?: words("line1"),
            line2 = reading.line2 ?: words("line2"),
            short = reading.short ?: words("short"),
            description = reading.description ?: words("description"),
            on = reading.on,
            needsPermission = false,
            tap = tap,
        )
    }
}

// One reader for each key. A branch calls only the readers its key needs.
@Composable
private fun readingFor(key: String): Reading {
    val env = LocalLauncher.current
    val text = env.settings.text
    val launcher = env.settings.launcher
    fun word(name: String) = text.get("indicators", "word_$name")
    fun onOff(on: Boolean) = word(if (on) "on" else "off")
    val unavailable = Reading(unavailable = true)

    return when (key) {
        // Time
        "clock" -> {
            val now = rememberClockTime(launcher.status.clockUpdate)
            Reading(clockValues(now, launcher.status.clock24h) + ("weekday" to now.dayOfWeek.shortName()))
        }
        "date" -> Reading(dateValues(rememberNow().value))
        "next" -> {
            val now = rememberNow().value
            val today = now.toLocalDate()
            val calendar = rememberEvents(today, today)
            val events = (calendar as? CalendarLoad.Read)?.events.orEmpty()
            val next = nextUp(events, LocalMux.current.day?.takeIf { it.date == today }?.entries.orEmpty(), now)
            if (next == null) {
                val first = text.get("indicators", "next_none")
                val second = text.get("indicators", "next_none_line")
                Reading(on = false, line1 = first, line2 = second, short = first, description = "$first $second")
            } else {
                Reading(mapOf("time" to hhmm(next.start), "title" to next.title))
            }
        }
        "alarm" -> {
            val at = rememberNextAlarm()
            if (at == null) {
                val none = text.get("indicators", "alarm_none")
                Reading(on = false, line1 = none, line2 = "", short = none, description = none)
            } else {
                val time = LocalDateTime.ofInstant(Instant.ofEpochMilli(at), ZoneId.systemDefault())
                Reading(mapOf("time" to hhmm(time), "weekday" to time.dayOfWeek.shortName()))
            }
        }

        // μx and notes
        "tasks" -> {
            val mux = LocalMux.current
            val today = rememberNow().value.toLocalDate()
            val day = mux.day?.takeIf { it.date == today }
            val counts = if (day != null) taskCounts(day.entries) else taskCounts(mux.list("picked").orEmpty(), mux.list("due_today").orEmpty())
            Reading(mapOf("open" to "${counts.open}", "done" to "${counts.done}"))
        }
        "sync" -> {
            val mux = LocalMux.current
            val today = rememberNow().value.toLocalDate()
            val state = when (mux.status) {
                MuxStatus.Synced -> word("synced")
                MuxStatus.SignedOut -> word("signed_out")
                else -> word("saved")
            }
            val at = mux.syncedAt
            Reading(
                mapOf("state" to state, "when" to if (at == null) word("never") else whenWords(at, today, text, weekdays = false)),
                on = mux.status == MuxStatus.Synced,
            )
        }
        "inbox" -> {
            // The Inbox list, when mux.local.yaml names one under lists as "inbox".
            val count = inboxCount(LocalMux.current.list("inbox"))
            if (count == null) unavailable else Reading(mapOf("count" to "$count"), on = count > 0)
        }
        "notebook" -> {
            val last = (rememberNotebooks() as? NotebookLoad.Read)?.rows?.let { recentFirst(it).firstOrNull() }
            if (last == null) {
                val none = text.get("header", "notebook_none")
                Reading(on = false, line1 = none, line2 = "", short = none, description = none)
            } else {
                val zone = ZoneId.systemDefault()
                Reading(
                    mapOf(
                        "title" to last.title,
                        "pages" to "${last.pageCount}",
                        "when" to whenWords(last.updated(zone), LocalDate.now(zone), text, weekdays = true),
                    ),
                )
            }
        }

        // Power
        "battery" -> {
            val power = rememberPower() ?: return unavailable
            val lines = batteryLines(text, launcher.status.batteryForm, launcher.header.batterySecond, power.percent, power.chargeMah, power.currentMa)
            Reading(mapOf("percent" to "${power.percent}"), line1 = lines.first, line2 = lines.second, short = lines.first)
        }
        "charging" -> {
            val power = rememberPower() ?: return unavailable
            val source = chargerWord(power.plugged, ::word)
            val charging = power.plugged != 0
            val minutes = power.minutesToFull
            when {
                !charging -> Reading(on = false, line1 = source, line2 = text.get("indicators", "charging_name"), short = source, description = source)
                minutes == null -> Reading(
                    on = true,
                    line1 = source,
                    line2 = text.get("indicators", "unavailable"),
                    short = source,
                    description = "${text.get("indicators", "charging_name")} $source",
                )
                else -> Reading(
                    mapOf(
                        "source" to source,
                        "time" to durationWords(minutes, text.template("indicators", "duration"), text.template("indicators", "duration_minutes")),
                    ),
                )
            }
        }
        "battery_charge" -> rememberPower()?.chargeMah?.let { Reading(mapOf("mah" to thousands(it))) } ?: unavailable
        "battery_current" -> rememberPower()?.currentMa?.let { Reading(mapOf("ma" to thousands(it))) } ?: unavailable
        "battery_temp" -> {
            val power = rememberPower()
            if (power == null || power.temperatureTenths == Int.MIN_VALUE) unavailable else Reading(mapOf("degrees" to temperatureWords(power.temperatureTenths)))
        }
        "battery_voltage" -> {
            val power = rememberPower()
            if (power == null || power.voltageMv <= 0) unavailable else Reading(mapOf("volts" to voltageWords(power.voltageMv)))
        }
        "battery_health" -> rememberPower()?.let { Reading(mapOf("health" to healthWord(it.health, ::word))) } ?: unavailable
        "battery_cycles" -> rememberPower()?.cycles?.let { Reading(mapOf("count" to "$it")) } ?: unavailable
        "battery_saver" -> {
            val on = rememberBatterySaver()
            Reading(mapOf("state" to onOff(on)), on = on)
        }

        // Network
        "wifi" -> {
            val wifi = rememberWifiDetail(launcher.indicators.signalDbm)
            Reading(
                mapOf("state" to onOff(wifi.on), "connection" to word(if (wifi.connected) "connected" else "not_connected")),
                on = wifi.on,
                icon = when {
                    !wifi.on -> "wifioff"
                    !wifi.connected -> "wifinone"
                    else -> wifiSignalIcon(wifi.signalLevel)
                },
            )
        }
        "wifi_signal" -> {
            val wifi = rememberWifiDetail(launcher.indicators.signalDbm)
            Reading(mapOf("level" to "${wifi.signalLevel}"), on = wifi.connected, icon = wifiSignalIcon(wifi.signalLevel))
        }
        "wifi_speed" -> rememberWifiDetail(launcher.indicators.signalDbm).speedMbps?.let { Reading(mapOf("mbps" to "$it")) } ?: unavailable
        "internet" -> {
            val online = rememberDefaultNetwork().validated
            Reading(mapOf("state" to word(if (online) "online" else "offline")), on = online)
        }
        "vpn" -> {
            val on = rememberDefaultNetwork().vpn
            Reading(mapOf("state" to onOff(on)), on = on)
        }
        "metered" -> {
            val metered = rememberDefaultNetwork().metered
            Reading(mapOf("state" to word(if (metered) "metered" else "unmetered")), on = metered)
        }
        "data_saver" -> {
            val on = rememberDataSaver()
            Reading(mapOf("state" to onOff(on)), on = on)
        }
        "airplane" -> {
            val on = rememberAirplane()
            Reading(mapOf("state" to onOff(on)), on = on)
        }
        "ip_address" -> rememberDefaultNetwork().ipAddress?.let { Reading(mapOf("address" to it)) } ?: unavailable
        "wifi_name" -> {
            val ssid = rememberWifiDetail(launcher.indicators.signalDbm).ssid
            // Permission held but no name: Location is off (or Wi-Fi is not connected). A tap
            // opens the Location settings, where the owner can turn it on.
            if (ssid == null) Reading(unavailable = true, askAgain = true, on = false) else Reading(mapOf("name" to ssid))
        }

        // Bluetooth
        "bluetooth" -> {
            val on = rememberBluetoothOn() ?: return unavailable
            // The count needs a permission this indicator does not ask for, so without it the second line is left blank.
            val peers = rememberBluetoothPeers()
            val state = onOff(on)
            Reading(
                mapOf("state" to state, "count" to "${peers?.size ?: 0}"),
                on = on,
                icon = if (on) null else "bluetoothoff",
                line2 = if (peers == null) "" else null,
                description = if (peers == null) text.get("indicators", "bluetooth_line1", mapOf("state" to state)) else null,
            )
        }
        "bluetooth_devices" -> {
            val peers = rememberBluetoothPeers() ?: return unavailable
            Reading(mapOf("count" to "${peers.size}", "names" to peers.joinToString(", ")), on = peers.isNotEmpty())
        }

        // Sound
        "dnd" -> {
            val filter = rememberInterruptionFilter()
            Reading(mapOf("filter" to filterWord(filter, ::word)), on = filter != NotificationManager.INTERRUPTION_FILTER_ALL)
        }
        "ringer" -> {
            val mode = rememberRingerMode()
            val normal = mode == AudioManager.RINGER_MODE_NORMAL
            Reading(
                mapOf("mode" to word(
                    when (mode) {
                        AudioManager.RINGER_MODE_VIBRATE -> "ringer_vibrate"
                        AudioManager.RINGER_MODE_SILENT -> "ringer_silent"
                        else -> "ringer_normal"
                    },
                )),
                on = normal,
                icon = when (mode) {
                    AudioManager.RINGER_MODE_VIBRATE -> "vibrate"
                    AudioManager.RINGER_MODE_SILENT -> "ringeroff"
                    else -> "ringer"
                },
            )
        }
        "volume" -> {
            val percent = rememberVolumePercent()
            Reading(mapOf("percent" to "$percent"), on = percent > 0, icon = if (percent > 0) null else "volumeoff")
        }
        "headphones" -> {
            val on = rememberHeadphones()
            Reading(mapOf("state" to word(if (on) "connected" else "not_connected")), on = on)
        }

        // Screen
        "light" -> {
            val light = rememberLight() ?: return unavailable
            if (!light.on) {
                val off = word("off")
                Reading(on = false, line1 = off, line2 = text.get("indicators", "light_name"), short = off, description = "${text.get("indicators", "light_name")} $off")
            } else if (light.warmth == null) {
                // A light with no warmth: the second line says what it is instead.
                Reading(mapOf("brightness" to "${light.brightness}", "warmth" to ""), line2 = text.get("indicators", "light_name"), description = "${text.get("indicators", "light_name")} ${light.brightness}%")
            } else {
                Reading(mapOf("brightness" to "${light.brightness}", "warmth" to "${light.warmth}"))
            }
        }
        "refresh" -> {
            val mode = rememberRefreshMode()
            if (mode == null || mode !in text.keys("refresh_modes")) unavailable else Reading(mapOf("mode" to text.get("refresh_modes", mode)))
        }
        "rotation_lock" -> {
            val locked = rememberRotationLocked()
            Reading(mapOf("state" to word(if (locked) "locked" else "auto")), on = locked)
        }
        "screen_timeout" -> {
            val ms = rememberScreenTimeoutMs()
            if (ms <= 0) unavailable else Reading(mapOf("time" to timeoutWords(ms, text)))
        }

        // Device
        "storage" -> {
            val storage = rememberStorage()
            Reading(mapOf("free" to "${storage.freeGb}", "total" to "${storage.totalGb}"))
        }
        "memory" -> {
            val memory = rememberMemory()
            Reading(memoryWords(memory.availBytes, memory.totalBytes))
        }
        "uptime" -> {
            val minutes = rememberUptimeMinutes()
            Reading(mapOf("duration" to durationWords(minutes, text.template("indicators", "duration"), text.template("indicators", "duration_minutes"))))
        }
        "location" -> {
            val on = rememberLocationOn()
            Reading(mapOf("state" to onOff(on)), on = on, icon = if (on) null else "locationoff")
        }
        "keyboard" -> {
            val names = rememberKeyboards()
            Reading(mapOf("name" to if (names.isEmpty()) word("not_connected") else names.joinToString(", ")), on = names.isNotEmpty())
        }
        "usb_debugging" -> {
            val on = rememberUsbDebugging()
            Reading(mapOf("state" to onOff(on)), on = on)
        }
        "wireless_debugging" -> {
            // The same global setting the shortcut of that name switches (config.yaml shortcuts).
            val on = rememberWirelessDebugging(launcher.shortcuts["wireless_debugging"]?.setting.orEmpty())
            Reading(mapOf("state" to onOff(on)), on = on)
        }
        "system" -> Reading(mapOf("version" to Build.VERSION.RELEASE, "build" to Build.DISPLAY))

        // Notifications
        "notifications" -> {
            val summary = rememberNotifications()
            if (!summary.connected) {
                unavailable
            } else {
                Reading(
                    mapOf("count" to "${summary.count}"),
                    on = summary.count > 0,
                    // The description adds the apps the notifications come from.
                    description = if (summary.apps.isEmpty()) null else text.get("indicators", "notifications_description", mapOf("count" to "${summary.count}")) + " " + summary.apps.joinToString(", "),
                )
            }
        }
        else -> error("There is no reader for the indicator $key")
    }
}

// BatteryManager's BATTERY_PLUGGED_AC, _USB, _WIRELESS and _DOCK as the words in text.yaml. A
// dock is a charger on the mains, so it takes the mains word.
private fun chargerWord(plugged: Int, word: (String) -> String): String = when (plugged) {
    0 -> word("source_none")
    BatteryManager.BATTERY_PLUGGED_USB -> word("source_usb")
    BatteryManager.BATTERY_PLUGGED_WIRELESS -> word("source_wireless")
    else -> word("source_ac")
}

private fun healthWord(health: Int, word: (String) -> String): String = word(
    when (health) {
        BatteryManager.BATTERY_HEALTH_GOOD -> "health_good"
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> "health_overheat"
        BatteryManager.BATTERY_HEALTH_DEAD -> "health_dead"
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "health_over_voltage"
        BatteryManager.BATTERY_HEALTH_COLD -> "health_cold"
        BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "health_failure"
        else -> "health_unknown"
    },
)

private fun filterWord(filter: Int, word: (String) -> String): String = word(
    when (filter) {
        NotificationManager.INTERRUPTION_FILTER_PRIORITY -> "filter_priority"
        NotificationManager.INTERRUPTION_FILTER_ALARMS -> "filter_alarms"
        NotificationManager.INTERRUPTION_FILTER_NONE -> "filter_none"
        else -> "filter_all"
    },
)
