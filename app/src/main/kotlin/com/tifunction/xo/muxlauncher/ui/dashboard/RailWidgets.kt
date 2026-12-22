package com.tifunction.xo.muxlauncher.ui.dashboard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.tifunction.xo.muxlauncher.apps.AppPins
import com.tifunction.xo.muxlauncher.apps.allPinned
import com.tifunction.xo.muxlauncher.apps.sortApps
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.apps.AppColumns
import com.tifunction.xo.muxlauncher.ui.apps.rememberAppGroups
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.home.RailMenuOpener
import com.tifunction.xo.muxlauncher.ui.home.RailNavButtons
import com.tifunction.xo.muxlauncher.ui.home.RailScreenButtons
import com.tifunction.xo.muxlauncher.ui.home.RailTopButtons
import com.tifunction.xo.muxlauncher.ui.logo.LogoGround
import com.tifunction.xo.muxlauncher.ui.logo.MuxLogo
import com.tifunction.xo.muxlauncher.ui.screen.LocalNavigator
import com.tifunction.xo.muxlauncher.ui.widgets.ArrowButton
import com.tifunction.xo.muxlauncher.ui.widgets.pageOf
import com.tifunction.xo.muxlauncher.ui.widgets.tap

// The widgets the owner asked for on 22 Dec 2026: the μx logo, which opens the rail menu (pin,
// show or hide the rail over a full-screen dashboard), the rail's three parts, and the app list.

/** The key of the menu the logo opens (config.yaml rail.menus). */
private const val RAIL_MODE_MENU = "rail_mode"

/** The μx logo, as the header draws it. A tap opens the Rail menu under it. */
@Composable
fun LogoWidget(spot: WidgetSpot) {
    val env = LocalLauncher.current
    val navigator = LocalNavigator.current
    val ink = spot.option("tone") == "ink"
    // The logo fills the widget's height less half a cell above and below.
    val heightPx = ((spot.height - 1).coerceAtLeast(1)) * env.cellPx
    Box(
        spot.modifier
            .tap { navigator.toggleMenuAt(RAIL_MODE_MENU, spot.screenColumn, spot.screenRow + spot.height) }
            .semantics { contentDescription = env.settings.text.get("rail_menus", RAIL_MODE_MENU) },
        contentAlignment = Alignment.Center,
    ) {
        MuxLogo(heightPx, if (ink) LogoGround.INK else LogoGround.PAPER)
    }
}

/**
 * One part of the rail as a widget: "top" the menus and shortcuts, "screens" the screen
 * buttons, "nav" Back, the page count, Next and New. The buttons run down the widget or
 * across it (the run option). A menu opens beside the button when they run down, on the side
 * with room for it, and under it when they run across.
 */
@Composable
fun RailWidget(spot: WidgetSpot, part: String) {
    val env = LocalLauncher.current
    val navigator = LocalNavigator.current
    val across = spot.option("run") == "across"
    val menuWidth = env.settings.launcher.rail.menuWidth
    val screenColumns = if (spot.landscape) env.settings.grid.landscape.columns else env.settings.grid.portrait.columns
    val opener: RailMenuOpener = { key, _, offset ->
        if (across) {
            navigator.toggleMenuAt(key, spot.screenColumn + offset, spot.screenRow + spot.height)
        } else {
            val right = spot.screenColumn + spot.width
            val column = if (right + menuWidth - 1 <= screenColumns) right else spot.screenColumn - menuWidth
            navigator.toggleMenuAt(key, column, spot.screenRow + offset)
        }
    }
    val buttons: @Composable () -> Unit = {
        when (part) {
            "top" -> RailTopButtons(across, opener)
            "screens" -> RailScreenButtons(navigator.screen, { navigator.go(it) }, across)
            else -> RailNavButtons(across, opener)
        }
    }
    if (across) {
        Row(spot.modifier.clipToBounds()) { buttons() }
    } else {
        Column(spot.modifier.clipToBounds()) { buttons() }
    }
}

/**
 * Apps in columns about 13 cells wide, with no rules between the rows: every app by name,
 * with the letter each is listed under at the left of its column, or the pinned apps in the
 * order they were pinned. When they do not all fit, the last row turns the page.
 */
@Composable
fun AppListWidget(spot: WidgetSpot) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val groups = rememberAppGroups()
    val pinnedOnly = spot.option("apps") == "pinned"
    val all = groups.orEmpty().flatMap { it.apps }.distinct()
    val apps = if (pinnedOnly) {
        allPinned(env.settings.launcher.apps.pinned, AppPins.held(LocalContext.current)).mapNotNull { name -> all.firstOrNull { it.packageName == name } }
    } else {
        sortApps(all, "name", emptyMap())
    }
    val columns = ((spot.width + 1) / APP_COLUMN).coerceAtLeast(1)
    val width = (spot.width + 1) / columns - 1
    val allRows = spot.height / 2
    val rows = if (apps.size > columns * allRows) allRows - 1 else allRows
    if (rows < 1) return
    var page by rememberSaveable(spot.placement.id) { mutableIntStateOf(1) }
    val shown = pageOf(apps, page, columns * rows)

    if (groups != null && apps.isEmpty()) {
        LText(text.get("apps", if (pinnedOnly) "empty" else "none"), role = "body", modifier = Modifier.cell(spot.column, spot.row, spot.width, 2))
    }
    AppColumns(shown.items, spot.column, spot.row, columns, width, rows, letters = !pinnedOnly, markPinned = !pinnedOnly)
    if (shown.pages > 1) {
        val pagerRow = spot.row + 2 * rows
        Box(Modifier.cell(spot.column, pagerRow, 2, 2), contentAlignment = Alignment.Center) {
            ArrowButton("prev", text.get("apps", "previous")) { page = if (shown.page <= 1) shown.pages else shown.page - 1 }
        }
        Box(Modifier.cell(spot.column + 2, pagerRow, spot.width - 4, 2), contentAlignment = Alignment.Center) {
            LText(text.get("rail", "page", mapOf("page" to "${shown.page}", "pages" to "${shown.pages}")), role = "label")
        }
        Box(Modifier.cell(spot.column + spot.width - 2, pagerRow, 2, 2), contentAlignment = Alignment.Center) {
            ArrowButton("fwd", text.get("apps", "next")) { page = if (shown.page >= shown.pages) 1 else shown.page + 1 }
        }
    }
}

// About 13 cells to a column of apps, and a cell between columns, as on the All apps screen.
private const val APP_COLUMN = 14
