package com.tifunction.xo.muxlauncher.ui.logo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.tifunction.xo.muxlauncher.logo.BackgroundEdit
import com.tifunction.xo.muxlauncher.logo.DesignKey
import com.tifunction.xo.muxlauncher.logo.IDENTITY_ID
import com.tifunction.xo.muxlauncher.logo.LogoFile
import com.tifunction.xo.muxlauncher.logo.LogoTokens
import com.tifunction.xo.muxlauncher.logo.Mono
import com.tifunction.xo.muxlauncher.logo.Paint
import com.tifunction.xo.muxlauncher.logo.SvgRender
import com.tifunction.xo.muxlauncher.logo.monoDesign
import com.tifunction.xo.muxlauncher.logo.part
import com.tifunction.xo.muxlauncher.logo.withPart
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.parseColour
import com.tifunction.xo.muxlauncher.ui.ruleBottom
import com.tifunction.xo.muxlauncher.ui.ruleBox
import com.tifunction.xo.muxlauncher.ui.widgets.TabButton
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp
import com.tifunction.xo.muxlauncher.ui.widgets.tap

// The panel beside the stage: its tabs, then the open tab's controls. A question (delete,
// go live with warnings, back to the identity) or the colour picker takes the panel's place
// until it is answered.

/** The words for the logo editor's [key] in text.yaml. */
@Composable
fun le(key: String, values: Map<String, String> = emptyMap()): String =
    LocalLauncher.current.settings.text.get("logo_editor", key, values)

@Composable
fun LogoPanel(state: LogoEditorState, layout: LogoEditorLayout, actions: LogoActions) {
    val perRow = (layout.panelWidth / 7).coerceIn(1, 5)
    PanelBody {
        val confirm = state.confirm
        val picking = state.picking
        when {
            confirm != null -> ConfirmPanel(state, confirm)
            picking != null -> PaintPicker(state, picking, layout)
            else -> {
                ButtonGrid(
                    LogoMode.entries.map { mode ->
                        PanelButton(le("mode_" + mode.name.lowercase()), selected = state.mode == mode) {
                            state.mode = mode
                            state.message = ""
                        }
                    },
                    perRow,
                )
                Spacer(Modifier.height(cellsDp(1)))
                if (state.mode == LogoMode.VERSIONS) {
                    VersionsPanel(state, layout, actions, perRow)
                } else if (state.designKey == DesignKey.MONO) {
                    // One colour either follows Light or is a design of its own (μx's follow switch).
                    ToggleRow(le("follow"), state.model.mono.follow, le("on"), le("off")) { follow ->
                        val m = state.model
                        val next = if (follow) m.copy(mono = Mono(follow = true)) else m.copy(mono = Mono(follow = false, design = monoDesign(m.light)))
                        if (!state.change(next)) state.message = state.lockedText
                    }
                    if (!state.model.mono.follow) ModePanel(state, layout, actions, perRow)
                } else {
                    ModePanel(state, layout, actions, perRow)
                }
            }
        }
    }
}

@Composable
private fun ModePanel(state: LogoEditorState, layout: LogoEditorLayout, actions: LogoActions, perRow: Int) {
    when (state.mode) {
        LogoMode.X -> XPanel(state, perRow)
        LogoMode.MU -> MuPanel(state)
        LogoMode.TILE -> TilePanel(state)
        LogoMode.BACKGROUND -> BackgroundPanel(state, layout, actions, perRow)
        LogoMode.VERSIONS -> Unit
    }
}

