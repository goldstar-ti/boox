package com.tifunction.xo.muxlauncher.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.calendar.CalendarLoad
import com.tifunction.xo.muxlauncher.calendar.rememberEvents
import com.tifunction.xo.muxlauncher.dashboard.Placement
import com.tifunction.xo.muxlauncher.dashboard.StyleChoice
import com.tifunction.xo.muxlauncher.mux.LocalMux
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.home.HeaderItem
import com.tifunction.xo.muxlauncher.ui.home.HeaderLogo
import com.tifunction.xo.muxlauncher.ui.home.NextUp
import com.tifunction.xo.muxlauncher.ui.home.TaskCounts
import com.tifunction.xo.muxlauncher.ui.home.clockValues
import com.tifunction.xo.muxlauncher.ui.home.nextUp
import com.tifunction.xo.muxlauncher.ui.home.packHeaderRun
import com.tifunction.xo.muxlauncher.ui.home.taskCounts
import com.tifunction.xo.muxlauncher.ui.logo.LogoColours
import com.tifunction.xo.muxlauncher.ui.logo.MuxLogo
import com.tifunction.xo.muxlauncher.ui.ruleBottom
import com.tifunction.xo.muxlauncher.ui.ruleStart
import com.tifunction.xo.muxlauncher.ui.ruleTop
import com.tifunction.xo.muxlauncher.ui.status.BatteryReading
import com.tifunction.xo.muxlauncher.ui.status.rememberBatteryReading
import com.tifunction.xo.muxlauncher.ui.status.rememberBluetoothOn
import com.tifunction.xo.muxlauncher.ui.status.rememberClockTime
import com.tifunction.xo.muxlauncher.ui.status.rememberNow
import com.tifunction.xo.muxlauncher.ui.status.rememberWifiReading
import com.tifunction.xo.muxlauncher.ui.widgets.WidgetLook
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp
import com.tifunction.xo.muxlauncher.ui.widgets.widgetLook
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.time.temporal.IsoFields
import java.util.Locale

// The three header banners of the "Boox launcher header banner directions" canvas, as widgets:
//   A day line: the logo, a ruler of the day filled up to now, and the header's items.
//   B type only: the date and the time set large, no boxes and no icons.
//   C black panel: paper on ink cells, one value a cell.
// Each is drawn at its 1x height (60 dp, about 4 cells) and grows into its 3x form (180 dp,
// about 11 cells) once the widget is 8 cells tall or more, adding what the 3x boards add.

/** Taller than this many cells, a banner takes its 3x form. */
private const val TALL_CELLS = 8

@Composable
fun HeaderBanner(spot: WidgetSpot) {
    val facts = rememberBannerFacts()
    when (spot.placement.widget) {
        "header_type" -> TypeBanner(spot, facts)
        "header_panel" -> PanelBanner(spot, facts)
        else -> DayLineBanner(spot, facts)
    }
    // A banner has its own rules, so the default border is not drawn round it; a border the
    // owner turns on in the widget's panel is.
    if (spot.placement.style.border.show == true) Box(spot.modifier.widgetBorder(spot))
}

/** What the banners show, read once for the three. */
private class BannerFacts(
    val now: LocalDateTime,
    val time: String,
    val counts: TaskCounts,
    val next: NextUp?,
    val wifiOn: Boolean,
    val bluetoothOn: Boolean?,
    val battery: BatteryReading?,
    val toCome: Int,
)

