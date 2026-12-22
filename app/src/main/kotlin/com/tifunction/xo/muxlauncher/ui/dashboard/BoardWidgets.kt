package com.tifunction.xo.muxlauncher.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.tifunction.xo.muxlauncher.eink.Onyx
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.home.rememberShortcutRunner
import com.tifunction.xo.muxlauncher.ui.icons.ChromeIcon
import com.tifunction.xo.muxlauncher.ui.screen.ExtraScreen
import com.tifunction.xo.muxlauncher.ui.screen.LocalNavigator
import com.tifunction.xo.muxlauncher.ui.screen.LocalWake
import com.tifunction.xo.muxlauncher.ui.status.rememberBatteryPercent
import com.tifunction.xo.muxlauncher.ui.status.rememberBluetoothOn
import com.tifunction.xo.muxlauncher.ui.status.rememberWifiReading
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp
import com.tifunction.xo.muxlauncher.ui.widgets.tap

// The small widgets of the D boards: the Capture to Inbox field, the status buttons and the
// blank panel. Each fills the cells its spot gives it.

/**
 * Runs [key] from config.yaml: a rail menu opens with its top left at [column], [row] of the
 * screen; a shortcut runs at once. The status buttons and the control wheel use it, so a
 * button off the rail does what the same key does on the rail.
 */
@Composable
fun rememberKeyRunner(): (key: String, column: Int, row: Int) -> Unit {
    val env = LocalLauncher.current
    val navigator = LocalNavigator.current
    val runner = rememberShortcutRunner()
    return remember(env.settings, navigator, runner) {
        { key, column, row ->
            if (key in env.settings.launcher.rail.menus) {
                navigator.toggleMenuAt(key, column, row)
            } else {
                navigator.closeMenu()
                runner.runAndSay(key)
            }
        }
    }
}

/**
 * The Capture to Inbox field and the round search button beside it. The field is not typed
 * in here: a tap opens the Inbox line screen, which sends the line to μx. The search button
 * shows the header's search field with the keyboard.
 */
@Composable
fun CaptureWidget(spot: WidgetSpot) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val navigator = LocalNavigator.current
    val stroke = env.settings.launcher.icons.tablerStroke
    val height = cellsDp(spot.height)
    val iconPx = env.cellPx * spot.height * 2 / 5
    Row(spot.modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(cellsDp(0.5))) {
        Row(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .outline(PillShape)
                .tap { navigator.open(ExtraScreen.NewTask(inbox = true)) }
                .padding(horizontal = cellsDp(1)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(cellsDp(0.6)),
        ) {
            ChromeIcon("new", iconPx, stroke, env.colours.ink)
            LText(text.get("board_widgets", "capture_prompt"), role = "body", sizeDp = typeDp(spot.height, 0.32), weight = 500.0)
        }
        RoundButton(
            icon = "search",
            label = null,
            filled = true,
            diameter = height,
            description = text.get("board_widgets", "search"),
            onClick = { navigator.startSearch() },
        )
    }
}

/**
 * Wi-Fi, Bluetooth and Light as round buttons, then the battery as a pill that fills with
 * the charge. A button is ink while what it stands for is on. A tap runs what config.yaml
 * dashboard.status_buttons names: by default Android's Wi-Fi panel, its Bluetooth settings
 * and the Light presets menu.
 */
@Composable
fun StatusWidget(spot: WidgetSpot) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val run = rememberKeyRunner()
    val buttons = env.settings.launcher.dashboard.statusButtons
    val wifi = rememberWifiReading()
    val bluetooth = rememberBluetoothOn()
    val battery = rememberBatteryPercent()
    // Read when the launcher comes back to the front and after a menu closes, as the rail does.
    val wake = LocalWake.current
    var lightOn by remember { mutableStateOf(false) }
    LaunchedEffect(wake, navigator.menu) { lightOn = Onyx.lightOn(context) == true }

    val diameter = cellsDp(spot.height)
    // A menu opens under the widget, from its left edge.
    val tap = { key: String? -> key?.let { { run(it, spot.screenColumn, spot.screenRow + spot.height) } } }
    Row(spot.modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(cellsDp(0.5))) {
        RoundButton(
            icon = when {
                wifi.on && wifi.connected -> "wifi"
                wifi.on -> "wifinone"
                else -> "wifioff"
            },
            label = null,
            filled = wifi.on,
            diameter = diameter,
            description = text.get("board_widgets", "wifi"),
            onClick = tap(buttons["wifi"]),
        )
        RoundButton(
            icon = if (bluetooth == true) "bluetooth" else "bluetoothoff",
            label = null,
            filled = bluetooth == true,
            diameter = diameter,
            description = text.get("board_widgets", "bluetooth"),
            onClick = tap(buttons["bluetooth"]),
        )
        RoundButton(
            icon = "light",
            label = null,
            filled = lightOn,
            diameter = diameter,
            description = text.get("board_widgets", "light"),
            onClick = tap(buttons["light"]),
        )
        BatteryPill(battery, Modifier.weight(1f).fillMaxHeight())
    }
}

// The battery: an outlined pill with an ink bar as long as the charge, and the percentage on it.
@Composable
private fun BatteryPill(percent: Int?, modifier: Modifier) {
    val env = LocalLauncher.current
    val words = percent?.let { env.settings.text.get("header", "battery", mapOf("percent" to "$it")) } ?: ""
    val inset = cellsDp(0.3)
    BoxWithConstraints(
        modifier
            .outline(PillShape)
            .padding(inset)
            .semantics { contentDescription = env.settings.text.get("header", "battery_words", mapOf("percent" to "${percent ?: 0}")) },
    ) {
        val share = ((percent ?: 0) / 100f).coerceIn(0f, 1f)
        Box(Modifier.width(maxWidth * share).fillMaxHeight().background(env.colours.ink, PillShape))
        // The words stand on the bar while it is long enough to hold them, and on the paper after it when not.
        val onBar = share >= 0.35f
        // The words are half the pill's height; one dp of the pill is one dp of type.
        val size = (maxHeight * 0.5f).value.toDouble()
        Box(Modifier.fillMaxSize().padding(horizontal = cellsDp(0.6)), contentAlignment = Alignment.CenterStart) {
            LText(words, role = "numeral", color = if (onBar) env.colours.paper else env.colours.ink, sizeDp = size, weight = 800.0)
        }
    }
}

/** A blank panel: nothing but its tone. Set on ink, it fills a gap in a column of ink widgets, as the D4 board's black column. */
@Composable
fun PanelWidget(spot: WidgetSpot) {
    Box(spot.modifier.fillMaxWidth())
}
