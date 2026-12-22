package com.tifunction.xo.muxlauncher.pattern

import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sqrt

// Background patterns: faint geometric patterns behind a dashboard, a widget or a widget's header.
//
// Eight kinds are ported from GeoPattern (https://github.com/btmills/geopattern, version 1.2.3,
// lib/pattern.js; MIT licence, copyright 2014 Jason Long and Brandon Mills), the library μx uses
// for its backgrounds: plusSigns, xes, sineWaves, hexagons, triangles, squares, diamonds and
// chevrons. The shapes, their proportions and where they sit are GeoPattern's; each function
// below names the GeoPattern function it follows. Two kinds are the launcher's own: lines and
// dots. The names are GeoPattern's, which are also what μx stores.
//
// GeoPattern draws a block of 6 by 6 shapes and gives each its own fill (light or dark) and
// its own opacity from a hash of a seed, so its patterns are a patchwork of light and dark.
// On an e-ink panel that patchwork is a noise of grey levels under the words, and it changes
// with the seed. Here every shape is drawn in one ink at one strength, so the repeat is the
// smallest unit of GeoPattern's lattice rather than its 6 by 6 block, and a pattern looks the
// same wherever it is drawn. One ink changes what can be seen of a kind whose shapes cover
// the whole plane, so three of them are drawn differently:
//
// - squares, triangles, hexagons, diamonds and chevrons fit edge to edge, so one fill would be
//   a flat grey. They are drawn by their edges, which GeoPattern strokes too (at 2% black).
//   For chevrons only the zigzag edges are drawn, not the short upright seams between the two
//   halves of one chevron, which with one fill are not edges anyone sees.
// - plus signs and crosses overlap their neighbours in GeoPattern, so one fill would merge
//   them into one grey. They keep GeoPattern's shape (each arm a third of the sign's width)
//   and its lattice, and are drawn at SIGN_SIZE of GeoPattern's size, which leaves clear paper
//   between neighbours.
// - sine waves are GeoPattern's curve, drawn as a line of the pattern's line width rather than
//   as a band as wide as the gap between two waves.
//
// Every kind has one size, the pitch: the device pixels from one sign or line to the next
// (config.yaml patterns.scales, in cells). Where GeoPattern takes two sizes from the hash (a
// diamond's width and height, a wave's period and amplitude) they are tied to the pitch, at the
// middle of GeoPattern's ranges where that suits the panel (see sineWaves for the one that does not).
//
// This file is plain Kotlin with no Android or Compose types, so the unit tests can check each
// tile. ui/pattern/PatternDraw.kt draws a tile into a small picture that repeats on the screen.

/** A point in device pixels, from the tile's top left. */
data class Point(val x: Float, val y: Float)

/** A box round a shape: its left, top, right and bottom edges, in device pixels. */
data class Bounds(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    /** True when some of the box lies inside a tile [width] by [height]. */
    fun overlapsTile(width: Float, height: Float): Boolean = right > 0f && left < width && bottom > 0f && top < height
}

/** One shape of a pattern. A tile is a list of these. */
sealed class PatternShape {
    /** The box round the shape, ink included. */
    abstract val bounds: Bounds

    /** The same shape with every point changed by [move]. */
    abstract fun map(move: (Point) -> Point): PatternShape

    fun moved(dx: Float, dy: Float): PatternShape = map { Point(it.x + dx, it.y + dy) }

    /** A filled polygon through [points]. */
    data class Fill(val points: List<Point>) : PatternShape() {
        override val bounds get() = box(points, 0f)
        override fun map(move: (Point) -> Point) = Fill(points.map(move))
    }

    /** A line [widthPx] wide through [points]; closed when the last point is the first. */
    data class Line(val points: List<Point>, val widthPx: Float) : PatternShape() {
        val closed get() = points.size > 2 && points.first() == points.last()

        // A whole width round the points, not half, so a mitred corner is inside the box too.
        override val bounds get() = box(points, widthPx)
        override fun map(move: (Point) -> Point) = Line(points.map(move), widthPx)
    }

    /** A filled round dot. */
    data class Dot(val centre: Point, val radius: Float) : PatternShape() {
        override val bounds get() = Bounds(centre.x - radius, centre.y - radius, centre.x + radius, centre.y + radius)
        override fun map(move: (Point) -> Point) = Dot(move(centre), radius)
    }

