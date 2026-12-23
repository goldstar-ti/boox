package com.tifunction.xo.muxlauncher.ui.logo

import com.tifunction.xo.muxlauncher.ui.widgets.sliderWords
import com.tifunction.xo.muxlauncher.ui.widgets.snapToStep
import com.tifunction.xo.muxlauncher.ui.widgets.OpacityControl
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.tifunction.xo.muxlauncher.logo.BackgroundEdit
import com.tifunction.xo.muxlauncher.logo.JoinOp
import com.tifunction.xo.muxlauncher.logo.LogoGlyphs
import com.tifunction.xo.muxlauncher.logo.LogoJoin
import com.tifunction.xo.muxlauncher.logo.LogoTokens
import com.tifunction.xo.muxlauncher.logo.Mu
import com.tifunction.xo.muxlauncher.logo.Paint
import com.tifunction.xo.muxlauncher.logo.Part
import com.tifunction.xo.muxlauncher.logo.PART_NAMES
import com.tifunction.xo.muxlauncher.logo.PartLimits
import com.tifunction.xo.muxlauncher.logo.Svg
import com.tifunction.xo.muxlauncher.logo.SvgEl
import com.tifunction.xo.muxlauncher.logo.XShape
import com.tifunction.xo.muxlauncher.logo.addPoint
import com.tifunction.xo.muxlauncher.logo.mirrored
import com.tifunction.xo.muxlauncher.logo.movePoint
import com.tifunction.xo.muxlauncher.logo.num2
import com.tifunction.xo.muxlauncher.logo.part
import com.tifunction.xo.muxlauncher.logo.removePoint
import com.tifunction.xo.muxlauncher.logo.setRadius
import com.tifunction.xo.muxlauncher.logo.withPart
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.parseColour
import com.tifunction.xo.muxlauncher.ui.widgets.TabButton
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp

// The tabs that change the design: the x, the micro sign, the tile and the background.

/** The x: a part at a time, a point at a time. */
@Composable
fun XPanel(state: LogoEditorState, perRow: Int) {
    val editor = LocalLauncher.current.settings.launcher.logoEditor
    val minus = le("minus")
    val plus = le("plus")
    val rising = le("guard_rising")
    val pair = le("mirror")
    val d = state.design
    val x = d.x
    ButtonGrid(PART_NAMES.map { name -> PanelButton(le("tab_$name"), selected = state.part == name) { state.part = name; state.point = 0 } }, 3)
    ToggleRow(pair, x.mirror, le("on"), le("off")) { state.changeDesign(d.copy(x = x.copy(mirror = it).mirrored())) }

    val part = x.part(state.part)
    val i = state.point.coerceIn(0, part.points.lastIndex)
    val pt = part.points[i]
    // A refused move says why: a through line that would fall, or held_b, which follows held_a.
    val why = if (state.part == "held_b") pair else rising
    fun apply(next: XShape?) {
        if (next == null) state.message = why else state.changeDesign(d.copy(x = next))
    }
    Row(Modifier.fillMaxWidth().height(cellsDp(ROW_CELLS)), verticalAlignment = Alignment.CenterVertically) {
        TabButton(le("previous_point"), false, { state.point = (i - 1 + part.points.size) % part.points.size }, Modifier.weight(1f).fillMaxHeight())
        Box(Modifier.weight(1.4f), contentAlignment = Alignment.Center) {
            LText(le("point", mapOf("number" to (i + 1).toString(), "count" to part.points.size.toString())), role = "label")
        }
        TabButton(le("next_point"), false, { state.point = (i + 1) % part.points.size }, Modifier.weight(1f).fillMaxHeight())
    }
    StepperRow(le("point_x"), pt.x, editor.nudge, 0.0, 64.0, minus, plus) { apply(x.movePoint(state.part, i, it, pt.y)) }
    StepperRow(le("point_y"), pt.y, editor.nudge, 0.0, 64.0, minus, plus) { apply(x.movePoint(state.part, i, pt.x, it)) }
    // Only a point with an edge on each side has a corner to round.
    if (part.closed || (i > 0 && i < part.points.lastIndex)) {
        StepperRow(le("point_r"), pt.r, editor.sizeStep, 0.0, PartLimits.MAX_RADIUS, minus, plus) { apply(x.setRadius(state.part, i, it)) }
    }
    ButtonGrid(
        listOf(
            PanelButton(le("add_point"), enabled = part.points.size < PartLimits.MAX_POINTS) {
                val added = x.addPoint(state.part, i)
                if (added == null) state.message = why else if (state.changeDesign(d.copy(x = added.first))) state.point = added.second
            },
            PanelButton(le("remove_point"), enabled = part.points.size > PartLimits.minPoints(part)) {
                apply(x.removePoint(state.part, i))
                state.point = (i - 1).coerceAtLeast(0)
            },
        ),
        2,
    )

    PanelHeading(le("part_${state.part}"))
    fun setPart(next: Part) {
        if (state.part == "held_b" && x.mirror) state.message = pair else state.changeDesign(d.copy(x = x.withPart(state.part, next)))
    }
    StepperRow(le("stroke_width"), part.strokeWidth, editor.sizeStep, 0.0, 30.0, minus, plus) { w ->
        // A width with no line colour gets the through colour, as μx gives a line when the width is set.
        setPart(part.copy(strokeWidth = w, stroke = part.stroke ?: if (w > 0) Paint.token(LogoTokens.THROUGH) else null))
    }
    ChoiceRow(le("cap"), listOf("round" to le("cap_round"), "butt" to le("cap_butt"), "square" to le("cap_square")), part.cap) { setPart(part.copy(cap = it)) }
    if (part.closed) {
        PaintRow(le("fill"), paintColour(state, part.fill), paintWords(part.fill)) { if (state.editable) state.picking = PaintTarget.PART_FILL }
    }
    PaintRow(le("stroke"), paintColour(state, part.stroke), paintWords(part.stroke)) { if (state.editable) state.picking = PaintTarget.PART_STROKE }
    val opacity = (part.stroke ?: part.fill)?.opacity ?: 100.0
    OpacityRow(le("opacity"), opacity) { o ->
        setPart(part.copy(fill = part.fill?.copy(opacity = o), stroke = part.stroke?.copy(opacity = o)))
    }
}

