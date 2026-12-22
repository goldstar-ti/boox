package com.tifunction.xo.muxlauncher.ui.logo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.tifunction.xo.muxlauncher.logo.Box
import com.tifunction.xo.muxlauncher.logo.DesignKey
import com.tifunction.xo.muxlauncher.logo.LogoInks
import com.tifunction.xo.muxlauncher.logo.LogoOp
import com.tifunction.xo.muxlauncher.logo.PaintResolver
import com.tifunction.xo.muxlauncher.logo.Seg
import com.tifunction.xo.muxlauncher.settings.Settings
import com.tifunction.xo.muxlauncher.ui.parseColour

// Draws the logo's outlines (logo/LogoScene.kt) with Compose, and works out the colours the
// logo's roles take on paper and on the ink. Everything the logo draws goes through here: the
// header, the framed header's black block, the banners, the editor's stage and its sizes.

/** What the logo is drawn on: the paper, or a black block such as the framed header's. */
enum class LogoGround { PAPER, INK }

/**
 * Which design the header draws on [ground]. The design rule: Light on paper, Dark on the
 * black block, and One colour whenever the panel shows no colour (eink.colour none).
 */
fun designFor(settings: Settings, ground: LogoGround): DesignKey = when {
    settings.launcher.eink.colour == "none" -> DesignKey.MONO
    ground == LogoGround.INK -> DesignKey.DARK
    else -> DesignKey.LIGHT
}

/**
 * The colours the logo's roles take on [ground], from type.yaml as the header has always used
 * them: logo.colour full gives the identity's three colours on either ground; ink gives the
 * logo.ink swatch on paper and the paper on the black block. The tile role is the ground.
 */
fun logoInks(settings: Settings, ground: LogoGround): LogoInks {
    val palette = settings.palette
    val colours = settings.launcher.colours
    val logo = settings.type.logo
    val paper = palette.hex(colours.paper)
    val ink = palette.hex(colours.ink)
    val groundHex = if (ground == LogoGround.PAPER) paper else ink
    return if (logo.colour == "full") {
        LogoInks(groundHex, through = palette.fixed(logo.full.bar), held = palette.fixed(logo.full.arms), mu = palette.fixed(logo.full.mu))
    } else {
        val one = if (ground == LogoGround.PAPER) palette.hex(logo.ink) else paper
        LogoInks(groundHex, one, one, one)
    }
}

/**
 * Turns a paint into the colour the panel draws. A swatch goes through the palette (grey when
 * the settings say so). A colour written in the file goes through it too when it is a swatch's
 * colour, which is how the editor writes the background's colours; any other colour is kept
 * unless the panel shows no colour.
 */
fun logoResolver(settings: Settings, ground: LogoGround): PaintResolver {
    val palette = settings.palette
    val colours = settings.launcher.colours
    val byHex = (colours.greys + colours.accents).entries.associate { (name, hex) -> hex.uppercase() to name }
    return PaintResolver(
        inks = logoInks(settings, ground),
        swatch = { name -> if (palette.has(name)) palette.hex(name) else null },
        fixed = { hex -> byHex[hex.uppercase()]?.let(palette::hex) ?: palette.fixed(hex) },
    )
}

/** The outlines as Compose paths, made once and drawn many times. */
sealed interface PreparedOp {
    class Fill(val path: Path, val colour: androidx.compose.ui.graphics.Color) : PreparedOp
    class Stroke(val path: Path, val colour: androidx.compose.ui.graphics.Color, val width: Float, val cap: StrokeCap, val join: StrokeJoin) : PreparedOp
    class Clip(val path: Path?, val ops: List<PreparedOp>) : PreparedOp
}

fun prepare(ops: List<LogoOp>): List<PreparedOp> = ops.map { op ->
    when (op) {
        is LogoOp.Fill -> PreparedOp.Fill(composePath(op.segs, op.evenOdd), colour(op.colour, op.alpha))
        is LogoOp.Stroke -> PreparedOp.Stroke(
            composePath(op.segs, false),
            colour(op.colour, op.alpha),
            op.width.toFloat(),
            when (op.cap) { "round" -> StrokeCap.Round; "square" -> StrokeCap.Square; else -> StrokeCap.Butt },
            when (op.join) { "round" -> StrokeJoin.Round; "bevel" -> StrokeJoin.Bevel; else -> StrokeJoin.Miter },
        )
        is LogoOp.Clip -> PreparedOp.Clip(if (op.segs.isEmpty()) null else composePath(op.segs, false), prepare(op.ops))
    }
}

private fun colour(hex: String, alpha: Double) = parseColour(hex).copy(alpha = alpha.toFloat().coerceIn(0f, 1f))

/** Segments as a Compose path, in grid units. */
fun composePath(segs: List<Seg>, evenOdd: Boolean): Path {
    val p = Path()
    for (s in segs) when (s) {
        is Seg.MoveTo -> p.moveTo(s.p.x.toFloat(), s.p.y.toFloat())
        is Seg.LineTo -> p.lineTo(s.p.x.toFloat(), s.p.y.toFloat())
        is Seg.QuadTo -> p.quadraticTo(s.c.x.toFloat(), s.c.y.toFloat(), s.p.x.toFloat(), s.p.y.toFloat())
        is Seg.CubicTo -> p.cubicTo(s.c1.x.toFloat(), s.c1.y.toFloat(), s.c2.x.toFloat(), s.c2.y.toFloat(), s.p.x.toFloat(), s.p.y.toFloat())
        Seg.Close -> p.close()
    }
    p.fillType = if (evenOdd) PathFillType.EvenOdd else PathFillType.NonZero
    return p
}

/** Draws [ops] with the grid's [view] fitted to [pxPerUnit] pixels a unit, its corner at [origin]. */
fun DrawScope.drawLogo(ops: List<PreparedOp>, view: Box, pxPerUnit: Float, origin: Offset = Offset.Zero) {
    translate(origin.x, origin.y) {
        scale(pxPerUnit, pivot = Offset.Zero) {
            translate(-view.x.toFloat(), -view.y.toFloat()) {
                drawOps(ops)
            }
        }
    }
}

private fun DrawScope.drawOps(ops: List<PreparedOp>) {
    for (op in ops) when (op) {
        is PreparedOp.Fill -> drawPath(op.path, op.colour)
        is PreparedOp.Stroke -> drawPath(op.path, op.colour, style = Stroke(width = op.width, cap = op.cap, join = op.join))
        is PreparedOp.Clip -> if (op.path == null) drawOps(op.ops) else clipPath(op.path) { drawOps(op.ops) }
    }
}
