package com.tifunction.xo.muxlauncher.ui.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.notes.BooxNotes
import com.tifunction.xo.muxlauncher.notes.Notebook
import com.tifunction.xo.muxlauncher.notes.fillStamps
import com.tifunction.xo.muxlauncher.notes.metaKey
import com.tifunction.xo.muxlauncher.notes.FOLDER_TYPE
import com.tifunction.xo.muxlauncher.notes.NOTEBOOK_TYPE
import com.tifunction.xo.muxlauncher.notes.Thumbnails
import com.tifunction.xo.muxlauncher.notes.favourites
import com.tifunction.xo.muxlauncher.notes.folderContents
import com.tifunction.xo.muxlauncher.notes.recentFirst
import com.tifunction.xo.muxlauncher.settings.TaxonomyConfig
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.icons.ChromeIcon
import com.tifunction.xo.muxlauncher.ui.ruleBox
import com.tifunction.xo.muxlauncher.ui.ruleStart
import com.tifunction.xo.muxlauncher.ui.screen.LocalWake
import com.tifunction.xo.muxlauncher.ui.screen.ShowOnRail
import com.tifunction.xo.muxlauncher.ui.screen.turnPage
import com.tifunction.xo.muxlauncher.ui.widgets.ViewTitle
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp
import com.tifunction.xo.muxlauncher.ui.widgets.pageOf
import com.tifunction.xo.muxlauncher.ui.widgets.perPage
import com.tifunction.xo.muxlauncher.ui.widgets.TabButton
import com.tifunction.xo.muxlauncher.ui.screen.ExtraScreen
import com.tifunction.xo.muxlauncher.ui.screen.LocalNavigator
import com.tifunction.xo.muxlauncher.ui.widgets.tap
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What reading the Notes table gave: still reading, could not read it, or the rows. */
sealed interface NotebookLoad {
    data object Reading : NotebookLoad
    data object Failed : NotebookLoad
    data class Read(val rows: List<Notebook>) : NotebookLoad
}

/**
 * The notebook table, read again each time the launcher comes back to the front, so a
 * notebook written in Notes moves to the top when the owner returns.
 */
@Composable
fun rememberNotebooks(): NotebookLoad {
    val context = LocalContext.current
    val wake = LocalWake.current
    val load by produceState<NotebookLoad>(NotebookLoad.Reading, wake) {
        // A content provider query is disk work, so it runs off the main thread.
        val rows = withContext(Dispatchers.IO) { BooxNotes.list(context.contentResolver) }
        value = if (rows == null) NotebookLoad.Failed else NotebookLoad.Read(rows)
    }
    return load
}

/**
 * The Notebooks view on Home, from the C3 Home boards: a title with a pager, the tabs,
 * tiles 3 across, and the New group under them. Recent lists every notebook, Pinned the
 * Notes favourites, and Folders one folder at a time: a folder tile opens it, and tapping
 * Folders again goes back to the root.
 */
@Composable
fun NotebooksView(body: HomeBody) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val context = LocalContext.current
    val load = rememberNotebooks()

    // config.yaml notebooks.default_tab: the tab Home opens on.
    var tab by rememberSaveable { mutableStateOf(env.settings.launcher.notebooks.defaultTab) }
    var page by rememberSaveable { mutableIntStateOf(1) }
    var folderId by rememberSaveable { mutableStateOf<String?>(null) }

    val all = (load as? NotebookLoad.Read)?.rows.orEmpty()
    val listed = when (tab) {
        "pinned" -> favourites(all)
        "folders" -> folderContents(all, folderId)
        else -> recentFirst(all)
    }
    val folderName = folderId?.let { id -> all.firstOrNull { it.id == id }?.title }
    val shown = pageOf(listed, page, perPage(env.settings.launcher.paging.notebooksPerPage, body.tiles.rows * 3))

    val wrap = env.settings.launcher.paging.wrap
    // The rail's Back and Next, and the volume keys, turn the notebooks on Home.
    ShowOnRail(shown.page, shown.pages) { page = it }

    ViewTitle(
        title = if (tab == "folders" && folderName != null) folderName else text.get("notebooks", "title"),
        right = text.get("notebooks", "page", mapOf("page" to "${shown.page}", "pages" to "${shown.pages}")),
        previousLabel = text.get("notebooks", "previous"),
        nextLabel = text.get("notebooks", "next"),
        onPrevious = { page = turnPage(shown.page, shown.pages, -1, wrap) },
        onNext = { page = turnPage(shown.page, shown.pages, 1, wrap) },
        modifier = Modifier.cell(body.notebooksColumn, body.titleRow, body.notebooksWidth, 2),
    )

    listOf("recent", "pinned", "folders").forEachIndexed { index, key ->
        TabButton(
            label = text.get("notebooks", "tab_$key"),
            selected = tab == key,
            onClick = { tab = key; page = 1; folderId = null },
            modifier = Modifier.cell(body.notebooksColumn + 7 * index, body.tabsRow, 6, 2),
        )
    }

    // A line in place of the tiles when there is nothing to show.
    val message = when {
        load is NotebookLoad.Failed -> text.get("notebooks", "unavailable")
        load is NotebookLoad.Read && tab == "pinned" && listed.isEmpty() -> text.get("notebooks", "no_pinned")
        load is NotebookLoad.Read && listed.isEmpty() -> text.get("notebooks", "empty")
        else -> null
    }
    if (message != null) {
        Box(Modifier.cell(body.notebooksColumn, body.tilesRow, body.notebooksWidth, 2), contentAlignment = Alignment.CenterStart) {
            LText(message, role = "body")
        }
    }

    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    shown.items.forEachIndexed { index, notebook ->
        NotebookTile(
            notebook = notebook,
            meta = if (notebook.type == FOLDER_TYPE) text.get("notebooks", "folder") else tileMeta(notebook, today, zone),
            gapCells = body.tiles.pitch - 10,
            onClick = {
                if (notebook.type == FOLDER_TYPE) {
                    folderId = notebook.id
                    page = 1
                } else {
                    context.startSafely(BooxNotes.openIntent(notebook))
                }
            },
            modifier = Modifier.cell(
                body.notebooksColumn + 7 * (index % 3),
                body.tilesRow + body.tiles.pitch * (index / 3),
                6,
                body.tiles.pitch,
            ),
        )
    }

    NewGroup(
        onQuick = { context.startQuickNotebook(env.settings.taxonomy) },
        modifier = Modifier.cell(body.notebooksColumn, body.newRow, body.notebooksWidth, 2),
    )
}

