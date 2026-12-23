package com.tifunction.xo.muxlauncher.ui.logo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import com.tifunction.xo.muxlauncher.logo.Affine
import com.tifunction.xo.muxlauncher.logo.BackgroundEdit
import com.tifunction.xo.muxlauncher.logo.Box
import com.tifunction.xo.muxlauncher.logo.LogoParts
import com.tifunction.xo.muxlauncher.logo.PART_NAMES
import com.tifunction.xo.muxlauncher.logo.Pt
import com.tifunction.xo.muxlauncher.logo.STAGE_VIEW
import com.tifunction.xo.muxlauncher.logo.SvgEl
import com.tifunction.xo.muxlauncher.logo.SvgRender
import com.tifunction.xo.muxlauncher.logo.bounds
import com.tifunction.xo.muxlauncher.logo.logoOps
import com.tifunction.xo.muxlauncher.logo.movePoint
import com.tifunction.xo.muxlauncher.logo.muSegs
import com.tifunction.xo.muxlauncher.logo.num2
import com.tifunction.xo.muxlauncher.logo.part
import com.tifunction.xo.muxlauncher.logo.tileSegs
import com.tifunction.xo.muxlauncher.logo.transformed
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import kotlin.math.hypot

// The stage: the design drawn large on its 64 unit grid, and what the pen or a finger does on
// it. On the x's tab a point is dragged; on the micro sign's tab the sign is; on the
// background's tab the tool decides: select and move (and resize by the corner square), move
// a path's points, draw a rectangle, an ellipse, a line, or a path by hand.
//
// A drag is shown as it goes (state.preview) and saved, with one Undo step, when the pen lifts.

/** How big a point's handle is drawn, in grid units, as μx draws it. */
private const val HANDLE_UNITS = 1.2

/** A drag on the stage: where it goes, and what happens when it ends. */
private interface StageDrag {
    fun move(p: Pt)
    fun end(p: Pt, moved: Boolean)
}