@Composable
private fun rememberBannerFacts(): BannerFacts {
    val env = LocalLauncher.current
    val mux = LocalMux.current
    val now = rememberNow().value
    val today = now.toLocalDate()
    val shown = rememberClockTime(env.settings.launcher.status.clockUpdate)
    val calendar = rememberEvents(today, today)
    val events = (calendar as? CalendarLoad.Read)?.events.orEmpty()
    val day = mux.day?.takeIf { it.date == today }
    val counts = if (day != null) taskCounts(day.entries) else taskCounts(mux.list("picked").orEmpty(), mux.list("due_today").orEmpty())
    val toCome = events.count { !it.allDay && it.start.toLocalDate() == today && it.start.isAfter(now) } +
        day?.entries.orEmpty().count { it.state == "todo" && (it.startAt()?.isAfter(now) ?: false) }
    return BannerFacts(
        now = now,
        time = env.settings.text.get("header", "clock", clockValues(shown, env.settings.launcher.status.clock24h)),
        counts = counts,
        next = nextUp(events, day?.entries.orEmpty(), now),
        wifiOn = rememberWifiReading().on,
        bluetoothOn = rememberBluetoothOn(),
        battery = rememberBatteryReading(),
        toCome = toCome,
    )
}

// Day and month names are English whatever the tablet's language is, as on the boards.
private fun LocalDateTime.weekdayLong() = dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
private fun LocalDateTime.monthLong() = month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)

private fun dateFields(now: LocalDateTime) = mapOf(
    "weekday" to now.weekdayLong(),
    "day" to "${now.dayOfMonth}",
    "month" to now.monthLong(),
    "year" to "${now.year}",
    "week" to "${now.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}",
    "day_of_year" to "${now.dayOfYear}",
)

/** A timeline's day line inside a banner: the same drawing as the Day timeline widget in its line form, with no header and no border. */
@Composable
private fun DayLine(spot: WidgetSpot, column: Int, row: Int, width: Int, height: Int) {
    val env = LocalLauncher.current
    if (width < 4 || height < 2) return
    val bare: WidgetLook = widgetLook(
        env.settings.launcher.dashboard.style,
        StyleChoice(header = "none", border = com.tifunction.xo.muxlauncher.dashboard.LineChoice(show = false), padding = 0.0),
        env.rules,
        env.cellPx,
    )
    val line = Placement(
        id = spot.placement.id + "-line",
        widget = "timeline",
        column = 1,
        row = 1,
        width = width,
        height = height,
        options = mapOf("form" to "line", "orientation" to "horizontal", "coming" to "off", "entries" to "off"),
    )
    TimelineWidget(WidgetSpot(line, column, row, width, height, spot.landscape, bare))
}

/**
 * A: the logo at the left, the day line, then the header's items packed to the right, over a
 * light rule. In its 3x form the items and the clock take the top band and the day line runs
 * the full width under it, with "Today" and what is still to come beside it.
 */
@Composable
private fun DayLineBanner(spot: WidgetSpot, facts: BannerFacts) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val widths = env.settings.launcher.header.widths
    val first = spot.column
    val last = spot.column + spot.width - 1
    val band = minOf(4, spot.height)

    // The light rule under the banner, along its bottom edge.
    Box(spot.modifier.ruleBottom(env.rules.row, env.colours.ink))
    HeaderLogo(Modifier.cell(first, spot.row, 5, band))

    if (spot.height < TALL_CELLS) {
        val run = packHeaderRun(listOf("date", "tasks", "wifi", "bluetooth", "battery"), widths, lastColumn = last, firstColumn = first + 6 + 12)
        run.forEachIndexed { index, (key, column) ->
            HeaderItem(key, first = index == 0, modifier = Modifier.cell(column, spot.row, widths.getValue(key), band))
        }
        val lineStart = first + 6
        val lineEnd = (run.firstOrNull()?.second ?: (last + 1)) - 2
        DayLine(spot, lineStart, spot.row, lineEnd - lineStart + 1, band)
        return
    }

    val run = packHeaderRun(listOf("date", "tasks", "wifi", "bluetooth", "battery", "clock"), widths, lastColumn = last, firstColumn = first + 6)
    run.forEachIndexed { index, (key, column) ->
        HeaderItem(key, first = index == 0, modifier = Modifier.cell(column, spot.row, widths.getValue(key), band))
    }
    // The second band: "Today" and what is to come, then the day line to the right edge.
    val lineRow = spot.row + band + 1
    val lineRows = spot.row + spot.height - lineRow
    if (lineRows < 2) return
    Column(Modifier.cell(first, lineRow, 6, minOf(lineRows, 4)), verticalArrangement = Arrangement.Center) {
        LText(text.get("header_banner", "today"), role = "subheading")
        LText(text.get("header_banner", "to_come", mapOf("count" to "${facts.toCome}")), role = "meta")
    }
    DayLine(spot, first + 7, lineRow, spot.width - 7, lineRows)
}

