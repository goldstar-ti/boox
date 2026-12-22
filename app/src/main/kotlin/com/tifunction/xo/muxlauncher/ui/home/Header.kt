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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import com.tifunction.xo.muxlauncher.ui.screen.LocalNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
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
import com.tifunction.xo.muxlauncher.ui.status.rememberBatteryReading
import com.tifunction.xo.muxlauncher.ui.status.rememberBluetoothOn
import com.tifunction.xo.muxlauncher.ui.status.rememberClockTime
import com.tifunction.xo.muxlauncher.ui.status.rememberNow
import com.tifunction.xo.muxlauncher.ui.status.rememberStorage
import com.tifunction.xo.muxlauncher.ui.status.rememberWifiReading
import androidx.compose.ui.platform.LocalContext
import com.tifunction.xo.muxlauncher.calendar.CalendarLoad
import com.tifunction.xo.muxlauncher.calendar.rememberEvents
import com.tifunction.xo.muxlauncher.mux.LocalMux
import com.tifunction.xo.muxlauncher.mux.MuxStatus
import com.tifunction.xo.muxlauncher.notes.BooxNotes
import com.tifunction.xo.muxlauncher.notes.Notebook
import com.tifunction.xo.muxlauncher.notes.recentFirst
import com.tifunction.xo.muxlauncher.ui.widgets.tap
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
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

// Items the app can fill now. The others (light, refresh, inbox, timer) wait for their
// sources and are left out before the run is packed.
private val BUILT_ITEMS = setOf("date", "next", "notebook", "storage", "wifi", "bluetooth", "battery", "tasks", "sync", "clock")

// Items that come from Mux, left out when Mux is off or not set up on this tablet.
private val MUX_ITEMS = setOf("tasks", "sync")

/** The keys of the run for this orientation, without items that have no source or are switched off. */
@Composable
fun headerRunKeys(landscape: Boolean): List<String> {
    val launcher = LocalLauncher.current.settings.launcher
    val mux = LocalMux.current
    val muxOn = launcher.mux.enabled && mux.status != MuxStatus.NotSetUp
    val listed = if (landscape) launcher.header.itemsLandscape else launcher.header.itemsPortrait
    return listed.filter { key ->
        key in BUILT_ITEMS &&
            !(key in MUX_ITEMS && !muxOn) &&
            // status.show off hides the clock and the battery together.
            !(key == "clock" && !(launcher.status.show && launcher.status.clock)) &&
            !(key == "battery" && !(launcher.status.show && launcher.status.battery))
    }
}

/** The logo, its top on the band's top edge. Its box is taller than the logo, so it is aligned to the top. */
@Composable
fun HeaderLogo(modifier: Modifier = Modifier) {
    val env = LocalLauncher.current
    val logo = env.settings.type.logo
    Box(modifier, contentAlignment = Alignment.TopStart) {
        MuxLogo(
            heightPx = (logo.heightCells * env.cellPx).toInt(),
            colours = logoColours(),
            muWeight = logo.muWeight.toFloat(),
        )
    }
}

