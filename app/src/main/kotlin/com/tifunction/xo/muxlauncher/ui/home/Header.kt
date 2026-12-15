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
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.icons.ChromeIcon
import com.tifunction.xo.muxlauncher.ui.logo.LogoColours
import com.tifunction.xo.muxlauncher.ui.logo.MuxLogo
import com.tifunction.xo.muxlauncher.ui.parseColour
import com.tifunction.xo.muxlauncher.ui.ruleBox
import com.tifunction.xo.muxlauncher.ui.status.rememberBatteryReading
import com.tifunction.xo.muxlauncher.ui.status.rememberBluetoothOn
import com.tifunction.xo.muxlauncher.ui.status.rememberNow
import com.tifunction.xo.muxlauncher.ui.status.rememberStorage
import com.tifunction.xo.muxlauncher.ui.status.rememberWifiReading
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.Month
import java.time.format.TextStyle
import java.time.temporal.IsoFields
import java.util.Locale

// The header band as the owner drew it on 15 Dec 2026, from the two "C3 Header as chosen"
// boards: the logo on the left, then a run of items packed to the right, ending with a
// large clock. An item is a bold line over a plain line, with a grey slash in front of it.

// Sizes from the boards, in dp.
private val TEXT_INSET = 8.dp          // from the item's edge to its text
private val DIVIDER_WIDTH = 12.dp      // the box the slash is centred in
private val DIVIDER_HEIGHT = 25.dp     // top of line one's capitals to line two's baseline
private val DIVIDER_LIFT = 4.dp        // from the band's bottom edge to the bottom of that box
private val CAP_GAP = 3.dp             // from the top of a 16 dp line to the top of its capitals
private const val LINE = 16.0 / 13.0   // a 16 dp line for 13 dp text

// Items the app can fill now. The others (next, notebook, tasks, light, refresh, inbox,
// timer, sync) wait for their sources and are left out before the run is packed.
private val BUILT_ITEMS = setOf("date", "storage", "wifi", "bluetooth", "battery", "clock")

/** The keys of the run for this orientation, without items that have no source or are switched off. */
@Composable
fun headerRunKeys(landscape: Boolean): List<String> {
    val launcher = LocalLauncher.current.settings.launcher
    val listed = if (landscape) launcher.header.itemsLandscape else launcher.header.itemsPortrait
    return listed.filter { key ->
        key in BUILT_ITEMS &&
            !(key == "clock" && !launcher.status.clock) &&
            !(key == "battery" && !launcher.status.battery)
    }
}

/** The logo, its top on the band's top edge. Its box is taller than the logo, so it is aligned to the top. */
@Composable
fun HeaderLogo(modifier: Modifier = Modifier) {
    val env = LocalLauncher.current
    Box(modifier, contentAlignment = Alignment.TopStart) {
        MuxLogo(heightPx = (env.settings.type.logo.heightCells * env.cellPx).toInt(), colours = logoColours())
    }
}

/** One item of the run, filling its cells. [first] is true for the first item, which has no slash. */
@Composable
fun HeaderItem(key: String, first: Boolean, modifier: Modifier = Modifier) {
    val header = LocalLauncher.current.settings.launcher.header
    val top = header.align == "top"
    val showDivider = header.divider.isNotEmpty() && (!first || header.dividerBeforeFirst)

    Box(modifier.fillMaxSize()) {
        if (showDivider) Divider(top)
        when (key) {
            "clock" -> ClockItem()
            "date" -> TwoLineText(dateLines(), top, flushRight = true)
            else -> TwoLineText(itemLines(key), top, flushRight = false)
        }
    }
}

// The slash in front of an item: centred on the item's left edge, over the height of the text.
@Composable
private fun androidx.compose.foundation.layout.BoxScope.Divider(top: Boolean) {
    val header = LocalLauncher.current.settings.launcher.header
    val position = if (top) {
        Modifier.align(Alignment.TopStart).offset(x = -DIVIDER_WIDTH / 2, y = CAP_GAP)
    } else {
        Modifier.align(Alignment.BottomStart).offset(x = -DIVIDER_WIDTH / 2, y = -DIVIDER_LIFT)
    }
    Box(position.size(DIVIDER_WIDTH, DIVIDER_HEIGHT), contentAlignment = Alignment.Center) {
        LText(
            text = header.divider,
            role = "title",
            // The slash is taller than its box. Unbounded lets it centre on the box instead of being cut.
            modifier = Modifier.wrapContentSize(unbounded = true),
            color = parseColour(header.dividerColour),
            sizeDp = header.dividerSize,
            weight = header.dividerWeight.toDouble(),
            lineHeight = 1.0,
        )
    }
}

// What an item shows: a bold line, a plain line, and an icon in front of the bold line if any.
private class ItemLines(val first: String, val second: String, val icon: String? = null)

