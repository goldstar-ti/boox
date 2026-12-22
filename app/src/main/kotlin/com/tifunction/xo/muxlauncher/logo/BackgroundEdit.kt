package com.tifunction.xo.muxlauncher.logo

import kotlin.math.abs
import kotlin.math.hypot

// The background editor's changes, as plain functions from one list of elements to the next.
// The editor keeps each list it shows on an undo stack, so a change never edits a list in
// place: it returns a new one. The joins, which need Android's path engine, are in LogoJoin.kt.
//
// The editor works on the background's top elements: a tap selects one, a group counts as one.

/** The attributes that say where a shape is, which a shape loses when it becomes a path. */
private val GEOMETRY = setOf("d", "x", "y", "width", "height", "rx", "ry", "cx", "cy", "r", "x1", "y1", "x2", "y2", "points")

/** The attributes that say how a shape is painted, which a group passes to its children. */
val PAINT_ATTRS = listOf(
    "fill", "fill-opacity", "fill-rule", "stroke", "stroke-width", "stroke-opacity",
    "stroke-linecap", "stroke-linejoin", "stroke-dasharray",
)

object BackgroundEdit {

    /** The top element under [p], the one drawn last first, or null. Lines count within [slop] units. */
    fun hit(nodes: List<SvgEl>, p: Pt, slop: Double): Int? {
        val shapes = SvgRender.shapes(nodes)
        for (s in shapes.asReversed()) {
            val lines = sample(s.segs, 0.5)
            if (s.fill != null && insideEvenOdd(p, lines.map { it.copy(closed = true) })) return s.top
            val reach = (if (s.stroke != null) s.strokeWidth / 2 else 0.0) + slop
            if (lines.any { distToPolyline(p, it) <= reach }) return s.top
        }
        return null
    }

    /** The box round the selected elements. */
    fun bounds(nodes: List<SvgEl>, selected: Set<Int>): Box? =
        selected.sorted().mapNotNull { nodes.getOrNull(it)?.let(SvgRender::bounds) }.reduceOrNull { a, b -> a.union(b) }

    /** [el] with [m] applied after its own transform. An identity transform is left out. */
    fun transform(el: SvgEl, m: Affine): SvgEl {
        val next = m * parseTransform(el.attr("transform"))
        return el.with("transform", if (next.isIdentity) null else next.svg())
    }

    fun moveBy(nodes: List<SvgEl>, selected: Set<Int>, dx: Double, dy: Double): List<SvgEl> =
        nodes.mapIndexed { i, el -> if (i in selected) transform(el, Affine.translate(dx, dy)) else el }

    /** Scales the selection so its box goes from [from] to [to]. */
    fun resize(nodes: List<SvgEl>, selected: Set<Int>, from: Box, to: Box): List<SvgEl> {
        if (from.w <= 0 || from.h <= 0 || to.w <= 0.5 || to.h <= 0.5) return nodes
        val m = Affine.translate(to.x, to.y) * Affine.scale(to.w / from.w, to.h / from.h) * Affine.translate(-from.x, -from.y)
        return nodes.mapIndexed { i, el -> if (i in selected) transform(el, m) else el }
    }

    fun delete(nodes: List<SvgEl>, selected: Set<Int>): List<SvgEl> = nodes.filterIndexed { i, _ -> i !in selected }

    /** Puts the selection in one group, at the place of the highest selected element. Returns the list and the group's index. */
    fun group(nodes: List<SvgEl>, selected: Set<Int>): Pair<List<SvgEl>, Int> {
        if (selected.size < 2) return nodes to (selected.firstOrNull() ?: -1)
        val picked = selected.sorted().map { nodes[it] }
        val rest = nodes.filterIndexed { i, _ -> i !in selected }.toMutableList()
        val at = (selected.max() - (selected.size - 1)).coerceIn(0, rest.size)
        rest.add(at, SvgEl("g", children = picked))
        return rest to at
    }

