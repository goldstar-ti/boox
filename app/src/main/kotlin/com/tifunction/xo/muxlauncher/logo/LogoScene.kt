package com.tifunction.xo.muxlauncher.logo

import kotlin.math.roundToInt

// What to draw for a design: a list of filled and stroked outlines with their colours, worked
// out here in plain Kotlin so the header, the editor's stage, the sizes preview and the SVG
// export all draw the same thing, and a unit test can check it. The Compose side only turns
// each item into a drawPath call (ui/logo/LogoCanvas.kt).

/** One thing to draw. Colours are "#RRGGBB"; alpha is 0 to 1. */
sealed interface LogoOp {
    data class Fill(val segs: List<Seg>, val colour: String, val alpha: Double, val evenOdd: Boolean = false) : LogoOp
    data class Stroke(
        val segs: List<Seg>,
        val colour: String,
        val alpha: Double,
        val width: Double,
        val cap: String = "round",
        val join: String = "round",
    ) : LogoOp

    /** [ops] drawn only inside [segs]: the background kept inside the tile. */
    data class Clip(val segs: List<Seg>, val ops: List<LogoOp>) : LogoOp
}

/**
 * The colours the logo's roles take on one ground (see Paint.token). The header fills them from
 * type.yaml: in one ink, or in the identity's three colours, and the ground is the paper or
 * the framed header's black block.
 */
data class LogoInks(val ground: String, val through: String, val held: String, val mu: String, val tile: String = ground)

/**
 * Turns a [Paint] into a colour. [swatch] gives a swatch's colour as the panel draws it, and
 * [fixed] passes a colour that is not a swatch through the same rule (grey when the panel
 * shows no colour).
 */
class PaintResolver(val inks: LogoInks, private val swatch: (String) -> String?, private val fixed: (String) -> String) {
    /** The paint's colour and its opacity from 0 to 1, or null for no paint. */
    fun resolve(paint: Paint?): Pair<String, Double>? {
        if (paint == null) return null
        val alpha = paint.opacity.coerceIn(0.0, 100.0) / 100.0
        val hex = when {
            paint.token != null -> when (paint.token) {
                LogoTokens.THROUGH -> inks.through
                LogoTokens.HELD -> inks.held
                LogoTokens.MU -> inks.mu
                else -> inks.tile
            }
            paint.swatch != null -> swatch(paint.swatch) ?: return null
            paint.hex != null -> fixed(paint.hex)
            else -> return null
        }
        return hex to alpha
    }

    /** A colour written in the background's SVG, passed through the same rule as a fixed colour. */
    fun svgColour(hex: String): String = fixed(hex)
}

/** The tile's box on the grid, as μx's frames have it: 92 units square, centred on the x. */
val TILE_BOX = Box(-14.0, -14.0, 92.0, 92.0)

/** The stage's view: the tile with room round it. */
val STAGE_VIEW = Box(-20.0, -20.0, 104.0, 104.0)

/** The header's view of the wordmark as it has always been drawn: x 0 to 56.5, y 7.5 to 56.5. */
val HEADER_VIEW = Box(0.0, 7.5, 56.5, 49.0)

/** The same without the micro sign: the x alone. */
val HEADER_MARK_VIEW = Box(7.5, 7.5, 49.0, 49.0)

/** The tile's outline for its shape. */
fun tileSegs(tile: Tile, box: Box = TILE_BOX): List<Seg> = when (tile.shape) {
    "circle" -> ellipseSegs(box.x + box.w / 2, box.y + box.h / 2, box.w / 2, box.h / 2)
    "square" -> rectSegs(box.x, box.y, box.w, box.h)
    else -> {
        val r = tile.radius.coerceIn(0.0, 50.0) / 100 * box.w
        rectSegs(box.x, box.y, box.w, box.h, r, r)
    }
}

/** True when the tile has a colour of its own; with the tile role it is the ground and draws nothing new. */
fun Tile.ownColour(): Boolean = paint.token != LogoTokens.TILE

/** What [logoOps] draws. */
data class LogoParts(val tile: Boolean, val mu: Boolean, val background: Boolean)

/** One part of the x as outlines to draw. */
fun partOps(part: Part, colours: PaintResolver): List<LogoOp> {
    val segs = roundedSegs(part)
    val out = mutableListOf<LogoOp>()
    if (part.closed) colours.resolve(part.fill)?.let { (c, a) -> out += LogoOp.Fill(segs, c, a) }
    if (part.strokeWidth > 0) {
        colours.resolve(part.stroke)?.let { (c, a) -> out += LogoOp.Stroke(segs, c, a, part.strokeWidth, part.cap, "round") }
    }
    return out
}

