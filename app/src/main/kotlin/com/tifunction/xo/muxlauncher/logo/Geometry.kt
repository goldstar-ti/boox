package com.tifunction.xo.muxlauncher.logo

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

// The geometry under the logo editor: points, affine transforms, and SVG path data read into
// a short list of segments. It is plain Kotlin with no Android types, so the unit tests can run
// it, and the same code draws the header, checks the guards and writes the exported SVG.
//
// Arcs are turned into cubic curves as they are read. Every later step (drawing, sampling,
// transforming, editing nodes) then has four kinds of segment to handle instead of five, and a
// cubic stays a cubic under any affine transform, which an arc does not.

/** A point in grid units (the logo's 64 grid). */
data class Pt(val x: Double, val y: Double) {
    operator fun plus(o: Pt) = Pt(x + o.x, y + o.y)
    operator fun minus(o: Pt) = Pt(x - o.x, y - o.y)
    operator fun times(k: Double) = Pt(x * k, y * k)
}

/** A box: its left, top, width and height. */
data class Box(val x: Double, val y: Double, val w: Double, val h: Double) {
    val right get() = x + w
    val bottom get() = y + h

    /** The smallest box holding this one and [o]. */
    fun union(o: Box): Box {
        val x0 = min(x, o.x)
        val y0 = min(y, o.y)
        return Box(x0, y0, max(right, o.right) - x0, max(bottom, o.bottom) - y0)
    }

    fun contains(p: Pt) = p.x >= x && p.x <= right && p.y >= y && p.y <= bottom
}

/**
 * An affine transform, as SVG writes one: matrix(a b c d e f) maps (x, y) to
 * (a x + c y + e, b x + d y + f).
 */
data class Affine(
    val a: Double = 1.0,
    val b: Double = 0.0,
    val c: Double = 0.0,
    val d: Double = 1.0,
    val e: Double = 0.0,
    val f: Double = 0.0,
) {
    fun apply(p: Pt) = Pt(a * p.x + c * p.y + e, b * p.x + d * p.y + f)

    /** Only the turning and scaling part, for a distance such as a drag. */
    fun applyVector(p: Pt) = Pt(a * p.x + c * p.y, b * p.x + d * p.y)

    /** This transform after [o]: o is applied to a point first, then this. */
    operator fun times(o: Affine) = Affine(
        a = a * o.a + c * o.b,
        b = b * o.a + d * o.b,
        c = a * o.c + c * o.d,
        d = b * o.c + d * o.d,
        e = a * o.e + c * o.f + e,
        f = b * o.e + d * o.f + f,
    )

    fun inverse(): Affine {
        val det = a * d - b * c
        if (abs(det) < 1e-12) return IDENTITY
        return Affine(
            a = d / det,
            b = -b / det,
            c = -c / det,
            d = a / det,
            e = (c * f - d * e) / det,
            f = (b * e - a * f) / det,
        )
    }

    /** How much the transform scales a length, on average: a stroke width is multiplied by this. */
    val scale: Double get() = sqrt(abs(a * d - b * c))

    val isIdentity get() = this == IDENTITY

    /** As an SVG transform: translate() when it only moves, else matrix(). */
    fun svg(): String =
        if (a == 1.0 && b == 0.0 && c == 0.0 && d == 1.0) {
            "translate(${num3(e)} ${num3(f)})"
        } else {
            "matrix(${num3(a)} ${num3(b)} ${num3(c)} ${num3(d)} ${num3(e)} ${num3(f)})"
        }

    companion object {
        val IDENTITY = Affine()
        fun translate(x: Double, y: Double) = Affine(e = x, f = y)
        fun scale(sx: Double, sy: Double = sx) = Affine(a = sx, d = sy)
        fun rotate(degrees: Double): Affine {
            val r = degrees * PI / 180
            return Affine(a = cos(r), b = sin(r), c = -sin(r), d = cos(r))
        }

        /** Scales by [sx] and [sy] about [origin], which stays where it is. */
        fun scaleAbout(origin: Pt, sx: Double, sy: Double) =
            translate(origin.x, origin.y) * scale(sx, sy) * translate(-origin.x, -origin.y)
    }
}

/** One segment of a path. Every point is absolute. */
sealed interface Seg {
    data class MoveTo(val p: Pt) : Seg
    data class LineTo(val p: Pt) : Seg
    data class QuadTo(val c: Pt, val p: Pt) : Seg
    data class CubicTo(val c1: Pt, val c2: Pt, val p: Pt) : Seg
    data object Close : Seg
}