    /** Takes a group apart: each child keeps the group's transform and the paint it took from the group. */
    fun ungroup(nodes: List<SvgEl>, index: Int): Pair<List<SvgEl>, Set<Int>> {
        val g = nodes.getOrNull(index) ?: return nodes to emptySet()
        if (g.name != "g") return nodes to setOf(index)
        val m = parseTransform(g.attr("transform"))
        val opacity = g.attr("opacity")?.toDoubleOrNull()
        val children = g.children.map { child ->
            var c = transform(child, m)
            for (key in PAINT_ATTRS) {
                val v = g.attr(key)
                if (v != null && c.attr(key) == null) c = c.with(key, v)
            }
            if (opacity != null) {
                val own = c.attr("opacity")?.toDoubleOrNull() ?: 1.0
                c = c.with("opacity", num2(own * opacity))
            }
            c
        }
        val out = nodes.toMutableList()
        out.removeAt(index)
        out.addAll(index, children)
        return out to children.indices.map { index + it }.toSet()
    }

    /** The selection drawn last (on top), in its own order. */
    fun toFront(nodes: List<SvgEl>, selected: Set<Int>): Pair<List<SvgEl>, Set<Int>> {
        val picked = selected.sorted().map { nodes[it] }
        val rest = nodes.filterIndexed { i, _ -> i !in selected }
        return (rest + picked) to picked.indices.map { rest.size + it }.toSet()
    }

    fun toBack(nodes: List<SvgEl>, selected: Set<Int>): Pair<List<SvgEl>, Set<Int>> {
        val picked = selected.sorted().map { nodes[it] }
        val rest = nodes.filterIndexed { i, _ -> i !in selected }
        return (picked + rest) to picked.indices.toSet()
    }

    /** One step forward: each selected element swaps with the one above it. */
    fun forward(nodes: List<SvgEl>, selected: Set<Int>): Pair<List<SvgEl>, Set<Int>> {
        val out = nodes.toMutableList()
        val sel = selected.toMutableSet()
        for (i in selected.sortedDescending()) {
            if (i + 1 < out.size && (i + 1) !in sel) {
                out[i] = out[i + 1].also { out[i + 1] = out[i] }
                sel.remove(i); sel.add(i + 1)
            }
        }
        return out to sel
    }

    fun backward(nodes: List<SvgEl>, selected: Set<Int>): Pair<List<SvgEl>, Set<Int>> {
        val out = nodes.toMutableList()
        val sel = selected.toMutableSet()
        for (i in selected.sorted()) {
            if (i - 1 >= 0 && (i - 1) !in sel) {
                out[i] = out[i - 1].also { out[i - 1] = out[i] }
                sel.remove(i); sel.add(i - 1)
            }
        }
        return out to sel
    }

    /** Sets an attribute on every selected element; null removes it. */
    fun setAttr(nodes: List<SvgEl>, selected: Set<Int>, key: String, value: String?): List<SvgEl> =
        nodes.mapIndexed { i, el -> if (i in selected) el.with(key, value) else el }

    /** A shape as a path element with the same look, so its points can be moved. A group cannot. */
    fun toPath(el: SvgEl): SvgEl? {
        if (el.name == "path") return el
        val segs = SvgRender.outline(el)
        if (segs.isEmpty()) return null
        val attrs = LinkedHashMap<String, String>()
        attrs["d"] = PathData.write(segs)
        for ((k, v) in el.attrs) if (k !in GEOMETRY) attrs[k] = v
        // A line and a polyline have no fill, whatever their fill says.
        if (el.name == "line" || el.name == "polyline") attrs["fill"] = "none"
        return SvgEl("path", attrs)
    }

    /** The points a path's nodes are drawn at on the grid: each segment's end, after the path's transform. */
    fun nodes(el: SvgEl): List<Pt> {
        val m = parseTransform(el.attr("transform"))
        return PathData.parse(el.attr("d") ?: "").mapNotNull { it.end?.let(m::apply) }
    }

