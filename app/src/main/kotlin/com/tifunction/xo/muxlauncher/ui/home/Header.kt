package com.tifunction.xo.muxlauncher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.icons.ChromeIcon
import com.tifunction.xo.muxlauncher.ui.logo.LogoColours
import com.tifunction.xo.muxlauncher.ui.logo.MuxLogo
import com.tifunction.xo.muxlauncher.ui.parseColour
import com.tifunction.xo.muxlauncher.ui.ruleBox
import com.tifunction.xo.muxlauncher.ui.ruleStart
import com.tifunction.xo.muxlauncher.ui.status.rememberBatteryPercent
import com.tifunction.xo.muxlauncher.ui.status.rememberNow
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.Month
import java.time.format.TextStyle
import java.time.temporal.IsoFields
import java.util.Locale

// The header of Home, from the C3 Home board: the identity block (logo, date and week),
// the clock and battery, the search field and the rule under them.

/** Logo, then the date over the week and day of the year. In landscape the clock follows. */
@Composable
fun IdentityBlock(showClockHere: Boolean, modifier: Modifier = Modifier) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val now by rememberNow()
    val status = env.settings.launcher.status

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        MuxLogo(heightPx = (env.settings.type.logo.heightCells * env.cellPx).toInt(), colours = logoColours())
        // The text block is 32 dp tall and sits 3 dp below the logo's baseline edge, as on the board.
        Column(Modifier.offset(y = 3.dp)) {
            LText(text.get("header", "date_bold", dateValues(now)), role = "title", weight = 700.0)
            LText(text.get("header", "week_day_line", dateValues(now)), role = "title")
        }
        if (showClockHere && status.show) ClockBlock()
    }
}

/** The clock and battery, with a rule on the left edge. */
@Composable
fun ClockBlock(modifier: Modifier = Modifier) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val status = env.settings.launcher.status
    val now by rememberNow()
    val percent = rememberBatteryPercent()

    Row(
        modifier = modifier
            .offset(y = 3.dp)
            .ruleStart(env.rulePx)
            .padding(start = 14.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (status.clock) {
            LText(text.get("header", "clock", clockValues(now, status.clock24h)), role = "clock")
        }
        if (status.battery && percent != null) {
            Row(
                Modifier.semantics { contentDescription = text.get("header", "battery_label") },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (status.batteryForm == "icon_and_percent") {
                    val iconPx = with(LocalDensity.current) { 22.dp.roundToPx() }
                    ChromeIcon("battery", iconPx, env.settings.launcher.icons.tablerStroke, Color.Black)
                }
                val key = if (status.batteryForm == "words") "battery_words" else "battery"
                LText(text.get("header", key, mapOf("percent" to percent.toString())), role = "label", sizeDp = 13.0)
            }
        }
    }
}

/** The search field: an icon, then a field. Typing is wired up in a later step. */
@Composable
fun SearchField(modifier: Modifier = Modifier) {
    val env = LocalLauncher.current
    val text = env.settings.text
    var query by rememberSaveable { mutableStateOf("") }
    // The C3 boards use the shorter text, which fits the field's width.
    val key = "search_placeholder_local"

    Row(
        modifier = modifier.ruleBox(env.rulePx).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.semantics { contentDescription = text.get("header", "search_label") }) {
            ChromeIcon("search", env.cellPx, env.settings.launcher.icons.tablerStroke, Color.Black)
        }
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = env.type.style("body"),
            cursorBrush = SolidColor(Color.Black),
            modifier = Modifier.weight(1f),
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) LText(text.get("header", key), role = "body")
                    field()
                }
            },
        )
    }
}

/** The line under the header. It is twice the rule's thickness and centred in its one row. */
@Composable
fun HeaderRule(modifier: Modifier = Modifier) {
    val env = LocalLauncher.current
    val thickness = with(LocalDensity.current) { (env.rulePx * 2).toDp() }
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().height(thickness).background(Color.Black))
    }
}

@Composable
private fun logoColours(): LogoColours {
    val logo = LocalLauncher.current.settings.type.logo
    return if (logo.colour == "full") {
        LogoColours(parseColour(logo.full.mu), parseColour(logo.full.arms), parseColour(logo.full.bar))
    } else {
        LogoColours.ink(parseColour(logo.ink))
    }
}

// The words and numbers that fill the {placeholders} in the date strings.
// Day and month names are English whatever the tablet's language is, as on the boards.
private fun dateValues(now: LocalDateTime): Map<String, String> = mapOf(
    "weekday" to now.dayOfWeek.shortName(),
    "day" to now.dayOfMonth.toString(),
    "month" to now.month.shortName(),
    "week" to now.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR).toString(),
    "day_of_year" to now.dayOfYear.toString(),
    "year" to now.year.toString(),
)

private fun clockValues(now: LocalDateTime, hour24: Boolean): Map<String, String> {
    val hour = if (hour24) now.hour else (now.hour % 12).let { if (it == 0) 12 else it }
    return mapOf(
        "hour" to hour.toString().padStart(2, '0'),
        "minute" to now.minute.toString().padStart(2, '0'),
    )
}

private fun DayOfWeek.shortName() = getDisplayName(TextStyle.SHORT, Locale.ENGLISH)

private fun Month.shortName() = getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
