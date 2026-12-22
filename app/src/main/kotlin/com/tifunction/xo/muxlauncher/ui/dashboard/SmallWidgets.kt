package com.tifunction.xo.muxlauncher.ui.dashboard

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
import java.time.LocalDate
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
    return spot.look.border?.let { this.ruleEdges(it, env.colours.ink, top = true) } ?: this
}

/** The time, as large as the widget is tall, in the header clock's weight. */
@Composable
fun ClockWidget(spot: WidgetSpot) {
    val env = LocalLauncher.current
    val header = env.settings.launcher.header
    val now = rememberNow().value
    val time = env.settings.text.get("header", "clock", mapOf("hour" to "%02d".format(now.hour), "minute" to "%02d".format(now.minute)))
    Box(spot.modifier.widgetBorder(spot), contentAlignment = Alignment.Center) {
        LText(
            time,
            role = "clock",
            sizeDp = minOf(typeDp(spot.height, 0.62), typeDp(spot.width, 0.36)),
            weight = header.clockWeight.toDouble(),
            trackingEm = header.clockTracking,
        )
    }
}

/** The weekday and date in bold over the week and the day of the year, as the header's date item writes them. */
@Composable
fun DateWidget(spot: WidgetSpot) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val today = rememberNow().value.toLocalDate()
    val line = text.get(
        "header",
        "week_day_line",
        mapOf("week" to "${today.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}", "day_of_year" to "${today.dayOfYear}"),
    )
    Column(
        spot.modifier.widgetBorder(spot),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LText(dateWords(text, today), role = "title", sizeDp = minOf(typeDp(spot.height, 0.38), typeDp(spot.width, 0.16)), weight = 800.0)
        LText(line, role = "meta", sizeDp = minOf(typeDp(spot.height, 0.2), typeDp(spot.width, 0.09)))
    }
}
