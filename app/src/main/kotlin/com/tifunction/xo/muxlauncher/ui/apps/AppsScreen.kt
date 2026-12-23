package com.tifunction.xo.muxlauncher.ui.apps

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.tifunction.xo.muxlauncher.apps.AppPins
import com.tifunction.xo.muxlauncher.apps.allPinned
import com.tifunction.xo.muxlauncher.apps.sortApps
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.screen.ExtraScreen
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.screen.ShowOnRail
import com.tifunction.xo.muxlauncher.ui.screen.turnPage
import com.tifunction.xo.muxlauncher.ui.widgets.TabButton
import com.tifunction.xo.muxlauncher.ui.widgets.ViewTitle
import com.tifunction.xo.muxlauncher.ui.widgets.pageOf

/** Columns of app rows on the All apps screen: how many, how wide, and rows in each. Pure, for the tests. */
data class AppGrid(val columns: Int, val width: Int, val rows: Int)

// A column is about 13 cells wide with a cell between columns: 4 in portrait, 5 in landscape.
fun appGrid(area: ScreenArea, top: Int): AppGrid {
    val columns = (area.columns + 1) / 14
    return AppGrid(columns = columns, width = (area.columns + 1) / columns - 1, rows = (area.lastRow - top + 1) / 2)
}

/**
 * All apps, in the order config.yaml apps.sort_all names, paged: a tab for the pinned apps, one for every app and one for each group, then columns of app
 * rows. Nothing scrolls; the arrows by the title turn the page. Opened from Home with the
 * whole list or with one group chosen.
 */
@Composable
fun AppsScreen(area: ScreenArea, group: String?) {
    val text = LocalLauncher.current.settings.text
    val groups = rememberAppGroups()
    var chosen by remember(group) { mutableStateOf(group) }
    var page by remember(chosen) { mutableIntStateOf(1) }

    // config.yaml apps.sort_all: by name, the last opened first, or the most opened first.
    val order = LocalLauncher.current.settings.launcher.apps.sortAll
    val uses = rememberAppUses()
    val all = groups.orEmpty().flatMap { it.apps }.distinct()
    val shownGroup = groups?.firstOrNull { it.id == chosen }
    // The Pinned tab: the apps pinned in config.yaml, then those pinned by hand, in that order.
    val showPinned = chosen == ExtraScreen.Apps.PINNED
    val pinned = allPinned(LocalLauncher.current.settings.launcher.apps.pinned, AppPins.held(LocalContext.current))
    val apps = if (showPinned) {
        pinned.mapNotNull { name -> all.firstOrNull { it.packageName == name } }
    } else {
        sortApps(shownGroup?.apps ?: all, order, uses)
    }
    val top = area.firstRow + 4
    val grid = appGrid(area, top)
    val shown = pageOf(apps, page, grid.columns * grid.rows)
    val wrap = LocalLauncher.current.settings.launcher.paging.wrap

    ShowOnRail(shown.page, shown.pages) { page = it }

    ViewTitle(
        title = if (showPinned) text.get("apps", "title") else shownGroup?.label ?: text.get("apps", "all"),
        right = if (shown.pages > 1) "${shown.page} / ${shown.pages}" else "${apps.size}",
        modifier = Modifier.cell(area.firstColumn, area.firstRow, area.titleWidth(area.firstColumn), 2),
        previousLabel = text.get("apps", "previous"),
        nextLabel = text.get("apps", "next"),
        onPrevious = if (shown.pages > 1) ({ page = turnPage(shown.page, shown.pages, -1, wrap) }) else null,
        onNext = if (shown.pages > 1) ({ page = turnPage(shown.page, shown.pages, 1, wrap) }) else null,
    )

    // Tabs: the pinned apps, every app, then each group. 8 cells each with a cell between.
    val tabs = listOf<Pair<String?, String>>(
        ExtraScreen.Apps.PINNED to text.get("apps", "pinned_tab"),
        null to text.get("apps", "everything"),
    ) + groups.orEmpty().map { it.id to it.label }
    tabs.forEachIndexed { index, (id, label) ->
        TabButton(label, selected = chosen == id, onClick = { chosen = id }, modifier = Modifier.cell(area.firstColumn + 9 * index, area.firstRow + 2, 8, 2))
    }

    if (groups != null && apps.isEmpty()) {
        LText(text.get("apps", if (showPinned) "empty" else "none"), role = "body", modifier = Modifier.cell(area.firstColumn, top, area.columns, 2))
    }
    // No rules between the rows (owner, 22 Dec 2026). Sorted by name, each column has the
    // letters at its left; the Pinned tab, which holds only pinned apps, has no Pinned marks.
    AppColumns(
        apps = shown.items,
        firstColumn = area.firstColumn,
        firstRow = top,
        columns = grid.columns,
        width = grid.width,
        rows = grid.rows,
        letters = !showPinned && order == "name",
        markPinned = !showPinned,
    )
}