/**
 * B: type only. The weekday in bold and the date in light, small capitals for the week, the
 * counts and the status, and the time set large and light at the right, between a heavy rule
 * on top and a light one under. The 3x form sets the day of the month huge.
 */
@Composable
private fun TypeBanner(spot: WidgetSpot, facts: BannerFacts) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val fields = dateFields(facts.now)
    Box(spot.modifier.ruleTop(env.rules.group, env.colours.ink).ruleBottom(env.rules.row, env.colours.ink))
    val status = listOf(
        text.get("header_banner", "label_wifi") + " " + text.get("header_banner", if (facts.wifiOn) "on" else "off"),
        facts.bluetoothOn?.let { text.get("header_banner", "label_bluetooth") + " " + text.get("header_banner", if (it) "on" else "off") },
        facts.battery?.let { text.get("header", "battery", mapOf("percent" to "${it.percent}")) },
    ).filterNotNull().joinToString("  ")
    val counts = text.get("header_banner", "counts_line", mapOf("open" to "${facts.counts.open}", "done" to "${facts.counts.done}"))
    val week = text.get("header_banner", "week_line", fields)

    if (spot.height < TALL_CELLS) {
        val timeCells = minOf(12, spot.width / 3)
        Row(
            Modifier.cell(spot.column, spot.row, spot.width - timeCells, spot.height).padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(cellsDp(1)),
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                LText(facts.now.weekdayLong() + " ", role = "title", sizeDp = typeDp(spot.height, 0.42), weight = 800.0)
                LText("${facts.now.dayOfMonth} ${facts.now.monthLong()}", role = "title", sizeDp = typeDp(spot.height, 0.42), weight = 300.0)
            }
            Column(horizontalAlignment = Alignment.End) {
                LText("$week \u00b7 $counts", role = "label")
                LText(status, role = "label")
            }
        }
        Box(Modifier.cell(spot.column + spot.width - timeCells, spot.row, timeCells, spot.height), contentAlignment = Alignment.CenterEnd) {
            LText(facts.time, role = "clock", sizeDp = minOf(typeDp(spot.height, 0.8), typeDp(timeCells, 0.32)), weight = 200.0)
        }
        return
    }

    // 3x: the day of the month huge at the left, the weekday over the month and year, the time huge at the right, and a strip of small capitals along the bottom.
    val strip = 2
    val big = spot.height - strip
    val dayCells = minOf(big, spot.width / 4)
    val timeCells = minOf(spot.width / 3, big * 2)
    Box(Modifier.cell(spot.column, spot.row, dayCells, big), contentAlignment = Alignment.CenterStart) {
        LText("${facts.now.dayOfMonth}", role = "clock", sizeDp = typeDp(big, 0.85), weight = 900.0, trackingEm = -0.03)
    }
    Column(
        Modifier.cell(spot.column + dayCells, spot.row, spot.width - dayCells - timeCells, big).padding(start = cellsDp(1)),
        verticalArrangement = Arrangement.Center,
    ) {
        LText(facts.now.weekdayLong(), role = "title", sizeDp = typeDp(big, 0.2), weight = 800.0)
        LText(text.get("header_banner", "month_year", fields), role = "title", sizeDp = typeDp(big, 0.17), weight = 300.0)
    }
    Box(Modifier.cell(spot.column + spot.width - timeCells, spot.row, timeCells, big), contentAlignment = Alignment.CenterEnd) {
        LText(facts.time, role = "clock", sizeDp = minOf(typeDp(big, 0.8), typeDp(timeCells, 0.32)), weight = 200.0)
    }
    val charge = facts.battery?.chargeMah?.let { text.get("header", "battery_charge", mapOf("mah" to "%,d".format(Locale.ENGLISH, it))) }.orEmpty()
    Row(
        Modifier.cell(spot.column, spot.row + big, spot.width, strip).ruleTop(env.rules.row, env.colours.ink),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        LText(week, role = "label")
        LText(counts, role = "label")
        LText(status, role = "label")
        LText(charge, role = "label")
    }
}