/** One item of the run, filling its cells. [first] is true for the first item, which has no slash. */
@Composable
fun HeaderItem(key: String, first: Boolean, modifier: Modifier = Modifier) {
    val header = LocalLauncher.current.settings.launcher.header
    val top = header.align == "top"
    val showDivider = header.divider.isNotEmpty() && (!first || header.dividerBeforeFirst)

    // The clock places its own slash, so the slash can keep clear of the large digits.
    if (key == "clock") {
        ClockItem(showDivider, modifier)
        return
    }
    // The notebook item opens the notebook it names.
    val context = LocalContext.current
    val last = if (key == "notebook") lastNotebook() else null
    Box(modifier.fillMaxSize().then(if (last != null) Modifier.tap { context.startSafely(BooxNotes.openIntent(last)) } else Modifier)) {
        if (showDivider) Divider(top)
        when (key) {
            "date" -> TwoLineText(dateLines(), top, flushRight = true)
            "wifi", "bluetooth" -> IconItem(key, top)
            "notebook" -> TwoLineText(notebookLines(last), top, flushRight = false)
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
    DividerGlyph(position)
}

// The slash itself, centred in a box 12 dp wide and as tall as the item text.
@Composable
private fun DividerGlyph(modifier: Modifier) {
    val env = LocalLauncher.current
    val header = env.settings.launcher.header
    Box(modifier.size(DIVIDER_WIDTH, DIVIDER_HEIGHT), contentAlignment = Alignment.Center) {
        LText(
            text = header.divider,
            role = "title",
            // The slash is taller than its box. Unbounded lets it centre on the box instead of being cut.
            modifier = Modifier.wrapContentSize(unbounded = true),
            color = env.colours.divider,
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
                ChromeIcon(lines.icon, iconPx, env.settings.launcher.icons.tablerStroke, env.colours.ink)
            }
            LText(lines.first, role = "title", weight = 700.0, lineHeight = LINE)
        }
        LText(lines.second, role = "title", lineHeight = LINE)
    }
}

/**
 * Wi-Fi and Bluetooth are drawn as an icon, not words. The icon stands where the item text
 * would: 8 dp in from the item's edge, over the height of the text. The words in text.yaml
 * are kept for a screen reader.
 */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.IconItem(key: String, top: Boolean) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val (icon, description) = when (key) {
        "wifi" -> {
            val wifi = rememberWifiReading()
            when {
                !wifi.on -> "wifioff" to text.get("header", "wifi_off")
                wifi.connected -> "wifi" to text.get("header", "wifi_on") + ", " + text.get("header", "wifi_connected")
                else -> "wifinone" to text.get("header", "wifi_on") + ", " + text.get("header", "wifi_not_connected")
            }
        }
        else -> {
            // Null means the tablet has no Bluetooth: draw nothing.
            val on = rememberBluetoothOn() ?: return
            if (on) "bluetooth" to text.get("header", "bluetooth_on") else "bluetoothoff" to text.get("header", "bluetooth_off")
        }
    }
    val sizeDp = env.settings.launcher.icons.size.dp
    val sizePx = with(LocalDensity.current) { sizeDp.roundToPx() }
    val position = if (top) {
        Modifier.align(Alignment.TopStart).offset(y = CAP_GAP)
    } else {
        Modifier.align(Alignment.BottomStart).offset(y = -DIVIDER_LIFT)
    }
    Box(
        position
            .padding(start = TEXT_INSET)
            .semantics { contentDescription = description },
    ) {
        ChromeIcon(icon, sizePx, env.settings.launcher.icons.tablerStroke, env.colours.ink)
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
            // config.yaml status.battery_form: the icon and the percent, the percent alone, or in words.
            val percent = mapOf("percent" to battery.percent.toString())
            when (env.settings.launcher.status.batteryForm) {
                "words" -> ItemLines(text.get("header", "battery_words", percent), second ?: "")
                "percent" -> ItemLines(text.get("header", "battery", percent), second ?: "")
                else -> ItemLines(text.get("header", "battery", percent), second ?: "", icon = "battery")
            }
        }
        "next" -> {
            val now = rememberNow().value
            val today = now.toLocalDate()
            val calendar = rememberEvents(today, today)
            val events = (calendar as? CalendarLoad.Read)?.events.orEmpty()
            val next = nextUp(events, LocalMux.current.day?.takeIf { it.date == today }?.entries.orEmpty(), now)
            if (next == null) {
                ItemLines(text.get("header", "next_none"), text.get("header", "next_none_line"))
            } else {
                ItemLines(text.get("header", "next_time", mapOf("time" to hhmm(next.start))), next.title)
            }
        }
        "tasks" -> {
            val mux = LocalMux.current
            val today = rememberNow().value.toLocalDate()
            val day = mux.day?.takeIf { it.date == today }
            val counts = if (day != null) {
                taskCounts(day.entries)
            } else {
                taskCounts(mux.list("picked").orEmpty(), mux.list("due_today").orEmpty())
            }
            ItemLines(
                text.get("header", "tasks_open", mapOf("count" to "${counts.open}")),
                text.get("header", "tasks_done", mapOf("count" to "${counts.done}")),
            )
        }
        "sync" -> {
            val mux = LocalMux.current
            val today = rememberNow().value.toLocalDate()
            val first = when (mux.status) {
                MuxStatus.Synced -> text.get("header", "sync_synced")
                MuxStatus.SignedOut -> text.get("header", "sync_signed_out")
                else -> text.get("header", "sync_saved")
            }
            val at = mux.syncedAt
            val second = when {
                at == null -> text.get("header", "sync_never")
                at.toLocalDate() == today -> text.get("header", "sync_at_time", mapOf("time" to hhmm(at)))
                else -> text.get("header", "sync_at_day", mapOf("day" to "${at.dayOfMonth}", "month" to at.month.shortName()))
            }
            ItemLines(first, second)
        }
        else -> error("The header has no item called $key")
    }
}

/** The notebook changed last in Notes, or null while the list is read or when it cannot be. */
@Composable
private fun lastNotebook(): Notebook? = (rememberNotebooks() as? NotebookLoad.Read)?.rows?.let { recentFirst(it).firstOrNull() }

// The last notebook's title in bold, over its pages and when it was changed, as on a tile.
@Composable
private fun notebookLines(last: Notebook?): ItemLines {
    val text = LocalLauncher.current.settings.text
    if (last == null) return ItemLines(text.get("header", "notebook_none"), "")
    val zone = ZoneId.systemDefault()
    return ItemLines(last.title, tileMeta(last, LocalDate.now(zone), zone))
}

private fun hhmm(at: LocalDateTime) = "%02d:%02d".format(at.hour, at.minute)

// The gap the clock's slash keeps from the clock's first digit.
private val CLOCK_GAP = 4.dp