@Composable
fun LogoStage(state: LogoEditorState, modifier: Modifier) {
    val env = LocalLauncher.current
    val settings = env.settings
    val editor = settings.launcher.logoEditor
    val key = state.designKey
    val design = state.design
    val prepared = remember(design, key, settings) {
        prepare(logoOps(design, editorResolver(settings, key), LogoParts(tile = true, mu = true, background = true)))
    }
    // A path being drawn by hand, in grid units: drawn over the stage until the pen lifts.
    var stroke by remember { mutableStateOf(listOf<Pt>()) }
    val ground = if (groundOf(key) == LogoGround.INK) env.colours.ink else env.colours.paper
    val colours = env.colours
    val cellPx = env.cellPx

    val gestures = Modifier.pointerInput(state, settings) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val ppu = size.width / STAGE_VIEW.w.toFloat()
            fun grid(o: Offset) = Pt(STAGE_VIEW.x + o.x / ppu, STAGE_VIEW.y + o.y / ppu)
            // A finger needs more room than a handle is drawn: at least a cell round it.
            val reach = maxOf(HANDLE_UNITS * 1.5, cellPx / ppu.toDouble())
            val drag = startDrag(state, grid(down.position), reach, editor.snap, editor.penTolerance, editor.lineWidth, editor.shapeFill, editor.shapeOpacity) { stroke = it }
            var moved = false
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                    drag?.end(grid(change.position), moved)
                    break
                }
                if (!moved && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                if (moved) {
                    drag?.move(grid(change.position))
                    change.consume()
                }
            }
        }
    }

    Canvas(modifier.fillMaxSize().background(ground).then(gestures)) {
        val ppu = size.width / STAGE_VIEW.w.toFloat()
        fun px(p: Pt) = Offset(((p.x - STAGE_VIEW.x) * ppu).toFloat(), ((p.y - STAGE_VIEW.y) * ppu).toFloat())
        drawGrid(::px, colours.overlay, colours.divider)
        drawLogo(prepared, STAGE_VIEW, ppu)
        // The tile's outline, so its shape shows even when it is the ground's own colour.
        val toPx = Affine(a = ppu.toDouble(), d = ppu.toDouble(), e = -STAGE_VIEW.x * ppu, f = -STAGE_VIEW.y * ppu)
        drawPath(composePath(tileSegs(design.tile).transformed(toPx), false), colours.divider, style = Stroke(2f))
        val handle = maxOf((HANDLE_UNITS * ppu).toFloat(), cellPx * 0.4f)
        when (state.mode) {
            LogoMode.X -> {
                val x = design.x
                for (name in PART_NAMES) {
                    val part = x.part(name)
                    val chosen = name == state.part
                    part.points.forEachIndexed { i, pt ->
                        val at = px(pt.pt)
                        if (!chosen) {
                            drawCircle(colours.ink, handle * 0.35f, at)
                            drawCircle(colours.paper, handle * 0.35f, at, style = Stroke(2f))
                        } else if (i == state.point) {
                            drawCircle(colours.ink, handle, at)
                            drawCircle(colours.paper, handle, at, style = Stroke(3f))
                        } else {
                            drawCircle(colours.paper, handle, at)
                            drawCircle(colours.ink, handle, at, style = Stroke(3f))
                        }
                    }
                }
            }
            LogoMode.MU -> bounds(muSegs(design.mu))?.let { drawBox(it, ::px, colours.ink, colours.paper) }
            LogoMode.BACKGROUND -> {
                val nodes = state.background
                for (i in state.selected) {
                    val el = nodes.getOrNull(i) ?: continue
                    SvgRender.bounds(el)?.let { drawBox(it, ::px, colours.ink, colours.paper) }
                }
                if (state.tool == "select") {
                    BackgroundEdit.bounds(nodes, state.selected)?.let { box ->
                        val corner = px(Pt(box.right, box.bottom))
                        drawRect(colours.ink, corner - Offset(handle, handle), Size(handle * 2, handle * 2))
                        drawRect(colours.paper, corner - Offset(handle, handle), Size(handle * 2, handle * 2), style = Stroke(3f))
                    }
                }
                if (state.tool == "pathedit" && state.selected.size == 1) {
                    val el = nodes.getOrNull(state.selected.first())?.let(BackgroundEdit::toPath)
                    if (el != null) for (n in BackgroundEdit.nodes(el)) {
                        drawCircle(colours.paper, handle * 0.7f, px(n))
                        drawCircle(colours.ink, handle * 0.7f, px(n), style = Stroke(3f))
                    }
                }
            }
            else -> Unit
        }
        if (stroke.size > 1) {
            for (k in 1 until stroke.size) drawLine(colours.ink, px(stroke[k - 1]), px(stroke[k]), strokeWidth = 3f)
        }
    }
}

/** The grid: a line every 4 units, a stronger one every 16, and the clear space's box at 7.5 and 56.5. */
private fun DrawScope.drawGrid(px: (Pt) -> Offset, minor: Color, major: Color) {
    for (u in 0..64 step 4) {
        val colour = if (u % 16 == 0) major else minor
        drawLine(colour, px(Pt(u.toDouble(), 0.0)), px(Pt(u.toDouble(), 64.0)), strokeWidth = 2f)
        drawLine(colour, px(Pt(0.0, u.toDouble())), px(Pt(64.0, u.toDouble())), strokeWidth = 2f)
    }
    val a = px(Pt(7.5, 7.5))
    val b = px(Pt(56.5, 56.5))
    drawRect(major, a, Size(b.x - a.x, b.y - a.y), style = Stroke(2f))
}