/** The point a segment ends on, or null for Close. */
val Seg.end: Pt?
    get() = when (this) {
        is Seg.MoveTo -> p
        is Seg.LineTo -> p
        is Seg.QuadTo -> p
        is Seg.CubicTo -> p
        Seg.Close -> null
    }

/** Every point of every segment mapped through [m]. Curves stay curves. */
fun List<Seg>.transformed(m: Affine): List<Seg> =
    if (m.isIdentity) this else map { s ->
        when (s) {
            is Seg.MoveTo -> Seg.MoveTo(m.apply(s.p))
            is Seg.LineTo -> Seg.LineTo(m.apply(s.p))
            is Seg.QuadTo -> Seg.QuadTo(m.apply(s.c), m.apply(s.p))
            is Seg.CubicTo -> Seg.CubicTo(m.apply(s.c1), m.apply(s.c2), m.apply(s.p))
            Seg.Close -> Seg.Close
        }
    }

/** A number with at most two decimals and no trailing zeros, as μx writes coordinates ("15.2", "48", "-0.5"). */
fun num2(n: Double): String = numPlaces(n, 2)

/** The same with three decimals, for transforms, whose scale needs the extra place. */
fun num3(n: Double): String = numPlaces(n, 3)

private fun numPlaces(n: Double, places: Int): String {
    if (!n.isFinite()) return "0"
    val text = BigDecimal(n).setScale(places, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    return if (text == "-0") "0" else text
}

/** Rounds to two decimals, as the model keeps every number. */
fun round2(n: Double): Double = BigDecimal(n).setScale(2, RoundingMode.HALF_UP).toDouble()

/** Reads and writes SVG path data ("M15.2 48.8 L48.8 15.2"). */
object PathData {

    /** The path data as absolute segments. Arcs become cubics. Data that stops making sense ends the path there, as a browser does. */
    fun parse(d: String): List<Seg> {
        val tokens = tokenize(d)
        val out = mutableListOf<Seg>()
        var i = 0
        var cmd = ' '
        var cur = Pt(0.0, 0.0)
        var start = Pt(0.0, 0.0)
        // The last control point, for the smooth curves S and T, which mirror it.
        var lastCubic: Pt? = null
        var lastQuad: Pt? = null

        fun isNumber(k: Int) = k < tokens.size && tokens[k] !is Char
        fun next(): Double = (tokens[i++] as Double)

        while (i < tokens.size) {
            val t = tokens[i]
            if (t is Char) {
                cmd = t
                i++
                if (cmd == 'Z' || cmd == 'z') {
                    out.add(Seg.Close)
                    cur = start
                    lastCubic = null
                    lastQuad = null
                    continue
                }
            } else if (cmd == ' ') {
                break
            }
            val rel = cmd.isLowerCase()
            val base = if (rel) cur else Pt(0.0, 0.0)
            try {
                when (cmd.uppercaseChar()) {
                    'M' -> {
                        if (!isNumber(i)) break
                        val p = Pt(next(), next()) + base
                        out.add(Seg.MoveTo(p))
                        cur = p
                        start = p
                        // Numbers after a move are lines, as SVG says.
                        cmd = if (rel) 'l' else 'L'
                        lastCubic = null; lastQuad = null
                    }
                    'L' -> {
                        if (!isNumber(i)) break
                        val p = Pt(next(), next()) + base
                        out.add(Seg.LineTo(p)); cur = p
                        lastCubic = null; lastQuad = null
                    }
                    'H' -> {
                        if (!isNumber(i)) break
                        val x = next() + (if (rel) cur.x else 0.0)
                        val p = Pt(x, cur.y)
                        out.add(Seg.LineTo(p)); cur = p
                        lastCubic = null; lastQuad = null
                    }
                    'V' -> {
                        if (!isNumber(i)) break
                        val y = next() + (if (rel) cur.y else 0.0)
                        val p = Pt(cur.x, y)
                        out.add(Seg.LineTo(p)); cur = p
                        lastCubic = null; lastQuad = null
                    }
                    'C' -> {
                        if (!isNumber(i)) break
                        val c1 = Pt(next(), next()) + base
                        val c2 = Pt(next(), next()) + base
                        val p = Pt(next(), next()) + base
                        out.add(Seg.CubicTo(c1, c2, p)); cur = p
                        lastCubic = c2; lastQuad = null
                    }
                    'S' -> {
                        if (!isNumber(i)) break
                        val c1 = lastCubic?.let { cur * 2.0 - it } ?: cur
                        val c2 = Pt(next(), next()) + base
                        val p = Pt(next(), next()) + base
                        out.add(Seg.CubicTo(c1, c2, p)); cur = p
                        lastCubic = c2; lastQuad = null
                    }
                    'Q' -> {
                        if (!isNumber(i)) break
                        val c = Pt(next(), next()) + base
                        val p = Pt(next(), next()) + base
                        out.add(Seg.QuadTo(c, p)); cur = p
                        lastQuad = c; lastCubic = null
                    }
                    'T' -> {
                        if (!isNumber(i)) break
                        val c = lastQuad?.let { cur * 2.0 - it } ?: cur
                        val p = Pt(next(), next()) + base
                        out.add(Seg.QuadTo(c, p)); cur = p
                        lastQuad = c; lastCubic = null
                    }
                    'A' -> {
                        if (!isNumber(i)) break
                        val rx = next()
                        val ry = next()
                        val rot = next()
                        val large = next() != 0.0
                        val sweep = next() != 0.0
                        val p = Pt(next(), next()) + base
                        out.addAll(arcToCubics(cur, rx, ry, rot, large, sweep, p))
                        cur = p
                        lastCubic = null; lastQuad = null
                    }
                    else -> break
                }
            } catch (_: RuntimeException) {
                // Too few numbers or a stray letter: keep what was read.
                break
            }
        }
        return out
    }

    /** Segments back to path data, every number to two decimals. */
    fun write(segs: List<Seg>): String = segs.joinToString(" ") { s ->
        when (s) {
            is Seg.MoveTo -> "M${num2(s.p.x)} ${num2(s.p.y)}"
            is Seg.LineTo -> "L${num2(s.p.x)} ${num2(s.p.y)}"
            is Seg.QuadTo -> "Q${num2(s.c.x)} ${num2(s.c.y)} ${num2(s.p.x)} ${num2(s.p.y)}"
            is Seg.CubicTo -> "C${num2(s.c1.x)} ${num2(s.c1.y)} ${num2(s.c2.x)} ${num2(s.c2.y)} ${num2(s.p.x)} ${num2(s.p.y)}"
            Seg.Close -> "Z"
        }
    }

    // Letters as Char, numbers as Double. Arc flags may be written with no space ("0 01 1"),
    // which the number reader handles: a flag is one digit.
    private fun tokenize(d: String): List<Any> {
        val out = mutableListOf<Any>()
        var i = 0
        var argIndex = 0
        var cmd = ' '
        while (i < d.length) {
            val ch = d[i]
            when {
                ch.isLetter() && ch != 'e' && ch != 'E' -> {
                    out.add(ch); cmd = ch; argIndex = 0; i++
                }
                ch == ',' || ch.isWhitespace() -> i++
                else -> {
                    // An arc's 4th and 5th numbers are flags: one character each.
                    val isFlag = (cmd == 'a' || cmd == 'A') && (argIndex % 7 == 3 || argIndex % 7 == 4)
                    if (isFlag && (ch == '0' || ch == '1')) {
                        out.add(if (ch == '1') 1.0 else 0.0); i++; argIndex++
                        continue
                    }
                    val start = i
                    if (d[i] == '+' || d[i] == '-') i++
                    var seenDot = false
                    var seenExp = false
                    while (i < d.length) {
                        val c = d[i]
                        if (c.isDigit()) { i++; continue }
                        if (c == '.' && !seenDot && !seenExp) { seenDot = true; i++; continue }
                        if ((c == 'e' || c == 'E') && !seenExp && i + 1 < d.length) {
                            seenExp = true; i++
                            if (d[i] == '+' || d[i] == '-') i++
                            continue
                        }
                        break
                    }
                    val text = d.substring(start, i)
                    val n = text.toDoubleOrNull() ?: return out
                    out.add(n)
                    argIndex++
                    if (i == start) return out
                }
            }
        }
        return out
    }

    /**
     * An elliptical arc as cubic curves, at most a quarter turn each, by the endpoint to centre
     * conversion in the SVG specification (appendix B.2.4).
     */
    fun arcToCubics(from: Pt, rxIn: Double, ryIn: Double, rotation: Double, large: Boolean, sweep: Boolean, to: Pt): List<Seg> {
        if (from == to) return emptyList()
        var rx = abs(rxIn)
        var ry = abs(ryIn)
        if (rx < 1e-9 || ry < 1e-9) return listOf(Seg.LineTo(to))
        val phi = rotation * PI / 180
        val cosPhi = cos(phi)
        val sinPhi = sin(phi)
        val dx2 = (from.x - to.x) / 2
        val dy2 = (from.y - to.y) / 2
        val x1p = cosPhi * dx2 + sinPhi * dy2
        val y1p = -sinPhi * dx2 + cosPhi * dy2
        // Radii too small to reach are scaled up, as SVG says.
        val lambda = (x1p * x1p) / (rx * rx) + (y1p * y1p) / (ry * ry)
        if (lambda > 1) {
            val s = sqrt(lambda)
            rx *= s; ry *= s
        }
        val num = rx * rx * ry * ry - rx * rx * y1p * y1p - ry * ry * x1p * x1p
        val den = rx * rx * y1p * y1p + ry * ry * x1p * x1p
        var coef = if (den == 0.0) 0.0 else sqrt(max(0.0, num / den))
        if (large == sweep) coef = -coef
        val cxp = coef * (rx * y1p / ry)
        val cyp = coef * (-ry * x1p / rx)
        val cx = cosPhi * cxp - sinPhi * cyp + (from.x + to.x) / 2
        val cy = sinPhi * cxp + cosPhi * cyp + (from.y + to.y) / 2

        fun angle(ux: Double, uy: Double, vx: Double, vy: Double): Double {
            val dot = ux * vx + uy * vy
            val len = hypot(ux, uy) * hypot(vx, vy)
            var a = acos((dot / len).coerceIn(-1.0, 1.0))
            if (ux * vy - uy * vx < 0) a = -a
            return a
        }
        val theta1 = angle(1.0, 0.0, (x1p - cxp) / rx, (y1p - cyp) / ry)
        var delta = angle((x1p - cxp) / rx, (y1p - cyp) / ry, (-x1p - cxp) / rx, (-y1p - cyp) / ry)
        if (!sweep && delta > 0) delta -= 2 * PI
        if (sweep && delta < 0) delta += 2 * PI

        val parts = max(1, ceil(abs(delta) / (PI / 2) - 1e-9).toInt())
        val step = delta / parts
        val k = 4.0 / 3.0 * tan(step / 4)
        val out = mutableListOf<Seg>()
        var t = theta1
        fun pointAt(a: Double): Pt {
            val x = rx * cos(a)
            val y = ry * sin(a)
            return Pt(cosPhi * x - sinPhi * y + cx, sinPhi * x + cosPhi * y + cy)
        }
        fun derivAt(a: Double): Pt {
            val x = -rx * sin(a)
            val y = ry * cos(a)
            return Pt(cosPhi * x - sinPhi * y, sinPhi * x + cosPhi * y)
        }
        repeat(parts) { n ->
            val t2 = t + step
            val p0 = pointAt(t)
            val p3 = if (n == parts - 1) to else pointAt(t2)
            val c1 = p0 + derivAt(t) * k
            val c2 = p3 - derivAt(t2) * k
            out.add(Seg.CubicTo(c1, c2, p3))
            t = t2
        }
        return out
    }
}

/** One run of points along a subpath, and whether it closes. */
data class Polyline(val points: List<Pt>, val closed: Boolean)

/**
 * Points along each subpath about [step] units apart: lines are cut into pieces and curves are
 * evaluated, so the guards can measure gaps and the hit test can tell inside from outside.
 */
fun sample(segs: List<Seg>, step: Double): List<Polyline> {
    val out = mutableListOf<Polyline>()
    var pts = mutableListOf<Pt>()
    var cur = Pt(0.0, 0.0)
    var start = cur
    fun flush(closed: Boolean) {
        if (pts.isNotEmpty()) out.add(Polyline(pts, closed))
        pts = mutableListOf()
    }
    fun line(to: Pt) {
        val n = max(1, ceil(hypot(to.x - cur.x, to.y - cur.y) / step).toInt())
        for (k in 1..n) pts.add(cur + (to - cur) * (k.toDouble() / n))
    }
    for (s in segs) {
        when (s) {
            is Seg.MoveTo -> {
                flush(false)
                cur = s.p; start = s.p; pts.add(cur)
            }
            is Seg.LineTo -> {
                if (pts.isEmpty()) pts.add(cur)
                line(s.p); cur = s.p
            }
            is Seg.QuadTo -> {
                if (pts.isEmpty()) pts.add(cur)
                val len = hypot(s.c.x - cur.x, s.c.y - cur.y) + hypot(s.p.x - s.c.x, s.p.y - s.c.y)
                val n = max(2, ceil(len / step).toInt())
                val p0 = cur
                for (k in 1..n) {
                    val t = k.toDouble() / n
                    val u = 1 - t
                    pts.add(Pt(u * u * p0.x + 2 * u * t * s.c.x + t * t * s.p.x, u * u * p0.y + 2 * u * t * s.c.y + t * t * s.p.y))
                }
                cur = s.p
            }
            is Seg.CubicTo -> {
                if (pts.isEmpty()) pts.add(cur)
                val len = hypot(s.c1.x - cur.x, s.c1.y - cur.y) + hypot(s.c2.x - s.c1.x, s.c2.y - s.c1.y) + hypot(s.p.x - s.c2.x, s.p.y - s.c2.y)
                val n = max(3, ceil(len / step).toInt())
                val p0 = cur
                for (k in 1..n) {
                    val t = k.toDouble() / n
                    val u = 1 - t
                    val a = u * u * u
                    val b = 3 * u * u * t
                    val c = 3 * u * t * t
                    val d = t * t * t
                    pts.add(Pt(a * p0.x + b * s.c1.x + c * s.c2.x + d * s.p.x, a * p0.y + b * s.c1.y + c * s.c2.y + d * s.p.y))
                }
                cur = s.p
            }
            Seg.Close -> {
                if (pts.isNotEmpty() && cur != start) line(start)
                cur = start
                flush(true)
            }
        }
    }
    flush(false)
    return out
}

/** The box around a path's sampled outline, grown by [pad] on every side; null for an empty path. */
fun bounds(segs: List<Seg>, pad: Double = 0.0): Box? {
    val pts = sample(segs, 0.25).flatMap { it.points }
    if (pts.isEmpty()) return null
    val x0 = pts.minOf { it.x } - pad
    val y0 = pts.minOf { it.y } - pad
    val x1 = pts.maxOf { it.x } + pad
    val y1 = pts.maxOf { it.y } + pad
    return Box(x0, y0, x1 - x0, y1 - y0)
}

/** Distance from [p] to the segment from [a] to [b]. */
fun distToSegment(p: Pt, a: Pt, b: Pt): Double {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val l2 = dx * dx + dy * dy
    val u = if (l2 > 0) (((p.x - a.x) * dx + (p.y - a.y) * dy) / l2).coerceIn(0.0, 1.0) else 0.0
    return hypot(p.x - (a.x + u * dx), p.y - (a.y + u * dy))
}

/** Distance from [p] to a polyline; a closed one includes the edge from its last point to its first. */
fun distToPolyline(p: Pt, line: Polyline): Double {
    val pts = line.points
    if (pts.size == 1) return hypot(p.x - pts[0].x, p.y - pts[0].y)
    var best = Double.MAX_VALUE
    for (i in 0 until pts.size - 1) best = min(best, distToSegment(p, pts[i], pts[i + 1]))
    if (line.closed && pts.size > 2) best = min(best, distToSegment(p, pts.last(), pts.first()))
    return best
}

/** Whether [p] is inside the closed outlines, by the even-odd rule (a hole is outside). */
fun insideEvenOdd(p: Pt, lines: List<Polyline>): Boolean {
    var hit = false
    for (line in lines) {
        val poly = line.points
        var j = poly.size - 1
        for (i in poly.indices) {
            val a = poly[i]
            val b = poly[j]
            if ((a.y > p.y) != (b.y > p.y) && p.x < (b.x - a.x) * (p.y - a.y) / (b.y - a.y) + a.x) hit = !hit
            j = i
        }
    }
    return hit
}

/** A rectangle with corners rounded by [rx] and [ry], as SVG draws one. */
fun rectSegs(x: Double, y: Double, w: Double, h: Double, rxIn: Double = 0.0, ryIn: Double = 0.0): List<Seg> {
    if (w <= 0 || h <= 0) return emptyList()
    // A missing radius takes the other one, and neither may pass half the side.
    var rx = if (rxIn > 0) rxIn else ryIn
    var ry = if (ryIn > 0) ryIn else rxIn
    rx = rx.coerceIn(0.0, w / 2)
    ry = ry.coerceIn(0.0, h / 2)
    if (rx <= 0 || ry <= 0) {
        return listOf(Seg.MoveTo(Pt(x, y)), Seg.LineTo(Pt(x + w, y)), Seg.LineTo(Pt(x + w, y + h)), Seg.LineTo(Pt(x, y + h)), Seg.Close)
    }
    val out = mutableListOf<Seg>(Seg.MoveTo(Pt(x + rx, y)), Seg.LineTo(Pt(x + w - rx, y)))
    out += PathData.arcToCubics(Pt(x + w - rx, y), rx, ry, 0.0, false, true, Pt(x + w, y + ry))
    out += Seg.LineTo(Pt(x + w, y + h - ry))
    out += PathData.arcToCubics(Pt(x + w, y + h - ry), rx, ry, 0.0, false, true, Pt(x + w - rx, y + h))
    out += Seg.LineTo(Pt(x + rx, y + h))
    out += PathData.arcToCubics(Pt(x + rx, y + h), rx, ry, 0.0, false, true, Pt(x, y + h - ry))
    out += Seg.LineTo(Pt(x, y + ry))
    out += PathData.arcToCubics(Pt(x, y + ry), rx, ry, 0.0, false, true, Pt(x + rx, y))
    out += Seg.Close
    return out
}

/** An ellipse as four cubic curves, the usual 0.5523 approximation of a quarter turn. */
fun ellipseSegs(cx: Double, cy: Double, rx: Double, ry: Double): List<Seg> {
    if (rx <= 0 || ry <= 0) return emptyList()
    val k = 0.5522847498
    return listOf(
        Seg.MoveTo(Pt(cx + rx, cy)),
        Seg.CubicTo(Pt(cx + rx, cy + k * ry), Pt(cx + k * rx, cy + ry), Pt(cx, cy + ry)),
        Seg.CubicTo(Pt(cx - k * rx, cy + ry), Pt(cx - rx, cy + k * ry), Pt(cx - rx, cy)),
        Seg.CubicTo(Pt(cx - rx, cy - k * ry), Pt(cx - k * rx, cy - ry), Pt(cx, cy - ry)),
        Seg.CubicTo(Pt(cx + k * rx, cy - ry), Pt(cx + rx, cy - k * ry), Pt(cx + rx, cy)),
        Seg.Close,
    )
}

/** A run of points as a path, closed for a polygon. */
fun polySegs(points: List<Pt>, closed: Boolean): List<Seg> {
    if (points.isEmpty()) return emptyList()
    val out = mutableListOf<Seg>(Seg.MoveTo(points[0]))
    for (p in points.drop(1)) out += Seg.LineTo(p)
    if (closed) out += Seg.Close
    return out
}

/** The numbers in an SVG points attribute ("32,3 57.11,17.5") as points. */
fun parsePoints(text: String): List<Pt> {
    val nums = text.split(Regex("[\\s,]+")).filter { it.isNotEmpty() }.mapNotNull { it.toDoubleOrNull() }
    return nums.chunked(2).filter { it.size == 2 }.map { Pt(it[0], it[1]) }
}

/**
 * An SVG transform list ("translate(3 4) scale(2)") as one affine transform. A function it
 * cannot read is left out.
 */
fun parseTransform(text: String?): Affine {
    if (text.isNullOrBlank()) return Affine.IDENTITY
    var m = Affine.IDENTITY
    val call = Regex("""([a-zA-Z]+)\s*\(([^)]*)\)""")
    for (match in call.findAll(text)) {
        val name = match.groupValues[1]
        val args = match.groupValues[2].split(Regex("[\\s,]+")).filter { it.isNotEmpty() }.mapNotNull { it.toDoubleOrNull() }
        val next = when (name) {
            "matrix" -> if (args.size == 6) Affine(args[0], args[1], args[2], args[3], args[4], args[5]) else null
            "translate" -> if (args.isNotEmpty()) Affine.translate(args[0], args.getOrElse(1) { 0.0 }) else null
            "scale" -> if (args.isNotEmpty()) Affine.scale(args[0], args.getOrElse(1) { args[0] }) else null
            "rotate" -> when (args.size) {
                1 -> Affine.rotate(args[0])
                3 -> Affine.translate(args[1], args[2]) * Affine.rotate(args[0]) * Affine.translate(-args[1], -args[2])
                else -> null
            }
            "skewX" -> if (args.size == 1) Affine(c = tan(args[0] * PI / 180)) else null
            "skewY" -> if (args.size == 1) Affine(b = tan(args[0] * PI / 180)) else null
            else -> null
        }
        if (next != null) m *= next
    }
    return m
}

/** The angle in degrees of the line from [a] to [b], with up as positive (the grid's y runs down). */
fun risingAngle(a: Pt, b: Pt): Double = atan2(a.y - b.y, b.x - a.x) * 180 / PI
