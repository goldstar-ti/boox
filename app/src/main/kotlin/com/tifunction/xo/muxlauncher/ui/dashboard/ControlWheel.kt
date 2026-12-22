package com.tifunction.xo.muxlauncher.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.tifunction.xo.muxlauncher.dashboard.WheelSlot
import com.tifunction.xo.muxlauncher.dashboard.ringAngles
import com.tifunction.xo.muxlauncher.dashboard.wheelSlot
import com.tifunction.xo.muxlauncher.eink.Onyx
import com.tifunction.xo.muxlauncher.eink.refreshModes
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.home.RailScreen
import com.tifunction.xo.muxlauncher.ui.home.startQuickNotebook
import com.tifunction.xo.muxlauncher.ui.screen.ExtraScreen
import com.tifunction.xo.muxlauncher.ui.screen.LocalNavigator
import com.tifunction.xo.muxlauncher.ui.screen.LocalRailPaging
import com.tifunction.xo.muxlauncher.ui.screen.LocalWake
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

// The control wheel of the D boards: the rail as a round cluster. Buttons stand round a ring,
// and a thick diagonal bar crosses the middle with round buttons along it and a larger button
// at each end. What each button runs is config.yaml launcher.dashboard.wheel, read by
// dashboard/Wheel.kt. The sizes below are the D1 board's, as shares of the wheel's side
// (306 board pixels), so the wheel keeps its shape at any size.

private const val RING_RADIUS = 129f / 306f     // from the centre to a ring button's centre
private const val RING_BUTTON = 48f / 306f      // a ring button's diameter
private const val BAR_REACH = 52f / 306f        // from the centre to each end of the bar, along each axis
private const val BAR_WIDTH = 49f / 306f        // the bar's thickness
private const val BAR_BUTTON = 36f / 306f       // a button on the bar
private const val END_OFFSET = 42f / 306f       // from the centre to an end button, along each axis
private const val END_BUTTON = 62f / 306f       // an end button

/** What a wheel button shows and does, worked out from its slot. */
private class WheelButton(
    val icon: String?,
    val label: String,
    val description: String,
    val filled: Boolean,
    // Null for a button that only shows something (the page count).
    val onClick: ((column: Int, row: Int) -> Unit)?,
)

