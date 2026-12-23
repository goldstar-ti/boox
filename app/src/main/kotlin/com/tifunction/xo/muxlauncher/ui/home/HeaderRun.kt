package com.tifunction.xo.muxlauncher.ui.home

import com.tifunction.xo.muxlauncher.status.Indicators

/**
 * Works out where each item of the header run starts.
 *
 * The run is the date, the items and the clock, side by side. It is packed to the right, so
 * the last item ends on [lastColumn]. If the run would start before [firstColumn], items are
 * dropped from the left, one at a time, but never the date or the clock.
 *
 * This is a plain function with no Compose in it, so the unit tests can check it without a
 * device.
 *
 * @param keys item keys in the order they stand, such as date, wifi, battery, clock
 * @param widths width of each item in cells
 * @return each kept key with the column of its left edge, left to right
 */
fun packHeaderRun(
    keys: List<String>,
    widths: Map<String, Int>,
    lastColumn: Int,
    firstColumn: Int,
): List<Pair<String, Int>> {
    val kept = keys.toMutableList()
    fun widthOf(key: String) = widths[key] ?: error("header.widths in config.yaml has no width for $key")

    while (lastColumn - kept.sumOf { widthOf(it) } + 1 < firstColumn) {
        // The first item that may go: anything but the date and the clock.
        val drop = kept.firstOrNull { it != "date" && it != "clock" } ?: break
        kept.remove(drop)
    }

    var column = lastColumn - kept.sumOf { widthOf(it) } + 1
    return kept.map { key ->
        val start = column
        column += widthOf(key)
        key to start
    }
}

// Items that come from μx, left out when μx is off or not set up on this tablet.
private val MUX_ITEMS = setOf("tasks", "sync")

/**
 * The keys of the header run that can be drawn: those the indicator catalogue knows (so light
 * and refresh show, and a key nothing reads is dropped), without the μx items while [muxOn]
 * is false. status.show off hides the clock and the battery together, and each has its own switch.
 * Plain Kotlin, so the unit tests can check it.
 */
fun headerKeysFor(listed: List<String>, muxOn: Boolean, statusShow: Boolean, clockOn: Boolean, batteryOn: Boolean): List<String> =
    listed.filter { key ->
        (key == "clock" || Indicators.spec(key) != null) &&
            !(key in MUX_ITEMS && !muxOn) &&
            !(key == "clock" && !(statusShow && clockOn)) &&
            !(key == "battery" && !(statusShow && batteryOn))
    }