/** The micro sign: shown or not, its weight, thickening, size, place, colour and shadow. */
@Composable
fun MuPanel(state: LogoEditorState) {
    val editor = LocalLauncher.current.settings.launcher.logoEditor
    val minus = le("minus")
    val plus = le("plus")
    val d = state.design
    val mu = d.mu
    fun set(next: Mu) { state.changeDesign(d.copy(mu = next)) }
    ToggleRow(le("mu_show"), mu.show, le("on"), le("off")) { set(mu.copy(show = it)) }
    ChoiceRow(le("mu_weight"), LogoGlyphs.weights.keys.map { it to le("weight_$it") }, mu.weight) { set(mu.copy(weight = it)) }
    StepperRow(le("mu_thicken"), mu.thicken, editor.nudge, 0.0, editor.thickenMax, minus, plus) { set(mu.copy(thicken = it)) }
    StepperRow(le("mu_scale"), mu.scale, editor.percentStep.toDouble(), 50.0, 200.0, minus, plus) { set(mu.copy(scale = it)) }
    StepperRow(le("mu_dx"), mu.dx, editor.nudge, -8.0, 8.0, minus, plus) { set(mu.copy(dx = it)) }
    StepperRow(le("mu_dy"), mu.dy, editor.nudge, -8.0, 8.0, minus, plus) { set(mu.copy(dy = it)) }
    PaintRow(le("paint_mu"), paintColour(state, mu.paint), paintWords(mu.paint)) { if (state.editable) state.picking = PaintTarget.MU }
    OpacityRow(le("opacity"), mu.paint.opacity) { set(mu.copy(paint = mu.paint.copy(opacity = it))) }
    ToggleRow(le("shadow"), mu.shadow.on, le("on"), le("off")) { set(mu.copy(shadow = mu.shadow.copy(on = it))) }
    if (mu.shadow.on) {
        StepperRow(le("shadow_dx"), mu.shadow.dx, editor.nudge, -3.0, 3.0, minus, plus) { set(mu.copy(shadow = mu.shadow.copy(dx = it))) }
        StepperRow(le("shadow_dy"), mu.shadow.dy, editor.nudge, -3.0, 3.0, minus, plus) { set(mu.copy(shadow = mu.shadow.copy(dy = it))) }
        PaintRow(le("shadow"), paintColour(state, mu.shadow.paint), paintWords(mu.shadow.paint)) { if (state.editable) state.picking = PaintTarget.SHADOW }
    }
}