/**
 * A design as outlines to draw, in μx's order: the tile, the background (inside the tile when
 * clip is on), held_a, held_b, the through line, the micro sign's shadow and the micro sign.
 */
fun logoOps(design: Design, colours: PaintResolver, parts: LogoParts): List<LogoOp> {
    val out = mutableListOf<LogoOp>()
    val tile = tileSegs(design.tile)
    if (parts.tile) colours.resolve(design.tile.paint)?.let { (c, a) -> out += LogoOp.Fill(tile, c, a) }
    if (parts.background) {
        val bg = backgroundOps(Svg.parseFragment(design.background.svg), colours)
        if (bg.isNotEmpty()) out += if (design.background.clip) LogoOp.Clip(tile, bg) else LogoOp.Clip(emptyList(), bg)
    }
    out += partOps(design.x.heldA, colours)
    out += partOps(design.x.heldB, colours)
    out += partOps(design.x.through, colours)
    if (parts.mu && design.mu.show) out += muOps(design.mu, colours)
    return out
}

/** The micro sign, with its shadow under it when the shadow is on. The shadow is drawn sharp: e-ink has no soft greys to blur into. */
fun muOps(mu: Mu, colours: PaintResolver): List<LogoOp> {
    val segs = muSegs(mu)
    val out = mutableListOf<LogoOp>()
    if (mu.shadow.on) {
        colours.resolve(mu.shadow.paint)?.let { (c, a) ->
            val moved = segs.transformed(Affine.translate(mu.shadow.dx, mu.shadow.dy))
            out += LogoOp.Fill(moved, c, a)
            if (mu.thicken > 0) out += LogoOp.Stroke(moved, c, a, mu.thicken, "butt", "round")
        }
    }
    colours.resolve(mu.paint)?.let { (c, a) ->
        out += LogoOp.Fill(segs, c, a)
        if (mu.thicken > 0) out += LogoOp.Stroke(segs, c, a, mu.thicken, "butt", "round")
    }
    return out
}

/** The background's shapes as outlines to draw. */
fun backgroundOps(nodes: List<SvgEl>, colours: PaintResolver): List<LogoOp> {
    val out = mutableListOf<LogoOp>()
    for (s in SvgRender.shapes(nodes)) {
        if (s.fill != null) out += LogoOp.Fill(s.segs, colours.svgColour(s.fill), s.fillOpacity, s.evenOdd)
        if (s.stroke != null && s.strokeWidth > 0) {
            out += LogoOp.Stroke(s.segs, colours.svgColour(s.stroke), s.strokeOpacity, s.strokeWidth, s.cap, s.join)
        }
    }
    return out
}

/** The box round everything [ops] draws, line widths included. */
fun opsBounds(ops: List<LogoOp>): Box? {
    var box: Box? = null
    fun add(b: Box?) { if (b != null) box = box?.union(b) ?: b }
    for (op in ops) when (op) {
        is LogoOp.Fill -> add(bounds(op.segs))
        is LogoOp.Stroke -> add(bounds(op.segs, op.width / 2))
        is LogoOp.Clip -> {
            val inner = opsBounds(op.ops)
            val clip = if (op.segs.isEmpty()) null else bounds(op.segs)
            add(if (inner != null && clip != null) intersect(inner, clip) else inner)
        }
    }
    return box
}

private fun intersect(a: Box, b: Box): Box? {
    val x0 = maxOf(a.x, b.x)
    val y0 = maxOf(a.y, b.y)
    val x1 = minOf(a.right, b.right)
    val y1 = minOf(a.bottom, b.bottom)
    return if (x1 > x0 && y1 > y0) Box(x0, y0, x1 - x0, y1 - y0) else null
}

/**
 * The header's drawing of a design and the view it is fitted to. The tile is drawn only when it
 * has a colour of its own: with the tile role it is the ground the header already has. The view
 * is the wordmark's box as the header always drew it, grown when the design reaches past it,
 * so the identity looks exactly as before and a bigger logo is never cut.
 */
