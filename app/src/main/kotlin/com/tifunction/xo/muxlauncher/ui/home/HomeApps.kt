package com.tifunction.xo.muxlauncher.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.apps.AppEntry
import com.tifunction.xo.muxlauncher.apps.AppGroup
import com.tifunction.xo.muxlauncher.apps.cutGroup
import com.tifunction.xo.muxlauncher.apps.AppPins
import com.tifunction.xo.muxlauncher.apps.allPinned
import androidx.compose.ui.platform.LocalContext
import com.tifunction.xo.muxlauncher.apps.fitGroups
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.apps.AppRow
import com.tifunction.xo.muxlauncher.ui.apps.GroupTitle
import com.tifunction.xo.muxlauncher.ui.apps.rememberAppGroups
import com.tifunction.xo.muxlauncher.ui.apps.rememberAppUses
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.icons.ChromeIcon
import com.tifunction.xo.muxlauncher.ui.screen.ExtraScreen
import com.tifunction.xo.muxlauncher.ui.screen.LocalNavigator
import com.tifunction.xo.muxlauncher.ui.widgets.TabButton
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp
import com.tifunction.xo.muxlauncher.ui.widgets.tap

/**
 * The app groups on Home, from the C3 Home boards. Portrait: an Apps title with All apps on
 * its right, then the first group (Boox) in the left column and the others in the right.
 * Landscape: an All apps button, then every group in one column. Each group shows as many of
 * its apps as config.yaml asks (rows_portrait, rows_landscape) and the cells allow.
 * config.yaml apps.group_layout can show the titles only (collapsed) or one group at a time (tabs).
 */
@Composable
fun HomeApps(body: HomeBody) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val navigator = LocalNavigator.current
    val place = body.apps
    val openAll = { navigator.open(ExtraScreen.Apps(null)) }

    if (body.area.landscape) {
        val (column, width) = place.columns.single()
        TabButton(text.get("apps", "all"), selected = false, onClick = openAll, modifier = Modifier.cell(column, place.titleRow, width, 2))
    } else {
        Row(
            Modifier.cell(body.notebooksColumn, place.titleRow, body.notebooksWidth, 2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LText(text.get("apps", "heading"), role = "heading", modifier = Modifier.weight(1f))
            Row(Modifier.tap(openAll), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                LText(text.get("apps", "all"), role = "button")
                ChromeIcon("fwd", env.cellPx, env.settings.launcher.icons.tablerStroke, Color.Black)
            }
        }
    }

    val groups = rememberAppGroups() ?: return
    if (groups.isEmpty()) return
    val config = env.settings.launcher.apps
    val uses = rememberAppUses()
    val landscape = body.area.landscape
    // The apps a group shows in [rows] rows: all of them by name if they fit, otherwise the
    // ones config.yaml apps.group_order_when_cut puts first.
    val pinned = allPinned(config.pinned, AppPins.held(LocalContext.current))
    val showApps = { group: AppGroup, rows: Int -> cutGroup(group.apps, rows, config.groupOrderWhenCut, pinned, uses) }

    if (config.groupLayout == "tabs") {
        AppTabs(body, groups, showApps)
        return
    }

    // stacked: each group's title, then its apps. collapsed: the titles only; each opens its group.
    val columns: List<List<AppGroup>> = if (place.columns.size == 2) {
        listOf(groups.take(1), groups.drop(1))
    } else {
        listOf(groups)
    }
    columns.forEachIndexed { index, inColumn ->
        val (column, width) = place.columns[index]
        val wanted = inColumn.map {
            if (config.groupLayout == "collapsed") 0 else minOf(it.apps.size, if (landscape) it.rowsLandscape else it.rowsPortrait)
        }
        val fits = fitGroups(place.lastRow - place.firstRow + 1, wanted)
        var row = place.firstRow
        inColumn.forEachIndexed { at, group ->
            val rows = fits[at] ?: return@forEachIndexed
            GroupTitle(group, onOpen = { navigator.open(ExtraScreen.Apps(group.id)) }, modifier = Modifier.cell(column, row, width, 2))
            showApps(group, rows).forEachIndexed { n, app ->
                AppRow(app, Modifier.cell(column, row + 2 + 2 * n, width, 2))
            }
            row += 2 + 2 * rows
        }
    }
}

/**
 * config.yaml apps.group_layout: tabs. One group at a time, picked by a tab, with its apps
 * filling the space the groups would share. Portrait puts the tabs side by side over both
 * columns; landscape, whose column is too narrow for that, puts one tab on each row.
 * Tapping the chosen tab again opens the whole group.
 */
@Composable
private fun AppTabs(body: HomeBody, groups: List<AppGroup>, showApps: (AppGroup, Int) -> List<AppEntry>) {
    val navigator = LocalNavigator.current
    val place = body.apps
    var chosen by rememberSaveable { mutableStateOf(groups.first().id) }
    val group = groups.firstOrNull { it.id == chosen } ?: groups.first()
    val onTab = { tab: AppGroup ->
        if (tab.id == group.id) navigator.open(ExtraScreen.Apps(tab.id)) else chosen = tab.id
    }

    val appsRow: Int
    if (body.area.landscape) {
        val (column, width) = place.columns.single()
        groups.forEachIndexed { index, tab ->
            TabButton(tab.label, selected = tab.id == group.id, onClick = { onTab(tab) }, modifier = Modifier.cell(column, place.firstRow + 2 * index, width, 2))
        }
        appsRow = place.firstRow + 2 * groups.size
    } else {
        val first = place.columns.first().first
        val (lastColumn, lastWidth) = place.columns.last()
        val span = lastColumn + lastWidth - first
        val tabWidth = (span + 1) / groups.size - 1
        groups.forEachIndexed { index, tab ->
            TabButton(tab.label, selected = tab.id == group.id, onClick = { onTab(tab) }, modifier = Modifier.cell(first + (tabWidth + 1) * index, place.firstRow, tabWidth, 2))
        }
        appsRow = place.firstRow + 2
    }

    // The chosen group's apps, down the first column, then the next.
    val perColumn = maxOf(0, (place.lastRow - appsRow + 1) / 2)
    showApps(group, perColumn * place.columns.size).forEachIndexed { index, app ->
        val (column, width) = place.columns[index / perColumn]
        AppRow(app, Modifier.cell(column, appsRow + 2 * (index % perColumn), width, 2))
    }
}
