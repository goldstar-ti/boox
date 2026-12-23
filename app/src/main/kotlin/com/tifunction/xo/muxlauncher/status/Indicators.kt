package com.tifunction.xo.muxlauncher.status

/**
 * The indicators: small readings of the tablet (23 Dec 2026). This file is the catalogue and has
 * no Compose in it, so a plain unit test can check it. The readers that find each value are in
 * ui/status/, the words are in text.yaml under indicators, and the settings are in config.yaml
 * under launcher.indicators.
 */

/** The groups the picker lists indicators under. [key] is the key in text.yaml's indicator_groups. */
enum class IndicatorGroup(val key: String) {
    TIME("time"),
    MUX("mux"),
    POWER("power"),
    NETWORK("network"),
    BLUETOOTH("bluetooth"),
    SOUND("sound"),
    SCREEN("screen"),
    DEVICE("device"),
    NOTIFICATIONS("notifications"),
}

/** How the header draws an indicator: as an icon alone, or as a bold line over a plain line. */
enum class IndicatorForm { ICON, LINES }

/**
 * One indicator. [icon] is a key of ChromeIcons. [permission] is what the owner must grant
 * first: an android.Manifest.permission value, or [NOTIFICATION_ACCESS] for the special access
 * that is granted on its own settings screen. Null means none.
 */
data class IndicatorSpec(
    val key: String,
    val group: IndicatorGroup,
    val icon: String,
    val permission: String? = null,
    val headerForm: IndicatorForm = IndicatorForm.LINES,
)

/** The permission that is not a runtime permission: Notification access, set in Android's settings. */
const val NOTIFICATION_ACCESS = "notification_access"

// The values of Manifest.permission.ACCESS_FINE_LOCATION and BLUETOOTH_CONNECT, written out so
// this file needs no Android classes and can run in a plain unit test.
private const val FINE_LOCATION = "android.permission.ACCESS_FINE_LOCATION"
private const val BLUETOOTH_CONNECT = "android.permission.BLUETOOTH_CONNECT"

object Indicators {
    private fun spec(
        key: String,
        group: IndicatorGroup,
        icon: String,
        permission: String? = null,
        form: IndicatorForm = IndicatorForm.LINES,
    ) = IndicatorSpec(key, group, icon, permission, form)

    /** Every indicator, in the order the picker lists them. */
    val all: List<IndicatorSpec> = listOf(
        spec("clock", IndicatorGroup.TIME, "clock"),
        spec("date", IndicatorGroup.TIME, "calendar"),
        spec("next", IndicatorGroup.TIME, "today"),
        spec("alarm", IndicatorGroup.TIME, "alarm"),

        spec("tasks", IndicatorGroup.MUX, "tasks"),
        spec("sync", IndicatorGroup.MUX, "clean"),
        spec("inbox", IndicatorGroup.MUX, "inbox"),
        spec("notebook", IndicatorGroup.MUX, "diary"),

        spec("battery", IndicatorGroup.POWER, "battery"),
        spec("charging", IndicatorGroup.POWER, "charging"),
        spec("battery_charge", IndicatorGroup.POWER, "battery"),
        spec("battery_current", IndicatorGroup.POWER, "current"),
        spec("battery_temp", IndicatorGroup.POWER, "temperature"),
        spec("battery_voltage", IndicatorGroup.POWER, "voltage"),
        spec("battery_health", IndicatorGroup.POWER, "health"),
        spec("battery_cycles", IndicatorGroup.POWER, "cycles"),
        spec("battery_saver", IndicatorGroup.POWER, "saver"),

        spec("wifi", IndicatorGroup.NETWORK, "wifi", form = IndicatorForm.ICON),
        spec("wifi_signal", IndicatorGroup.NETWORK, "wifi"),
        spec("wifi_speed", IndicatorGroup.NETWORK, "speed"),
        spec("internet", IndicatorGroup.NETWORK, "globe"),
        spec("vpn", IndicatorGroup.NETWORK, "vpn"),
        spec("metered", IndicatorGroup.NETWORK, "metered"),
        spec("data_saver", IndicatorGroup.NETWORK, "datasaver"),
        spec("airplane", IndicatorGroup.NETWORK, "airplane"),
        spec("ip_address", IndicatorGroup.NETWORK, "network"),
        spec("wifi_name", IndicatorGroup.NETWORK, "wifi", permission = FINE_LOCATION),

        spec("bluetooth", IndicatorGroup.BLUETOOTH, "bluetooth", form = IndicatorForm.ICON),
        spec("bluetooth_devices", IndicatorGroup.BLUETOOTH, "btconnected", permission = BLUETOOTH_CONNECT),

        spec("dnd", IndicatorGroup.SOUND, "dnd"),
        spec("ringer", IndicatorGroup.SOUND, "ringer"),
        spec("volume", IndicatorGroup.SOUND, "volume"),
        spec("headphones", IndicatorGroup.SOUND, "headphones"),

        spec("light", IndicatorGroup.SCREEN, "light"),
        spec("refresh", IndicatorGroup.SCREEN, "regal"),
        spec("rotation_lock", IndicatorGroup.SCREEN, "rotationlock"),
        spec("screen_timeout", IndicatorGroup.SCREEN, "timeout"),

        spec("storage", IndicatorGroup.DEVICE, "storage"),
        spec("memory", IndicatorGroup.DEVICE, "memory"),
        spec("uptime", IndicatorGroup.DEVICE, "uptime"),
        spec("location", IndicatorGroup.DEVICE, "location"),
        spec("keyboard", IndicatorGroup.DEVICE, "keyboard"),
        spec("usb_debugging", IndicatorGroup.DEVICE, "debug"),
        spec("wireless_debugging", IndicatorGroup.DEVICE, "debug"),
        spec("system", IndicatorGroup.DEVICE, "system"),

        spec("notifications", IndicatorGroup.NOTIFICATIONS, "bell", permission = NOTIFICATION_ACCESS),
    )

    private val byKey: Map<String, IndicatorSpec> = all.associateBy { it.key }

    val keys: Set<String> = byKey.keys

    fun spec(key: String): IndicatorSpec? = byKey[key]
}

/**
 * The Wi-Fi icon for a signal level from 0 to 4 (see signalLevel): none, one bar, two bars,
 * then the full icon for 3 and 4, which the set has no separate drawing for. The off and
 * switched-off variants used elsewhere are wifioff (Wi-Fi off), bluetoothoff, ringeroff,
 * vibrate, volumeoff and locationoff.
 */
fun wifiSignalIcon(level: Int): String = when {
    level <= 0 -> "wifinone"
    level == 1 -> "wifi1"
    level == 2 -> "wifi2"
    else -> "wifi"
}
