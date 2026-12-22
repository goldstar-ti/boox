package com.tifunction.xo.muxlauncher.logo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.tan

// The logo as data, ported from μx's logo editor: the x drawn as three parts whose points sit
// on a 64 unit grid, the micro sign placed beside it, a tile behind both, and a background of
// shapes. A logo has three designs: Light (on paper), Dark (on the ink) and One colour (on a
// panel shown without colour).
//
// Every class here is @Serializable, so the store writes a version to JSON and reads it back
// with no code of its own (kotlinx-serialization generates it). The fields have defaults, so a
// file written by an older launcher, which lacks a newer field, still reads.

/** One point of a part, in grid units, and how much its corner is rounded (r, 0 for sharp). */
@Serializable
data class LogoPoint(val x: Double, val y: Double, val r: Double = 0.0) {
    val pt get() = Pt(x, y)
}

/**
 * A colour for one piece of the logo. Exactly one of the three is meant to be set:
 * - [token]: one of the logo's roles ("through", "held", "mu", "tile"), which the header turns
 *   into its colours for the ground it draws on (see LogoInks). The identity uses only these,
 *   which is why it looks the same in the light header and on the framed header's black block.
 * - [swatch]: a swatch of the launcher's colour system (config.yaml launcher.colours).
 * - [hex]: a colour read from an imported file, kept as it was.
 */
@Serializable
data class Paint(
    val token: String? = null,
    val swatch: String? = null,
    val hex: String? = null,
    // Per cent, from 0 to 100, in steps as fine as config.yaml controls.opacity.step.
    val opacity: Double = 100.0,
) {
    companion object {
        fun token(name: String) = Paint(token = name)
        fun swatch(name: String) = Paint(swatch = name)
    }
}

/** The names of the logo's colour roles, which [Paint.token] takes. */
object LogoTokens {
    const val THROUGH = "through"
    const val HELD = "held"
    const val MU = "mu"
    const val TILE = "tile"
    val all = listOf(THROUGH, HELD, MU, TILE)
}

/**
 * One of the x's three parts: a run of points, open (a line) or closed (a shape). An open part
 * is drawn as a line [strokeWidth] wide with [cap] ends; a closed part is filled, and stroked
 * as well when it has a [stroke].
 */
@Serializable
data class Part(
    val closed: Boolean,
    val cap: String = "round",
    @SerialName("stroke_width") val strokeWidth: Double = 0.0,
    val fill: Paint? = null,
    val stroke: Paint? = null,
    val points: List<LogoPoint>,
)

/** The x: the through line from bottom left to top right, and the two held lines. */
@Serializable
data class XShape(
    // Mirror keeps held_b as held_a turned half a turn about the centre, so the pair stays a pair.
    val mirror: Boolean = true,
    val through: Part,
    @SerialName("held_a") val heldA: Part,
    @SerialName("held_b") val heldB: Part,
)

@Serializable
data class Shadow(
    val on: Boolean = false,
    val dx: Double = 0.0,
    val dy: Double = 0.38,
    val blur: Double = 0.57,
    val paint: Paint = Paint(hex = "#000000", opacity = 20.0),
)

/**
 * The micro sign: which weight of the glyph, how much heavier it is drawn ([thicken], a stroke
 * of that width round its outline), its size in per cent and how far it is moved.
 */
@Serializable
data class Mu(
    val show: Boolean = true,
    val weight: String = "300",
    val thicken: Double = 0.0,
    val scale: Double = 100.0,
    val dx: Double = 0.0,
    val dy: Double = 0.0,
    val paint: Paint = Paint.token(LogoTokens.MU),
    val shadow: Shadow = Shadow(),
)

/** The shape behind the mark: rounded (corners [radius] per cent of its width), square or circle. */
@Serializable
data class Tile(
    val shape: String = "rounded",
    val radius: Double = 22.0,
    val paint: Paint = Paint.token(LogoTokens.TILE),
)

/** Shapes drawn behind the mark: SVG elements on the 64 grid, kept inside the tile when [clip] is on. */
@Serializable
data class Background(val svg: String = "", val clip: Boolean = true)

@Serializable
data class Design(
    val tile: Tile = Tile(),
    val background: Background = Background(),
    val x: XShape,
    val mu: Mu = Mu(),
)

/** One colour: either follows the Light design drawn in one colour, or is a design of its own. */
@Serializable
data class Mono(val follow: Boolean = true, val design: Design? = null)

@Serializable
data class LogoModel(
    val v: Int = 1,
    val light: Design,
    val dark: Design,
    val mono: Mono = Mono(),
)

/** Which of the three designs. */
enum class DesignKey { LIGHT, DARK, MONO }

/** The micro sign's glyph in each weight the editor offers, as path data and the transform that places it. */
data class MuGlyph(val d: String, val transform: String)