/** The tile behind the mark: its shape, corners and colour, and whether the background is kept inside it. */
@Composable
fun TilePanel(state: LogoEditorState) {
    val editor = LocalLauncher.current.settings.launcher.logoEditor
    val minus = le("minus")
    val plus = le("plus")
    val d = state.design
    val tile = d.tile
    ChoiceRow(
        le("tile_shape"),
        listOf("rounded" to le("shape_rounded"), "square" to le("shape_square"), "circle" to le("shape_circle")),
        tile.shape,
    ) { state.changeDesign(d.copy(tile = tile.copy(shape = it))) }
    if (tile.shape == "rounded") {
        StepperRow(le("tile_radius"), tile.radius, editor.percentStep.toDouble(), 0.0, 50.0, minus, plus) {
            state.changeDesign(d.copy(tile = tile.copy(radius = it)))
        }
    }
    PaintRow(le("paint_tile"), paintColour(state, tile.paint), paintWords(tile.paint)) { if (state.editable) state.picking = PaintTarget.TILE }
    OpacityRow(le("opacity"), tile.paint.opacity) { state.changeDesign(d.copy(tile = tile.copy(paint = tile.paint.copy(opacity = it)))) }
    ToggleRow(le("clip"), d.background.clip, le("on"), le("off")) {
        state.changeDesign(d.copy(background = d.background.copy(clip = it)))
    }
}

/** The background: tools, arrangement, joins, files and start shapes on one tab; colours on the other. */
@Composable
fun BackgroundPanel(state: LogoEditorState, layout: LogoEditorLayout, actions: LogoActions, perRow: Int) {
    val env = LocalLauncher.current
    val editor = env.settings.launcher.logoEditor
    var colourTab by remember { mutableStateOf(false) }
    ButtonGrid(
        listOf(
            PanelButton(le("shapes"), selected = !colourTab) { colourTab = false },
            PanelButton(le("colour_title"), selected = colourTab) { colourTab = true },
        ),
        2,
    )
    val nodes = state.background
    val sel = state.selected.filter { it in nodes.indices }.toSet()
    PanelNote(if (sel.isEmpty()) le("nothing_selected") else le("selected_count", mapOf("count" to sel.size.toString())))
    if (colourTab) {
        BackgroundColours(state, nodes, sel)
        return
    }
    val joinFailed = le("join_failed")
    fun joined(op: JoinOp) {
        val result = LogoJoin.join(nodes, sel, op)
        if (result == null) state.message = joinFailed else state.changeBackground(result.first, setOf(result.second))
    }
    fun arranged(result: Pair<List<SvgEl>, Set<Int>>) { state.changeBackground(result.first, result.second) }

    PanelHeading(le("tool"))
    ButtonGrid(
        listOf("select", "pathedit", "rect", "ellipse", "line", "path").map { tool ->
            PanelButton(le("tool_$tool"), selected = state.tool == tool) { state.tool = tool }
        },
        perRow,
    )
    PanelHeading(le("arrange"))
    val any = sel.isNotEmpty()
    ButtonGrid(
        listOf(
            PanelButton(le("group"), enabled = sel.size > 1) {
                val (next, at) = BackgroundEdit.group(nodes, sel)
                state.changeBackground(next, setOf(at))
            },
            PanelButton(le("ungroup"), enabled = sel.size == 1 && nodes[sel.first()].name == "g") { arranged(BackgroundEdit.ungroup(nodes, sel.first())) },
            PanelButton(le("front"), enabled = any) { arranged(BackgroundEdit.toFront(nodes, sel)) },
            PanelButton(le("back"), enabled = any) { arranged(BackgroundEdit.toBack(nodes, sel)) },
            PanelButton(le("up"), enabled = any) { arranged(BackgroundEdit.forward(nodes, sel)) },
            PanelButton(le("down"), enabled = any) { arranged(BackgroundEdit.backward(nodes, sel)) },
        ),
        perRow,
    )
    PanelHeading(le("shapes"))
    ButtonGrid(
        listOf(
            PanelButton(le("join"), enabled = sel.size > 1) { joined(JoinOp.UNION) },
            PanelButton(le("cut"), enabled = sel.size > 1) { joined(JoinOp.DIFFERENCE) },
            PanelButton(le("overlap"), enabled = sel.size > 1) { joined(JoinOp.INTERSECT) },
            PanelButton(le("remove"), enabled = any) { state.changeBackground(BackgroundEdit.delete(nodes, sel), emptySet()) },
        ),
        perRow,
    )
    PanelHeading(le("file"))
    ButtonGrid(
        listOf(
            PanelButton(le("import"), enabled = state.editable) { actions.importSvg() },
            PanelButton(le("export")) { actions.exportSvg() },
        ),
        perRow,
    )
    PanelHeading(le("start_from"))
    val fill = state.swatchHex(editor.shapeFill)
    ButtonGrid(
        editor.startShapes.map { (name, svg) ->
            PanelButton(le("start_$name"), enabled = state.editable) {
                val shape = runCatching { Svg.parse(svg).single() }.getOrNull() ?: return@PanelButton
                val painted = shape.with("fill", fill).with("fill-opacity", num2(editor.shapeOpacity / 100.0))
                state.changeBackground(nodes + painted, setOf(nodes.size))
            }
        },
        perRow,
    )
}