    /**
     * The path with node [k] (counted as [nodes] counts them) moved to [to] on the grid. The
     * curve handles on either side of the node move with it, so a curve keeps its shape.
     */
    fun moveNode(el: SvgEl, k: Int, to: Pt): SvgEl {
        if (el.name != "path") return el
        val m = parseTransform(el.attr("transform"))
        val local = m.inverse().apply(to)
        val segs = PathData.parse(el.attr("d") ?: "").toMutableList()
        val withEnd = segs.indices.filter { segs[it].end != null }
        val at = withEnd.getOrNull(k) ?: return el
        val old = segs[at].end!!
        val d = local - old
        segs[at] = when (val s = segs[at]) {
            is Seg.MoveTo -> Seg.MoveTo(local)
            is Seg.LineTo -> Seg.LineTo(local)
            is Seg.QuadTo -> Seg.QuadTo(s.c, local)
            is Seg.CubicTo -> Seg.CubicTo(s.c1, s.c2 + d, local)
            Seg.Close -> Seg.Close
        }
        val after = at + 1
        if (after < segs.size) {
            val s = segs[after]
            if (s is Seg.CubicTo) segs[after] = Seg.CubicTo(s.c1 + d, s.c2, s.p)
        }
        return el.with("d", PathData.write(segs))
    }

    fun rect(a: Pt, b: Pt, paint: Map<String, String>): SvgEl? {
        val x = minOf(a.x, b.x); val y = minOf(a.y, b.y)
        val w = abs(a.x - b.x); val h = abs(a.y - b.y)
        if (w < 0.5 || h < 0.5) return null
        return SvgEl("rect", linkedMapOf("x" to num2(x), "y" to num2(y), "width" to num2(w), "height" to num2(h)) + paint)
    }

    fun ellipse(a: Pt, b: Pt, paint: Map<String, String>): SvgEl? {
        val rx = abs(a.x - b.x) / 2; val ry = abs(a.y - b.y) / 2
        if (rx < 0.25 || ry < 0.25) return null
        return SvgEl("ellipse", linkedMapOf("cx" to num2((a.x + b.x) / 2), "cy" to num2((a.y + b.y) / 2), "rx" to num2(rx), "ry" to num2(ry)) + paint)
    }

    fun line(a: Pt, b: Pt, paint: Map<String, String>): SvgEl? {
        if (hypot(a.x - b.x, a.y - b.y) < 0.5) return null
        return SvgEl("line", linkedMapOf("x1" to num2(a.x), "y1" to num2(a.y), "x2" to num2(b.x), "y2" to num2(b.y)) + paint)
    }

    /**
     * A path drawn with the pen or a finger: the points it passed through, thinned to the ones
     * that matter (see simplify) and joined by straight lines. Closed when it ends near where it
     * began.
     */
    fun drawnPath(points: List<Pt>, tolerance: Double, paint: Map<String, String>): SvgEl? {
        if (points.size < 2) return null
        val kept = simplify(points, tolerance)
        if (kept.size < 2) return null
        val closed = kept.size > 2 && hypot(kept.first().x - kept.last().x, kept.first().y - kept.last().y) < tolerance * 4
        val pts = if (closed) kept.dropLast(1) else kept
        return SvgEl("path", linkedMapOf("d" to PathData.write(polySegs(pts, closed))) + paint)
    }

    /**
     * The Ramer-Douglas-Peucker thinning: keep the point furthest from the line between the
     * ends if it is more than [tolerance] away, and do the same on each side of it. A stroke of
     * hundreds of pen samples becomes a few dozen points with the same shape.
     */
    fun simplify(points: List<Pt>, tolerance: Double): List<Pt> {
        if (points.size < 3) return points
        var worst = 0.0
        var at = 0
        for (i in 1 until points.size - 1) {
            val d = distToSegment(points[i], points.first(), points.last())
            if (d > worst) { worst = d; at = i }
        }
        if (worst <= tolerance) return listOf(points.first(), points.last())
        val left = simplify(points.subList(0, at + 1), tolerance)
        val right = simplify(points.subList(at, points.size), tolerance)
        return left.dropLast(1) + right
    }

    /** Snaps [n] to the nearest [step] of the grid, or leaves it when the step is 0. */
    fun snap(n: Double, step: Double): Double = if (step <= 0) round2(n) else round2(Math.round(n / step) * step)
}

