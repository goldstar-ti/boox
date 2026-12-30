package com.tifunction.xo.muxlauncher.ui.browse

import android.graphics.Bitmap
import android.net.Uri
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.apps.AppEntry
import com.tifunction.xo.muxlauncher.apps.DeviceApps
import com.tifunction.xo.muxlauncher.browse.BrowseView
import com.tifunction.xo.muxlauncher.browse.CrossTable
import com.tifunction.xo.muxlauncher.browse.Item
import com.tifunction.xo.muxlauncher.browse.Thumbnail
import com.tifunction.xo.muxlauncher.notes.Notebook
import com.tifunction.xo.muxlauncher.notes.Thumbnails
import com.tifunction.xo.muxlauncher.settings.TextCatalogue
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.home.dateValues
import com.tifunction.xo.muxlauncher.ui.ruleBox
import com.tifunction.xo.muxlauncher.ui.ruleTop
import com.tifunction.xo.muxlauncher.ui.screen.turnPage
import com.tifunction.xo.muxlauncher.ui.widgets.ArrowButton
import com.tifunction.xo.muxlauncher.ui.widgets.longPress
import com.tifunction.xo.muxlauncher.ui.widgets.pageOf
import com.tifunction.xo.muxlauncher.ui.widgets.tap
import java.io.IOException
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The line under an item's title: its kind, and the day it last changed when that is known. */
internal fun itemMeta(text: TextCatalogue, item: Item): String {
    val kind = kindWord(text, item.kind)
    val at = item.changedAt ?: return kind
    return text.get("browse", "meta", mapOf("kind" to kind, "date" to itemDate(text, at)))
}

/** A day as the Browse page writes it, such as 19 Dec 2026. */
internal fun itemDate(text: TextCatalogue, millis: Long): String =
    text.get("browse", "date", dateValues(LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault())))

/** An item as a row of 2 cells: its title, then its kind and day. A tap opens it; press and hold opens its menu. */
@Composable
internal fun ItemRow(item: Item, onOpen: () -> Unit, onHold: () -> Unit, modifier: Modifier) {
    val env = LocalLauncher.current
    Row(
        modifier
            .ruleTop(env.rules.row, env.colours.ink)
            .longPress(onHold)
            .tap(onOpen)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LText(item.title, role = "body", modifier = Modifier.weight(1f))
        LText(itemMeta(env.settings.text, item), role = "meta")
    }
}

/**
 * An item as a tile: its picture (a notebook's page, an app's icon, a picture's thumbnail), or
 * its kind when it has none, over its title.
 */
@Composable
internal fun ItemTile(item: Item, notebooks: Map<String, Notebook>, onOpen: () -> Unit, onHold: () -> Unit, modifier: Modifier) {
    val env = LocalLauncher.current
    val context = LocalContext.current
    val widthPx = env.settings.launcher.browse.tile[0] * env.cellPx
    // Pictures are read off the main thread; Notes' and the app icons' own caches keep them after.
    val picture by produceState<Bitmap?>(null, item.thumbnail) {
        value = withContext(Dispatchers.IO) {
            when (val thumb = item.thumbnail) {
                is Thumbnail.Notebook -> notebooks[thumb.notesId]?.let { Thumbnails.load(context.contentResolver, it, widthPx) }
                is Thumbnail.AppIcon -> DeviceApps.icon(context.packageManager, AppEntry("", thumb.packageName, thumb.activity), widthPx / 2)
                is Thumbnail.Media -> try {
                    context.contentResolver.loadThumbnail(Uri.parse(thumb.uri), Size(widthPx, widthPx), null)
                } catch (e: IOException) {
                    null
                } catch (e: SecurityException) {
                    null
                }
                null -> null
            }
        }
    }
    // Kaleido colour is muted, so app icons are grey unless config.yaml eink.colour asks for colour, as in the app lists.
    val grey = remember(env.settings.launcher.eink.colour) {
        if (env.settings.launcher.eink.colour == "icons") null else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    Column(
        modifier
            .ruleBox(env.rules.frame, env.colours.ink)
            .longPress(onHold)
            .tap(onOpen)
            .padding(4.dp),
    ) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val bitmap = picture
            if (bitmap != null) {
                Image(
                    bitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    colorFilter = if (item.thumbnail is Thumbnail.AppIcon) grey else null,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                LText(kindWord(env.settings.text, item.kind), role = "meta")
            }
        }
        LText(item.title, role = "meta", maxLines = 2, modifier = Modifier.fillMaxWidth())
    }
}

