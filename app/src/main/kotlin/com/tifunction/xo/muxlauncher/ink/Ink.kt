package com.tifunction.xo.muxlauncher.ink

import kotlin.math.roundToInt

/** One sample of the pen: where it was on the page, in page pixels, and how hard it pressed. */
data class InkPoint(val x: Float, val y: Float, val pressure: Float)

/** One stroke: the pen's samples from touching the page to leaving it. */
data class InkStroke(val points: List<InkPoint>)

/**
 * A handwritten page. [width] and [height] are the size, in pixels, of the page when its
 * first stroke was written. Every point is kept in that size, so a page written in portrait
 * can be drawn smaller in landscape without its strokes moving against each other.
 *
 * These are plain data classes with no Android in them, so the unit tests can check them.
 */
data class InkPage(val width: Int, val height: Int, val strokes: List<InkStroke>) {
    /** This page with [stroke] added. A stroke with no points is not kept. */
    fun plus(stroke: InkStroke): InkPage = if (stroke.points.isEmpty()) this else copy(strokes = strokes + stroke)

    /** This page without its last stroke. */
    fun undone(): InkPage = copy(strokes = strokes.dropLast(1))

    /** This page without the strokes that pass within [radius] pixels of any point in [rubbed]. */
    fun erased(rubbed: List<InkPoint>, radius: Float): InkPage {
        val limit = radius * radius
        return copy(
            strokes = strokes.filterNot { stroke ->
                stroke.points.any { p -> rubbed.any { r -> (p.x - r.x) * (p.x - r.x) + (p.y - r.y) * (p.y - r.y) <= limit } }
            },
        )
    }
}

/**
 * The largest scale at which a page of [pageWidth] by [pageHeight] fits a view of [viewWidth]
 * by [viewHeight], never above 1: a page is not blown up to fill a larger view.
 */
fun fitScale(pageWidth: Int, pageHeight: Int, viewWidth: Int, viewHeight: Int): Float {
    if (pageWidth <= 0 || pageHeight <= 0) return 1f
    return minOf(1f, viewWidth.toFloat() / pageWidth, viewHeight.toFloat() / pageHeight)
}

private const val HEADER = "ink 1"

/**
 * The page as text, the form it is saved in. The first line is "ink 1 width height" (1 is
 * the version of this format). Each line after it is one stroke: its points, each written
 * "x,y,pressure" in tenths of a pixel and thousandths of full pressure, with spaces between.
 * Whole numbers keep the file small and read the same in every locale.
 */
fun encodeInk(page: InkPage): String = buildString {
    append(HEADER).append(' ').append(page.width).append(' ').append(page.height).append('\n')
    for (stroke in page.strokes) {
        stroke.points.joinTo(this, " ") { p ->
            "${(p.x * 10).roundToInt()},${(p.y * 10).roundToInt()},${(p.pressure * 1000).roundToInt()}"
        }
        append('\n')
    }
}

/** The page [text] holds, or null when the text is not a page in this format. */
fun decodeInk(text: String): InkPage? {
    val lines = text.lines()
    val head = lines.firstOrNull()?.split(' ') ?: return null
    if (head.size != 4 || "${head[0]} ${head[1]}" != HEADER) return null
    val width = head[2].toIntOrNull() ?: return null
    val height = head[3].toIntOrNull() ?: return null
    val strokes = lines.drop(1).filter { it.isNotBlank() }.map { line ->
        InkStroke(
            line.split(' ').map { point ->
                val parts = point.split(',')
                if (parts.size != 3) return null
                InkPoint(
                    x = (parts[0].toIntOrNull() ?: return null) / 10f,
                    y = (parts[1].toIntOrNull() ?: return null) / 10f,
                    pressure = (parts[2].toIntOrNull() ?: return null) / 1000f,
                )
            },
        )
    }
    return InkPage(width, height, strokes)
}
