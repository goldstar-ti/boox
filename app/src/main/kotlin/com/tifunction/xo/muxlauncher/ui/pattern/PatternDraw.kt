package com.tifunction.xo.muxlauncher.ui.pattern

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.tifunction.xo.muxlauncher.pattern.PatternLook
import com.tifunction.xo.muxlauncher.pattern.PatternShape
import com.tifunction.xo.muxlauncher.pattern.Point
import com.tifunction.xo.muxlauncher.ui.parseColour

// How a pattern reaches the screen. One tile of it (pattern/Pattern.kt) is drawn once into a
// small picture, an ImageBitmap, and that picture is repeated over the area by a ShaderBrush
// with TileMode.Repeated.
//
// Why a repeated picture and not the shapes drawn one by one with Canvas: a widget's backdrop
// can hold several hundred signs, and the panel redraws a widget whenever something in it
// changes. Drawing the shapes each time would walk all of them on every redraw; the shader
// lays the same few kilobytes of pixels over the area in one call. The tile has a whole number
// of pixels each way, so the copies meet exactly and the lines run on without a seam.
//
// The tile is drawn in the pattern's colour at full strength, and the strength is laid on once,
// as the alpha of the whole area. Where two shapes in a tile overlap they do not get darker.
//
// A pattern starts at the top left of what it is drawn behind, which is always on a cell's
// corner, so the squares and lines kinds at whole cells lie on the cell grid.

/** Draws [look] behind the content of this element. Null draws nothing. */
fun Modifier.patternBehind(look: PatternLook?): Modifier =
    if (look == null) this else drawBehind { drawPattern(look) }

/** Fills the area being drawn with [look]. */
fun DrawScope.drawPattern(look: PatternLook) {
    val tile = PatternTiles.picture(look)
    drawRect(ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated)), alpha = look.strength)
}

// The pictures already drawn, by everything that shapes them (all of the look but the
// strength, which is laid on when the picture is used). Only the newest few are kept, since
// the owner trying kinds and colours in the panel would otherwise keep every one. Drawing
// happens on the main thread only, so a plain map is enough.
private object PatternTiles {
    private const val KEEP = 32

    private val pictures = object : LinkedHashMap<PatternLook, ImageBitmap>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<PatternLook, ImageBitmap>?) = size > KEEP
    }

    fun picture(look: PatternLook): ImageBitmap = pictures.getOrPut(look.copy(strength = 1f)) { draw(look) }

    private fun draw(look: PatternLook): ImageBitmap {
        val tile = look.tile()
        val picture = ImageBitmap(tile.width, tile.height)
        val canvas = Canvas(picture)
        // No anti-aliasing. A shape cut by an edge is drawn again from the far edge, and the two
        // copies meet or overlap by a pixel or two; anti-aliased, the grey pixels along each edge
        // would be laid twice there and show as dark ticks at every seam. Without it a copy moved
        // by a whole tile fills exactly the same pixels, and the lines stay crisp on the panel.
        val paint = Paint().apply {
            isAntiAlias = false
            color = parseColour(look.colour)
            strokeCap = StrokeCap.Butt
            strokeJoin = StrokeJoin.Miter
        }
        for (shape in tile.shapes) canvas.drawShape(shape, paint)
        return picture
    }
}

private fun Canvas.drawShape(shape: PatternShape, paint: Paint) {
    when (shape) {
        is PatternShape.Fill -> {
            paint.style = PaintingStyle.Fill
            drawPath(pathThrough(shape.points), paint)
        }
        is PatternShape.Line -> {
            paint.style = PaintingStyle.Stroke
            paint.strokeWidth = shape.widthPx
            drawPath(pathThrough(shape.points.let { if (shape.closed) it.dropLast(1) else it }, close = shape.closed), paint)
        }
        is PatternShape.Dot -> {
            paint.style = PaintingStyle.Fill
            drawCircle(Offset(shape.centre.x, shape.centre.y), shape.radius, paint)
        }
        is PatternShape.Curve -> {
            paint.style = PaintingStyle.Stroke
            paint.strokeWidth = shape.widthPx
            val path = Path().apply {
                moveTo(shape.start.x, shape.start.y)
                for ((c1, c2, end) in shape.curves) cubicTo(c1.x, c1.y, c2.x, c2.y, end.x, end.y)
            }
            drawPath(path, paint)
        }
    }
}

// A path through [points]; [close] joins the last back to the first, so a polygon's corners all mitre.
private fun pathThrough(points: List<Point>, close: Boolean = true): Path = Path().apply {
    points.forEachIndexed { index, p -> if (index == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
    if (close) close()
}