object LogoGlyphs {
    /** Light (300): the micro sign the header has always drawn, already in place. */
    const val MU_300 = "M0.005 39.244V26.033H0.935V31.945Q0.935 33.326 1.658 34.017Q2.381 34.708 3.593 34.708Q4.512 34.708 5.254 34.3Q5.996 33.891 6.434 33.118Q6.873 32.344 6.873 31.258V26.033H7.803V35.336H7.021L6.952 33.376Q6.557 34.352 5.643 34.937Q4.73 35.522 3.528 35.522Q2.672 35.522 1.985 35.168Q1.298 34.814 0.935 34.111V39.244Z"

    /** Thin (100), drawn larger and moved into the same place. */
    private const val MU_100 = "M8.33 77.08V7.5H9.898V39.938Q9.898 47.68 14.357 51.894Q18.816 56.108 25.774 56.108Q31.654 56.108 36.211 53.462Q40.768 50.816 43.365 46.455Q45.962 42.094 45.962 36.998V7.5H47.53V56.5H45.962V43.466Q44.296 49.444 38.808 53.462Q33.32 57.48 25.48 57.48Q20.09 57.48 15.925 54.834Q11.76 52.188 9.898 47.288V77.08Z"

    val weights: Map<String, MuGlyph> = linkedMapOf(
        "300" to MuGlyph(MU_300, ""),
        "100" to MuGlyph(MU_100, "translate(-0.454 25.653) scale(0.18987) translate(-6.33 -5.5)"),
    )

    /** The point the micro sign is scaled about: the middle of the Light glyph. */
    val muPivot = Pt(3.9, 32.64)
}

/** Limits on a part's points, as μx has them. */
object PartLimits {
    const val GRID = 64.0
    const val MAX_POINTS = 32
    const val MIN_OPEN = 2
    const val MIN_CLOSED = 3
    const val MAX_RADIUS = 32.0
    fun minPoints(part: Part) = if (part.closed) MIN_CLOSED else MIN_OPEN
}

/**
 * The identity: the logo as the owner's identity canvas draws it, and as the header drew it
 * before the editor. [muThicken] is type.yaml logo.mu_weight, so the micro sign is as heavy as
 * before. Its rounded corners give exactly the arms' semicircles (see roundedPath).
 */
fun identityModel(muThicken: Double): LogoModel {
    val design = Design(
        tile = Tile(shape = "rounded", radius = 22.0, paint = Paint.token(LogoTokens.TILE)),
        background = Background(),
        x = XShape(
            mirror = true,
            through = Part(
                closed = false,
                cap = "round",
                strokeWidth = 15.4,
                stroke = Paint.token(LogoTokens.THROUGH),
                points = listOf(LogoPoint(15.2, 48.8), LogoPoint(48.8, 15.2)),
            ),
            heldA = Part(
                closed = true,
                fill = Paint.token(LogoTokens.HELD),
                points = listOf(LogoPoint(17.43, 28.32), LogoPoint(4.32, 15.2, 7.7), LogoPoint(15.2, 4.32, 7.7), LogoPoint(28.32, 17.43)),
            ),
            heldB = Part(
                closed = true,
                fill = Paint.token(LogoTokens.HELD),
                points = listOf(LogoPoint(46.57, 35.68), LogoPoint(59.68, 48.8, 7.7), LogoPoint(48.8, 59.68, 7.7), LogoPoint(35.68, 46.57)),
            ),
        ),
        mu = Mu(show = true, weight = "300", thicken = muThicken, scale = 100.0, paint = Paint.token(LogoTokens.MU)),
    )
    return LogoModel(light = design, dark = design, mono = Mono(follow = true))
}

/** The design to draw for [key]. One colour that follows Light is worked out here (see monoDesign). */
fun LogoModel.design(key: DesignKey): Design = when (key) {
    DesignKey.LIGHT -> light
    DesignKey.DARK -> dark
    DesignKey.MONO -> if (mono.follow || mono.design == null) monoDesign(light) else mono.design
}

/** A copy of the model with [key]'s design replaced. Setting One colour stops it following Light. */
fun LogoModel.withDesign(key: DesignKey, design: Design): LogoModel = when (key) {
    DesignKey.LIGHT -> copy(light = design)
    DesignKey.DARK -> copy(dark = design)
    DesignKey.MONO -> copy(mono = Mono(follow = false, design = design))
}

/**
 * The Light design in one colour, as μx makes it: the tile keeps its role, every part of the x
 * and the micro sign take the through line's colour at full strength, the background goes and
 * so does the shadow.
 */