    /** A line [widthPx] wide from [start] through cubic curves, each two control points and an end. */
    data class Curve(val start: Point, val curves: List<Triple<Point, Point, Point>>, val widthPx: Float) : PatternShape() {
        // A cubic curve stays inside the box round its control points.
        override val bounds get() = box(listOf(start) + curves.flatMap { listOf(it.first, it.second, it.third) }, widthPx)
        override fun map(move: (Point) -> Point) = Curve(move(start), curves.map { Triple(move(it.first), move(it.second), move(it.third)) }, widthPx)
    }
}

private fun box(points: List<Point>, margin: Float) = Bounds(
    left = points.minOf { it.x } - margin,
    top = points.minOf { it.y } - margin,
    right = points.maxOf { it.x } + margin,
    bottom = points.maxOf { it.y } + margin,
)

/**
 * One repeat of a pattern: a tile [width] by [height] device pixels and the shapes on it. A shape
 * that runs over an edge is there a second time, moved by the tile's width or height, so the
 * tiles meet with no seam when they are laid side by side.
 */
data class PatternTile(val width: Int, val height: Int, val shapes: List<PatternShape>)

/**
 * GeoPattern's plus signs and crosses overlap their neighbours. Drawn at this share of
 * GeoPattern's size, each stands apart with clear paper round it: a plus sign is then as wide
 * as 0.6 of the gap from one to the next.
 */
const val SIGN_SIZE = 0.4f

/**
 * The tile of the pattern [kind] with signs or lines [pitchPx] apart, lines [linePx] wide and
 * dots [dotPx] across. [angle] is the direction of the lines kind. A kind the launcher does not
 * know gives an empty tile.
 */
fun patternTile(kind: String, pitchPx: Float, linePx: Float, dotPx: Float, angle: String = "horizontal"): PatternTile {
    val u = pitchPx.coerceAtLeast(2f)
    val raw = when (kind) {
        "squares" -> squares(u, linePx)
        "triangles" -> triangles(u, linePx)
        "hexagons" -> hexagons(u, linePx)
        "diamonds" -> diamonds(u, linePx)
        "chevrons" -> chevrons(u, linePx)
        "plusSigns" -> plusSigns(u)
        "xes" -> xes(u)
        "sineWaves" -> sineWaves(u, linePx)
        "lines" -> lines(u, linePx, angle)
        "dots" -> dots(u, dotPx)
        else -> Raw(u, u, emptyList())
    }
    return wrapped(fitted(raw))
}

// A tile before it is fitted to whole pixels.
private class Raw(val width: Float, val height: Float, val shapes: List<PatternShape>)

// The tile is drawn into a picture of whole pixels, so its width and height are rounded, and
// the shapes are stretched by the same small amount (under half a pixel a tile) to fit. Without
// this the repeat would drift by the fraction on every tile and the lines would not meet.
private fun fitted(raw: Raw): Raw {
    val w = raw.width.roundToInt().coerceAtLeast(1)
    val h = raw.height.roundToInt().coerceAtLeast(1)
    val sx = w / raw.width
    val sy = h / raw.height
    return Raw(w.toFloat(), h.toFloat(), raw.shapes.map { shape -> shape.map { Point(it.x * sx, it.y * sy) } })
}

// Each shape, and its copies one tile to each side and above and below, where they reach into
// the tile. That way a shape cut by one edge is finished from the far edge, and a tile can
// place a shape anywhere in its repeat without thinking about the edges.
private fun wrapped(raw: Raw): PatternTile {
    val shapes = buildList {
        for (shape in raw.shapes) {
            for (dy in listOf(-raw.height, 0f, raw.height)) {
                for (dx in listOf(-raw.width, 0f, raw.width)) {
                    val copy = if (dx == 0f && dy == 0f) shape else shape.moved(dx, dy)
                    if (copy.bounds.overlapsTile(raw.width, raw.height)) add(copy)
                }
            }
        }
    }
    return PatternTile(raw.width.toInt(), raw.height.toInt(), shapes)
}

private fun closedLine(points: List<Point>, width: Float) = PatternShape.Line(points + points.first(), width)

// GeoPattern geoSquares: squares of one size, edge to edge. One square is the repeat.
private fun squares(u: Float, line: Float): Raw {
    val s = u
    return Raw(s, s, listOf(closedLine(listOf(Point(0f, 0f), Point(s, 0f), Point(s, s), Point(0f, s)), line)))
}