// Two lines in the title role, 16 dp apart. Line one is bold.
// With align bottom the second line's box ends on the band's bottom edge.
@Composable
private fun androidx.compose.foundation.layout.BoxScope.TwoLineText(lines: ItemLines, top: Boolean, flushRight: Boolean) {
    val env = LocalLauncher.current
    val alignment = when {
        top && flushRight -> Alignment.TopEnd
        top -> Alignment.TopStart
        flushRight -> Alignment.BottomEnd
        else -> Alignment.BottomStart
    }
    val inset = if (flushRight) Modifier.padding(end = TEXT_INSET) else Modifier.padding(start = TEXT_INSET)
    Column(
        Modifier.align(alignment).then(inset),
        horizontalAlignment = if (flushRight) Alignment.End else Alignment.Start,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            if (lines.icon != null && lines.first.isNotEmpty()) {
                val iconPx = with(LocalDensity.current) { 13.dp.roundToPx() }
                ChromeIcon(lines.icon, iconPx, env.settings.launcher.icons.tablerStroke, Color.Black)
            }
            LText(lines.first, role = "title", weight = 700.0, lineHeight = LINE)
        }
        LText(lines.second, role = "title", lineHeight = LINE)
    }
}

@Composable
private fun dateLines(): ItemLines {
    val text = LocalLauncher.current.settings.text
    val now by rememberNow()
    val values = dateValues(now)
    return ItemLines(text.get("header", "date_bold", values), text.get("header", "week_day_line", values))
}

@Composable
private fun itemLines(key: String): ItemLines {
    val env = LocalLauncher.current
    val text = env.settings.text
    return when (key) {
        "wifi" -> {
            val wifi = rememberWifiReading()
            val second = when {
                !wifi.on -> ""
                wifi.connected -> text.get("header", "wifi_connected")
                else -> text.get("header", "wifi_not_connected")
            }
            ItemLines(text.get("header", if (wifi.on) "wifi_on" else "wifi_off"), second)
        }
        "bluetooth" -> {
            // Line two stays empty until the device count is built (header.bluetooth_devices).
            val on = rememberBluetoothOn()
            ItemLines(if (on == null) "" else text.get("header", if (on) "bluetooth_on" else "bluetooth_off"), "")
        }
        "storage" -> {
            val storage = rememberStorage()
            ItemLines(
                text.get("header", "storage_free", mapOf("free" to storage.freeGb.toString())),
                text.get("header", "storage_total", mapOf("total" to storage.totalGb.toString())),
            )
        }
        "battery" -> {
            val battery = rememberBatteryReading() ?: return ItemLines("", "")
            val second = when (env.settings.launcher.header.batterySecond) {
                "charge_mah" -> battery.chargeMah?.let {
                    text.get("header", "battery_charge", mapOf("mah" to "%,d".format(Locale.ENGLISH, it)))
                }
                "current_ma" -> battery.currentMa?.let {
                    text.get("header", "battery_current", mapOf("ma" to "%,d".format(Locale.ENGLISH, it)))
                }
                else -> null
            }
            ItemLines(
                text.get("header", "battery", mapOf("percent" to battery.percent.toString())),
                second ?: "",
                icon = "battery",
            )
        }
        else -> error("The header has no item called $key")
    }
}

// The large clock: one line, flush right, with its baseline on the band's bottom edge.
@Composable
private fun ClockItem() {
    val env = LocalLauncher.current
    val header = env.settings.launcher.header
    val now by rememberNow()
    LText(
        text = env.settings.text.get("header", "clock", clockValues(now, env.settings.launcher.status.clock24h)),
        role = "clock",
        modifier = Modifier.fillMaxSize().baselineOnBottomRight(),
        sizeDp = header.clockSize,
        weight = header.clockWeight.toDouble(),
        trackingEm = header.clockTracking,
        lineHeight = 1.0,
    )
}

/**
 * Places the text flush right, with its first baseline on the bottom edge of the space it is
 * given. The text may be taller than that space; it then reaches above it.
 */
private fun Modifier.baselineOnBottomRight(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints(maxWidth = constraints.maxWidth))
    val baseline = placeable[FirstBaseline]
    layout(constraints.maxWidth, constraints.maxHeight) {
        placeable.place(constraints.maxWidth - placeable.width, constraints.maxHeight - baseline)
    }
}

/**
 * The rule under the band, on the top edge of the clear row. With rule "items" it is a light
 * stroke under the run, from the first item to the clock. It starts 7 dp in, as on the boards.
 */
@Composable
fun ItemsRule(modifier: Modifier = Modifier) {
    val env = LocalLauncher.current
    val thickness = with(LocalDensity.current) { env.rulePx.toDp() }
    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .padding(start = 7.dp)
                .fillMaxWidth()
                .height(thickness)
                .background(parseColour(env.settings.launcher.header.ruleColour)),
        )
    }
}

/** With rule "band": the black header rule under the whole band, twice the rule's thickness, centred in its row. */
@Composable
fun BandRule(modifier: Modifier = Modifier) {
    val env = LocalLauncher.current
    val thickness = with(LocalDensity.current) { (env.rulePx * 2).toDp() }
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().height(thickness).background(Color.Black))
    }
}

/** The search field: an icon, then a field. Searching is wired up in a later step. */
@Composable
fun SearchField(modifier: Modifier = Modifier) {
    val env = LocalLauncher.current
    val text = env.settings.text
    var query by rememberSaveable { mutableStateOf("") }
    // The C3 boards use the shorter text, which fits the field.
    val placeholder = text.get("header", "search_placeholder_local")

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
                    if (query.isEmpty()) LText(placeholder, role = "body")
                    field()
                }
            },
        )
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