fun monoDesign(light: Design): Design {
    val one = Paint.token(LogoTokens.THROUGH)
    fun part(p: Part) = p.copy(fill = p.fill?.let { one }, stroke = p.stroke?.let { one })
    return light.copy(
        tile = light.tile.copy(paint = Paint.token(LogoTokens.TILE)),
        background = light.background.copy(svg = ""),
        x = light.x.copy(through = part(light.x.through), heldA = part(light.x.heldA), heldB = part(light.x.heldB)),
        mu = light.mu.copy(paint = one, shadow = light.mu.shadow.copy(on = false)),
    )
}

/** held_a turned half a turn about the grid's centre (32, 32): the points held_b gets when mirrored. */
fun mirrorPoints(points: List<LogoPoint>): List<LogoPoint> =
    points.map { LogoPoint(round2(64 - it.x), round2(64 - it.y), it.r) }

/** The x with held_b set from held_a, when mirror is on. */
fun XShape.mirrored(): XShape =
    if (!mirror) this else copy(heldB = heldA.copy(points = mirrorPoints(heldA.points)))

/** Which part of the x: "through", "held_a" or "held_b". */
fun XShape.part(name: String): Part = when (name) {
    "held_a" -> heldA
    "held_b" -> heldB
    else -> through
}

fun XShape.withPart(name: String, part: Part): XShape = when (name) {
    "held_a" -> copy(heldA = part)
    "held_b" -> copy(heldB = part)
    else -> copy(through = part)
}.mirrored()

val PART_NAMES = listOf("through", "held_a", "held_b")

/**
 * Whether the through line rises from bottom left to top right: its lower end (greater y, as
 * the grid's y runs down) is further left than its upper end.
 */
fun rises(through: Part): Boolean {
    val ends = throughEnds(through) ?: return false
    val (low, high) = ends
    return low.y > high.y && low.x < high.x
}

/** The through line's lower and upper ends, or null with fewer than two points. */
fun throughEnds(through: Part): Pair<Pt, Pt>? {
    val pts = through.points
    if (pts.size < 2) return null
    val a = pts.first().pt
    val b = pts.last().pt
    return if (a.y >= b.y) a to b else b to a
}

/**
 * The x after moving point [index] of [partName] to ([x], [y]), held to the grid and rounded to
 * two decimals, or null when the move is refused: held_b while mirrored (it follows held_a),
 * or a move that would make the through line fall.
 */
fun XShape.movePoint(partName: String, index: Int, x: Double, y: Double): XShape? {
    if (partName == "held_b" && mirror) return null
    val part = part(partName)
    if (index !in part.points.indices) return null
    val moved = part.points.toMutableList()
    moved[index] = moved[index].copy(x = round2(x.coerceIn(0.0, 64.0)), y = round2(y.coerceIn(0.0, 64.0)))
    val next = part.copy(points = moved)
    if (partName == "through" && !rises(next)) return null
    return withPart(partName, next)
}

/** Sets point [index]'s corner radius. */
fun XShape.setRadius(partName: String, index: Int, r: Double): XShape? {
    if (partName == "held_b" && mirror) return null
    val part = part(partName)
    if (index !in part.points.indices) return null
    val pts = part.points.toMutableList()
    pts[index] = pts[index].copy(r = round2(r.coerceIn(0.0, PartLimits.MAX_RADIUS)))
    return withPart(partName, part.copy(points = pts))
}

/**
 * Adds a point halfway along the edge after point [index] (before it when it is the last point
 * of an open part), as μx does. Null at 32 points. Returns the new x and the new point's index.
 */
fun XShape.addPoint(partName: String, index: Int): Pair<XShape, Int>? {
    if (partName == "held_b" && mirror) return null
    val part = part(partName)
    val pts = part.points
    if (pts.size >= PartLimits.MAX_POINTS || index !in pts.indices) return null
    val atEnd = !part.closed && index == pts.lastIndex
    val a = if (atEnd) pts[index - 1] else pts[index]
    val b = if (atEnd) pts[index] else pts[(index + 1) % pts.size]
    val mid = LogoPoint(round2((a.x + b.x) / 2), round2((a.y + b.y) / 2))
    val insertAt = if (atEnd) index else index + 1
    val next = pts.toMutableList().also { it.add(insertAt, mid) }
    return withPart(partName, part.copy(points = next)) to insertAt
}

/** Removes point [index], keeping at least the part's least number of points and a rising through line. */
fun XShape.removePoint(partName: String, index: Int): XShape? {
    if (partName == "held_b" && mirror) return null
    val part = part(partName)
    if (part.points.size <= PartLimits.minPoints(part) || index !in part.points.indices) return null
    val next = part.copy(points = part.points.toMutableList().also { it.removeAt(index) })
    if (partName == "through" && !rises(next)) return null
    return withPart(partName, next)
}

