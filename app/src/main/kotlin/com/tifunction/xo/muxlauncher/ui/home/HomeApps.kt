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
import com.tifunction.xo.muxlauncher.apps.AppGroup
import com.tifunction.xo.muxlauncher.apps.fitGroups
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.apps.AppRow
import com.tifunction.xo.muxlauncher.ui.apps.GroupTitle
import com.tifunction.xo.muxlauncher.ui.apps.rememberAppGroups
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
    val columns: List<List<AppGroup>> = if (place.columns.size == 2) {
        listOf(groups.take(1), groups.drop(1))
    } else {
        listOf(groups)
    }
    columns.forEachIndexed { index, inColumn ->
        val (column, width) = place.columns[index]
        val wanted = inColumn.map { minOf(it.apps.size, if (body.area.landscape) it.rowsLandscape else it.rowsPortrait) }
        val fits = fitGroups(place.lastRow - place.firstRow + 1, wanted)
        var row = place.firstRow
        inColumn.forEachIndexed { at, group ->
            val rows = fits[at] ?: return@forEachIndexed
            GroupTitle(group, onOpen = { navigator.open(ExtraScreen.Apps(group.id)) }, modifier = Modifier.cell(column, row, width, 2))
            group.apps.take(rows).forEachIndexed { n, app ->
                AppRow(app, Modifier.cell(column, row + 2 + 2 * n, width, 2))
            }
            row += 2 + 2 * rows
        }
    }
}
