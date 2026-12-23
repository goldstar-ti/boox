package com.tifunction.xo.muxlauncher.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.tifunction.xo.muxlauncher.settings.TextCatalogue
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.ruleEdges
import com.tifunction.xo.muxlauncher.ui.status.rememberNow
import androidx.compose.foundation.layout.fillMaxWidth
import com.tifunction.xo.muxlauncher.dashboard.strftime
import com.tifunction.xo.muxlauncher.ui.widgets.swatchColour
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.time.temporal.IsoFields
import java.util.Locale

// Widgets made of a few words set large: the clock and the date. Their type grows with the
// widget's height, so the owner sizes them by dragging, not by a setting.

/** "Tue 22 Dec", from the header's date string in text.yaml. */
fun dateWords(text: TextCatalogue, day: LocalDate): String = text.get(
    "header",
    "date_bold",
    mapOf(
        "weekday" to day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
        "day" to "${day.dayOfMonth}",
        "month" to day.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
    ),
)

/** dp for type that takes [share] of [cells] cells. */
@Composable
internal fun typeDp(cells: Int, share: Double): Double {
    val env = LocalLauncher.current
    return with(LocalDensity.current) { (env.cellPx * cells * share).toFloat().toDp().value.toDouble() }
}

/** The widget's border, when its look has one. A strip header has no meaning here, so the border closes all four sides. */
@Composable
internal fun Modifier.widgetBorder(spot: WidgetSpot): Modifier {
    val env = LocalLauncher.current
    return spot.look.border?.let { this.ruleEdges(it, spot.look.borderColour ?: env.colours.ink, top = true) } ?: this
}

/**
 * The time, as large as the widget is tall, in the header clock's weight. The Form option
 * "pill" sets it in paper on an ink pill that fills the widget, as the D boards draw it.
 */
@Composable
fun ClockWidget(spot: WidgetSpot) {
    val env = LocalLauncher.current
    val header = env.settings.launcher.header
    val now = rememberNow().value
    val time = env.settings.text.get("header", "clock", mapOf("hour" to "%02d".format(now.hour), "minute" to "%02d".format(now.minute)))
    val pill = spot.option("form") == "pill"
    val box = if (pill) spot.modifier.background(env.colours.ink, PillShape) else spot.modifier
    Box(box, contentAlignment = Alignment.Center) {
        LText(
            time,
            role = "clock",
            color = if (pill) env.colours.paper else env.colours.ink,
            sizeDp = if (pill) minOf(typeDp(spot.height, 0.74), typeDp(spot.width, 0.3)) else minOf(typeDp(spot.height, 0.62), typeDp(spot.width, 0.36)),
            weight = header.clockWeight.toDouble(),
            trackingEm = header.clockTracking,
        )
    }
}

/**
 * The date. Form "header": the weekday and date in bold over the week and the day of the
 * year, as the header's date item writes them. "long" and "short": the D boards' date, the
 * weekday large over the date (18 December 2026, or 18 Dec) and, in long, the week and the day
 * of the year in small capitals. Align puts the lines on the left or the right.
 */
@Composable
fun DateWidget(spot: WidgetSpot) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val now = rememberNow().value
    val today = now.toLocalDate()
    val week = today.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
    val form = spot.option("form")
    if (form == "lines") {
        DateLines(spot, now)
        return
    }
    if (form == "long" || form == "short") {
        val end = spot.option("align") == "end"
        val month = today.month.getDisplayName(if (form == "long") TextStyle.FULL else TextStyle.SHORT, Locale.ENGLISH)
        val values = mapOf("day" to "${today.dayOfMonth}", "month" to month, "year" to "${today.year}")
        Column(
            spot.modifier,
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = if (end) Alignment.End else Alignment.Start,
        ) {
            LText(
                today.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH),
                role = "title",
                sizeDp = minOf(typeDp(spot.height, if (form == "long") 0.42 else 0.5), typeDp(spot.width, 0.17)),
                weight = 900.0,
                lineHeight = 1.0,
            )
            LText(
                text.get("board_widgets", if (form == "long") "date_long" else "date_short", values),
                role = "body",
                sizeDp = minOf(typeDp(spot.height, if (form == "long") 0.25 else 0.32), typeDp(spot.width, 0.09)),
                weight = 300.0,
                lineHeight = 1.15,
            )
            if (form == "long") {
                LText(
                    text.get("board_widgets", "week_line", mapOf("week" to "$week", "day_of_year" to "${today.dayOfYear}")),
                    role = "label",
                    sizeDp = minOf(typeDp(spot.height, 0.115), typeDp(spot.width, 0.045)),
                    weight = 800.0,
                    lineHeight = 1.6,
                )
            }
        }
        return
    }
    val line = text.get(
        "header",
        "week_day_line",
        mapOf("week" to "$week", "day_of_year" to "${today.dayOfYear}"),
    )
    Column(
        spot.modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LText(dateWords(text, today), role = "title", sizeDp = minOf(typeDp(spot.height, 0.38), typeDp(spot.width, 0.16)), weight = 800.0)
        LText(line, role = "meta", sizeDp = minOf(typeDp(spot.height, 0.2), typeDp(spot.width, 0.09)))
    }
}

/**
 * The Date widget's own lines (form "lines"): each line written from its strftime format, in its
 * type role, weight, colour and alignment. A role's size is its share of the widget's height from
 * config.yaml dashboard.date_lines.roles; when the lines' shares add up to more than fill, they
 * are all scaled down by the same amount, so the lines keep their sizes relative to each other.
 */
@Composable
private fun DateLines(spot: WidgetSpot, now: LocalDateTime) {
    val env = LocalLauncher.current
    val config = env.settings.launcher.dashboard.dateLines
    val lines = spot.placement.lines.ifEmpty { config.start }
    val shares = lines.map { config.roles[it.role] ?: config.roles.values.first() }
    val scale = minOf(1.0, config.fill / shares.sum())
    Column(spot.modifier, verticalArrangement = Arrangement.Center) {
        lines.forEachIndexed { i, line ->
            val align = when (line.align) {
                "centre" -> Alignment.Center
                "end" -> Alignment.CenterEnd
                else -> Alignment.CenterStart
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = align) {
                LText(
                    strftime(line.format, now),
                    role = line.role,
                    color = swatchColour(line.colour, env.settings) ?: env.colours.ink,
                    sizeDp = minOf(typeDp(spot.height, shares[i] * scale), typeDp(spot.width, 0.17)),
                    weight = line.weight.toDouble(),
                    lineHeight = 1.1,
                )
            }
        }
    }
}
