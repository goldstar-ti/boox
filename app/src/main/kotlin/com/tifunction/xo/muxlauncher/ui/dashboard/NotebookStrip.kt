package com.tifunction.xo.muxlauncher.ui.dashboard

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.tifunction.xo.muxlauncher.notes.BooxNotes
import com.tifunction.xo.muxlauncher.notes.Notebook
import com.tifunction.xo.muxlauncher.notes.Thumbnails
import com.tifunction.xo.muxlauncher.notes.recentFirst
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.home.NotebookLoad
import com.tifunction.xo.muxlauncher.ui.home.rememberNotebooks
import com.tifunction.xo.muxlauncher.ui.home.startQuickNotebook
import com.tifunction.xo.muxlauncher.ui.home.startSafely
import com.tifunction.xo.muxlauncher.ui.home.tileMeta
import com.tifunction.xo.muxlauncher.ui.icons.ChromeIcon
import com.tifunction.xo.muxlauncher.ui.ruleBox
import com.tifunction.xo.muxlauncher.ui.screen.ExtraScreen
import com.tifunction.xo.muxlauncher.ui.screen.LocalNavigator
import com.tifunction.xo.muxlauncher.ui.screen.turnPage
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp
import com.tifunction.xo.muxlauncher.ui.widgets.tap
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// The notebooks strip of the D boards: the notebooks, most recent first, as a row of covers.
// One is chosen (framed thick); Back and Next move the choice, and the strip shows the covers
// round it. Its name, page count and day stand at the right with Open.

/** The heading row's height in cells: NOTEBOOKS 3 of 11, Back, Next and New. */
private const val TOP_CELLS = 3

/** Cells for the chosen notebook's name, meta and Open at the right of the covers. */
private const val INFO_CELLS = 10

/** A cover's width in cells, and the clear cell after it. */
private const val COVER_CELLS = 4
private const val COVER_GAP = 1

@Composable
fun NotebookStripWidget(spot: WidgetSpot) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val load = rememberNotebooks()
    val notebooks = (load as? NotebookLoad.Read)?.rows?.let { recentFirst(it) }.orEmpty()
    var chosen by rememberSaveable(spot.placement.id) { mutableIntStateOf(0) }
    val at = chosen.coerceIn(0, (notebooks.size - 1).coerceAtLeast(0))
    val wrap = env.settings.launcher.paging.wrap
    val move = { by: Int -> if (notebooks.isNotEmpty()) chosen = turnPage(at + 1, notebooks.size, by, wrap) - 1 }
    val open = { notebook: Notebook -> context.startSafely(BooxNotes.openIntent(notebook)) }
    val newNotebook = {
        if (env.settings.launcher.notebooks.nameBuilder) navigator.open(ExtraScreen.NewNotebook("pen")) else context.startQuickNotebook(env.settings.taxonomy)
    }
    val button = cellsDp(2.4)

    Column(spot.modifier) {
        Row(Modifier.fillMaxWidth().height(cellsDp(TOP_CELLS)), verticalAlignment = Alignment.CenterVertically) {
            BoardHeading(
                spot.title(text.get("board_widgets", "notebooks")),
                right = if (notebooks.isEmpty()) "" else text.get("board_widgets", "notebooks_count", mapOf("number" to "${at + 1}", "count" to "${notebooks.size}")),
                modifier = Modifier.weight(1f),
            )
            RoundButton("prev", null, false, button, text.get("board_widgets", "previous"), { move(-1) })
            Spacer(Modifier.width(cellsDp(0.8)))
            RoundButton("fwd", null, false, button, text.get("board_widgets", "next"), { move(1) })
            Spacer(Modifier.width(cellsDp(0.8)))
            Row(
                Modifier.height(button).background(env.colours.ink, PillShape).tap(newNotebook).padding(horizontal = cellsDp(1)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(cellsDp(0.5)),
            ) {
                ChromeIcon("new", env.cellPx, env.settings.launcher.icons.tablerStroke, env.colours.paper)
                LText(text.get("board_widgets", "notebook_new"), role = "title", color = env.colours.paper, weight = 700.0)
            }
        }
        Spacer(Modifier.height(cellsDp(1)))
        if (notebooks.isEmpty()) {
            val message = if (load is NotebookLoad.Failed) text.get("notebooks", "unavailable") else text.get("board_widgets", "notebooks_none")
            if (load !is NotebookLoad.Reading) LText(message, role = "body")
            return@Column
        }
        // As many covers as the width holds beside the info, in pages that hold the chosen one.
        val covers = ((spot.width - INFO_CELLS) / (COVER_CELLS + COVER_GAP)).coerceAtLeast(1)
        val first = at / covers * covers
        Row(Modifier.fillMaxWidth().weight(1f)) {
            for (i in first until minOf(first + covers, notebooks.size)) {
                val notebook = notebooks[i]
                Cover(
                    notebook,
                    chosen = i == at,
                    modifier = Modifier.width(cellsDp(COVER_CELLS)).fillMaxHeight().tap { if (i == at) open(notebook) else chosen = i },
                )
                Spacer(Modifier.width(cellsDp(COVER_GAP)))
            }
            Spacer(Modifier.weight(1f))
            val notebook = notebooks[at]
            val zone = ZoneId.systemDefault()
            Column(Modifier.width(cellsDp(INFO_CELLS)).fillMaxHeight()) {
                LText(notebook.title, role = "title", sizeDp = 17.0, weight = 800.0)
                LText(tileMeta(notebook, LocalDate.now(zone), zone), role = "meta")
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier.height(button).outline(PillShape).tap { open(notebook) }.padding(horizontal = cellsDp(1)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(cellsDp(0.5)),
                ) {
                    ChromeIcon("pencil", env.cellPx, env.settings.launcher.icons.tablerStroke, env.colours.ink)
                    LText(text.get("board_widgets", "notebook_open"), role = "title", weight = 700.0)
                }
            }
        }
    }
}

// A cover: the thumbnail Notes made, framed; the chosen one framed with the group rule, which is thicker.
@Composable
private fun Cover(notebook: Notebook, chosen: Boolean, modifier: Modifier) {
    val env = LocalLauncher.current
    val context = LocalContext.current
    val thumbnail by produceState<ImageBitmap?>(null, notebook.id, notebook.updatedAt) {
        if (env.settings.launcher.notebooks.thumbnails) {
            value = withContext(Dispatchers.IO) { Thumbnails.load(context.contentResolver, notebook, env.cellPx * COVER_CELLS)?.asImageBitmap() }
        }
    }
    val rule = if (chosen) env.rules.group else env.rules.frame
    Box(modifier.ruleBox(rule, env.colours.ink), contentAlignment = Alignment.Center) {
        val image = thumbnail
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = notebook.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(with(LocalDensity.current) { rule.widthPx.toDp() }),
            )
        } else {
            LText(notebook.title, role = "meta", modifier = Modifier.padding(cellsDp(0.3)))
        }
    }
}
