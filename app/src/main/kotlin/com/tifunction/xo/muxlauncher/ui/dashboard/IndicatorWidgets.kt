package com.tifunction.xo.muxlauncher.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.tifunction.xo.muxlauncher.status.Indicators
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.home.HeaderBlock
import com.tifunction.xo.muxlauncher.ui.icons.ChromeIcon
import com.tifunction.xo.muxlauncher.ui.status.indicatorView
import com.tifunction.xo.muxlauncher.ui.widgets.ViewTitle
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp
import com.tifunction.xo.muxlauncher.ui.widgets.tap

// The three widgets that show the indicators (23 Dec 2026): one indicator, a run of them, and
// the header itself. What each indicator says comes from indicatorView, the same reading the
// header's items use, so a widget and the header never disagree.

// An icon is this share of the tile's shorter side; the words are this share of its height.
private const val ICON_SHARE = 0.5
private const val TEXT_SHARE = 0.27

// A 16 dp line for 13 dp text, as the header's items are set.
private const val LINE = 16.0 / 13.0

/**
 * One indicator. Options: Item (any indicator), Form (icon; icon and words; two lines, which
 * starts as the header draws that indicator) and Align. A tap runs what config.yaml
 * launcher.indicators.taps names for it; a rail menu opens under the widget.
 */
@Composable
fun IndicatorWidget(spot: WidgetSpot) {
    val settings = LocalLauncher.current.settings
    val p = spot.placement
    val item = optionValue(settings, p, "item")
    if (Indicators.spec(item) == null) {
        UnknownIndicator(spot, item)
        return
    }
    IndicatorTile(
        key = item,
        form = optionValue(settings, p, "form"),
        align = optionValue(settings, p, "align"),
        width = spot.width,
        height = spot.height,
        tapColumn = spot.screenColumn,
        tapRow = spot.screenRow + spot.height,
        modifier = spot.modifier,
    )
}

/**
 * A run of indicators, across or down. Their keys are the widget's own list (set on its
 * panel), or config.yaml dashboard.indicators.start while it has none. An item that does not
 * fit is left out from the start of the list, as the header drops its items; see indicatorRun.
 * Across, Align puts the run at the start, middle or end of the widget; down, it sets which
 * side the words stand on.
 */
@Composable
fun IndicatorsWidget(spot: WidgetSpot) {
    val settings = LocalLauncher.current.settings
    val config = settings.launcher
    val p = spot.placement
    val form = optionValue(settings, p, "form")
    val down = optionValue(settings, p, "run") == "down"
    val align = optionValue(settings, p, "align")
    // A key the catalogue does not know (from a newer launcher's file) is left out.
    val keys = p.items.ifEmpty { config.dashboard.indicators.start }.filter { it in Indicators.keys }
    val sizes = keys.associateWith { itemCells(it, form, down, config.header.widths, config.dashboard.indicators) }

    // The padding is already in the modifier, so the run fits in what is left of the widget's cells.
    val padding = spot.look.paddingCells
    val along = ((if (down) spot.height else spot.width) - 2 * padding).toInt().coerceAtLeast(1)
    val across = ((if (down) spot.width else spot.height) - 2 * padding).toInt().coerceAtLeast(1)
    val run = indicatorRun(keys, sizes, along, if (down) "start" else align)
    if (run.isEmpty()) return
    val first = run.first().second

    if (down) {
        Column(spot.modifier) {
            Spacer(Modifier.height(cellsDp(first)))
            for ((key, at) in run) {
                IndicatorTile(key, form, align, across, sizes.getValue(key), spot.screenColumn, spot.screenRow + at + sizes.getValue(key))
            }
        }
    } else {
        Row(spot.modifier) {
            Spacer(Modifier.width(cellsDp(first)))
            for ((key, at) in run) {
                IndicatorTile(key, form, "start", sizes.getValue(key), across, spot.screenColumn + at, spot.screenRow + spot.height)
            }
        }
    }
}

/**
 * The header, as a widget: the logo, the search glass, the run of items and the clock, framed
 * or light (the Style option; it starts as config.yaml header.style). It is drawn by the same
 * code as the screen's header, inside the widget's own cells.
 */
@Composable
fun HeaderWidget(spot: WidgetSpot) {
    val settings = LocalLauncher.current.settings
    HeaderBlock(
        style = optionValue(settings, spot.placement, "style"),
        firstColumn = spot.column,
        lastColumn = spot.column + spot.width - 1,
        firstRow = spot.row,
        rows = spot.height,
        landscape = spot.landscape,
        shareOf = spot.width,
    )
}

/**
 * One indicator in [width] by [height] cells. It is drawn in ink while it is on and in the
 * grey the header uses for an icon that is off. [tapColumn] and [tapRow] are where a rail menu
 * opens on the screen, if the indicator's tap opens one.
 */
@Composable
private fun IndicatorTile(
    key: String,
    form: String,
    align: String,
    width: Int,
    height: Int,
    tapColumn: Int,
    tapRow: Int,
    modifier: Modifier = Modifier,
) {
    val env = LocalLauncher.current
    val view = indicatorView(key)
    val stroke = env.settings.launcher.icons.tablerStroke
    val colour = if (view.on) env.colours.ink else env.colours.divider
    val iconPx = (env.cellPx * minOf(width, height) * ICON_SHARE).toInt()
    val textDp = typeDp(height, TEXT_SHARE)
    val onTap = view.tap?.let { tap -> { tap(tapColumn, tapRow) } }
    val box = modifier.size(cellsDp(width), cellsDp(height)).tap(onTap).semantics { contentDescription = view.description }

    when (itemForm(key, form)) {
        "icon" -> Box(
            box,
            contentAlignment = when (align) {
                "centre" -> Alignment.Center
                "end" -> Alignment.CenterEnd
                else -> Alignment.CenterStart
            },
        ) {
            ChromeIcon(view.icon, iconPx, stroke, colour)
        }
        "icon_words" -> Row(
            box,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = when (align) {
                "centre" -> Arrangement.spacedBy(cellsDp(0.3), Alignment.CenterHorizontally)
                "end" -> Arrangement.spacedBy(cellsDp(0.3), Alignment.End)
                else -> Arrangement.spacedBy(cellsDp(0.3), Alignment.Start)
            },
        ) {
            ChromeIcon(view.icon, iconPx, stroke, colour)
            LText(view.short, role = "title", sizeDp = textDp, weight = 700.0, lineHeight = LINE)
        }
        else -> Column(
            box,
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = when (align) {
                "centre" -> Alignment.CenterHorizontally
                "end" -> Alignment.End
                else -> Alignment.Start
            },
        ) {
            LText(view.line1, role = "title", sizeDp = textDp, weight = 700.0, lineHeight = LINE)
            if (view.line2.isNotEmpty()) LText(view.line2, role = "title", sizeDp = textDp, lineHeight = LINE)
        }
    }
}

/** A widget that names an indicator this launcher does not know, from a newer launcher's file: a box that says so. */
@Composable
private fun UnknownIndicator(spot: WidgetSpot, key: String) {
    val text = LocalLauncher.current.settings.text
    ViewTitle(title = text.get("dashboard", "unknown_widget", mapOf("kind" to key)), right = "", modifier = spot.modifier)
}
