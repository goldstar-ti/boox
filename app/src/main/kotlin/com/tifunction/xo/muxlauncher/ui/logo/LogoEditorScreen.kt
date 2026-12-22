package com.tifunction.xo.muxlauncher.ui.logo

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.tifunction.xo.muxlauncher.logo.DesignKey
import com.tifunction.xo.muxlauncher.logo.GuardLimits
import com.tifunction.xo.muxlauncher.logo.IDENTITY_ID
import com.tifunction.xo.muxlauncher.logo.LogoGuards
import com.tifunction.xo.muxlauncher.logo.LogoStore
import com.tifunction.xo.muxlauncher.logo.PaintResolver
import com.tifunction.xo.muxlauncher.logo.Svg
import com.tifunction.xo.muxlauncher.logo.exportSvg
import com.tifunction.xo.muxlauncher.settings.Settings
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.widgets.TabButton
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp

// The logo editor, ported from μx's: named versions with one live, three designs, the x's points
// on the 64 grid, the micro sign, the tile and a background of shapes, with μx's checks. It
// takes the whole screen (no header, no rail): a bar along the top, the stage on the left, the
// panel of the open tab beside it, and the checks and sizes under the stage. Nothing scrolls:
// the versions list pages, and each tab fits its panel.

/** The ground each design is drawn on in the editor: Dark on the ink, the others on paper. */
fun groundOf(key: DesignKey) = if (key == DesignKey.DARK) LogoGround.INK else LogoGround.PAPER

/** The guards' limits from config.yaml. */
fun guardLimits(settings: Settings): GuardLimits = settings.launcher.logoEditor.guards.let {
    GuardLimits(gapWarn = it.gapWarn, gapStop = it.gapStop, angleWarn = it.angleWarn, contrastMark = it.contrastMark, contrastMu = it.contrastMu)
}

/** The colours each design is checked and drawn with in the editor. */
fun editorResolver(settings: Settings, key: DesignKey): PaintResolver = logoResolver(settings, groundOf(key))

/** Where the editor's parts go on the grid, in cells. */
data class LogoEditorLayout(
    val stageColumn: Int,
    val stageRow: Int,
    val stageCells: Int,
    val panelColumn: Int,
    val panelWidth: Int,
    val panelRows: Int,
    val belowRow: Int,
    val belowRows: Int,
) {
    companion object {
        fun of(area: ScreenArea): LogoEditorLayout {
            val top = area.firstRow + 4
            // Portrait gives the panel 22 cells and keeps room under the stage for the checks and
            // sizes; landscape keeps 13 rows under the stage and gives the panel the rest.
            val stage = if (area.landscape) {
                minOf(area.rows - 4 - 14, area.columns - 40)
            } else {
                minOf(area.columns - 24, area.rows - 4 - 22)
            }.coerceAtLeast(20)
            val column = area.firstColumn + 1
            val panelColumn = column + stage + 1
            return LogoEditorLayout(
                stageColumn = column,
                stageRow = top,
                stageCells = stage,
                panelColumn = panelColumn,
                panelWidth = area.lastColumn - panelColumn,
                panelRows = area.lastRow - top,
                belowRow = top + stage + 1,
                belowRows = area.lastRow - (top + stage + 1),
            )
        }
    }
}

@Composable
fun LogoEditorScreen(area: ScreenArea, onClose: () -> Unit) {
    val env = LocalLauncher.current
    val settings = env.settings
    val text = settings.text
    val context = LocalContext.current.applicationContext
    val editor = settings.launcher.logoEditor
    val state = remember {
        LogoEditorState(
            file = LogoStore.all(context),
            identity = identityFor(settings),
            undoLimit = editor.undoSteps,
            save = { LogoStore.save(context, it) },
            lockedText = text.get("logo_editor", "locked"),
            swatchHex = { name -> settings.launcher.colours.let { it.greys[name] ?: it.accents[name] } },
        )
    }
    fun t(key: String, values: Map<String, String> = emptyMap()) = text.get("logo_editor", key, values)
    val layout = LogoEditorLayout.of(area)

    // Import reads an SVG through Android's file picker (no storage permission needed); Export
    // writes one through the same picker, where the owner chooses the folder and the name.
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val max = editor.importMaxKb * 1024
        val bytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readNBytes(max + 1) }
        }.getOrNull()
        when {
            bytes == null -> state.message = t("import_bad")
            bytes.size > max -> state.message = t("import_large", mapOf("kb" to editor.importMaxKb.toString()))
            else -> {
                val nodes = Svg.importFile(String(bytes, Charsets.UTF_8), max)
                if (nodes == null) {
                    state.message = t("import_bad")
                } else {
                    val all = state.background + nodes
                    if (!state.changeBackground(all, (all.size - nodes.size until all.size).toSet())) state.message = t("locked")
                }
            }
        }
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/svg+xml")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val svg = exportSvg(state.design, editorResolver(settings, state.designKey))
        val ok = runCatching {
            context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(svg.toByteArray()) } != null
        }.getOrDefault(false)
        state.message = t(if (ok) "export_done" else "export_failed")
    }

    val actions = LogoActions(
        makeLive = { id -> makeLive(state, settings, id) },
        importSvg = { importer.launch(arrayOf("image/svg+xml", "text/xml", "application/xml", "text/plain")) },
        exportSvg = {
            val design = t("design_" + state.designKey.name.lowercase())
            exporter.launch(t("export_name", mapOf("design" to design.lowercase().replace(' ', '-'))))
        },
    )

    TopBar(area, state, onClose)

    // One line under the bar: the last thing done, or why the stage does not take changes.
    val note = when {
        state.message.isNotEmpty() -> state.message
        state.locked && state.mode != LogoMode.VERSIONS -> t("locked")
        else -> ""
    }
    Box(Modifier.cell(layout.stageColumn, area.firstRow + 3, area.columns - 2, 1), contentAlignment = Alignment.CenterStart) {
        LText(note, role = "meta")
    }

    LogoStage(state, Modifier.cell(layout.stageColumn, layout.stageRow, layout.stageCells, layout.stageCells))

    Column(
        Modifier
            .cell(layout.panelColumn, layout.stageRow, layout.panelWidth, layout.panelRows)
            .background(env.colours.paper),
    ) {
        LogoPanel(state, layout, actions)
    }

    Column(Modifier.cell(layout.stageColumn, layout.belowRow, layout.stageCells, layout.belowRows)) {
        LogoChecksAndSizes(state, layout)
    }
}

