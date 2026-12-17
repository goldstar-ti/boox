package com.tifunction.xo.muxlauncher.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.apps.AppEntry
import com.tifunction.xo.muxlauncher.notes.BooxNotes
import com.tifunction.xo.muxlauncher.notes.Notebook
import com.tifunction.xo.muxlauncher.notes.recentFirst
import com.tifunction.xo.muxlauncher.search.searchFor
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.apps.AppRow
import com.tifunction.xo.muxlauncher.ui.apps.rememberAppGroups
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.home.NotebookLoad
import com.tifunction.xo.muxlauncher.ui.home.rememberNotebooks
import com.tifunction.xo.muxlauncher.ui.home.startSafely
import com.tifunction.xo.muxlauncher.ui.home.tileMeta
import com.tifunction.xo.muxlauncher.ui.screen.LocalNavigator
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.screen.ShowOnRail
import com.tifunction.xo.muxlauncher.ui.screen.turnPage
import com.tifunction.xo.muxlauncher.ui.widgets.ViewTitle
import com.tifunction.xo.muxlauncher.ui.widgets.pageOf
import com.tifunction.xo.muxlauncher.ui.ruleTop
import com.tifunction.xo.muxlauncher.ui.widgets.tap
import java.time.LocalDate
import java.time.ZoneId

/**
 * What the header's search field finds: notebooks on the left, apps on the right, each a
 * column of rows of 2 cells with its own pager. It takes the place of the screen while the
 * field holds anything. Opening a result clears the search, so the launcher is back on its
 * screen when the owner returns.
 */
@Composable
fun SearchScreen(area: ScreenArea, query: String) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val wrap = env.settings.launcher.paging.wrap

    val rows = (rememberNotebooks() as? NotebookLoad.Read)?.rows.orEmpty()
    val notebooks = searchFor(recentFirst(rows), query) { it.title }
    val allApps = rememberAppGroups().orEmpty().flatMap { it.apps }.distinct().sortedBy { it.label.lowercase() }
    val apps = searchFor(allApps, query) { it.label }

    // Two columns with a gutter cell between them.
    val leftWidth = (area.columns - 1) / 2
    val rightColumn = area.firstColumn + leftWidth + 1
    val rightWidth = area.lastColumn - rightColumn + 1
    val firstRow = area.firstRow + 2
    val perPage = maxOf(1, (area.lastRow - firstRow + 1) / 2)

    var notebookPage by remember(query) { mutableIntStateOf(1) }
    var appPage by remember(query) { mutableIntStateOf(1) }
    val shownNotebooks = pageOf(notebooks, notebookPage, perPage)
    val shownApps = pageOf(apps, appPage, perPage)

    // The rail turns the notebooks, which take the most room on Home too.
    ShowOnRail(shownNotebooks.page, shownNotebooks.pages) { notebookPage = it }

    ResultsTitle(
        title = text.get("search", "notebooks"),
        count = notebooks.size,
        page = shownNotebooks.page,
        pages = shownNotebooks.pages,
        onTurn = { notebookPage = turnPage(shownNotebooks.page, shownNotebooks.pages, it, wrap) },
        modifier = Modifier.cell(area.firstColumn, area.firstRow, leftWidth, 2),
    )
    ResultsTitle(
        title = text.get("search", "apps"),
        count = apps.size,
        page = shownApps.page,
        pages = shownApps.pages,
        onTurn = { appPage = turnPage(shownApps.page, shownApps.pages, it, wrap) },
        modifier = Modifier.cell(rightColumn, area.firstRow, area.titleWidth(rightColumn), 2),
    )

    if (notebooks.isEmpty()) {
        LText(text.get("search", "none", mapOf("query" to query.trim())), role = "body", modifier = Modifier.cell(area.firstColumn, firstRow, leftWidth, 2))
    }
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    shownNotebooks.items.forEachIndexed { index, notebook ->
        NotebookResult(
            notebook = notebook,
            note = folderOf(rows, notebook) ?: tileMeta(notebook, today, zone),
            onClick = {
                navigator.query = ""
                context.startSafely(BooxNotes.openIntent(notebook))
            },
            modifier = Modifier.cell(area.firstColumn, firstRow + 2 * index, leftWidth, 2),
        )
    }

    if (apps.isEmpty()) {
        LText(text.get("search", "none", mapOf("query" to query.trim())), role = "body", modifier = Modifier.cell(rightColumn, firstRow, rightWidth, 2))
    }
    shownApps.items.forEachIndexed { index, app: AppEntry ->
        AppRow(app, Modifier.cell(rightColumn, firstRow + 2 * index, rightWidth, 2), onOpened = { navigator.query = "" })
    }
}

// A column's title: its name, then the count, or a pager when there is more than a page.
@Composable
private fun ResultsTitle(title: String, count: Int, page: Int, pages: Int, onTurn: (Int) -> Unit, modifier: Modifier) {
    val text = LocalLauncher.current.settings.text
    ViewTitle(
        title = title,
        right = if (pages > 1) text.get("search", "page", mapOf("page" to "$page", "pages" to "$pages")) else "$count",
        previousLabel = text.get("search", "previous"),
        nextLabel = text.get("search", "next"),
        onPrevious = if (pages > 1) ({ onTurn(-1) }) else null,
        onNext = if (pages > 1) ({ onTurn(1) }) else null,
        modifier = modifier,
    )
}

// A notebook found: its title, with its folder on the right, or its pages and date in the root folder.
@Composable
private fun NotebookResult(notebook: Notebook, note: String, onClick: () -> Unit, modifier: Modifier) {
    val env = LocalLauncher.current
    Row(
        modifier.ruleTop(env.rules.row, env.colours.ink).tap(onClick).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LText(notebook.title, role = "body", modifier = Modifier.weight(1f))
        LText(note, role = "meta")
    }
}

// The name of the folder a notebook is in, or null for the root folder.
private fun folderOf(rows: List<Notebook>, notebook: Notebook): String? =
    notebook.parentId?.let { id -> rows.firstOrNull { it.id == id }?.title }