/**
 * The Table layout: the view's first facet down the side, its second across, and in each cell
 * how many items have both. A tap on a count lists those items under the table; a tap on a
 * row's or a column's name picks that value alone. A cell no item falls in is blank and takes
 * no tap. Rows and columns page when there are more than fit.
 */
@Composable
internal fun CountTable(
    table: CrossTable,
    view: BrowseView,
    column: Int,
    row: Int,
    width: Int,
    height: Int,
    cellWidth: Int,
    labelWidth: Int,
    onPickRow: (String) -> Unit,
    onPickColumn: (String) -> Unit,
    onPickCell: (String, String) -> Unit,
) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val wrap = env.settings.launcher.paging.wrap
    val rowFacet = view.facets[0]
    val columnFacet = view.facets[1]
    var rowPage by remember(view.facets) { mutableIntStateOf(1) }
    var columnPage by remember(view.facets) { mutableIntStateOf(1) }
    val rows = pageOf(table.rows, rowPage, maxOf(1, (height - 2) / 2))
    val columns = pageOf(table.columns, columnPage, maxOf(1, (width - labelWidth) / cellWidth))
    val rowPicks = view.picks[rowFacet].orEmpty()
    val columnPicks = view.picks[columnFacet].orEmpty()

    // The corner: both facets' names, and the arrows that page rows (up and down) and columns (left and right).
    Row(Modifier.cell(column, row, labelWidth, 2), verticalAlignment = Alignment.CenterVertically) {
        LText(
            text.get("browse", "table_corner", mapOf("rows" to facetWord(text, rowFacet), "columns" to facetWord(text, columnFacet))),
            role = "label",
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
        )
        if (rows.pages > 1) {
            ArrowButton("back", text.get("browse", "previous")) { rowPage = turnPage(rows.page, rows.pages, -1, wrap) }
            ArrowButton("next", text.get("browse", "next")) { rowPage = turnPage(rows.page, rows.pages, 1, wrap) }
        }
        if (columns.pages > 1) {
            ArrowButton("prev", text.get("browse", "previous")) { columnPage = turnPage(columns.page, columns.pages, -1, wrap) }
            ArrowButton("fwd", text.get("browse", "next")) { columnPage = turnPage(columns.page, columns.pages, 1, wrap) }
        }
    }
    columns.items.forEachIndexed { index, (value, _) ->
        TableCell(
            words = valueWord(text, columnFacet, value),
            on = value in columnPicks,
            onClick = { onPickColumn(value) },
            modifier = Modifier.cell(column + labelWidth + index * cellWidth, row, cellWidth, 2),
            role = "label",
        )
    }
    rows.items.forEachIndexed { r, (rowValue, _) ->
        val y = row + 2 + 2 * r
        TableCell(
            words = valueWord(text, rowFacet, rowValue),
            on = rowValue in rowPicks,
            onClick = { onPickRow(rowValue) },
            modifier = Modifier.cell(column, y, labelWidth, 2),
            role = "body",
            start = true,
        )
        columns.items.forEachIndexed { c, (columnValue, _) ->
            val count = table.count(rowValue, columnValue)
            TableCell(
                words = if (count == 0) "" else "$count",
                on = rowPicks == listOf(rowValue) && columnPicks == listOf(columnValue),
                onClick = if (count == 0) null else ({ onPickCell(rowValue, columnValue) }),
                modifier = Modifier.cell(column + labelWidth + c * cellWidth, y, cellWidth, 2),
                role = "numeral",
            )
        }
    }
}

// One cell of the table, in ink with paper words when picked, a row rule over it.
@Composable
private fun TableCell(words: String, on: Boolean, onClick: (() -> Unit)?, modifier: Modifier, role: String, start: Boolean = false) {
    val env = LocalLauncher.current
    Box(
        modifier
            .then(if (on) Modifier.background(env.colours.ink) else Modifier)
            .ruleTop(env.rules.row, env.colours.ink)
            .tap(onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = if (start) Alignment.CenterStart else Alignment.Center,
    ) {
        LText(words, role = role, color = if (on) env.colours.paper else env.colours.ink)
    }
}