/** The versions: the identity first, then the owner's, a page at a time; then what can be done to the one open. */
@Composable
private fun VersionsPanel(state: LogoEditorState, layout: LogoEditorLayout, actions: LogoActions, perRow: Int) {
    val env = LocalLauncher.current
    val file = state.file
    val ids = listOf(IDENTITY_ID) + file.versions.map { it.id }
    // The list takes what is left of the panel after the actions under it (about 22 cells).
    val perPage = ((layout.panelRows - 4 - 22) / ROW_CELLS).coerceIn(3, 12)
    var page by remember { mutableIntStateOf(0) }
    val pages = (ids.size + perPage - 1) / perPage
    page = page.coerceIn(0, (pages - 1).coerceAtLeast(0))
    PanelHeading(le("mode_versions"))
    for (id in ids.drop(page * perPage).take(perPage)) {
        val open = id == state.versionId
        Row(
            Modifier.fillMaxWidth().height(cellsDp(ROW_CELLS))
                .background(if (open) env.colours.ink else env.colours.paper)
                .ruleBottom(env.rules.row, env.colours.ink)
                .tap { state.open(id); state.message = "" }
                .padding(horizontal = cellsDp(0.5)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val colour = if (open) env.colours.paper else env.colours.ink
            LText(state.versionName(id, le("identity")), role = "title", color = colour, modifier = Modifier.weight(1f))
            if (id == file.live) LText(le("live_mark"), role = "label", color = colour)
        }
    }
    if (pages > 1) {
        Row(Modifier.fillMaxWidth().height(cellsDp(ROW_CELLS)), verticalAlignment = Alignment.CenterVertically) {
            TabButton(le("previous_page"), false, { if (page > 0) page-- }, Modifier.weight(1f).fillMaxHeight().dim(page == 0))
            Box(Modifier.width(cellsDp(5)), contentAlignment = Alignment.Center) {
                LText(le("version_count", mapOf("number" to (page + 1).toString(), "count" to pages.toString())), role = "label")
            }
            TabButton(le("next_page"), false, { if (page < pages - 1) page++ }, Modifier.weight(1f).fillMaxHeight().dim(page >= pages - 1))
        }
    }
    Spacer(Modifier.height(cellsDp(1)))

    // What can be done to the open version.
    val id = state.versionId
    val name = state.versionName(id, le("identity"))
    if (state.locked) PanelNote(le("locked"))
    var draft by remember(id) { mutableStateOf(name) }
    if (id != IDENTITY_ID) {
        NameRow(le("name"), draft, onValue = { draft = it.take(LogoFile.NAME_MAX) }, onDone = {
            state.replaceFile(state.file.rename(id, draft))
        })
    }
    val copyName = le("copy_name", mapOf("name" to name)).take(LogoFile.NAME_MAX)
    val deleteTitle = le("delete_title", mapOf("name" to name))
    ButtonGrid(
        listOf(
            PanelButton(le("duplicate")) {
                val (next, newId) = state.file.duplicate(state.model, copyName)
                state.replaceFile(next)
                state.open(newId)
            },
            PanelButton(le("rename"), enabled = id != IDENTITY_ID) { state.replaceFile(state.file.rename(id, draft)) },
            PanelButton(le("delete"), enabled = !state.locked) { state.confirm = LogoConfirm.Delete(id, deleteTitle) },
            PanelButton(le("make_live"), enabled = id != file.live) { actions.makeLive(id) },
            PanelButton(le("reset"), enabled = file.live != IDENTITY_ID) { state.confirm = LogoConfirm.Reset },
        ),
        perRow,
    )
}

/** A question in place of the panel, with its two answers. */
@Composable
private fun ConfirmPanel(state: LogoEditorState, confirm: LogoConfirm) {
    val settings = LocalLauncher.current.settings
    val resetDone = le("reset_done")
    when (confirm) {
        is LogoConfirm.Delete -> {
            PanelHeading(confirm.name)
            ButtonGrid(
                listOf(
                    PanelButton(le("delete")) {
                        state.replaceFile(state.file.delete(confirm.id))
                        state.open(state.file.live)
                        state.confirm = null
                    },
                    PanelButton(le("cancel")) { state.confirm = null },
                ),
                2,
            )
        }
        is LogoConfirm.LiveWithWarnings -> {
            PanelHeading(le("make_live"))
            PanelNote(le("live_warn_body", mapOf("count" to confirm.count.toString())))
            ButtonGrid(
                listOf(
                    PanelButton(le("make_live_anyway")) { goLive(state, settings, confirm.id) },
                    PanelButton(le("cancel")) { state.confirm = null },
                ),
                2,
            )
        }
        LogoConfirm.Reset -> {
            PanelHeading(le("reset"))
            PanelNote(le("reset_body"))
            ButtonGrid(
                listOf(
                    PanelButton(le("reset")) {
                        state.replaceFile(state.file.reset())
                        state.confirm = null
                        state.message = resetDone
                    },
                    PanelButton(le("cancel")) { state.confirm = null },
                ),
                2,
            )
        }
    }
}

/** The colour a paint draws on the open design's ground, for a PaintRow. */
@Composable
fun paintColour(state: LogoEditorState, paint: Paint?): Color? {
    val settings = LocalLauncher.current.settings
    val (hex, _) = editorResolver(settings, state.designKey).resolve(paint) ?: return null
    return parseColour(hex)
}

/** The words a PaintRow shows over the colour: a role's name, none, or nothing for a swatch. */
@Composable
fun paintWords(paint: Paint?): String? = when {
    paint == null -> le("paint_none")
    paint.token != null -> le("paint_" + paint.token)
    paint.hex != null -> le("paint_own")
    else -> null
}

/**
 * The colour picker: the logo's roles as buttons, then every swatch as a square. One colour
 * keeps to the tile and through roles, as μx does. The background takes swatches only, since
 * its colours are written into its SVG.
 */
@Composable
private fun PaintPicker(state: LogoEditorState, target: PaintTarget, layout: LogoEditorLayout) {
    val env = LocalLauncher.current
    val colours = env.settings.launcher.colours
    val mono = state.designKey == DesignKey.MONO
    val background = target == PaintTarget.BG_FILL || target == PaintTarget.BG_STROKE
    val noneAllowed = target in setOf(PaintTarget.PART_FILL, PaintTarget.PART_STROKE, PaintTarget.TILE, PaintTarget.BG_FILL, PaintTarget.BG_STROKE)
    val roles = when {
        background -> emptyList()
        mono -> listOf(LogoTokens.THROUGH, LogoTokens.TILE)
        else -> LogoTokens.all
    }
    Row(Modifier.fillMaxWidth().height(cellsDp(ROW_CELLS)), verticalAlignment = Alignment.CenterVertically) {
        LText(le("colour_title"), role = "subheading", modifier = Modifier.weight(1f))
        TabButton(le("done"), false, { state.picking = null }, Modifier.width(cellsDp(6)).fillMaxHeight())
    }
    Spacer(Modifier.height(cellsDp(1)))
    val pick: (Paint?) -> Unit = { paint -> applyPaint(state, target, paint); state.picking = null }
    val buttons = roles.map { PanelButton(le("paint_$it")) { pick(Paint.token(it)) } } +
        (if (noneAllowed) listOf(PanelButton(le("paint_none")) { pick(null) }) else emptyList())
    ButtonGrid(buttons, 2)
    if (mono) return
    Spacer(Modifier.height(cellsDp(1)))
    val names = colours.greys.keys + colours.accents.keys
    val perRow = ((layout.panelWidth - 1) / 3).coerceAtLeast(1)
    for (row in names.chunked(perRow)) {
        Row(Modifier.fillMaxWidth().height(cellsDp(3))) {
            for (name in row) {
                Box(
                    Modifier.width(cellsDp(3)).fillMaxHeight().padding(cellsDp(0.25))
                        .background(parseColour(env.settings.palette.hex(name)))
                        .ruleBox(env.rules.frame, env.colours.ink)
                        .tap { pick(Paint.swatch(name)) },
                )
            }
        }
    }
}

/** Sets the chosen paint on what the picker was opened for, keeping its opacity. */
private fun applyPaint(state: LogoEditorState, target: PaintTarget, paint: Paint?) {
    val d = state.design
    val colours = state.swatchHex
    when (target) {
        PaintTarget.PART_FILL, PaintTarget.PART_STROKE -> {
            val part = d.x.part(state.part)
            val old = if (target == PaintTarget.PART_FILL) part.fill else part.stroke
            val p = paint?.copy(opacity = old?.opacity ?: 100.0)
            val next = if (target == PaintTarget.PART_FILL) part.copy(fill = p) else part.copy(stroke = p)
            state.changeDesign(d.copy(x = d.x.withPart(state.part, next)))
        }
        PaintTarget.MU -> if (paint != null) state.changeDesign(d.copy(mu = d.mu.copy(paint = paint.copy(opacity = d.mu.paint.opacity))))
        PaintTarget.SHADOW -> if (paint != null) {
            state.changeDesign(d.copy(mu = d.mu.copy(shadow = d.mu.shadow.copy(paint = paint.copy(opacity = d.mu.shadow.paint.opacity)))))
        }
        PaintTarget.TILE -> state.changeDesign(d.copy(tile = d.tile.copy(paint = paint?.copy(opacity = d.tile.paint.opacity) ?: Paint())))
        PaintTarget.BG_FILL, PaintTarget.BG_STROKE -> {
            val key = if (target == PaintTarget.BG_FILL) "fill" else "stroke"
            val value = paint?.swatch?.let(colours) ?: "none"
            state.changeBackground(BackgroundEdit.setAttr(state.background, state.selected, key, value))
        }
    }
}

/** The colour of the background's selected shapes for a PaintRow: the first one's. */
fun bgColourOf(state: LogoEditorState, key: String): String? {
    val el = state.selected.minOrNull()?.let { state.background.getOrNull(it) } ?: return null
    val v = el.attr(key) ?: return if (key == "fill") "#000000" else null
    return SvgRender.colour(v).ifEmpty { null }
}