/**
 * A part's outline as path segments, each corner with r > 0 rounded by an arc of that radius
 * (cut down when the edges beside it are too short), as μx's roundedPath draws it. The arc is
 * written as cubic curves, which draw the same as SVG's A command to well under a hundredth of
 * a unit.
 */
fun roundedSegs(part: Part): List<Seg> {
    val pts = part.points
    val n = pts.size
    val out = mutableListOf<Seg>()
    if (n == 0) return out
    fun emit(p: Pt) {
        out += if (out.isEmpty()) Seg.MoveTo(p) else Seg.LineTo(p)
    }
    for (i in 0 until n) {
        val p = pts[i]
        val hasNeighbours = part.closed || (i > 0 && i < n - 1)
        if (p.r <= 0 || !hasNeighbours || n < 3) {
            emit(p.pt); continue
        }
        val prev = pts[(i - 1 + n) % n].pt
        val next = pts[(i + 1) % n].pt
        val toPrev = prev - p.pt
        val toNext = next - p.pt
        val lu = hypot(toPrev.x, toPrev.y)
        val lv = hypot(toNext.x, toNext.y)
        if (lu < 1e-9 || lv < 1e-9) {
            emit(p.pt); continue
        }
        val u = toPrev * (1 / lu)
        val v = toNext * (1 / lv)
        val t = acos((u.x * v.x + u.y * v.y).coerceIn(-1.0, 1.0))
        if (t <= 1e-3 || t >= PI - 1e-3) {
            emit(p.pt); continue
        }
        val k = min(p.r / tan(t / 2), min(lu / 2, lv / 2))
        val a = p.pt + u * k
        val b = p.pt + v * k
        val rr = k * tan(t / 2)
        val cross = (p.x - prev.x) * (next.y - p.y) - (p.y - prev.y) * (next.x - p.x)
        emit(a)
        out += PathData.arcToCubics(a, rr, rr, 0.0, false, cross > 0, b)
    }
    if (part.closed) out += Seg.Close
    return out
}

/** The same outline as SVG path data with arcs, as μx writes it (two decimals). */
fun roundedPathData(part: Part): String {
    val pts = part.points
    val n = pts.size
    if (n == 0) return ""
    val sb = StringBuilder()
    fun emit(p: Pt) {
        sb.append(if (sb.isEmpty()) "M" else " L").append(num2(p.x)).append(' ').append(num2(p.y))
    }
    for (i in 0 until n) {
        val p = pts[i]
        val hasNeighbours = part.closed || (i > 0 && i < n - 1)
        if (p.r <= 0 || !hasNeighbours || n < 3) { emit(p.pt); continue }
        val prev = pts[(i - 1 + n) % n].pt
        val next = pts[(i + 1) % n].pt
        val toPrev = prev - p.pt
        val toNext = next - p.pt
        val lu = hypot(toPrev.x, toPrev.y)
        val lv = hypot(toNext.x, toNext.y)
        if (lu < 1e-9 || lv < 1e-9) { emit(p.pt); continue }
        val u = toPrev * (1 / lu)
        val v = toNext * (1 / lv)
        val t = acos((u.x * v.x + u.y * v.y).coerceIn(-1.0, 1.0))
        if (t <= 1e-3 || t >= PI - 1e-3) { emit(p.pt); continue }
        val k = min(p.r / tan(t / 2), min(lu / 2, lv / 2))
        val a = p.pt + u * k
        val b = p.pt + v * k
        val rr = k * tan(t / 2)
        val cross = (p.x - prev.x) * (next.y - p.y) - (p.y - prev.y) * (next.x - p.x)
        emit(a)
        sb.append(" A").append(num2(rr)).append(' ').append(num2(rr)).append(" 0 0 ").append(if (cross > 0) 1 else 0)
            .append(' ').append(num2(b.x)).append(' ').append(num2(b.y))
    }
    if (part.closed) sb.append(" Z")
    return sb.toString()
}

/** The transform that places the micro sign: its glyph's own, then scaled about the pivot, then moved. */
fun muTransform(mu: Mu): Affine {
    val glyph = LogoGlyphs.weights[mu.weight] ?: LogoGlyphs.weights.getValue("300")
    val s = mu.scale / 100
    val pivot = LogoGlyphs.muPivot
    return Affine.translate(mu.dx, mu.dy) * Affine.scaleAbout(pivot, s, s) * parseTransform(glyph.transform)
}

/** The micro sign's outline on the grid, placed. */
fun muSegs(mu: Mu): List<Seg> {
    val glyph = LogoGlyphs.weights[mu.weight] ?: LogoGlyphs.weights.getValue("300")
    return PathData.parse(glyph.d).transformed(muTransform(mu))
}

/** True when two numbers are the same to the two decimals the model keeps. */
fun same2(a: Double, b: Double) = abs(a - b) < 0.005