// GeoPattern geoTriangles and buildTriangleShape: triangles of side [u] in rows, pointing up
// and down in turn, each row starting the other way from the row before. The repeat is two
// triangles across and two rows down.
private fun triangles(u: Float, line: Float): Raw {
    val side = u
    val height = side / 2 * sqrt(3f)
    val up = listOf(Point(side / 2, 0f), Point(side, height), Point(0f, height))
    val shapes = buildList {
        for (y in 0..1) {
            for (x in 0..1) {
                // GeoPattern turns the triangle half a turn about its box's centre on these.
                val turned = if (y % 2 == 0) x % 2 == 0 else x % 2 != 0
                val points = if (turned) up.map { Point(side - it.x, height - it.y) } else up
                add(closedLine(points, line).moved(x * side / 2 - side / 2, height * y))
            }
        }
    }
    return Raw(side, height * 2, shapes)
}

// GeoPattern geoHexagons and buildHexagonShape: hexagons with flat tops, in columns 1.5 sides
// apart, every other column half a hexagon lower. The side is two thirds of the pitch, so the
// columns are one pitch apart. The repeat is two columns across and one hexagon down.
private fun hexagons(u: Float, line: Float): Raw {
    val c = u * 2 / 3
    val a = c / 2
    val b = c * sqrt(3f) / 2
    val hexHeight = b * 2
    val hexWidth = c * 2
    val hexagon = listOf(Point(0f, b), Point(a, 0f), Point(a + c, 0f), Point(2 * c, b), Point(a + c, 2 * b), Point(a, 2 * b))
    val shapes = (0..1).map { x ->
        val dy = if (x % 2 == 0) 0f else hexHeight / 2
        closedLine(hexagon, line).moved(x * c * 1.5f - hexWidth / 2, dy - hexHeight / 2)
    }
    return Raw(c * 3, hexHeight, shapes)
}

// GeoPattern geoDiamonds and buildDiamondShape: diamonds in rows half a diamond apart, every
// other row moved half a diamond across. GeoPattern takes the width and the height from two
// parts of the hash with the same range, so at the middle they are equal: both are the pitch.
private fun diamonds(u: Float, line: Float): Raw {
    val w = u
    val h = u
    val diamond = listOf(Point(w / 2, 0f), Point(w, h / 2), Point(w / 2, h), Point(0f, h / 2))
    val shapes = (0..1).map { y ->
        val dx = if (y % 2 == 0) 0f else w / 2
        closedLine(diamond, line).moved(-w / 2 + dx, h / 2 * y - h / 2)
    }
    return Raw(w, h, shapes)
}

// GeoPattern geoChevrons and buildChevronShape: chevrons as wide as they are tall, in rows
// 0.66 of their height apart, so each row's lower edge is the next row's upper edge. One
// zigzag is the repeat.
private fun chevrons(u: Float, line: Float): Raw {
    val w = u
    val h = u
    val e = h * 0.66f
    val zigzag = PatternShape.Line(listOf(Point(0f, 0f), Point(w / 2, h - e), Point(w, 0f)), line)
    return Raw(w, e, listOf(zigzag))
}

// GeoPattern geoPlusSigns and buildPlusShape: plus signs three squares across, in rows two
// squares apart, every other row moved one square across. Here a square is half the pitch, and
// each sign is drawn at SIGN_SIZE about its centre. The repeat is one sign across and two rows down.
private fun plusSigns(u: Float): Raw {
    val square = u / 2
    val span = square * 3 * SIGN_SIZE
    val arm = square * SIGN_SIZE
    val shapes = buildList {
        for (y in 0..1) {
            val dx = if (y % 2 == 0) 0f else 1f
            // The centre of GeoPattern's sign: its box's top left, plus half its width.
            val cx = dx * square - square + square * 1.5f
            val cy = y * square * 2 - square * 1.5f + square * 1.5f
            add(rectangle(cx, cy, arm, span, turned = false))
            add(rectangle(cx, cy, span, arm, turned = false))
        }
    }
    return Raw(square * 2, square * 4, shapes)
}

