package com.tifunction.xo.muxlauncher.logo

import android.graphics.Path
import android.graphics.PathIterator

// Join, Cut out and Keep overlap, done with Android's own path engine (Path.op, which is
// Skia's), as the brief asked. μx does the same three with a JavaScript library; Android has
// them built in, so the launcher needs no new library for them.
//
// The result is read back with Path.getPathIterator (Android 14 and later; the launcher needs
// 16), which hands over Skia's lines, quadratic and cubic curves and conics as they are, so a
// joined circle stays a curve. A conic is the one kind SVG cannot write; it becomes a cubic
// (see conicToCubic). The result is stored as SVG path data like any other shape, so the
// background stays plain SVG that exports and imports unchanged.
//
// This file uses android.graphics and so cannot run in a unit test without an emulator. Its
// pure step, conicToCubic, is tested; the joins themselves need trying on the tablet.

/** Which join. */
enum class JoinOp { UNION, DIFFERENCE, INTERSECT }

object LogoJoin {

    /**
     * The selected elements made one path by [op], in drawing order: Join unites them, Cut out
     * takes every later one from the first (the lowest), Keep overlap keeps what they all share.
     * Lines and strokes do not count: only filled outlines join. The path takes the lowest
     * element's paint and its place. Null when fewer than two are selected or nothing is left.
     */
    fun join(nodes: List<SvgEl>, selected: Set<Int>, op: JoinOp): Pair<List<SvgEl>, Int>? {
        val order = selected.sorted()
        if (order.size < 2) return null
        var result: Path? = null
        for (i in order) {
            val p = toAndroid(nodes[i])
            result = if (result == null) p else {
                val mode = when (op) {
                    JoinOp.UNION -> Path.Op.UNION
                    JoinOp.DIFFERENCE -> Path.Op.DIFFERENCE
                    JoinOp.INTERSECT -> Path.Op.INTERSECT
                }
                if (!result.op(p, mode)) return null
                result
            }
        }
        val segs = fromAndroid(result ?: return null)
        if (segs.none { it is Seg.LineTo || it is Seg.CubicTo || it is Seg.QuadTo }) return null
        val bottom = nodes[order.first()]
        val attrs = LinkedHashMap<String, String>()
        attrs["d"] = PathData.write(segs)
        for (key in PAINT_ATTRS + "opacity") paintOf(bottom, key)?.let { attrs[key] = it }
        attrs["fill-rule"] = if (result.fillType == Path.FillType.EVEN_ODD) "evenodd" else "nonzero"
        val rest = nodes.filterIndexed { i, _ -> i !in selected }.toMutableList()
        val at = order.first().coerceAtMost(rest.size)
        rest.add(at, SvgEl("path", attrs))
        return rest to at
    }

    // An element's paint, or its first child's when it is a group, so a joined group keeps its look.
    private fun paintOf(el: SvgEl, key: String): String? =
        el.attr(key) ?: if (el.name == "g") el.children.firstNotNullOfOrNull { paintOf(it, key) } else null

    /** An element's filled outlines, transforms applied, as one Android path. */
    private fun toAndroid(el: SvgEl): Path {
        val path = Path()
        var evenOdd = false
        for (shape in SvgRender.shapes(listOf(el))) {
            evenOdd = evenOdd || shape.evenOdd
            for (s in shape.segs) when (s) {
                is Seg.MoveTo -> path.moveTo(s.p.x.toFloat(), s.p.y.toFloat())
                is Seg.LineTo -> path.lineTo(s.p.x.toFloat(), s.p.y.toFloat())
                is Seg.QuadTo -> path.quadTo(s.c.x.toFloat(), s.c.y.toFloat(), s.p.x.toFloat(), s.p.y.toFloat())
                is Seg.CubicTo -> path.cubicTo(
                    s.c1.x.toFloat(), s.c1.y.toFloat(), s.c2.x.toFloat(), s.c2.y.toFloat(), s.p.x.toFloat(), s.p.y.toFloat(),
                )
                Seg.Close -> path.close()
            }
        }
        path.fillType = if (evenOdd) Path.FillType.EVEN_ODD else Path.FillType.WINDING
        return path
    }

    /** An Android path back to segments. Each step hands over its start point first, then its other points. */
    private fun fromAndroid(path: Path): List<Seg> {
        val out = mutableListOf<Seg>()
        val it = path.pathIterator
        while (it.hasNext()) {
            val seg = it.next()
            val p = seg.points
            fun pt(k: Int) = Pt(p[2 * k].toDouble(), p[2 * k + 1].toDouble())
            when (seg.verb) {
                PathIterator.VERB_MOVE -> out += Seg.MoveTo(pt(0))
                PathIterator.VERB_LINE -> out += Seg.LineTo(pt(1))
                PathIterator.VERB_QUAD -> out += Seg.QuadTo(pt(1), pt(2))
                PathIterator.VERB_CONIC -> out += conicToCubic(pt(0), pt(1), pt(2), seg.conicWeight.toDouble())
                PathIterator.VERB_CUBIC -> out += Seg.CubicTo(pt(1), pt(2), pt(3))
                PathIterator.VERB_CLOSE -> out += Seg.Close
                PathIterator.VERB_DONE -> break
            }
        }
        return out
    }
}

/**
 * A conic (a curve with a weight, which Skia uses for arcs) as a cubic. With handles
 * 4w / (3 (1 + w)) of the way to the control point, a weight of 1 gives the quadratic exactly
 * and a quarter circle (weight cos 45 degrees) gives the usual 0.5523 handles.
 */
fun conicToCubic(p0: Pt, p1: Pt, p2: Pt, w: Double): Seg.CubicTo {
    val k = 4 * w / (3 * (1 + w))
    return Seg.CubicTo(p0 + (p1 - p0) * k, p2 + (p1 - p2) * k, p2)
}