/** A box round a selection: ink with a paper line inside it, so it shows on either ground. */
private fun DrawScope.drawBox(box: Box, px: (Pt) -> Offset, ink: Color, paper: Color) {
    val a = px(Pt(box.x, box.y))
    val b = px(Pt(box.right, box.bottom))
    drawRect(ink, a, Size(b.x - a.x, b.y - a.y), style = Stroke(3f))
    drawRect(paper, a + Offset(3f, 3f), Size(b.x - a.x - 6f, b.y - a.y - 6f), style = Stroke(2f))
}

private fun snap(p: Pt, step: Double) = Pt(BackgroundEdit.snap(p.x, step), BackgroundEdit.snap(p.y, step))

/** What a touch at [at] starts, by the open tab and tool; null when it starts nothing. */
private fun startDrag(
    state: LogoEditorState,
    at: Pt,
    reach: Double,
    snapStep: Double,
    tolerance: Double,
    lineWidth: Double,
    shapeFill: String,
    shapeOpacity: Int,
    showStroke: (List<Pt>) -> Unit,
): StageDrag? {
    state.message = ""
    val design = state.design
    return when (state.mode) {
        LogoMode.X -> {
            // The nearest point of any part within reach; held_b follows held_a while mirrored.
            var best: Pair<String, Int>? = null
            var bestDistance = reach
            for (name in PART_NAMES) {
                if (name == "held_b" && design.x.mirror) continue
                design.x.part(name).points.forEachIndexed { i, pt ->
                    val d = hypot(pt.x - at.x, pt.y - at.y)
                    if (d <= bestDistance) { bestDistance = d; best = name to i }
                }
            }
            val (name, index) = best ?: return null
            state.part = name
            state.point = index
            object : StageDrag {
                override fun move(p: Pt) {
                    val q = snap(p, snapStep)
                    design.x.movePoint(name, index, q.x, q.y)?.let { state.previewDesign(design.copy(x = it)) }
                }
                override fun end(p: Pt, moved: Boolean) {
                    state.preview?.let { state.change(it) }
                }
            }
        }
        LogoMode.MU -> {
            val mu = design.mu
            object : StageDrag {
                override fun move(p: Pt) {
                    val dx = BackgroundEdit.snap((mu.dx + p.x - at.x).coerceIn(-8.0, 8.0), snapStep)
                    val dy = BackgroundEdit.snap((mu.dy + p.y - at.y).coerceIn(-8.0, 8.0), snapStep)
                    state.previewDesign(design.copy(mu = mu.copy(dx = dx, dy = dy)))
                }
                override fun end(p: Pt, moved: Boolean) {
                    state.preview?.let { state.change(it) }
                }
            }
        }
        LogoMode.BACKGROUND -> backgroundDrag(state, at, reach, snapStep, tolerance, lineWidth, shapeFill, shapeOpacity, showStroke)
        else -> null
    }
}

