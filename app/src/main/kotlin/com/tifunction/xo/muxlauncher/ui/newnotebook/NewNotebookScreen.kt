package com.tifunction.xo.muxlauncher.ui.newnotebook

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.notes.BooxNotes
import com.tifunction.xo.muxlauncher.notes.FOLDER_TYPE
import com.tifunction.xo.muxlauncher.notes.NamePicks
import com.tifunction.xo.muxlauncher.notes.applyPreset
import com.tifunction.xo.muxlauncher.notes.buildName
import com.tifunction.xo.muxlauncher.notes.folderAt
import com.tifunction.xo.muxlauncher.notes.folderListing
import com.tifunction.xo.muxlauncher.notes.folderNames
import com.tifunction.xo.muxlauncher.notes.nextNumber
import com.tifunction.xo.muxlauncher.notes.stampOf
import com.tifunction.xo.muxlauncher.notes.stampText
import com.tifunction.xo.muxlauncher.settings.TaxonomyConfig
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.home.NotebookLoad
import com.tifunction.xo.muxlauncher.ui.home.rememberNotebooks
import com.tifunction.xo.muxlauncher.ui.home.startSafely
import com.tifunction.xo.muxlauncher.ui.ruleBox
import com.tifunction.xo.muxlauncher.ui.screen.LocalNavigator
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.status.rememberNow
import com.tifunction.xo.muxlauncher.ui.widgets.RowKind
import com.tifunction.xo.muxlauncher.ui.widgets.TabButton
import com.tifunction.xo.muxlauncher.ui.widgets.ViewTitle
import com.tifunction.xo.muxlauncher.ui.widgets.Widget
import com.tifunction.xo.muxlauncher.ui.widgets.WidgetRow
import com.tifunction.xo.muxlauncher.ui.widgets.pageOf
import com.tifunction.xo.muxlauncher.ui.widgets.tap

/** A widget's place in cells: first column, first row, width and rows of 2 cells under its strip. */
data class Place(val column: Int, val row: Int, val width: Int, val rows: Int)

/**
 * Where the parts of the New notebook screen go, from the C3 New notebook board: the name
 * with Cancel and Create, the four level lists, what the notebook will be, then presets and
 * the folder's contents. Landscape puts the notebook details right of the levels. Pure, so
 * a test can check it fits.
 */
class NewNotebookLayout(val area: ScreenArea, pageSize: Int, presets: Int) {
    private val first = area.firstColumn
    val createWidth = 6
    val cancelWidth = 5
    val createColumn = area.lastColumn - createWidth + 1
    val cancelColumn = createColumn - 1 - cancelWidth
    val nameRow = area.firstRow
    val nameWidth = cancelColumn - 1 - first

    val levelsTitleRow = nameRow + 3
    val levelsRow = levelsTitleRow + 2
    val levels: List<Place> = List(4) { Place(first + 14 * it, levelsRow, 13, pageSize) }
    // The levels' title spans the four lists, so in landscape it stops before the notebook details.
    val levelsTitleWidth = if (area.landscape) 4 * 14 - 1 else area.columns
    private val levelsEnd = levelsRow + 2 + 2 * pageSize

    val notebookTitleRow: Int
    val notebook: Place
    val folder: Place
    val shortcutsTitleRow: Int

    init {
        if (area.landscape) {
            val column = first + 56
            notebookTitleRow = levelsTitleRow
            notebook = Place(column, levelsRow, area.lastColumn - column + 1, 3)
            folder = Place(column, levelsRow + 9, area.lastColumn - column + 1, 2)
            shortcutsTitleRow = levelsEnd + 1
        } else {
            notebookTitleRow = levelsEnd + 1
            notebook = Place(first, notebookTitleRow + 2, 27, 3)
            folder = Place(first + 28, notebookTitleRow + 2, area.lastColumn - first - 27, 2)
            shortcutsTitleRow = notebookTitleRow + 2 + 8 + 1
        }
    }

    private val shortcutsRow = shortcutsTitleRow + 2
    private val shortcutRows = (area.lastRow - shortcutsRow + 1 - 2) / 2
    val presets = Place(first, shortcutsRow, 27, minOf(presets, shortcutRows))
    val contents = Place(first + 28, shortcutsRow, area.lastColumn - first - 27, shortcutRows)
}

private fun Place.modifier() = Modifier.cell(column, row, width, 2 + 2 * rows)

/**
 * The New notebook screen: one pick per level builds the name, and Create hands the name and
 * folder to Notes, which opens its own new notebook screen for the type and template.
 * [kind] is the New group button pressed (pen, text or infinite), shown as the type.
 */