@Composable
fun ControlWheel(spot: WidgetSpot) {
    val env = LocalLauncher.current
    val settings = env.settings
    val text = settings.text
    val rail = settings.launcher.rail
    val wheel = settings.launcher.dashboard.wheel
    val navigator = LocalNavigator.current
    val paging = LocalRailPaging.current
    val context = LocalContext.current
    val run = rememberKeyRunner()
    val wrap = settings.launcher.paging.wrap

    // The refresh mode in use, for the label of a refresh menu, read as the rail reads it.
    val wake = LocalWake.current
    var mode by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(wake, navigator.menu) { mode = Onyx.refreshMode() }

    fun button(key: String): WheelButton? {
        val slot = wheelSlot(key, rail.menus.keys, settings.launcher.shortcuts.keys) ?: return null
        return when (slot) {
            WheelSlot.Empty -> null
            is WheelSlot.Screen -> {
                val screen = RailScreen.entries.first { it.name.lowercase() == slot.key }
                WheelButton(screen.icon, text.get("mux", screen.textKey), text.get("mux", screen.textKey), navigator.screen == screen) { _, _ -> navigator.go(screen) }
            }
            is WheelSlot.Page -> {
                val page = paging.current
                when (slot.delta) {
                    0 -> WheelButton(null, text.get("rail", "page", mapOf("page" to "${page?.page ?: 1}", "pages" to "${page?.pages ?: 1}")), "", false, null)
                    -1 -> WheelButton("back", text.get("rail", "back"), text.get("rail", "previous_page"), false, page?.let { { _, _ -> paging.turn(-1, wrap) } })
                    else -> WheelButton("next", text.get("rail", "next"), text.get("rail", "next_page"), false, page?.let { { _, _ -> paging.turn(1, wrap) } })
                }
            }
            WheelSlot.New -> WheelButton("new", text.get("board_widgets", "wheel_new_short"), text.get("rail", "new_long"), true) { column, row ->
                when {
                    rail.newButton.isNotEmpty() -> run(rail.newButton, column, row)
                    settings.launcher.notebooks.nameBuilder -> navigator.open(ExtraScreen.NewNotebook("pen"))
                    else -> context.startQuickNotebook(settings.taxonomy)
                }
            }
            WheelSlot.Chrome -> WheelButton("prev", text.get("board_widgets", "wheel_chrome_short"), text.get("dashboard", "show_chrome"), false) { _, _ ->
                navigator.closeMenu()
                navigator.chromeShown = true
            }
            is WheelSlot.Menu -> {
                val menu = rail.menus.getValue(slot.key)
                val kinds = menu.items.map { settings.launcher.shortcuts.getValue(it).open }.distinct()
                val label = if (kinds == listOf("refresh")) {
                    text.get("refresh_modes", mode?.takeIf { it in refreshModes } ?: settings.launcher.eink.homeRefresh)
                } else {
                    text.get("rail_menus", slot.key)
                }
                WheelButton(menu.icon, label, text.get("rail", "menu_open", mapOf("menu" to text.get("rail_menus", slot.key))), true) { column, row -> run(slot.key, column, row) }
            }
            is WheelSlot.Shortcut -> WheelButton(
                wheel.icons[slot.key] ?: rail.icons.getValue(slot.key),
                text.get("shortcuts", "${slot.key}_short"),
                text.get("shortcuts", slot.key),
                true,
            ) { column, row -> run(slot.key, column, row) }
        }
    }

    val ringButtons = wheel.ring.map { button(it) }
    val barButtons = wheel.bar.map { button(it) }
    val endButtons = wheel.ends.map { button(it) }
    val angles = ringAngles(wheel.ring.size, wheel.startAngle)
    val density = LocalDensity.current
    val ink = env.colours.ink

    BoxWithConstraints(spot.modifier) {
        val side = minOf(maxWidth, maxHeight)
        val cx = maxWidth / 2
        val cy = maxHeight / 2

        // A menu opens beside the button that opened it: [x] and [y] are the button's right
        // edge and top in the widget, turned into the screen's cells.
        fun cellOf(x: Dp, y: Dp): Pair<Int, Int> = with(density) {
            spot.screenColumn + floor(x.toPx() / env.cellPx).toInt() to spot.screenRow + floor(y.toPx() / env.cellPx).toInt()
        }

        @Composable
        fun place(b: WheelButton?, x: Dp, y: Dp, diameter: Dp, shape: Shape = CircleShape) {
            if (b == null) return
            val modifier = Modifier.offset(x - diameter / 2, y - diameter / 2)
            if (b.onClick == null && b.icon == null) {
                // The page count: words alone, centred on the place.
                Box(modifier.size(diameter), contentAlignment = Alignment.Center) { LText(b.label, role = "label", sizeDp = 13.0) }
                return
            }
            val (column, row) = cellOf(x + diameter / 2, y - diameter / 2)
            RoundButton(
                icon = b.icon,
                label = b.label,
                filled = b.filled,
                diameter = diameter,
                description = b.description,
                onClick = b.onClick?.let { click -> { click(column, row) } },
                modifier = modifier,
                shape = shape,
            )
        }

        // The bar, drawn first so its buttons lie on it.
        val reach = side * BAR_REACH
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(cx.toPx(), cy.toPx())
            val r = reach.toPx()
            drawLine(ink, Offset(c.x - r, c.y + r), Offset(c.x + r, c.y - r), strokeWidth = (side * BAR_WIDTH).toPx(), cap = StrokeCap.Round)
        }

        // The ring, clockwise from the start angle.
        val ringRadius = side * RING_RADIUS
        ringButtons.forEachIndexed { i, b ->
            val a = Math.toRadians(angles[i])
            place(b, cx + ringRadius * cos(a).toFloat(), cy + ringRadius * sin(a).toFloat(), side * RING_BUTTON)
        }

        // Along the bar, from its lower left end to its upper right, spread evenly. Drawn in
        // paper with ink marks, as on the board: the inverse of the bar under them.
        val count = barButtons.size
        barButtons.forEachIndexed { i, b ->
            val t = if (count == 1) 0f else -1f + 2f * i / (count - 1)
            val d = reach * t
            place(b?.let { WheelButton(it.icon, "", it.description, false, it.onClick) }, cx + d, cy - d, side * BAR_BUTTON)
        }

        // The two ends: upper left and lower right, each with its sharp corner towards the middle.
        val end = side * END_OFFSET
        val round = 50
        place(endButtons.getOrNull(0)?.let { WheelButton(it.icon, "", it.description, true, it.onClick) }, cx - end, cy - end, side * END_BUTTON,
            RoundedCornerShape(topStartPercent = round, topEndPercent = round, bottomEndPercent = 0, bottomStartPercent = round))
        place(endButtons.getOrNull(1)?.let { WheelButton(it.icon, "", it.description, true, it.onClick) }, cx + end, cy + end, side * END_BUTTON,
            RoundedCornerShape(topStartPercent = 0, topEndPercent = round, bottomEndPercent = round, bottomStartPercent = round))
    }
}
