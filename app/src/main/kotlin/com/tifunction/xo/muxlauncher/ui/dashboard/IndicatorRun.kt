package com.tifunction.xo.muxlauncher.ui.dashboard

import com.tifunction.xo.muxlauncher.settings.DashboardIndicatorsConfig
import com.tifunction.xo.muxlauncher.status.IndicatorForm
import com.tifunction.xo.muxlauncher.status.Indicators
import com.tifunction.xo.muxlauncher.ui.home.packHeaderRun

// The Indicators widget's run: which items fit and where each stands. Plain functions with no
// Compose in them, so the unit tests can check them without a device.

/**
 * The form one item is drawn in. The widget's form "header" draws each item as the header does:
 * an icon for Wi-Fi and Bluetooth, two lines for the rest. Any other form applies to every item.
 */
fun itemForm(key: String, form: String): String =
    if (form != "header") form else if (Indicators.spec(key)?.headerForm == IndicatorForm.ICON) "icon" else "lines"

/**
 * The cells one item takes along the run: wide when the run goes across, tall when it goes down.
 * [headerWidths] is config.yaml header.widths. An item drawn as an icon takes the icon's cells;
 * one drawn with words takes its header width, but at least the words' cells, since an icon
 * item's header width is too narrow for words.
 */
fun itemCells(key: String, form: String, down: Boolean, headerWidths: Map<String, Int>, sizes: DashboardIndicatorsConfig): Int {
    val icon = itemForm(key, form) == "icon"
    return when {
        down -> if (icon) sizes.iconRows else sizes.wordsRows
        icon -> sizes.iconCells
        else -> maxOf(headerWidths[key] ?: sizes.wordsCells, sizes.wordsCells)
    }
}

/**
 * Where each item of a run stands, in cells from the run's start, for [available] cells.
 * Items that do not fit are left out from the start of [keys], by the rule of the header's run
 * (packHeaderRun, which keeps the date and the clock). The items left stand as a block at the
 * start, the middle or the end ([align]: start, centre or end), one after another.
 *
 * @param sizes the cells of each key along the run
 */
fun indicatorRun(keys: List<String>, sizes: Map<String, Int>, available: Int, align: String): List<Pair<String, Int>> {
    // packHeaderRun packs to the right from column 1; its columns are the run's cells plus one.
    val kept = packHeaderRun(keys, sizes, lastColumn = available, firstColumn = 1)
    val used = kept.sumOf { sizes.getValue(it.first) }
    val free = (available - used).coerceAtLeast(0)
    val shift = when (align) {
        "end" -> free
        "centre" -> free / 2
        else -> 0
    }
    var at = shift
    return kept.map { (key, _) ->
        val start = at
        at += sizes.getValue(key)
        key to start
    }
}