private fun backgroundDrag(
    state: LogoEditorState,
    at: Pt,
    reach: Double,
    snapStep: Double,
    tolerance: Double,
    lineWidth: Double,
    shapeFill: String,
    shapeOpacity: Int,
    showStroke: (List<Pt>) -> Unit,
): StageDrag? {
    val nodes = state.background
    val colour = state.swatchHex(shapeFill) ?: return null
    val fillPaint = mapOf("fill" to colour, "fill-opacity" to num2(shapeOpacity / 100.0))
    val linePaint = mapOf(
        "fill" to "none", "stroke" to colour, "stroke-width" to num2(lineWidth),
        "stroke-linecap" to "round", "stroke-linejoin" to "round",
    )
    fun commitNew(make: (Pt, Pt) -> SvgEl?): StageDrag {
        val a = snap(at, snapStep)
        return object : StageDrag {
            override fun move(p: Pt) {
                make(a, snap(p, snapStep))?.let { state.previewBackground(nodes + it) }
            }
            override fun end(p: Pt, moved: Boolean) {
                val el = if (moved) make(a, snap(p, snapStep)) else null
                state.preview = null
                if (el != null) state.changeBackground(nodes + el, setOf(nodes.size))
            }
        }
    }
    return when (state.tool) {
        "rect" -> commitNew { a, b -> BackgroundEdit.rect(a, b, fillPaint) }
        "ellipse" -> commitNew { a, b -> BackgroundEdit.ellipse(a, b, fillPaint) }
        "line" -> commitNew { a, b -> BackgroundEdit.line(a, b, linePaint) }
        "path" -> {
            val points = mutableListOf(at)
            object : StageDrag {
                override fun move(p: Pt) {
                    points += p
                    showStroke(points.toList())
                }
                override fun end(p: Pt, moved: Boolean) {
                    showStroke(emptyList())
                    val el = BackgroundEdit.drawnPath(points, tolerance, linePaint) ?: return
                    state.changeBackground(nodes + el, setOf(nodes.size))
                }
            }
        }
        "pathedit" -> {
            val index = state.selected.singleOrNull()
            val path = index?.let { nodes.getOrNull(it) }?.let(BackgroundEdit::toPath)
            val near = path?.let { el -> BackgroundEdit.nodes(el).withIndex().minByOrNull { hypot(it.value.x - at.x, it.value.y - at.y) } }
            if (path == null || near == null || hypot(near.value.x - at.x, near.value.y - at.y) > reach) {
                // Not on a node: a tap picks the shape whose points to show.
                val hit = BackgroundEdit.hit(nodes, at, reach / 2)
                state.selected = if (hit == null) emptySet() else setOf(hit)
                return null
            }
            object : StageDrag {
                fun moved(p: Pt) = nodes.toMutableList().also { it[index] = BackgroundEdit.moveNode(path, near.index, snap(p, snapStep)) }
                override fun move(p: Pt) = state.previewBackground(moved(p))
                override fun end(p: Pt, moved: Boolean) {
                    state.preview = null
                    if (moved) state.changeBackground(moved(p))
                }
            }
        }
        else -> selectDrag(state, nodes, at, reach, snapStep)
    }
}

/** Select: a tap adds a shape to the selection or takes it out; a drag moves the selection; the corner square resizes it. */
private fun selectDrag(state: LogoEditorState, nodes: List<SvgEl>, at: Pt, reach: Double, snapStep: Double): StageDrag {
    val box = BackgroundEdit.bounds(nodes, state.selected)
    if (box != null && hypot(box.right - at.x, box.bottom - at.y) <= reach) {
        val sel = state.selected
        return object : StageDrag {
            fun resized(p: Pt): List<SvgEl> {
                val q = snap(p, snapStep)
                return BackgroundEdit.resize(nodes, sel, box, Box(box.x, box.y, q.x - box.x, q.y - box.y))
            }
            override fun move(p: Pt) = state.previewBackground(resized(p))
            override fun end(p: Pt, moved: Boolean) {
                state.preview = null
                if (moved) state.changeBackground(resized(p), sel)
            }
        }
    }
    val hit = BackgroundEdit.hit(nodes, at, reach / 2)
    return object : StageDrag {
        var sel = state.selected
        override fun move(p: Pt) {
            if (hit == null) return
            if (hit !in sel) sel = setOf(hit)
            val dx = BackgroundEdit.snap(p.x - at.x, snapStep)
            val dy = BackgroundEdit.snap(p.y - at.y, snapStep)
            state.selected = sel
            state.previewBackground(BackgroundEdit.moveBy(nodes, sel, dx, dy))
        }
        override fun end(p: Pt, moved: Boolean) {
            state.preview = null
            when {
                moved && hit != null -> state.changeBackground(
                    BackgroundEdit.moveBy(nodes, sel, BackgroundEdit.snap(p.x - at.x, snapStep), BackgroundEdit.snap(p.y - at.y, snapStep)),
                    sel,
                )
                hit == null -> state.selected = emptySet()
                hit in state.selected -> state.selected = state.selected - hit
                else -> state.selected = state.selected + hit
            }
        }
    }
}