/** "14 pages, 08:10", "31 pages, Sat" or "7 pages, 8 Dec", from text.yaml. */
@Composable
internal fun tileMeta(notebook: Notebook, today: LocalDate, zone: ZoneId): String {
    val text = LocalLauncher.current.settings.text
    val updated = notebook.updated(zone)
    val key = metaKey(updated.toLocalDate(), today)
    return text.get(
        "notebooks",
        key,
        when (key) {
            "meta_today" -> mapOf("count" to "${notebook.pageCount}", "time" to updated.format(DateTimeFormatter.ofPattern("HH:mm")))
            "meta_this_week" -> mapOf("count" to "${notebook.pageCount}", "weekday" to updated.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH))
            else -> mapOf(
                "count" to "${notebook.pageCount}",
                "day" to "${updated.dayOfMonth}",
                "month" to updated.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
            )
        },
    )
}

/**
 * A notebook tile: a clear cell (when the pitch allows), a page frame of 6 x 8 cells, then
 * the title and the meta line, one cell each. The frame holds the thumbnail Notes made of
 * the notebook, a folder icon for a folder, or nothing.
 */
@Composable
private fun NotebookTile(notebook: Notebook, meta: String, gapCells: Int, onClick: () -> Unit, modifier: Modifier) {
    val env = LocalLauncher.current
    val context = LocalContext.current
    val thumbnail by produceState<ImageBitmap?>(null, notebook.id, notebook.updatedAt) {
        if (notebook.type == NOTEBOOK_TYPE && env.settings.launcher.notebooks.thumbnails) {
            value = withContext(Dispatchers.IO) {
                Thumbnails.load(context.contentResolver, notebook, env.cellPx * 6)?.asImageBitmap()
            }
        }
    }
    Column(modifier.tap(onClick).padding(top = cellsDp(gapCells))) {
        Box(Modifier.fillMaxWidth().height(cellsDp(8)).ruleBox(env.rules.frame, env.colours.ink), contentAlignment = Alignment.Center) {
            val image = thumbnail
            when {
                image != null -> Image(
                    bitmap = image,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(with(LocalDensity.current) { env.rulePx.toDp() }),
                )
                notebook.type == FOLDER_TYPE -> ChromeIcon("files", env.cellPx * 2, env.settings.launcher.icons.tablerStroke, env.colours.ink)
            }
        }
        Box(Modifier.fillMaxWidth().height(cellsDp(1)), contentAlignment = Alignment.CenterStart) {
            LText(notebook.title, role = "title", sizeDp = 12.0)
        }
        Box(Modifier.fillMaxWidth().height(cellsDp(1)), contentAlignment = Alignment.CenterStart) {
            LText(meta, role = "meta")
        }
    }
}

/**
 * The New group: a black "New" segment, then Pen, Text, Infinite and Quick, sharing their
 * strokes. Quick makes a notebook named by taxonomy.yaml's quick_pattern. The other three
 * wait for the New notebook screen.
 */
@Composable
private fun NewGroup(onQuick: () -> Unit, modifier: Modifier) {
    val env = LocalLauncher.current
    val navigator = LocalNavigator.current
    val text = env.settings.text
    Row(modifier.ruleBox(env.rules.frame, env.colours.ink)) {
        Row(
            Modifier.weight(1f).fillMaxSize().background(env.colours.ink),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            ChromeIcon("new", env.cellPx, env.settings.launcher.icons.tablerStroke, env.colours.paper)
            LText(text.get("notebooks", "new_group"), role = "button", color = env.colours.paper)
        }
        env.settings.launcher.notebooks.newGroup.forEachIndexed { index, kind ->
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxSize()
                    // The part rule stands between two buttons. The first needs none: the black block ends there.
                    .then(if (index > 0) Modifier.ruleStart(env.rules.part, env.colours.ink) else Modifier)
                    // Quick makes a notebook at once. The others open the name builder, unless
                    // config.yaml turns it off (name_builder: false), when they act like Quick.
                    .tap(
                        if (kind == "quick" || !env.settings.launcher.notebooks.nameBuilder) {
                            onQuick
                        } else {
                            { navigator.open(ExtraScreen.NewNotebook(kind)) }
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                LText(text.get("notebooks", "new_$kind"), role = "button")
            }
        }
    }
}

/** Makes a notebook at once, named by taxonomy.yaml's quick_pattern, in the root folder. */
fun Context.startQuickNotebook(taxonomy: TaxonomyConfig) {
    val name = fillStamps(taxonomy.quickPattern, LocalDateTime.now(), taxonomy.levels.stamp.entries)
    startSafely(BooxNotes.createIntent(name))
}

/** Starts another app's screen. A missing or changed app does nothing rather than crash the launcher. */
fun Context.startSafely(intent: Intent) {
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // Notes is missing or its screen moved. Nothing to open.
    } catch (e: SecurityException) {
        // The screen is not exported any more.
    }
}