/** One cell of the black panel: a small label in capitals over a value. */
@Composable
private fun PanelCell(label: String, value: String, valueDp: Double, modifier: Modifier, divider: Boolean = true) {
    val env = LocalLauncher.current
    Column(
        modifier
            .then(if (divider) Modifier.ruleStart(env.rules.row, env.colours.paper) else Modifier)
            .padding(horizontal = cellsDp(0.5)),
        verticalArrangement = Arrangement.Center,
    ) {
        LText(label, role = "label", color = env.colours.paper)
        LText(value, role = "title", color = env.colours.paper, sizeDp = valueDp, weight = 800.0)
    }
}

/**
 * C: paper on an ink panel, one value a cell, with paper rules between the cells: the logo,
 * the week and date, To do, Done, Wi-Fi, Bluetooth, Battery and the time. The 3x form adds a
 * second band with the counts set large, Next, and the battery as ten segments, and moves the
 * time, date and week to a column at the right.
 */
@Composable
private fun PanelBanner(spot: WidgetSpot, facts: BannerFacts) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val paper = env.colours.paper
    val fields = dateFields(facts.now)
    val logo = env.settings.type.logo
    Box(spot.modifier.background(env.colours.ink))

    val labels = text.let { t ->
        listOf(
            t.get("header_banner", "label_todo") to "${facts.counts.open}",
            t.get("header_banner", "label_done") to "${facts.counts.done}",
            t.get("header_banner", "label_wifi") to t.get("header_banner", if (facts.wifiOn) "on" else "off"),
            t.get("header_banner", "label_bluetooth") to t.get("header_banner", if (facts.bluetoothOn == true) "on" else "off"),
            t.get("header_banner", "label_battery") to (facts.battery?.let { t.get("header", "battery", mapOf("percent" to "${it.percent}")) } ?: ""),
        )
    }
    val logoCells = 5
    Box(Modifier.cell(spot.column, spot.row, logoCells, minOf(4, spot.height)).padding(cellsDp(0.5)), contentAlignment = Alignment.Center) {
        MuxLogo(heightPx = (minOf(logo.heightCells, minOf(4, spot.height) - 1.0) * env.cellPx).toInt(), colours = LogoColours.ink(paper), muWeight = logo.muWeight.toFloat())
    }

    if (spot.height < TALL_CELLS) {
        val timeCells = minOf(9, spot.width / 5)
        val dateCells = 9
        val rest = spot.width - logoCells - timeCells - dateCells
        val each = (rest / labels.size).coerceAtLeast(1)
        var column = spot.column + logoCells
        PanelCell(text.get("header_banner", "label_week", fields), text.get("header", "date_bold", mapOf("weekday" to facts.now.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), "day" to "${facts.now.dayOfMonth}", "month" to facts.now.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH))), typeDp(spot.height, 0.26), Modifier.cell(column, spot.row, dateCells, spot.height))
        column += dateCells
        if (rest >= labels.size * 3) {
            for ((label, value) in labels) {
                PanelCell(label, value, typeDp(spot.height, 0.26), Modifier.cell(column, spot.row, each, spot.height))
                column += each
            }
        }
        Box(
            Modifier.cell(spot.column + spot.width - timeCells, spot.row, timeCells, spot.height).ruleStart(env.rules.row, paper),
            contentAlignment = Alignment.Center,
        ) {
            LText(facts.time, role = "clock", color = paper, sizeDp = minOf(typeDp(spot.height, 0.62), typeDp(timeCells, 0.36)), weight = 900.0)
        }
        return
    }

    // 3x: a column at the right for the time, the date and the week; on the left a top band (logo, Wi-Fi, Bluetooth) and a tall band (the counts, Next and the battery).
    val rightCells = minOf(spot.width / 3, 20)
    val leftCells = spot.width - rightCells
    val topRows = 4
    val lowRows = spot.height - topRows
    Column(
        Modifier.cell(spot.column + leftCells, spot.row, rightCells, spot.height).ruleStart(env.rules.row, paper).padding(horizontal = cellsDp(1)),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.End,
    ) {
        LText(facts.time, role = "clock", color = paper, sizeDp = minOf(typeDp(spot.height, 0.5), typeDp(rightCells, 0.3)), weight = 900.0, trackingEm = -0.03)
        LText(text.get("header_banner", "date_long", fields), role = "title", color = paper, sizeDp = typeDp(spot.height, 0.11), weight = 800.0)
        LText(text.get("header_banner", "week_line", fields), role = "meta", color = paper)
    }
    // Top band: Wi-Fi and Bluetooth after the logo, over a paper rule.
    Box(Modifier.cell(spot.column, spot.row, leftCells, topRows).ruleBottom(env.rules.row, paper))
    val topEach = ((leftCells - logoCells) / 2).coerceAtLeast(1)
    PanelCell(labels[2].first, labels[2].second, typeDp(topRows, 0.3), Modifier.cell(spot.column + logoCells, spot.row, topEach, topRows))
    PanelCell(labels[3].first, labels[3].second, typeDp(topRows, 0.3), Modifier.cell(spot.column + logoCells + topEach, spot.row, topEach, topRows))
    // Tall band: To do and Done set large, Next, and the battery.
    val lowRow = spot.row + topRows
    val cellW = (leftCells / 4).coerceAtLeast(1)
    PanelCell(labels[0].first, labels[0].second, typeDp(lowRows, 0.45), Modifier.cell(spot.column, lowRow, cellW, lowRows), divider = false)
    PanelCell(labels[1].first, labels[1].second, typeDp(lowRows, 0.45), Modifier.cell(spot.column + cellW, lowRow, cellW, lowRows))
    val nextValue = facts.next?.let { "%02d:%02d".format(it.start.hour, it.start.minute) } ?: text.get("header_banner", "none_next")
    Column(
        Modifier.cell(spot.column + 2 * cellW, lowRow, cellW, lowRows).ruleStart(env.rules.row, paper).padding(horizontal = cellsDp(0.5)),
        verticalArrangement = Arrangement.Center,
    ) {
        LText(text.get("header_banner", "label_next"), role = "label", color = paper)
        LText(nextValue, role = "title", color = paper, sizeDp = typeDp(lowRows, 0.3), weight = 800.0)
        facts.next?.let { LText(it.title, role = "meta", color = paper) }
    }
    Column(
        Modifier.cell(spot.column + 3 * cellW, lowRow, leftCells - 3 * cellW, lowRows).ruleStart(env.rules.row, paper).padding(horizontal = cellsDp(0.5)),
        verticalArrangement = Arrangement.Center,
    ) {
        LText(labels[4].first, role = "label", color = paper)
        LText(labels[4].second, role = "title", color = paper, sizeDp = typeDp(lowRows, 0.3), weight = 800.0)
        BatteryGauge(facts.battery?.percent ?: 0, paper, env.colours.ink)
    }
}

/** The battery as ten segments, filled to the charge, as the 3x black panel draws it. */
@Composable
private fun BatteryGauge(percent: Int, on: Color, off: Color) {
    val env = LocalLauncher.current
    val filled = (percent + 5) / 10
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(top = 4.dp)) {
        repeat(10) { index ->
            Box(
                Modifier
                    .size(width = cellsDp(0.6), height = cellsDp(0.8))
                    .background(if (index < filled) on else off)
                    .then(Modifier.ruleTop(env.rules.row, on).ruleBottom(env.rules.row, on).ruleStart(env.rules.row, on)),
            )
        }
    }
}