/**
 * The large clock: one line, flush right, with its baseline on the band's bottom edge.
 * Its slash stands where every slash does, centred on the item's left edge, unless the
 * digits reach that far. Then the slash moves left until it is CLOCK_GAP clear of them.
 *
 * A custom Layout is used because where the slash goes depends on how wide the clock's
 * text turns out to be, which is only known once the text is measured.
 */
@Composable
private fun ClockItem(showDivider: Boolean, modifier: Modifier) {
    val env = LocalLauncher.current
    val header = env.settings.launcher.header
    val top = header.align == "top"
    val now = rememberClockTime(env.settings.launcher.status.clockUpdate)

    Layout(
        modifier = modifier.fillMaxSize(),
        content = {
            LText(
                text = env.settings.text.get("header", "clock", clockValues(now, env.settings.launcher.status.clock24h)),
                role = "clock",
                sizeDp = header.clockSize,
                weight = header.clockWeight.toDouble(),
                trackingEm = header.clockTracking,
                lineHeight = 1.0,
            )
            if (showDivider) DividerGlyph(Modifier)
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val clock = measurables[0].measure(Constraints(maxWidth = width))
        val slash = measurables.getOrNull(1)?.measure(Constraints())
        val clockX = width - clock.width

        layout(width, height) {
            clock.place(clockX, height - clock[FirstBaseline])
            if (slash != null) {
                val usualX = -slash.width / 2
                val clearX = clockX - CLOCK_GAP.roundToPx() - slash.width
                val y = if (top) CAP_GAP.roundToPx() else height - DIVIDER_LIFT.roundToPx() - slash.height
                slash.place(minOf(usualX, clearX), y)
            }
        }
    }
}

/**
 * The rule under the band, on the top edge of the clear row. With rule "items" it is a light
 * stroke under the run, from the first item to the end of the clock. It starts 7 dp in, as on the boards.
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
                .background(env.colours.lightRule),
        )
    }
}

/** With rule "band": the black header rule under the whole band, twice the rule's thickness, centred in its row. */
@Composable
fun BandRule(modifier: Modifier = Modifier) {
    val env = LocalLauncher.current
    val thickness = with(LocalDensity.current) { (env.rulePx * 2).toDp() }
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().height(thickness).background(env.colours.ink))
    }
}

/**
 * The search field: a magnifying glass, then a field with no stroke and no words in it until
 * something is typed (owner, 17 Dec 2026). The glass is the size of the Wi-Fi and Bluetooth
 * icons and stands as they do, on the bottom of the cells it is given, so in the framed
 * header all three are on one line. What is typed goes to the navigator, and
 * the search results show in place of the screen while it holds anything. The keyboard's
 * search key closes the keyboard and leaves the results.
 */
@Composable
fun SearchField(modifier: Modifier = Modifier) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val navigator = LocalNavigator.current
    val focus = LocalFocusManager.current
    val query = navigator.query
    // Back clears the search: the keyboard goes with it.
    val cleared = query.isEmpty()
    LaunchedEffect(cleared) { if (cleared) focus.clearFocus() }
    // A search button elsewhere (the capture widget, a shortcut) asks for the field: it takes the keyboard.
    val requester = remember { FocusRequester() }
    val request = navigator.searchRequest
    // requestFocus throws if the field is not yet placed; the request then waits for the next tap.
    LaunchedEffect(request) {
        if (request > 0) {
            runCatching { requester.requestFocus() }
        }
    }
    val iconPx = with(LocalDensity.current) { env.settings.launcher.icons.size.dp.roundToPx() }

    Box(modifier) {
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(y = -DIVIDER_LIFT)
                .padding(horizontal = TEXT_INSET),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.semantics { contentDescription = text.get("header", "search_label") }) {
                ChromeIcon("search", iconPx, env.settings.launcher.icons.tablerStroke, env.colours.ink)
            }
            BasicTextField(
                value = query,
                onValueChange = { navigator.query = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                textStyle = env.type.style("body").copy(color = env.colours.ink),
                cursorBrush = SolidColor(env.colours.ink),
                modifier = Modifier.weight(1f).focusRequester(requester),
            )
        }
    }
}

@Composable
private fun logoColours(): LogoColours {
    val env = LocalLauncher.current
    val logo = env.settings.type.logo
    return if (logo.colour == "full") {
        env.colours.logoFull
    } else {
        LogoColours.ink(env.colours.logoInk)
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

internal fun clockValues(now: LocalDateTime, hour24: Boolean): Map<String, String> {
    val hour = if (hour24) now.hour else (now.hour % 12).let { if (it == 0) 12 else it }
    return mapOf(
        "hour" to hour.toString().padStart(2, '0'),
        "minute" to now.minute.toString().padStart(2, '0'),
    )
}

private fun DayOfWeek.shortName() = getDisplayName(TextStyle.SHORT, Locale.ENGLISH)

private fun Month.shortName() = getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