@Composable
fun NewNotebookScreen(area: ScreenArea, kind: String) {
    val context = LocalContext.current
    val env = LocalLauncher.current
    val text = env.settings.text
    val taxonomy = env.settings.taxonomy
    val navigator = LocalNavigator.current
    val now = rememberNow().value
    val rows = (rememberNotebooks() as? NotebookLoad.Read)?.rows.orEmpty()

    val last = remember { readLast(context) }
    var picks by remember { mutableStateOf(if (taxonomy.rememberLast) NamePicks(area = last.area, topic = last.topic) else NamePicks()) }
    var fromName by remember { mutableStateOf(taxonomy.foldersFollow.isNotEmpty()) }

    val layout = NewNotebookLayout(area, taxonomy.listPageSize, taxonomy.presets.size)
    val names = if (fromName) folderNames(taxonomy, picks) else emptyList()
    val folderId = folderAt(rows, names)
    val usesNumber = stampOf(taxonomy, picks)?.format?.contains("{n:") == true
    val number = if (usesNumber) nextNumber(rows, folderId, buildName(taxonomy, picks.copy(stamp = ""), now)) else 1
    val name = buildName(taxonomy, picks, now, number)
    val levelsPicked = picks.area != null || picks.topic != null || picks.kind != null

    // The name, Cancel and Create.
    Row(
        Modifier.cell(area.firstColumn, layout.nameRow, layout.nameWidth, 2).ruleBox(env.rulePx).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LText(text.get("new_notebook", "name_field"), role = "label")
        LText(if (levelsPicked) name else text.get("new_notebook", "name_empty"), role = "title", modifier = Modifier.weight(1f))
    }
    TabButton(text.get("new_notebook", "cancel"), selected = false, onClick = { navigator.back() }, modifier = Modifier.cell(layout.cancelColumn, layout.nameRow, layout.cancelWidth, 2))
    Box(
        Modifier
            .cell(layout.createColumn, layout.nameRow, layout.createWidth, 2)
            .background(if (levelsPicked) env.accent else Color.White)
            .ruleBox(env.rulePx, if (levelsPicked) env.accent else Color.Black)
            .tap(
                if (!levelsPicked) null else ({
                    if (taxonomy.rememberLast) saveLast(context, picks)
                    context.startSafely(BooxNotes.createIntent(name, folderId))
                    navigator.back()
                }),
            ),
        contentAlignment = Alignment.Center,
    ) {
        LText(text.get("new_notebook", "create"), role = "button", color = if (levelsPicked) Color.White else Color.Black)
    }

    // The four levels.
    ViewTitle(
        title = text.get("new_notebook", "name_title"),
        right = text.get("new_notebook", "pattern_hint", mapOf("pattern" to patternWords(taxonomy))),
        modifier = Modifier.cell(area.firstColumn, layout.levelsTitleRow, layout.levelsTitleWidth, 2),
    )
    val levels = taxonomy.levels
    val topics = picks.area?.let { levels.topic.entries[it] } ?: levels.topic.entries.values.flatten().distinct()
    val stamp = stampOf(taxonomy, picks)
    PickList(
        title = text.get("new_notebook", "level_title", mapOf("number" to "1", "level" to levels.area.label)),
        entries = levels.area.entries.map { it to "" },
        picked = picks.area,
        onPick = { picks = picks.copy(area = it, topic = if (it == picks.area) picks.topic else null) },
        place = layout.levels[0],
    )
    PickList(
        title = text.get("new_notebook", "level_title", mapOf("number" to "2", "level" to levels.topic.label)),
        entries = topics.map { it to "" },
        picked = picks.topic,
        onPick = { picks = picks.copy(topic = it) },
        place = layout.levels[1],
    )
    PickList(
        title = text.get("new_notebook", "level_title", mapOf("number" to "3", "level" to levels.kind.label)),
        entries = levels.kind.entries.map { entry -> entry.name to (entry.type?.let { id -> taxonomy.types.firstOrNull { it.id == id }?.label } ?: "") },
        picked = picks.kind,
        onPick = { picks = picks.copy(kind = it) },
        place = layout.levels[2],
    )
    PickList(
        title = text.get("new_notebook", "level_title", mapOf("number" to "4", "level" to levels.stamp.label)),
        entries = levels.stamp.entries.map { it.label to stampText(it, now, number) },
        picked = stamp?.label,
        // A second tap does not clear the stamp: it goes back to the default instead.
        onPick = { label -> picks = picks.copy(stamp = levels.stamp.entries.firstOrNull { it.label == label }?.id) },
        place = layout.levels[3],
        clears = false,
    )

    // What the notebook will be. Notes picks the type and template on its own screen after
    // Create, because the route the launcher uses can only pass the name and the folder.
    ViewTitle(
        title = text.get("new_notebook", "notebook_title"),
        right = text.get("new_notebook", "opens_hint"),
        modifier = Modifier.cell(layout.notebook.column, layout.notebookTitleRow, if (area.landscape) layout.notebook.width else area.columns, 2),
    )
    val kindEntry = levels.kind.entries.firstOrNull { it.name == picks.kind }
    val typeId = kindEntry?.type ?: kind
    val inNotes = text.get("new_notebook", "type_in_notes")
    Widget(
        title = text.get("new_notebook", "notebook_title"),
        right = "",
        rows = listOf(
            WidgetRow(text.get("new_notebook", "type"), note = (taxonomy.types.firstOrNull { it.id == typeId }?.label ?: typeId) + ", " + inNotes),
            WidgetRow(text.get("new_notebook", "template"), note = (kindEntry?.template?.let { "$it, " } ?: "") + inNotes),
            WidgetRow(
                text.get("new_notebook", "folder"),
                note = when {
                    names.isEmpty() -> text.get("new_notebook", "folder_root")
                    folderId == null -> text.get("new_notebook", "folder_not_found", mapOf("folder" to names.joinToString(taxonomy.separator)))
                    else -> names.joinToString(taxonomy.separator)
                },
            ),
        ),
        rowCount = layout.notebook.rows,
        kind = RowKind.Pair,
        modifier = layout.notebook.modifier(),
    )
    val folderChoices = buildList {
        if (taxonomy.foldersFollow.isNotEmpty()) add(WidgetRow(text.get("new_notebook", "folder_from_name"), inverted = fromName, onClick = { fromName = true }))
        add(WidgetRow(text.get("new_notebook", "folder_none"), inverted = !fromName, onClick = { fromName = false }))
    }
    Widget(
        title = text.get("new_notebook", "folder"),
        right = "",
        rows = folderChoices,
        rowCount = layout.folder.rows,
        kind = RowKind.Pair,
        modifier = layout.folder.modifier(),
    )

    // Shortcuts: presets fill every level in one tap; the folder's contents show what is
    // already there, so a new name can follow the ones before it.
    ViewTitle(
        title = text.get("new_notebook", "shortcuts_title"),
        right = text.get("new_notebook", "shortcuts_hint"),
        modifier = Modifier.cell(area.firstColumn, layout.shortcutsTitleRow, area.columns, 2),
    )
    Widget(
        title = text.get("new_notebook", "presets"),
        right = "${taxonomy.presets.size}",
        rows = taxonomy.presets.map { preset -> WidgetRow(preset.label, onClick = { picks = applyPreset(preset, last) }) },
        rowCount = layout.presets.rows,
        kind = RowKind.Pair,
        modifier = layout.presets.modifier(),
    )
    val listing = folderListing(rows, folderId)
    var contentsPage by remember(folderId) { mutableIntStateOf(1) }
    val shown = pageOf(listing, contentsPage, maxOf(1, layout.contents.rows))
    Widget(
        title = if (folderId == null) text.get("new_notebook", "folder_root") else names.joinToString(taxonomy.separator),
        right = if (shown.pages > 1) "${shown.page} / ${shown.pages}" else "${listing.size}",
        rows = shown.items.map { WidgetRow(it.title, note = if (it.type == FOLDER_TYPE) text.get("notebooks", "folder") else "") },
        rowCount = layout.contents.rows,
        kind = RowKind.Pair,
        modifier = layout.contents.modifier(),
        empty = text.get("new_notebook", "lands_empty"),
        onStrip = if (shown.pages > 1) ({ contentsPage = if (shown.page >= shown.pages) 1 else shown.page + 1 }) else null,
    )
}