// GeoPattern geoXes: GeoPattern's plus sign turned an eighth of a turn, in columns half a
// cross apart, every other column a quarter of a cross lower. A cross is 3 x 0.943 squares;
// here it is twice the pitch, so the columns are one pitch apart, and each is drawn at
// SIGN_SIZE about its centre. The repeat is two columns across and one cross down.
private fun xes(u: Float): Raw {
    val xSize = u * 2
    val square = xSize / (3 * 0.943f)
    val span = square * 3 * SIGN_SIZE
    val arm = square * SIGN_SIZE
    val shapes = buildList {
        for (x in 0..1) {
            val cx = x * xSize / 2
            val cy = if (x % 2 == 0) 0f else xSize / 4
            add(rectangle(cx, cy, arm, span, turned = true))
            add(rectangle(cx, cy, span, arm, turned = true))
        }
    }
    return Raw(xSize, xSize / 2, shapes)
}

// A filled rectangle [width] by [height] about a centre, upright or turned an eighth of a turn.
private fun rectangle(cx: Float, cy: Float, width: Float, height: Float, turned: Boolean): PatternShape.Fill {
    val corners = listOf(Point(-width / 2, -height / 2), Point(width / 2, -height / 2), Point(width / 2, height / 2), Point(-width / 2, height / 2))
    // An eighth of a turn: cos and sin of 45 degrees are both one over the square root of 2.
    val r = 1 / sqrt(2f)
    return PatternShape.Fill(
        corners.map {
            if (turned) Point(cx + (it.x - it.y) * r, cy + (it.x + it.y) * r) else Point(cx + it.x, cy + it.y)
        },
    )
}

// GeoPattern geoSineWaves: the same wave again and again, each one gap lower. The gap is the
// pitch. GeoPattern takes the period, the amplitude and the gap from three parts of the hash;
// at the middle of their ranges the period is 15 gaps, which at the gaps the panel needs (a
// line every 1 to 2 cells) makes one wave longer than most widgets, so it reads as a slope.
// Here the period is 8 gaps, and the amplitude keeps GeoPattern's share of the period (65 to
// 250, about a quarter). The repeat is one period across and one gap down.
private fun sineWaves(u: Float, line: Float): Raw {
    val gap = u
    val period = gap * 8
    val amplitude = period / 4
    val xOffset = period / 4 * 0.7f
    // GeoPattern's path: M0 A C ... S ... S ..., with each S's first control point the mirror
    // of the curve before's second control point, written out here.
    val wave = PatternShape.Curve(
        start = Point(0f, amplitude),
        curves = listOf(
            Triple(Point(xOffset, 0f), Point(period / 2 - xOffset, 0f), Point(period / 2, amplitude)),
            Triple(Point(period / 2 + xOffset, amplitude * 2), Point(period - xOffset, amplitude * 2), Point(period, amplitude)),
            Triple(Point(period + xOffset, 0f), Point(period * 1.5f - xOffset, 0f), Point(period * 1.5f, amplitude)),
        ),
        widthPx = line,
    )
    // Enough waves above and below that every one that reaches into the tile is there.
    val reach = ceil(amplitude * 2 / gap).toInt() + 1
    val shapes = (-reach..reach).map { i -> wave.moved(-period / 4, gap * i - amplitude * 1.5f) }
        .filter { it.bounds.overlapsTile(period, gap) }
    return Raw(period, gap, shapes)
}

// The launcher's own: straight lines one pitch apart, across, down, or at an eighth of a turn
// rising or falling. A diagonal tile is the pitch times the square root of 2 on each side, so
// the lines are one pitch apart measured across them. Each line runs a line's width past the
// tile at both ends, so its cut ends never show.
private fun lines(u: Float, line: Float, angle: String): Raw = when (angle) {
    "vertical" -> Raw(u, u, listOf(PatternShape.Line(listOf(Point(0f, -line), Point(0f, u + line)), line)))
    "rising" -> {
        val p = u * sqrt(2f)
        Raw(p, p, listOf(PatternShape.Line(listOf(Point(-line, p + line), Point(p + line, -line)), line)))
    }
    "falling" -> {
        val p = u * sqrt(2f)
        Raw(p, p, listOf(PatternShape.Line(listOf(Point(-line, -line), Point(p + line, p + line)), line)))
    }
    else -> Raw(u, u, listOf(PatternShape.Line(listOf(Point(-line, 0f), Point(u + line, 0f)), line)))
}

// The launcher's own: a dot at every crossing of a grid one pitch square, as on dotted paper.
private fun dots(u: Float, dot: Float): Raw = Raw(u, u, listOf(PatternShape.Dot(Point(0f, 0f), dot / 2)))