/** The selected shapes' fill, line and opacity. */
@Composable
private fun BackgroundColours(state: LogoEditorState, nodes: List<SvgEl>, sel: Set<Int>) {
    val editor = LocalLauncher.current.settings.launcher.logoEditor
    val minus = le("minus")
    val plus = le("plus")
    val first = sel.minOrNull()?.let { nodes.getOrNull(it) }
    fun set(key: String, value: String?) { if (sel.isNotEmpty()) state.changeBackground(BackgroundEdit.setAttr(nodes, sel, key, value)) }
    fun percent(key: String) = ((first?.attr(key)?.toDoubleOrNull() ?: 1.0) * 100)
    val fill = bgColourOf(state, "fill")
    val stroke = bgColourOf(state, "stroke")
    val settings = LocalLauncher.current.settings
    val resolver = editorResolver(settings, state.designKey)
    PaintRow(le("fill"), fill?.let { parseColour(resolver.svgColour(it)) }, if (fill == null) le("paint_none") else null) {
        if (sel.isNotEmpty() && state.editable) state.picking = PaintTarget.BG_FILL
    }
    OpacityRow(le("fill_opacity"), percent("fill-opacity")) { set("fill-opacity", num4(it / 100)) }
    PaintRow(le("stroke"), stroke?.let { parseColour(resolver.svgColour(it)) }, if (stroke == null) le("paint_none") else null) {
        if (sel.isNotEmpty() && state.editable) state.picking = PaintTarget.BG_STROKE
    }
    val width = first?.attr("stroke-width")?.toDoubleOrNull() ?: if (stroke == null) 0.0 else 1.0
    StepperRow(le("stroke_width"), width, editor.sizeStep, 0.0, 30.0, minus, plus) { w ->
        if (sel.isEmpty()) return@StepperRow
        // A width with no line gives the shape a line in the ink's colour, as μx does.
        var next = BackgroundEdit.setAttr(nodes, sel, "stroke-width", num2(w))
        if (w > 0 && stroke == null) next = BackgroundEdit.setAttr(next, sel, "stroke", state.swatchHex(settings.launcher.colours.ink))
        state.changeBackground(next)
    }
    OpacityRow(le("stroke_opacity"), percent("stroke-opacity")) { set("stroke-opacity", num4(it / 100)) }
    OpacityRow(le("opacity"), percent("opacity")) { set("opacity", num4(it / 100)) }
    Spacer(Modifier.height(cellsDp(1)))
    val d = state.design
    ToggleRow(le("clip"), d.background.clip, le("on"), le("off")) {
        state.changeDesign(d.copy(background = d.background.copy(clip = it)))
    }
}

/**
 * An opacity of the logo, in per cent: the shared opacity control (config.yaml controls.opacity)
 * under its name. Reset goes back to 100, fully opaque. The value is snapped to the control's
 * step, so one read from a file with more decimals shows as the slider has it.
 */
@Composable
private fun OpacityRow(label: String, percent: Double, onChange: (Double) -> Unit) {
    val step = LocalLauncher.current.settings.launcher.controls.opacity.step
    OpacityControl(snapToStep(percent, 0.0, 100.0, step), default = 100.0, onChange = onChange, rowHeight = cellsDp(ROW_CELLS), label = label)
}

/** [value] with up to four decimals, for an SVG opacity of a percentage in steps of 0.05. */
private fun num4(value: Double): String = sliderWords(value)