/** What the panels ask the screen to do: the things that need Android or the whole file. */
class LogoActions(val makeLive: (String) -> Unit, val importSvg: () -> Unit, val exportSvg: () -> Unit)

/**
 * Make live, as μx does it: a version with stops cannot go live; one with warnings asks first;
 * one with neither goes live at once.
 */
private fun makeLive(state: LogoEditorState, settings: Settings, id: String) {
    val text = settings.text
    val model = if (id == IDENTITY_ID) state.identity else state.file.find(id)?.model ?: return
    val findings = LogoGuards.check(model, guardLimits(settings)) { editorResolver(settings, it) }
    val stops = findings.count { it.stop }
    val warnings = findings.size - stops
    when {
        id == IDENTITY_ID -> state.confirm = LogoConfirm.Reset
        stops > 0 -> state.message = text.get("logo_editor", "live_stop_body", mapOf("count" to stops.toString()))
        warnings > 0 -> state.confirm = LogoConfirm.LiveWithWarnings(id, warnings)
        else -> goLive(state, settings, id)
    }
}

fun goLive(state: LogoEditorState, settings: Settings, id: String) {
    val text = settings.text
    state.replaceFile(state.file.makeLive(id))
    state.confirm = null
    state.message = text.get("logo_editor", "live_done", mapOf("name" to state.versionName(id, text.get("logo_editor", "identity"))))
}

/** The bar along the top: the title and the version's name, the three designs, Undo, Redo and Close. */
@Composable
private fun TopBar(area: ScreenArea, state: LogoEditorState, onClose: () -> Unit) {
    val text = LocalLauncher.current.settings.text
    fun t(key: String) = text.get("logo_editor", key)
    val row = area.firstRow
    val first = area.firstColumn + 1
    val last = area.lastColumn - 1
    val button = 5
    val designWidth = 6
    val closeAt = last - button + 1
    val redoAt = closeAt - button - 1
    val undoAt = redoAt - button
    val designsAt = undoAt - 1 - designWidth * 3

    Box(Modifier.cell(first, row, 6, 3), contentAlignment = Alignment.CenterStart) {
        LText(t("title"), role = "heading")
    }
    Box(Modifier.cell(first + 6, row, (designsAt - first - 7).coerceAtLeast(1), 3), contentAlignment = Alignment.CenterStart) {
        val name = state.versionName(state.versionId, t("identity"))
        val words = if (state.versionId == state.file.live) text.get("logo_editor", "bar_live", mapOf("name" to name)) else name
        LText(words, role = "title")
    }
    DesignKey.entries.forEachIndexed { i, key ->
        TabButton(
            label = t("design_" + key.name.lowercase()),
            selected = state.designKey == key,
            onClick = { state.designKey = key; state.selected = emptySet(); state.picking = null },
            modifier = Modifier.cell(designsAt + i * designWidth, row, designWidth, 3),
        )
    }
    TabButton(t("undo"), selected = false, onClick = { state.undo() }, modifier = Modifier.cell(undoAt, row, button, 3).dim(!state.canUndo))
    TabButton(t("redo"), selected = false, onClick = { state.redo() }, modifier = Modifier.cell(redoAt, row, button, 3).dim(!state.canRedo))
    TabButton(t("close"), selected = false, onClick = onClose, modifier = Modifier.cell(closeAt, row, button, 3))
}

/** A panel's body, padded half a cell from its edges. */
@Composable
fun PanelBody(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(horizontal = cellsDp(0.5))) {
        Column { content() }
    }
}
