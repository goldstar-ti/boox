package com.tifunction.xo.muxlauncher.settings

import com.tifunction.xo.muxlauncher.status.Indicators

/** A header item that is not an indicator: the timer has its own reading and is kept as it was. */
private val headerOnlyItems = setOf("timer")

/**
 * Checks the indicators' settings as the files load, the same way checkRail does: a key that is
 * not in the catalogue, an item without a width, a tap that runs nothing, or an indicator without
 * words stops the app at once with the key in the message, not when the owner first sees it.
 */
fun checkIndicators(settings: Settings) {
    val launcher = settings.launcher
    val text = settings.text
    val keys = Indicators.keys
    fun known(at: String, key: String, extra: Set<String> = emptySet()) =
        require(key in keys || key in extra) { "$at: \"$key\" is not an indicator" }

    for ((name, items) in listOf("items_portrait" to launcher.header.itemsPortrait, "items_landscape" to launcher.header.itemsLandscape)) {
        for (key in items) {
            known("launcher.header.$name", key, headerOnlyItems)
            require(key in launcher.header.widths) { "launcher.header.widths has no width for $key, which is in $name" }
        }
    }
    // Every indicator can be put in the header, so every one needs a width.
    for (key in keys) require(key in launcher.header.widths) { "launcher.header.widths has no width for the indicator $key" }
    for (key in launcher.header.widths.keys) known("launcher.header.widths", key, headerOnlyItems)

    for ((key, target) in launcher.indicators.taps) {
        known("launcher.indicators.taps", key)
        require(target in launcher.rail.menus || target in launcher.shortcuts) {
            "launcher.indicators.taps.$key: \"$target\" is neither a menu nor a shortcut"
        }
    }
    val start = launcher.dashboard.indicators.start
    require(start.isNotEmpty()) { "launcher.dashboard.indicators.start is empty" }
    for (key in start) known("launcher.dashboard.indicators.start", key)

    val dbm = launcher.indicators.signalDbm
    require(dbm.size == 4 && dbm.zipWithNext().all { (a, b) -> a < b }) {
        "launcher.indicators.signal_dbm: give four numbers in rising order, the dBm at which levels 1 to 4 begin"
    }

    for (spec in Indicators.all) {
        for (part in listOf("name", "line1", "description")) {
            require("${spec.key}_$part" in text.keys("indicators")) { "text.yaml indicators has no ${spec.key}_$part" }
        }
        require(spec.group.key in text.keys("indicator_groups")) { "text.yaml indicator_groups has no ${spec.group.key}" }
    }
    for (part in listOf("unavailable", "tap_to_allow", "duration", "duration_minutes")) {
        require(part in text.keys("indicators")) { "text.yaml indicators has no $part" }
    }
}
