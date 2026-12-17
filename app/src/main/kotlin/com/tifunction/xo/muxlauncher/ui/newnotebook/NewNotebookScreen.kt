package com.tifunction.xo.muxlauncher.ui.newnotebook

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import com.tifunction.xo.muxlauncher.notes.NameMemory
import com.tifunction.xo.muxlauncher.notes.withAdded
import com.tifunction.xo.muxlauncher.settings.KindEntry
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

    // Recent names under the presets, in the rows left. Rows 0 when none are left.
    val recent = Place(first, shortcutsRow + 2 + 2 * this.presets.rows, 27, maxOf(0, shortcutRows - this.presets.rows - 1))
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
    val memory = remember { NameMemory(context) }
    var recent by remember { mutableStateOf(memory.recent()) }
    // A level the owner is typing a new entry for ("area", "topic" or "kind"), and what is typed.
    var adding by remember { mutableStateOf<String?>(null) }
    var typed by remember { mutableStateOf("") }
    // Goes up when an entry is added, so the lists read the added entries again.
    var addedCount by remember { mutableIntStateOf(0) }
    var picks by remember { mutableStateOf(if (taxonomy.rememberLast) NamePicks(area = last.area, topic = last.topic) else NamePicks()) }
    var fromName by remember { mutableStateOf(taxonomy.foldersFollow.isNotEmpty()) }

    val layout = NewNotebookLayout(area, taxonomy.listPageSize, taxonomy.presets.size)
    val names = if (fromName) folderNames(taxonomy, picks) else emptyList()
    val folderId = folderAt(rows, names)
    val usesNumber = stampOf(taxonomy, picks)?.format?.contains("{n:") == true
    val number = if (usesNumber) nextNumber(rows, folderId, buildName(taxonomy, picks.copy(stamp = ""), now)) else 1
    val name = buildName(taxonomy, picks, now, number)
    val levelsPicked = picks.area != null || picks.topic != null || picks.kind != null

    // The name, Cancel and Create. While a new entry is typed, the name row is its field, and
    // Cancel and Add act on the entry.
    val levelLabel = when (adding) {
        "area" -> taxonomy.levels.area.label
        "topic" -> taxonomy.levels.topic.label
        else -> taxonomy.levels.kind.label
    }
    val nameRow = Modifier.cell(area.firstColumn, layout.nameRow, layout.nameWidth, 2)
    if (adding != null) {
        EntryField(
            label = text.get("new_notebook", "new_entry", mapOf("level" to levelLabel.lowercase())),
            value = typed,
            onValueChange = { typed = it },
            modifier = nameRow,
        )
    } else {
        Row(
            nameRow.ruleBox(env.rules.frame, env.colours.ink).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LText(text.get("new_notebook", "name_field"), role = "label")
            LText(if (levelsPicked) name else text.get("new_notebook", "name_empty"), role = "title", modifier = Modifier.weight(1f))
        }
    }
    TabButton(
        text.get("new_notebook", "cancel"),
        selected = false,
        onClick = { if (adding != null) adding = null else navigator.back() },
        modifier = Modifier.cell(layout.cancelColumn, layout.nameRow, layout.cancelWidth, 2),
    )
    val entry = typed.trim()
    val ready = if (adding != null) entry.isNotEmpty() else levelsPicked
    Box(
        Modifier
            .cell(layout.createColumn, layout.nameRow, layout.createWidth, 2)
            .background(if (ready) env.colours.accent else env.colours.paper)
            .ruleBox(env.rules.frame, if (ready) env.colours.accent else env.colours.ink)
            .tap(
                when {
                    !ready -> null
                    adding != null -> ({
                        when (adding) {
                            "area" -> picks = picks.copy(area = entry, topic = null)
                            "topic" -> picks = picks.copy(topic = entry)
                            else -> picks = picks.copy(kind = entry)
                        }
                        memory.add(adding!!, entry, area = picks.area)
                        addedCount += 1
                        adding = null
                    })
                    else -> ({
                        if (taxonomy.rememberLast) saveLast(context, picks)
                        memory.saveRecent(picks, RECENT_KEEP)
                        recent = memory.recent()
                        context.startSafely(BooxNotes.createIntent(name, folderId))
                        navigator.back()
                    })
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        LText(
            text.get("new_notebook", if (adding != null) "add_entry" else "create"),
            role = "button",
            color = if (ready) env.colours.onAccent else env.colours.ink,
        )
    }

    // The four levels.
    ViewTitle(
        title = text.get("new_notebook", "name_title"),
        right = text.get("new_notebook", "pattern_hint", mapOf("pattern" to patternWords(taxonomy))),
        modifier = Modifier.cell(area.firstColumn, layout.levelsTitleRow, layout.levelsTitleWidth, 2),
    )
    val levels = taxonomy.levels
    // The entries taxonomy.yaml lists, then any typed on this screen.
    val areas = remember(addedCount) { withAdded(levels.area.entries, memory.added("area")) }
    val topics = remember(addedCount, picks.area) {
        picks.area?.let { withAdded(levels.topic.entries[it].orEmpty(), memory.added("topic", it)) }
            ?: levels.topic.entries.values.flatten().distinct()
    }
    val kinds = remember(addedCount) {
        val listed = levels.kind.entries.map { it.name }
        levels.kind.entries + (withAdded(listed, memory.added("kind")) - listed.toSet()).map { KindEntry(it) }
    }
    // The "New area" rows, when taxonomy.yaml allows them. A topic belongs to an area, so
    // New topic waits until an area is picked.
    fun startAdding(level: String): (() -> Unit)? =
        if (!taxonomy.allowNewOnScreen || (level == "topic" && picks.area == null)) null else ({ adding = level; typed = "" })
    val stamp = stampOf(taxonomy, picks)
    PickList(
        title = text.get("new_notebook", "level_title", mapOf("number" to "1", "level" to levels.area.label)),
        entries = areas.map { it to "" },
        picked = picks.area,
        onPick = { picks = picks.copy(area = it, topic = if (it == picks.area) picks.topic else null) },
        place = layout.levels[0],
        newLabel = text.get("new_notebook", "new_entry", mapOf("level" to levels.area.label.lowercase())),
        onNew = startAdding("area"),
    )
    PickList(
        title = text.get("new_notebook", "level_title", mapOf("number" to "2", "level" to levels.topic.label)),
        entries = topics.map { it to "" },
        picked = picks.topic,
        onPick = { picks = picks.copy(topic = it) },
        place = layout.levels[1],
        newLabel = text.get("new_notebook", "new_entry", mapOf("level" to levels.topic.label.lowercase())),
        onNew = startAdding("topic"),
    )
    PickList(
        title = text.get("new_notebook", "level_title", mapOf("number" to "3", "level" to levels.kind.label)),
        entries = kinds.map { entry -> entry.name to (entry.type?.let { id -> taxonomy.types.firstOrNull { it.id == id }?.label } ?: "") },
        picked = picks.kind,
        onPick = { picks = picks.copy(kind = it) },
        place = layout.levels[2],
        newLabel = text.get("new_notebook", "new_entry", mapOf("level" to levels.kind.label.lowercase())),
        onNew = startAdding("kind"),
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
    val kindEntry = kinds.firstOrNull { it.name == picks.kind }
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
    if (layout.recent.rows > 0) {
        var recentPage by remember { mutableIntStateOf(1) }
        val shownRecent = pageOf(recent, recentPage, layout.recent.rows)
        Widget(
            title = text.get("new_notebook", "recent_names"),
            right = if (shownRecent.pages > 1) "${shownRecent.page} / ${shownRecent.pages}" else "${recent.size}",
            rows = shownRecent.items.map { made -> WidgetRow(buildName(taxonomy, made, now, 1), onClick = { picks = made }) },
            rowCount = layout.recent.rows,
            kind = RowKind.Pair,
            modifier = layout.recent.modifier(),
            empty = text.get("new_notebook", "recent_empty"),
            onStrip = if (shownRecent.pages > 1) ({ recentPage = if (shownRecent.page >= shownRecent.pages) 1 else shownRecent.page + 1 }) else null,
        )
    }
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
 * With [onNew], a last row named [newLabel] starts typing a new entry.
 */
@Composable
private fun PickList(
    title: String,
    entries: List<Pair<String, String>>,
    picked: String?,
    onPick: (String?) -> Unit,
    place: Place,
    clears: Boolean = true,
    newLabel: String = "",
    onNew: (() -> Unit)? = null,
) {
    var page by remember(title, entries.size) { mutableIntStateOf(1) }
    // The New row goes after the entries, on the last page. It is an extra row, so it pages with them.
    val rows = entries.map { (entry, note) ->
        WidgetRow(entry, note = note, inverted = entry == picked, onClick = { onPick(if (entry == picked && clears) null else entry) })
    } + listOfNotNull(onNew?.let { WidgetRow(newLabel, note = "+", onClick = it) })
    val shown = pageOf(rows, page, maxOf(1, place.rows))
    Widget(
        title = title,
        right = if (shown.pages > 1) "${shown.page} / ${shown.pages}" else "${entries.size}",
        rows = shown.items,
        rowCount = place.rows,
        kind = RowKind.Pair,
        modifier = place.modifier(),
        onStrip = if (shown.pages > 1) ({ page = if (shown.page >= shown.pages) 1 else shown.page + 1 }) else null,
    )
}

/**
 * The field a new level entry is typed in, in place of the name: its label, then the field,
 * boxed like the name. It takes the focus when it opens, so the keyboard comes up at once.
 */
@Composable
private fun EntryField(label: String, value: String, onValueChange: (String) -> Unit, modifier: Modifier) {
    val env = LocalLauncher.current
    val focus = remember { FocusRequester() }
    Row(
        modifier.ruleBox(env.rules.frame, env.colours.ink).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LText(label, role = "label")
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = env.type.style("title").copy(color = env.colours.ink),
            cursorBrush = SolidColor(env.colours.ink),
            modifier = Modifier.weight(1f).focusRequester(focus),
        )
    }
    LaunchedEffect(Unit) { focus.requestFocus() }
}

// How many names Recent names keeps.
private const val RECENT_KEEP = 12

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