/**
 * One level's entries as a widget of rows, list_page_size a page, paged by tapping the strip.
 * The picked entry is black. Tapping it again clears the level, unless [clears] is false.
 */
@Composable
private fun PickList(
    title: String,
    entries: List<Pair<String, String>>,
    picked: String?,
    onPick: (String?) -> Unit,
    place: Place,
    clears: Boolean = true,
) {
    var page by remember(title, entries.size) { mutableIntStateOf(1) }
    val shown = pageOf(entries, page, maxOf(1, place.rows))
    Widget(
        title = title,
        right = if (shown.pages > 1) "${shown.page} / ${shown.pages}" else "${entries.size}",
        rows = shown.items.map { (entry, note) ->
            WidgetRow(entry, note = note, inverted = entry == picked, onClick = { onPick(if (entry == picked && clears) null else entry) })
        },
        rowCount = place.rows,
        kind = RowKind.Pair,
        modifier = place.modifier(),
        onStrip = if (shown.pages > 1) ({ page = if (shown.page >= shown.pages) 1 else shown.page + 1 }) else null,
    )
}

// "Area / Topic / Kind Stamp": the pattern with each level's label, for the hint by the title.
private fun patternWords(taxonomy: TaxonomyConfig): String =
    taxonomy.pattern
        .replace("{sep}", taxonomy.separator)
        .replace("{area}", taxonomy.levels.area.label)
        .replace("{topic}", taxonomy.levels.topic.label)
        .replace("{kind}", taxonomy.levels.kind.label)
        .replace("{stamp}", taxonomy.levels.stamp.label)

// The last Area and Topic picked, for remember_last and the "@last" presets. Kept in the
// app's own preferences file: two short strings need nothing bigger.
private const val PREFS = "new_notebook"

private fun readLast(context: Context): NamePicks {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    return NamePicks(area = prefs.getString("area", null), topic = prefs.getString("topic", null), kind = prefs.getString("kind", null))
}

private fun saveLast(context: Context, picks: NamePicks) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        .putString("area", picks.area)
        .putString("topic", picks.topic)
        .putString("kind", picks.kind)
        .apply()
}