fun headerOps(design: Design, colours: PaintResolver, showMu: Boolean): Pair<List<LogoOp>, Box> {
    val ops = logoOps(design, colours, LogoParts(tile = design.tile.ownColour(), mu = showMu, background = true))
    val base = if (showMu && design.mu.show) HEADER_VIEW else HEADER_MARK_VIEW
    val content = opsBounds(ops) ?: return ops to base
    // Up to a unit may spill past the view uncounted, as the micro sign's thickening always
    // has (0.8 units to the left): the header does not clip the logo.
    val spill = 1.0
    val grown = Box(
        x = if (content.x < base.x - spill) content.x else base.x,
        y = if (content.y < base.y - spill) content.y else base.y,
        w = 0.0, h = 0.0,
    )
    val right = if (content.right > base.right + spill) content.right else base.right
    val bottom = if (content.bottom > base.bottom + spill) content.bottom else base.bottom
    return ops to grown.copy(w = right - grown.x, h = bottom - grown.y)
}

/** A design as an SVG file in the stage's frame, with every colour written as it is drawn. */
fun exportSvg(design: Design, colours: PaintResolver): String {
    val v = STAGE_VIEW
    val sb = StringBuilder()
    sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"${num2(v.x)} ${num2(v.y)} ${num2(v.w)} ${num2(v.h)}\">")
    val tile = tileSegs(design.tile)
    val tileD = PathData.write(tile)
    val shadow = design.mu.show && design.mu.shadow.on
    if (design.background.clip || shadow) {
        sb.append("<defs>")
        if (design.background.clip) sb.append("<clipPath id=\"tile\"><path d=\"$tileD\"/></clipPath>")
        if (shadow) {
            val s = design.mu.shadow
            val (c, a) = colours.resolve(s.paint) ?: ("#000000" to 0.2)
            sb.append("<filter id=\"mu-shadow\"><feDropShadow dx=\"${num2(s.dx)}\" dy=\"${num2(s.dy)}\" stdDeviation=\"${num2(s.blur)}\" flood-color=\"$c\" flood-opacity=\"${num2(a)}\"/></filter>")
        }
        sb.append("</defs>")
    }
    colours.resolve(design.tile.paint)?.let { (c, a) -> sb.append("<path d=\"$tileD\"${paintAttrs("fill", c, a)}/>") }
    val bg = Svg.parseFragment(design.background.svg)
    if (bg.isNotEmpty()) {
        sb.append(if (design.background.clip) "<g clip-path=\"url(#tile)\">" else "<g>")
        sb.append(Svg.write(bg))
        sb.append("</g>")
    }
    for (part in listOf(design.x.heldA, design.x.heldB, design.x.through)) {
        val d = roundedPathData(part)
        val fill = if (part.closed) colours.resolve(part.fill) else null
        val stroke = if (part.strokeWidth > 0) colours.resolve(part.stroke) else null
        sb.append("<path d=\"$d\"")
        sb.append(if (fill != null) paintAttrs("fill", fill.first, fill.second) else " fill=\"none\"")
        if (stroke != null) {
            sb.append(paintAttrs("stroke", stroke.first, stroke.second))
            sb.append(" stroke-width=\"${num2(part.strokeWidth)}\" stroke-linecap=\"${part.cap}\" stroke-linejoin=\"round\"")
        }
        sb.append("/>")
    }
    if (design.mu.show) {
        val glyph = LogoGlyphs.weights[design.mu.weight] ?: LogoGlyphs.weights.getValue("300")
        val m = muTransform(design.mu)
        colours.resolve(design.mu.paint)?.let { (c, a) ->
            sb.append("<path d=\"${glyph.d}\" transform=\"${m.svg()}\"${paintAttrs("fill", c, a)}")
            if (design.mu.thicken > 0) sb.append(paintAttrs("stroke", c, a)).append(" stroke-width=\"${num2(design.mu.thicken / m.scale)}\" stroke-linejoin=\"round\"")
            if (shadow) sb.append(" filter=\"url(#mu-shadow)\"")
            sb.append("/>")
        }
    }
    sb.append("</svg>")
    return sb.toString()
}

private fun paintAttrs(kind: String, colour: String, alpha: Double): String =
    if (alpha >= 1.0) " $kind=\"$colour\"" else " $kind=\"$colour\" $kind-opacity=\"${num2(alpha)}\""

/** [fg] at [alpha] over [bg], as the eye sees it: the colour the contrast guard measures. */
fun mixOver(fg: String, alpha: Double, bg: String): String {
    val f = fg.removePrefix("#").toInt(16)
    val b = bg.removePrefix("#").toInt(16)
    fun ch(shift: Int): Int {
        val a = (f shr shift) and 0xFF
        val c = (b shr shift) and 0xFF
        return (a * alpha + c * (1 - alpha)).roundToInt().coerceIn(0, 255)
    }
    return "#%02X%02X%02X".format(ch(16), ch(8), ch(0))
}
