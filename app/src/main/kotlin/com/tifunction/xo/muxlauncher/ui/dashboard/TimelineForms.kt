package com.tifunction.xo.muxlauncher.ui.dashboard

import com.tifunction.xo.muxlauncher.dashboard.TimelineDay
import com.tifunction.xo.muxlauncher.dashboard.TimelineItem
import com.tifunction.xo.muxlauncher.dashboard.stackLabels
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// The forms of the day timeline, one function each. None of them draws anything itself. Each one
// adds shapes and labels to a Scene, in device pixels, and TimelineWidget.kt draws the Scene with
// a Canvas and LText. Keeping the geometry apart from Compose means a form is just arithmetic.
//
// A form that can run either way (channels, stack, grid, line, winding) is written once, in a
// Plane: "along" is the direction of time and "across" is the other one. A Plane maps the two to
// x and y, so the vertical orientation (time runs down) and the horizontal one share their code.

// The widths of the lines come from the five kinds of rule in config.yaml (launcher.rules), scaled
// by these two ratios. The future part of a line is the row rule x 1.5 (3 px, as on the boards)
// and the part already gone is the group rule x 1.6 (about 10 px), so the past reads as heavy.
const val FUTURE_LINE_RATIO = 1.5f
const val PAST_LINE_RATIO = 1.6f

// Share of the widget's height the chart itself keeps. The now text, the Coming footer and the
// entries list are only added while the chart keeps at least this much.
private const val MIN_CHART_SHARE = 0.5f

// Type sizes, as a share of one cell.
private const val LABEL = 0.7f
private const val SMALL = 0.58f

// The marker's radius, as a share of one cell.
private const val MARKER = 0.3f

enum class Tone { Ink, Paper, Grey }

sealed interface Shape

class Seg(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val width: Float, val tone: Tone) : Shape

class Block(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val fill: Tone?,
    val stroke: Float,
    val strokeTone: Tone,
    val radius: Float,
) : Shape

class Disc(val cx: Float, val cy: Float, val r: Float, val fill: Tone?, val stroke: Float, val strokeTone: Tone) : Shape

// Angles in degrees, clockwise from the east, as Compose's drawArc takes them.
class Sweep(val cx: Float, val cy: Float, val r: Float, val start: Float, val sweep: Float, val width: Float, val tone: Tone) : Shape

class Poly(val points: List<Pair<Float, Float>>, val fill: Tone?, val stroke: Float, val tone: Tone) : Shape

/** A written label. [x] and [y] are the point the text hangs from, [ax] and [ay] say which part of the text sits on it (0 start, 1 end). */
class Tag(
    val text: String,
    val x: Float,
    val y: Float,
    val ax: Float,
    val ay: Float,
    val size: Float,
    val role: String,
    val weight: Double?,
    val tone: Tone,
    val background: Tone?,
    val padX: Float,
    val strike: Boolean,
    // Drawn on a pill (round ends) instead of a plain block: the heads of the E0 and E1 lines.
    val pill: Boolean = false,
)

private class Area(val l: Float, val t: Float, val r: Float, val b: Float)

/** The words of the timeline, from text.yaml, so no form writes a word of its own. */
class TimelineWords(
    val now: (String) -> String,
    val next: (String, String) -> String,
    val nextNone: String,
    val channel: (String) -> String,
    val hour: (Int) -> String,
    val anyTime: String,
    val more: (Int) -> String,
    val coming: String,
    val comingNote: (String, String) -> String,
    val comingNone: String,
    val bang: String,
    // The head of a line with its count, "Overdue 3"; the name alone where no words are given.
    val head: (String, Int) -> String = { name, _ -> name },
)

/** The widget's options, as the panel writes them. */
class TimelineOptions(
    val form: String,
    val vertical: Boolean,
    // Labels after the line (right of it, below it) or before it (left, above).
    val after: Boolean,
    // The now mark is a bar (black, carrying words) or a line.
    val bar: Boolean,
    val coming: Boolean,
    val entries: Boolean,
)

fun hhmm(at: LocalDateTime) = "%02d:%02d".format(at.hour, at.minute)

/**
 * Everything one drawing holds: the shapes, the labels, and the places already taken, so that a
 * label that would land on another is dropped. All sizes are device pixels; [u] is one grid cell.
 */
class Scene(
    val w: Float,
    val h: Float,
    val u: Float,
    // The future part of a line, the past part, and the least width (the row rule).
    val thin: Float,
    val thick: Float,
    val hair: Float,
    private val caps: (String) -> Boolean,
) {
    val shapes = mutableListOf<Shape>()
    val tags = mutableListOf<Tag>()
    private val taken = mutableListOf<Area>()

    // A label's size is estimated from its length, since the real text is only measured when drawn.
    fun textWidth(text: String, size: Float, role: String = "meta") = text.length * size * (if (caps(role)) 0.66f else 0.56f)

    fun textHeight(size: Float) = size * 1.25f

    /** [text] cut to fit [maxWidth] with an ellipsis, or null when fewer than three letters would show. */
    fun fit(text: String, size: Float, role: String, maxWidth: Float): String? {
        if (text.isEmpty()) return null
        val per = size * (if (caps(role)) 0.66f else 0.56f)
        if (text.length * per <= maxWidth) return text
        val chars = (maxWidth / per).toInt() - 1
        if (chars < 3) return null
        return text.take(chars).trimEnd() + "\u2026"
    }

    fun take(l: Float, t: Float, r: Float, b: Float) {
        taken.add(Area(l, t, r, b))
    }

    private fun free(l: Float, t: Float, r: Float, b: Float): Boolean =
        taken.none { l < it.r - 1f && r > it.l + 1f && t < it.b - 1f && b > it.t + 1f }

    fun seg(x1: Float, y1: Float, x2: Float, y2: Float, width: Float, tone: Tone = Tone.Ink) {
        shapes.add(Seg(x1, y1, x2, y2, max(2f, width), tone))
    }

    fun block(x: Float, y: Float, bw: Float, bh: Float, fill: Tone?, stroke: Float = 0f, strokeTone: Tone = Tone.Ink, radius: Float = 0f) {
        shapes.add(Block(x, y, bw, bh, fill, if (stroke > 0f) max(2f, stroke) else 0f, strokeTone, radius))
    }

    fun disc(cx: Float, cy: Float, r: Float, fill: Tone?, stroke: Float = 0f, strokeTone: Tone = Tone.Ink) {
        shapes.add(Disc(cx, cy, r, fill, if (stroke > 0f) max(2f, stroke) else 0f, strokeTone))
    }

    /**
     * Writes [text] hanging from (x, y). Returns false, writing nothing, when the text would leave
     * the drawing or land on something already there. [force] skips that check, for words on a bar
     * the form has just drawn. [clamp] slides the text back inside the drawing instead of dropping it.
     */
    fun text(
        text: String,
        x: Float,
        y: Float,
        ax: Float = 0f,
        ay: Float = 0.5f,
        size: Float,
        role: String = "meta",
        weight: Double? = null,
        tone: Tone = Tone.Ink,
        background: Tone? = null,
        strike: Boolean = false,
        maxWidth: Float = w,
        clamp: Boolean = false,
        force: Boolean = false,
        pill: Boolean = false,
    ): Boolean {
        // A pill's round ends need more room each side than a block's square ones.
        val padX = if (background == null) 0f else if (pill) 0.5f * u else 0.2f * u
        val padY = if (background != null) 0.05f * u else 0f
        // The room the drawing leaves on the side the text grows towards.
        val room = when {
            ax <= 0f -> w - x
            ax >= 1f -> x
            else -> 2f * min(x, w - x)
        }
        val shown = fit(text, size, role, min(maxWidth, room) - 2f * padX) ?: return false
        val tw = textWidth(shown, size, role) + 2f * padX
        val th = textHeight(size) + 2f * padY
        var left = x - ax * tw
        val top = y - ay * th
        if (clamp) left = left.coerceIn(0f, max(0f, w - tw))
        if (!force) {
            if (left < -1f || top < -1f || left + tw > w + 1f || top + th > h + 1f) return false
            if (!free(left, top, left + tw, top + th)) return false
        }
        take(left, top, left + tw, top + th)
        tags.add(Tag(shown, left + ax * tw, top + ay * th, ax, ay, size, role, weight, tone, background, padX, strike, pill))
        return true
    }

    /**
     * A marker for an item: a dot, or a pill for a duty. Done is black with a tick, to come is white
     * with a border, now is white with a heavy border and a black centre, missed has a heavy border
     * and a "!". The black ones carry a paper outline so they stay visible on a black bar.
     */
    fun marker(cx: Float, cy: Float, state: String, pill: Boolean, r: Float, bang: String) {
        val halfW = if (pill) r * 1.7f else r
        fun body(fill: Tone, stroke: Float, strokeTone: Tone) {
            if (pill) {
                block(cx - halfW, cy - r, 2f * halfW, 2f * r, fill, stroke, strokeTone, radius = r)
            } else {
                disc(cx, cy, r, fill, stroke, strokeTone)
            }
        }
        when (state) {
            "done" -> {
                body(Tone.Ink, hair, Tone.Paper)
                val tick = max(2f, r * 0.3f)
                seg(cx - r * 0.45f, cy, cx - r * 0.1f, cy + r * 0.4f, tick, Tone.Paper)
                seg(cx - r * 0.1f, cy + r * 0.4f, cx + r * 0.5f, cy - r * 0.4f, tick, Tone.Paper)
            }
            "now" -> {
                body(Tone.Paper, thick * 0.5f, Tone.Ink)
                disc(cx, cy, r * 0.4f, Tone.Ink)
            }
            "missed" -> {
                body(Tone.Paper, thick * 0.6f, Tone.Ink)
                text(bang, cx, cy, 0.5f, 0.5f, size = r * 1.6f, weight = 800.0, force = true)
            }
            else -> body(Tone.Paper, thin, Tone.Ink)
        }
        take(cx - halfW, cy - r, cx + halfW, cy + r)
    }
}

/**
 * A rectangle of the drawing with a direction of time: [vertical] means time runs down it. "Along"
 * is the direction of time, "across" the other; a point is (a, b) in those two.
 */
class Plane(val sc: Scene, val x0: Float, val y0: Float, val x1: Float, val y1: Float, val vertical: Boolean) {
    val w get() = x1 - x0
    val h get() = y1 - y0
    val aMin get() = if (vertical) y0 else x0
    val aMax get() = if (vertical) y1 else x1
    val bMin get() = if (vertical) x0 else y0
    val bMax get() = if (vertical) x1 else y1

    fun x(a: Float, b: Float) = if (vertical) b else a
    fun y(a: Float, b: Float) = if (vertical) a else b

    fun seg(a1: Float, b1: Float, a2: Float, b2: Float, width: Float, tone: Tone = Tone.Ink) =
        sc.seg(x(a1, b1), y(a1, b1), x(a2, b2), y(a2, b2), width, tone)

    /** A box from (a1, b1) to (a2, b2), either way round. */
    fun block(a1: Float, b1: Float, a2: Float, b2: Float, fill: Tone?, stroke: Float = 0f, radius: Float = 0f) {
        val xa = x(a1, b1)
        val xb = x(a2, b2)
        val ya = y(a1, b1)
        val yb = y(a2, b2)
        sc.block(min(xa, xb), min(ya, yb), kotlin.math.abs(xb - xa), kotlin.math.abs(yb - ya), fill, stroke, Tone.Ink, radius)
    }

    fun lerp(f: Double, from: Float, to: Float) = from + (to - from) * f.toFloat()

    /**
     * Text at point (a, b) on [side] of the line of time (+1 right of it or below it, -1 left or
     * above). Beside a vertical line the text starts or ends at the point; across a horizontal one
     * it is centred on it and hangs below or sits above.
     */
    fun text(
        text: String,
        a: Float,
        b: Float,
        side: Int,
        size: Float,
        role: String = "meta",
        weight: Double? = null,
        tone: Tone = Tone.Ink,
        background: Tone? = null,
        strike: Boolean = false,
        maxWidth: Float = sc.w,
        clamp: Boolean = false,
        force: Boolean = false,
    ): Boolean = if (vertical) {
        sc.text(text, x(a, b), y(a, b), if (side > 0) 0f else 1f, 0.5f, size, role, weight, tone, background, strike, maxWidth, clamp, force)
    } else {
        sc.text(text, x(a, b), y(a, b), 0.5f, if (side > 0) 0f else 1f, size, role, weight, tone, background, strike, maxWidth, clamp, force)
    }

    /** Text at the start or end of a line of time ([dir] -1 before it, +1 after it), centred across it. */
    fun endText(text: String, a: Float, b: Float, dir: Int, size: Float, tone: Tone = Tone.Ink): Boolean =
        if (vertical) {
            sc.text(text, x(a, b), y(a, b), 0.5f, if (dir < 0) 1f else 0f, size, tone = tone)
        } else {
            sc.text(text, x(a, b), y(a, b), if (dir < 0) 1f else 0f, 0.5f, size, tone = tone)
        }

    /** Labels for items at [a] positions, written on [side] of the line at [b], moved along so they do not overlap. [room] is the space across for them. */
    fun beside(specs: List<LabelSpec>, b: Float, side: Int, size: Float, room: Float, aFrom: Float = aMin, aTo: Float = aMax) {
        if (specs.isEmpty() || room <= 0f) return
        if (!vertical && room < sc.textHeight(size)) return
        val along = if (vertical) room else min(8f * sc.u, aTo - aFrom)
        val fitted = specs.mapNotNull { spec -> sc.fit(spec.text, size, "meta", along)?.let { spec to it } }
        val extents = fitted.map { (_, shown) -> if (vertical) sc.textHeight(size) else sc.textWidth(shown, size) }
        val starts = stackLabels(
            fitted.map { it.first.a.toDouble() },
            extents.map { it.toDouble() },
            aFrom.toDouble(),
            aTo.toDouble(),
            gap = 0.1 * sc.u,
        )
        fitted.forEachIndexed { i, (spec, shown) ->
            val start = starts[i] ?: return@forEachIndexed
            text(shown, start.toFloat() + extents[i] / 2f, b, side, size, weight = spec.weight, strike = spec.strike, maxWidth = along)
        }
    }
}

/** One label to stack beside a line: its words and where along the line its item is. */
class LabelSpec(val text: String, val a: Float, val strike: Boolean = false, val weight: Double? = null)

/** The smallest step of hours (1, 2, 3, 6 or 12) at which labels of [extent] along a line [length] long over [span] hours keep clear of each other. */
private fun hourStep(length: Float, span: Int, extent: Float): Int =
    listOf(1, 2, 3, 6, 12).firstOrNull { length / span * it >= extent * 1.4f } ?: 12

private fun pickStep(span: Int, labels: Int): Int = listOf(1, 2, 3, 6, 12).firstOrNull { span / it <= labels } ?: 12

private fun isPill(channel: String) = channel == "duties"

private fun nextWords(day: TimelineDay, words: TimelineWords): String =
    day.next?.let { words.next(hhmm(it.start!!), it.title) } ?: words.nextNone

/** What goes on the foot row under the chart. */
private enum class Foot { None, Next, NowAndNext }

private fun footFor(o: TimelineOptions): Foot = when (o.form) {
    "channels", "stack" -> if (o.vertical && o.bar) Foot.None else Foot.Next
    "grid" -> Foot.NowAndNext
    "dial" -> Foot.None
    else -> Foot.Next
}

/**
 * Draws the whole timeline into [sc]: the chosen form, then, as far as the height allows, the now and
 * next row, the Coming footer and the entries list. The chart always has first call on the room.
 */
fun drawTimeline(sc: Scene, day: TimelineDay, o: TimelineOptions, words: TimelineWords) {
    val u = sc.u
    var bottom = sc.h
    val minChart = sc.h * MIN_CHART_SHARE

    // Reserved from the foot up: the foot row is lowest, then Coming, then the entries.
    fun reserve(height: Float): Float? {
        if (bottom - height < minChart) return null
        bottom -= height
        return bottom
    }

    val foot = footFor(o)
    val footTop = if (foot == Foot.None) null else reserve(1.3f * u)
    val comingHeight = if (bottom - 2.6f * u >= minChart) 2.6f * u else 1.4f * u
    val comingTop = if (o.coming && day.coming.isNotEmpty()) reserve(comingHeight) else null
    var entryRows = 0
    var entriesTop = bottom
    if (o.entries && day.items.isNotEmpty()) {
        val rowHeight = 1.1f * u
        val fit = floor((bottom - minChart) / rowHeight).toInt()
        entryRows = if (day.items.size <= fit) day.items.size else if (fit >= 2) fit else 0
        if (entryRows > 0) {
            bottom -= entryRows * rowHeight
            entriesTop = bottom
        }
    }

    val plane = Plane(sc, 0f, 0f, sc.w, bottom, o.vertical)
    when (o.form) {
        "stack" -> stack(plane, day, o, words)
        "grid" -> grid(plane, day, o, words)
        "line" -> line(plane, day, o, words)
        "dial" -> dial(sc, plane, day, o, words)
        "diagonal" -> diagonal(sc, plane, day, o, words)
        "winding" -> winding(plane, day, o, words)
        else -> channels(plane, day, o, words)
    }

    if (footTop != null) {
        val y = footTop + 0.65f * u
        var x = 0.3f * u
        if (foot == Foot.NowAndNext) {
            val nowText = words.now(hhmm(day.now))
            sc.text(nowText, x, y, 0f, 0.5f, SMALL * u, "label", tone = Tone.Paper, background = Tone.Ink, force = true)
            x += sc.textWidth(nowText, SMALL * u, "label") + 0.8f * u
        }
        sc.text(nextWords(day, words), x, y, 0f, 0.5f, LABEL * u, force = true)
    }
    if (comingTop != null) comingFooter(sc, day, words, comingTop, comingHeight)
    if (entryRows > 0) entriesList(sc, day, words, entriesTop, entryRows, 1.1f * u)
}

private fun comingFooter(sc: Scene, day: TimelineDay, words: TimelineWords, top: Float, height: Float) {
    val u = sc.u
    val y = top + 0.7f * u
    val chip = SMALL * u
    sc.text(words.coming, 0.3f * u, y, 0f, 0.5f, chip, "label", tone = Tone.Paper, background = Tone.Ink, force = true)
    val ruleStart = 0.3f * u + sc.textWidth(words.coming, chip, "label") + 0.8f * u
    val ruleEnd = sc.w - 0.3f * u
    if (ruleEnd - ruleStart < 3f * u) return
    sc.seg(ruleStart, y, ruleEnd, y, sc.thin)
    val count = day.coming.size
    day.coming.forEachIndexed { i, note ->
        val x = ruleStart + (i + 1) * (ruleEnd - ruleStart) / (count + 1)
        // Outlined dots, as on the boards; a day with something on it carries the number.
        sc.disc(x, y, 0.42f * u, Tone.Paper, sc.thin)
        if (note.count > 0) sc.text("${note.count}", x, y, 0.5f, 0.5f, 0.5f * u, weight = 700.0, force = true)
    }
    if (height >= 2.5f * u) {
        val first = day.coming.firstOrNull { it.count > 0 }
        val note = if (first == null) {
            words.comingNone
        } else {
            words.comingNote(first.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), first.first)
        }
        sc.text(note, 0.3f * u, top + 1.8f * u, 0f, 0.5f, SMALL * u, maxWidth = sc.w - 0.6f * u)
    }
}

private fun entriesList(sc: Scene, day: TimelineDay, words: TimelineWords, top: Float, rows: Int, rowHeight: Float) {
    val u = sc.u
    val size = SMALL * u
    val timeWidth = min(3.4f * u, sc.w * 0.3f)
    // When not every item fits, the last row says how many are left.
    val shown = if (day.items.size <= rows) day.items else day.items.take(rows - 1)
    shown.forEachIndexed { i, item ->
        val y = top + i * rowHeight
        sc.seg(0f, y, sc.w, y, sc.hair, Tone.Grey)
        val cy = y + rowHeight / 2f
        val time = if (item.timed) hhmm(item.start!!) else words.anyTime
        sc.text(time, 0.3f * u, cy, 0f, 0.5f, size, maxWidth = timeWidth, force = true)
        val done = item.state == "done"
        val tail = if (item.state == "missed") " " + words.bang else ""
        sc.text(
            item.title + tail,
            0.3f * u + timeWidth,
            cy,
            0f,
            0.5f,
            size,
            weight = if (item.state == "now") 700.0 else null,
            strike = done,
            maxWidth = sc.w - timeWidth - 0.6f * u,
            force = true,
        )
    }
    if (shown.size < day.items.size) {
        val y = top + shown.size * rowHeight
        sc.seg(0f, y, sc.w, y, sc.hair, Tone.Grey)
        sc.text(words.more(day.items.size - shown.size), 0.3f * u, y + rowHeight / 2f, 0f, 0.5f, size, force = true)
    }
}

// ---------------------------------------------------------------- channels (E0 and E1)

private fun channels(p: Plane, day: TimelineDay, o: TimelineOptions, words: TimelineWords) {
    val sc = p.sc
    val u = sc.u
    val names = (if (day.overdue.isNotEmpty()) listOf("overdue") else emptyList()) + day.channels
    if (names.isEmpty()) return
    val chipSize = SMALL * u
    val labelSize = LABEL * u
    val hourSize = SMALL * u
    // Each head carries its count, as on the E0 and E1 boards: the overdue tasks, or the items on that line.
    val chipWords = names.map { name ->
        val count = if (name == "overdue") day.overdue.size else day.items.count { it.channel == name }
        words.head(words.channel(name), count)
    }

    // Where the lines run: from aMin to aMax along, from bMin to bMax across, one lane for each line.
    val aMin: Float
    val aMax: Float
    val bMin: Float
    val bMax: Float
    if (p.vertical) {
        aMin = p.y0 + 1.5f * u
        aMax = p.y1 - 0.5f * u
        bMin = p.x0 + 1.9f * u
        bMax = p.x1 - 0.2f * u
    } else {
        val chipLength = min(chipWords.maxOf { sc.textWidth(it, chipSize, "label") } + 1.4f * u, p.w * 0.3f)
        aMin = p.x0 + chipLength + 0.3f * u
        aMax = p.x1 - 0.8f * u
        bMin = p.y0 + 1.1f * u
        bMax = p.y1 - 1.4f * u
    }
    if (aMax - aMin < 2f * u || bMax - bMin < 1f * u) return
    val lane = (bMax - bMin) / names.size
    fun centre(i: Int) = bMin + (i + 0.5f) * lane
    val nowA = p.lerp(day.nowFraction, aMin, aMax)
    val r = MARKER * u
    val pad = 0.2f * u

    // The lines: the future thin all along, the past heavy over it. Overdue is all past.
    names.forEachIndexed { i, name ->
        val c = centre(i)
        if (name == "overdue") {
            val stub = min(day.overdue.size, 4) * 1.4f * u + 0.3f * u
            p.seg(aMin, c, min(aMax, aMin + stub), c, sc.thick)
        } else {
            p.seg(aMin, c, aMax, c, sc.thin)
            if (nowA > aMin) p.seg(aMin, c, nowA, c, sc.thick)
        }
        // The channel's name: above a vertical line, at the start of a horizontal one.
        if (p.vertical) {
            sc.text(chipWords[i], centre(i), p.y0 + 0.7f * u, 0.5f, 0.5f, chipSize, "label", tone = Tone.Paper, background = Tone.Ink, maxWidth = lane - 0.2f * u, pill = true)
        } else {
            sc.text(chipWords[i], p.x0, centre(i), 0f, 0.5f, chipSize, "label", tone = Tone.Paper, background = Tone.Ink, maxWidth = aMin - p.x0 - 0.2f * u, pill = true)
        }
    }

    // Hour ticks on the outer edge of the lines, labels only as often as they fit.
    val edge = if (p.vertical) bMin else bMax
    val dir = if (p.vertical) -1 else 1
    val extent = if (p.vertical) sc.textHeight(hourSize) else sc.textWidth("00", hourSize)
    val step = hourStep(aMax - aMin, day.span, extent)
    val labelled = mutableListOf<Pair<Int, Float>>()
    for (hour in day.hourMarks()) {
        val a = p.lerp(day.fractionOfHour(hour.toDouble()), aMin, aMax)
        val long = hour % 6 == 0
        val length = (if (long) 0.5f else 0.3f) * u
        p.seg(a, edge, a, edge + dir * length, sc.hair)
        if (hour % step == 0) labelled.add(hour to a)
    }

    // Now, before the markers and labels, which then avoid it.
    nowMark(p, o, nowA, bMax, words.now(hhmm(day.now)), if (p.vertical && o.bar) nextWords(day, words) else null)

    // Markers and the labels beside them.
    names.forEachIndexed { i, name ->
        val c = centre(i)
        val side = if (o.after) 1 else -1
        val room = if (p.vertical) {
            val neighbour = if (side > 0) i < names.size - 1 else i > 0
            if (neighbour) lane - 2f * (r + pad) else lane / 2f - (r + pad)
        } else {
            lane / 2f - (r + pad)
        }
        if (name == "overdue") {
            val specs = mutableListOf<LabelSpec>()
            day.overdue.take(4).forEachIndexed { k, title ->
                val a = aMin + 0.7f * u + k * 1.4f * u
                if (a > aMax) return@forEachIndexed
                sc.marker(p.x(a, c), p.y(a, c), "missed", true, r, words.bang)
                specs.add(LabelSpec(title, a))
            }
            p.beside(specs, c + side * (r + pad), side, labelSize, room)
        } else {
            val items = day.timed.filter { it.channel == name }
            val specs = items.map { item ->
                val a = p.lerp(day.fraction(item.start!!), aMin, aMax)
                sc.marker(p.x(a, c), p.y(a, c), item.state, isPill(name), r, words.bang)
                LabelSpec(item.title, a, strike = item.state == "done" && name == "events")
            }
            // A pill is wider than a dot, so its label starts a little further out.
            val extra = if (isPill(name) && p.vertical) r * 0.7f else 0f
            p.beside(specs, c + side * (r + pad + extra), side, labelSize, room - extra)
        }
    }

    // Hour labels last: they give way to everything else.
    for ((hour, a) in labelled) {
        p.text(words.hour(hour), a, edge + dir * 0.6f * u, dir, hourSize, tone = Tone.Ink)
    }
}

/**
 * The mark for now, across the lines of a form at [a] along the time axis. A bar is black and
 * carries the time (and, when [nextText] is given, what is next); a line is lighter with a chip.
 * [crossTo] is how far down a horizontal form its bar runs.
 */
private fun nowMark(p: Plane, o: TimelineOptions, a: Float, crossTo: Float, nowText: String, nextText: String?) {
    val sc = p.sc
    val u = sc.u
    val size = SMALL * u
    if (o.bar && p.vertical) {
        val barH = 1.1f * u
        sc.block(p.x0, a - barH / 2f, p.w, barH, Tone.Ink)
        sc.take(p.x0, a - barH / 2f, p.x1, a + barH / 2f)
        sc.text(nowText, p.x0 + 0.3f * u, a, 0f, 0.5f, size, "label", tone = Tone.Paper, force = true)
        if (nextText != null) {
            val used = sc.textWidth(nowText, size, "label") + 1.2f * u
            sc.text(nextText, p.x1 - 0.3f * u, a, 1f, 0.5f, size, tone = Tone.Paper, maxWidth = p.w - used, force = true)
        }
    } else if (o.bar) {
        // Time runs across: a black bar standing on the lines with the time on a chip above it.
        sc.block(a - 0.25f * u, p.y0, 0.5f * u, crossTo - p.y0, Tone.Ink)
        sc.take(a - 0.25f * u, p.y0, a + 0.25f * u, crossTo)
        sc.text(nowText, a, p.y0, 0.5f, 0f, size, "label", tone = Tone.Paper, background = Tone.Ink, clamp = true, force = true)
    } else if (p.vertical) {
        val width = sc.thick * 0.6f
        sc.seg(p.x0, a, p.x1, a, width)
        sc.take(p.x0, a - width, p.x1, a + width)
        sc.text(nowText, p.x1, a - width, 1f, 1f, size, "label", tone = Tone.Paper, background = Tone.Ink, force = true)
    } else {
        val width = sc.thick * 0.6f
        sc.seg(a, p.y0, a, crossTo, width)
        sc.take(a - width, p.y0, a + width, crossTo)
        sc.text(nowText, a, p.y0, 0.5f, 0f, size, "label", tone = Tone.Paper, background = Tone.Ink, clamp = true, force = true)
    }
}

// ---------------------------------------------------------------- stack (E3)

private fun stack(p: Plane, day: TimelineDay, o: TimelineOptions, words: TimelineWords) {
    val sc = p.sc
    val u = sc.u
    val timed = day.timed
    val nowAt = timed.indexOfFirst { it.start!! > day.now }.let { if (it < 0) timed.size else it }
    // Mirrored when labels come before: everything is laid out for "after" and flipped across the middle.
    fun fx(x: Float) = if (o.after) x else p.x0 + p.x1 - x
    fun fa(ax: Float) = if (o.after) ax else 1f - ax
    val nowText = words.now(hhmm(day.now))
    val size = SMALL * u

    if (p.vertical) {
        val rowH = 1.5f * u
        val fit = max(1, (p.h / rowH).toInt())
        val rows: List<TimelineItem?> = timed.take(nowAt) + listOf(null) + timed.drop(nowAt)
        val start = if (rows.size <= fit) 0 else (nowAt - fit / 3).coerceIn(0, rows.size - fit)
        val timeW = min(3f * u, p.w * 0.25f)
        rows.drop(start).take(fit).forEachIndexed { k, item ->
            val y = p.y0 + k * rowH
            val cy = y + rowH / 2f
            if (item == null) {
                if (o.bar) {
                    sc.block(p.x0, y + 0.2f * u, p.w, rowH - 0.4f * u, Tone.Ink)
                    sc.text(nowText, fx(p.x0 + 0.3f * u), cy, fa(0f), 0.5f, size, "label", tone = Tone.Paper, force = true)
                    val used = sc.textWidth(nowText, size, "label") + 1.2f * u
                    sc.text(nextWords(day, words), fx(p.x1 - 0.3f * u), cy, fa(1f), 0.5f, size, tone = Tone.Paper, maxWidth = p.w - used, force = true)
                } else {
                    sc.seg(p.x0, y + rowH - 0.3f * u, p.x1, y + rowH - 0.3f * u, sc.thick * 0.6f)
                    sc.text(nowText, fx(p.x0 + 0.1f * u), cy - 0.1f * u, fa(0f), 0.5f, size, "label", weight = 800.0, force = true)
                }
                return@forEachIndexed
            }
            sc.text(hhmm(item.start!!), fx(p.x0 + 0.1f * u), cy, fa(0f), 0.5f, size, maxWidth = timeW, force = true)
            val left = p.x0 + timeW
            val region = p.x1 - left
            val pill = isPill(item.channel)
            val bx0 = if (pill) p.x1 - region * 0.55f else left
            val bx1 = if (pill) p.x1 else left + region * 0.66f
            val bh = if (pill) 0.9f * u else 1f * u
            val xa = min(fx(bx0), fx(bx1))
            stackBox(sc, xa, cy - bh / 2f, bx1 - bx0, bh, item, pill, size, words, centred = false, flipped = !o.after)
        }
    } else {
        val cardW = max(5.5f * u, p.w / 6f)
        val nowW = min(sc.textWidth(nowText, size, "label") + 0.8f * u, 4f * u)
        val fit = max(1, ((p.w - nowW) / cardW).toInt())
        val start = if (timed.size <= fit) 0 else (nowAt - fit / 3).coerceIn(0, timed.size - fit)
        val visible = timed.drop(start).take(fit)
        val at = (nowAt - start).coerceIn(0, visible.size)
        val columns: List<TimelineItem?> = visible.take(at) + listOf(null) + visible.drop(at)
        var x = p.x0
        for (item in columns) {
            if (item == null) {
                val xa = if (o.after) x else p.x1 - (x - p.x0) - nowW
                if (o.bar) sc.block(xa, p.y0, nowW, p.h, Tone.Ink) else sc.seg(xa + nowW / 2f, p.y0, xa + nowW / 2f, p.y1, sc.thick * 0.6f)
                sc.take(xa, p.y0, xa + nowW, p.y1)
                sc.text(nowText, xa + nowW / 2f, p.y0 + 0.5f * u, 0.5f, 0.5f, size, "label", tone = Tone.Paper, background = Tone.Ink, clamp = true, force = true)
                x += nowW
                continue
            }
            val xa = if (o.after) x else p.x1 - (x - p.x0) - cardW
            sc.text(hhmm(item.start!!), xa + cardW / 2f, p.y0 + 0.5f * u, 0.5f, 0.5f, size, force = true)
            val pill = isPill(item.channel)
            val cy = if (pill) p.y0 + p.h * 0.74f else p.y0 + p.h * 0.36f
            val bh = if (pill) 0.9f * u else 1.1f * u
            stackBox(sc, xa + 0.2f * u, cy - bh / 2f, cardW - 0.4f * u, bh, item, pill, size, words, centred = true, flipped = false)
            x += cardW
        }
    }
}

/** One item of the stack: a bar for an event, a pill for a duty or a task, drawn by its state. */
private fun stackBox(sc: Scene, x: Float, y: Float, bw: Float, bh: Float, item: TimelineItem, pill: Boolean, size: Float, words: TimelineWords, centred: Boolean, flipped: Boolean) {
    val u = sc.u
    val solid = item.state == "done"
    val stroke = when (item.state) {
        "missed" -> sc.thick * 0.6f
        "now" -> sc.thick * 0.5f
        else -> sc.thin
    }
    sc.block(x, y, bw, bh, if (solid) Tone.Ink else Tone.Paper, stroke, Tone.Ink, radius = if (pill) bh / 2f else 0f)
    sc.take(x, y, x + bw, y + bh)
    val tone = if (solid) Tone.Paper else Tone.Ink
    val inner = bw - 0.7f * u - (if (item.state == "missed") 0.8f * u else 0f)
    val weight = if (item.state == "now") 700.0 else null
    if (centred) {
        sc.text(item.title, x + bw / 2f, y + bh / 2f, 0.5f, 0.5f, size, tone = tone, weight = weight, maxWidth = inner, force = true)
    } else if (flipped) {
        sc.text(item.title, x + bw - 0.35f * u, y + bh / 2f, 1f, 0.5f, size, tone = tone, weight = weight, maxWidth = inner, force = true)
    } else {
        sc.text(item.title, x + 0.35f * u, y + bh / 2f, 0f, 0.5f, size, tone = tone, weight = weight, maxWidth = inner, force = true)
    }
    if (item.state == "missed") {
        sc.text(words.bang, if (flipped) x + 0.3f * u else x + bw - 0.3f * u, y + bh / 2f, 0.5f, 0.5f, size, weight = 800.0, force = true)
    }
}

// ---------------------------------------------------------------- grid of hours (E5)

private fun grid(p: Plane, day: TimelineDay, o: TimelineOptions, words: TimelineWords) {
    val sc = p.sc
    val u = sc.u
    val n = day.span
    if (p.w < 3f * u || p.h < 3f * u) return
    // Horizontal fills a row of hours then the next row; vertical fills a column then the next.
    val cols: Int
    val rows: Int
    if (o.vertical) {
        rows = ceil(sqrt(n * p.h / p.w)).toInt().coerceIn(1, n)
        cols = ceil(n / rows.toFloat()).toInt()
    } else {
        cols = ceil(sqrt(n * p.w / p.h)).toInt().coerceIn(1, n)
        rows = ceil(n / cols.toFloat()).toInt()
    }
    val cw = p.w / cols
    val ch = p.h / rows
    val nowHour = day.nowFraction * day.span + day.firstHour
    val hourSize = SMALL * u
    val itemSize = 0.5f * u
    val lineH = sc.textHeight(itemSize)
    val hourH = sc.textHeight(hourSize)

    for (index in 0 until n) {
        val hour = day.firstHour + index
        val col = if (o.vertical) index / rows else index % cols
        val row = if (o.vertical) index % rows else index / cols
        val x = p.x0 + col * cw
        val y = p.y0 + row * ch
        val filled = (nowHour - hour).coerceIn(0.0, 1.0).toFloat()
        sc.block(x, y, cw, ch, Tone.Paper, sc.hair, Tone.Ink)
        sc.take(x, y, x + cw, y + ch)
        if (filled > 0f) {
            if (o.vertical) sc.block(x, y, cw, ch * filled, Tone.Ink) else sc.block(x, y, cw * filled, ch, Tone.Ink)
        }
        if (filled > 0f && filled < 1f) {
            // The boundary of the fill is the now bar, standing a little proud of the cell.
            val width = if (o.bar) sc.thick else sc.hair
            if (o.vertical) {
                sc.seg(x - 0.1f * u, y + ch * filled, x + cw + 0.1f * u, y + ch * filled, width)
            } else {
                sc.seg(x + cw * filled, y - 0.1f * u, x + cw * filled, y + ch + 0.1f * u, width)
            }
        }
        // Words on a part-filled cell sit on paper so they can be read over the black.
        val tone = if (filled >= 1f) Tone.Paper else Tone.Ink
        val back = if (filled > 0f && filled < 1f) Tone.Paper else null
        val hourTop = if (o.after) y + 0.1f * u else y + ch - 0.1f * u
        sc.text(words.hour(hour), x + 0.2f * u, hourTop, 0f, if (o.after) 0f else 1f, hourSize, weight = 700.0, tone = tone, background = back, force = true)

        // The items of the hour, under the number (labels after) or over it (before).
        val items = day.timed.filter { it.start!!.hour == hour }
        if (items.isEmpty()) continue
        val firstY = if (o.after) y + 0.1f * u + hourH + 0.05f * u else y + 0.05f * u
        val lastY = if (o.after) y + ch - 0.05f * u else y + ch - hourH - 0.15f * u
        val fit = floor((lastY - firstY) / lineH).toInt()
        if (fit <= 0) continue
        val shown = if (items.size <= fit) items else items.take(fit - 1)
        shown.forEachIndexed { k, item ->
            val label = if (cw >= 5f * u) hhmm(item.start!!) + " " + item.title else item.title
            sc.text(label, x + 0.2f * u, firstY + k * lineH + lineH / 2f, 0f, 0.5f, itemSize, tone = tone, background = back, strike = item.state == "done", maxWidth = cw - 0.4f * u, force = true)
        }
        if (shown.size < items.size && fit >= 1) {
            sc.text(words.more(items.size - shown.size), x + 0.2f * u, firstY + shown.size * lineH + lineH / 2f, 0f, 0.5f, itemSize, tone = tone, background = back, force = true)
        }
    }
}

// ---------------------------------------------------------------- day line (the A header's)

private fun line(p: Plane, day: TimelineDay, o: TimelineOptions, words: TimelineWords) {
    val sc = p.sc
    val u = sc.u
    // The side the items and their labels are on: after is right of the ruler or below it.
    val s = if (o.after) 1 else -1
    val margin = 0.8f * u
    val aMin = p.aMin + margin
    val aMax = p.aMax - margin
    if (aMax - aMin < 3f * u) return
    val b0 = if (p.vertical) p.x0 + p.w * (if (s > 0) 0.3f else 0.7f) else p.y0 + p.h * (if (s > 0) 0.3f else 0.7f)
    val nowA = p.lerp(day.nowFraction, aMin, aMax)
    val hourSize = SMALL * u
    val labelSize = LABEL * u
    val offset = 0.9f * u
    val square = 0.5f * u

    // The ruler, thin; the day so far over it as a thick bar.
    p.seg(aMin, b0, aMax, b0, sc.thin)
    p.seg(aMin, b0, nowA, b0, sc.thick * 1.5f)

    // The now tick, then its time on the side the hours are on.
    val tick = if (o.bar) sc.thick else sc.thin
    p.seg(nowA, b0 - 1f * u, nowA, b0 + 1f * u, tick)
    p.text(words.now(hhmm(day.now)), nowA, b0 - s * 1.1f * u, -s, SMALL * u, "label", tone = Tone.Paper, background = Tone.Ink, clamp = true, force = true)

    // Items: a square for what is still to come, a notch in the bar for what is done.
    val upcoming = mutableListOf<LabelSpec>()
    for (item in day.timed) {
        val a = p.lerp(day.fraction(item.start!!), aMin, aMax)
        if (item.state == "done") {
            if (a <= nowA) {
                p.seg(a, b0 - 0.35f * u, a, b0 + 0.35f * u, 4f, Tone.Paper)
            } else {
                p.seg(a, b0, a, b0 - s * 0.4f * u, sc.thin)
            }
            continue
        }
        val c = b0 + s * offset
        p.seg(a, b0, a, c - s * square / 2f, sc.hair)
        val missed = item.state == "missed"
        p.block(a - square / 2f, c - square / 2f, a + square / 2f, c + square / 2f, Tone.Paper, if (missed) sc.thick * 0.6f else sc.thin)
        sc.take(p.x(a, c) - square / 2f, p.y(a, c) - square / 2f, p.x(a, c) + square / 2f, p.y(a, c) + square / 2f)
        if (missed) sc.text(words.bang, p.x(a, c), p.y(a, c), 0.5f, 0.5f, square, weight = 800.0, force = true)
        upcoming.add(LabelSpec(item.title, a))
    }
    val labelB = b0 + s * (offset + square / 2f + 0.2f * u)
    val room = if (p.vertical) (if (s > 0) p.x1 - labelB else labelB - p.x0) else (if (s > 0) p.y1 - labelB else labelB - p.y0)
    p.beside(upcoming, labelB, s, labelSize, room, aMin, aMax)

    // The hour comb, on the other side of the ruler from the items; hours are written as often as they fit.
    val extent = if (p.vertical) sc.textHeight(hourSize) else sc.textWidth("00", hourSize)
    val step = hourStep(aMax - aMin, day.span, extent)
    for (hour in day.hourMarks()) {
        val a = p.lerp(day.fractionOfHour(hour.toDouble()), aMin, aMax)
        val length = (if (hour % 6 == 0) 0.55f else 0.3f) * u
        p.seg(a, b0, a, b0 - s * length, sc.hair)
        if (hour % step == 0) p.text(words.hour(hour), a, b0 - s * (length + 0.15f * u), -s, hourSize)
    }
}

// ---------------------------------------------------------------- winding (E6)

private fun winding(p: Plane, day: TimelineDay, o: TimelineOptions, words: TimelineWords) {
    val sc = p.sc
    val u = sc.u
    // Room at the ends of the rows for the hour numbers.
    val gutter = if (p.vertical) 1.0f * u else 1.8f * u
    val aMin = p.aMin + gutter
    val aMax = p.aMax - gutter
    val bMin = p.bMin + 0.4f * u
    val bMax = p.bMax - 0.4f * u
    if (aMax - aMin < 3f * u || bMax - bMin < 3f * u) return
    val lane = (bMax - bMin) / 3f
    fun rowB(k: Int) = bMin + (k + 0.5f) * lane
    val nowF = day.nowFraction

    // Where fraction f of the day is: the rows run forward, back, forward.
    fun rowOf(f: Double) = min(2, floor(f * 3).toInt())
    fun posA(f: Double): Float {
        val k = rowOf(f)
        val t = (f * 3 - k).toFloat()
        return if (k % 2 == 0) aMin + t * (aMax - aMin) else aMax - t * (aMax - aMin)
    }

    // The path: past heavy, future thin; the turns join the rows at alternate ends.
    for (k in 0..2) {
        val from = k / 3.0
        val to = (k + 1) / 3.0
        val split = nowF.coerceIn(from, to)
        p.seg(posA(from), rowB(k), posA(to), rowB(k), sc.thin)
        if (split > from) p.seg(posA(from), rowB(k), posA(split), rowB(k), sc.thick)
    }
    p.seg(aMax, rowB(0), aMax, rowB(1), if (nowF >= 1 / 3.0) sc.thick else sc.thin)
    p.seg(aMin, rowB(1), aMin, rowB(2), if (nowF >= 2 / 3.0) sc.thick else sc.thin)

    // The hour each row starts at, and the day's last hour at the end.
    val hourSize = SMALL * u
    for (k in 0..2) {
        val hour = day.firstHour + Math.round(k * day.span / 3f)
        val atLeft = k % 2 == 0
        p.endText(words.hour(hour), if (atLeft) aMin - 0.15f * u else aMax + 0.15f * u, rowB(k), if (atLeft) -1 else 1, hourSize)
    }
    p.endText(words.hour(day.lastHour), aMax + 0.15f * u, rowB(2), 1, hourSize)

    // Now: a bar across the row with its time on the far side from the labels.
    val side = if (o.after) 1 else -1
    val a = posA(nowF)
    val k = rowOf(nowF)
    val nowWidth = if (o.bar) sc.thick * 1.2f else sc.thin
    p.seg(a, rowB(k) - 0.6f * u, a, rowB(k) + 0.6f * u, nowWidth)
    p.text(words.now(hhmm(day.now)), a, rowB(k) - side * 0.8f * u, -side, SMALL * u, "label", tone = Tone.Paper, background = Tone.Ink, clamp = true, force = true)

    // Items on the path, labelled row by row.
    val r = MARKER * u
    val byRow = Array(3) { mutableListOf<LabelSpec>() }
    for (item in day.timed) {
        val f = day.fraction(item.start!!)
        val row = rowOf(f)
        val ia = posA(f)
        sc.marker(p.x(ia, rowB(row)), p.y(ia, rowB(row)), item.state, isPill(item.channel), r, words.bang)
        byRow[row].add(LabelSpec(item.title, ia, strike = item.state == "done"))
    }
    for (row in 0..2) {
        // Rows that run backwards are written in time order too: the labels are sorted by position along the row.
        val specs = byRow[row].sortedBy { it.a }
        p.beside(specs, rowB(row) + side * (r + 0.2f * u), side, LABEL * u, lane / 2f - r - 0.2f * u, aMin, aMax)
    }
}

// ---------------------------------------------------------------- dial (E2)

private fun dial(sc: Scene, p: Plane, day: TimelineDay, o: TimelineOptions, words: TimelineWords) {
    val u = sc.u
    val cx = (p.x0 + p.x1) / 2f
    val cy = (p.y0 + p.y1) / 2f
    val margin = (min(p.w, p.h) * 0.2f).coerceIn(0.8f * u, 4f * u)
    val radius = min(p.w, p.h) / 2f - margin
    if (radius < 2f * u) return
    // 270 degrees open at the bottom: the day starts at the lower left (135) and ends at the lower right.
    fun angle(f: Double) = (135.0 + 270.0 * f) * PI / 180.0
    fun px(f: Double, rad: Float) = cx + rad * cos(angle(f)).toFloat()
    fun py(f: Double, rad: Float) = cy + rad * sin(angle(f)).toFloat()
    val nowF = day.nowFraction

    sc.shapes.add(Sweep(cx, cy, radius, 135f, 270f, sc.thin, Tone.Ink))
    if (nowF > 0.0) sc.shapes.add(Sweep(cx, cy, radius, 135f, (270.0 * nowF).toFloat(), sc.thick, Tone.Ink))
    sc.take(cx - radius * 0.62f, cy - radius * 0.62f, cx + radius * 0.62f, cy + radius * 0.62f)

    // The hand, and the time and what is next in the middle.
    val hand = if (o.bar) sc.thick else sc.thin
    sc.seg(px(nowF, radius * 0.65f), py(nowF, radius * 0.65f), px(nowF, radius + 0.3f * u), py(nowF, radius + 0.3f * u), hand)
    val centreWidth = radius * 1.1f
    sc.text(words.now(hhmm(day.now)), cx, cy - 0.15f * u, 0.5f, 1f, SMALL * u, "label", weight = 800.0, maxWidth = centreWidth, force = true)
    sc.text(nextWords(day, words), cx, cy + 0.15f * u, 0.5f, 0f, SMALL * u, maxWidth = centreWidth, force = true)

    // Hour ticks, and the hours written inside the ring.
    val step = pickStep(day.span, 5)
    for (hour in day.hourMarks()) {
        val f = day.fractionOfHour(hour.toDouble())
        val long = hour % step == 0
        val inner = radius - (if (long) 0.5f else 0.25f) * u
        sc.seg(px(f, inner), py(f, inner), px(f, radius), py(f, radius), sc.hair)
        if (long) sc.text(words.hour(hour), px(f, radius - 1.0f * u), py(f, radius - 1.0f * u), 0.5f, 0.5f, SMALL * u)
    }

    // Items on the ring with a short leader to a label, outside it (after) or inside it (before).
    val r = MARKER * u
    val outward = if (o.after) 1f else -1f
    for (item in day.timed) {
        val f = day.fraction(item.start!!)
        sc.marker(px(f, radius), py(f, radius), item.state, false, r, words.bang)
        val labelRadius = radius + outward * (r + 0.7f * u)
        val lx = px(f, labelRadius)
        val ly = py(f, labelRadius)
        val rightSide = cos(angle(f)) >= 0
        val ax = if (rightSide == (outward > 0)) 0f else 1f
        val drawn = sc.text(item.title, lx, ly, ax, 0.5f, LABEL * u, strike = item.state == "done", maxWidth = 6f * u)
        if (drawn) sc.seg(px(f, radius + outward * r), py(f, radius + outward * r), lx, ly, sc.hair)
    }
}

// ---------------------------------------------------------------- diagonal (E4)

private fun diagonal(sc: Scene, p: Plane, day: TimelineDay, o: TimelineOptions, words: TimelineWords) {
    val u = sc.u
    val m = 1.4f * u
    val sx = p.x0 + m
    val sy = p.y1 - m
    val ex = p.x1 - m
    val ey = p.y0 + m
    val length = kotlin.math.hypot(ex - sx, ey - sy)
    if (length < 4f * u) return
    val dx = (ex - sx) / length
    val dy = (ey - sy) / length
    // The normal points to the lower right; minus it, to the upper left.
    val nx = -dy
    val ny = dx
    val half = 0.55f * u
    fun px(f: Double, off: Float = 0f) = sx + (ex - sx) * f.toFloat() + nx * off
    fun py(f: Double, off: Float = 0f) = sy + (ey - sy) * f.toFloat() + ny * off
    val nowF = day.nowFraction

    fun quad(f0: Double, f1: Double, fill: Tone?, stroke: Float) = sc.shapes.add(
        Poly(
            listOf(px(f0, -half) to py(f0, -half), px(f1, -half) to py(f1, -half), px(f1, half) to py(f1, half), px(f0, half) to py(f0, half)),
            fill,
            stroke,
            Tone.Ink,
        ),
    )
    // The hollow bar, then the part of the day already gone filled black.
    quad(0.0, 1.0, Tone.Paper, sc.thin)
    if (nowF > 0.0) quad(0.0, nowF, Tone.Ink, 0f)
    // Labels keep clear of the bar. A label's check is a rectangle, so the bar is taken as small squares along it.
    for (i in 0..12) {
        val f = i / 12.0
        sc.take(px(f) - half, py(f) - half, px(f) + half, py(f) + half)
    }

    // Now: a bar across the bar; its time on the upper-left side, away from the labels after the line.
    val nowWidth = if (o.bar) sc.thick else sc.thin
    sc.seg(px(nowF, -half - 0.3f * u), py(nowF, -half - 0.3f * u), px(nowF, half + 0.3f * u), py(nowF, half + 0.3f * u), nowWidth)
    val side = if (o.after) 1f else -1f
    val chipOff = -side * (half + 0.6f * u)
    sc.text(words.now(hhmm(day.now)), px(nowF, chipOff), py(nowF, chipOff), if (side > 0) 1f else 0f, if (side > 0) 1f else 0f, SMALL * u, "label", tone = Tone.Paper, background = Tone.Ink, clamp = true, force = true)

    // Hour numbers on the far side, as often as they fit.
    val step = pickStep(day.span, 6)
    for (hour in day.hourMarks().filter { it % step == 0 }) {
        val f = day.fractionOfHour(hour.toDouble())
        val off = -side * (half + 0.45f * u)
        sc.text(words.hour(hour), px(f, off), py(f, off), if (side > 0) 1f else 0f, if (side > 0) 1f else 0f, SMALL * u)
    }

    // Items on the bar, labelled on the near side.
    val r = MARKER * u
    for (item in day.timed) {
        val f = day.fraction(item.start!!)
        sc.marker(px(f), py(f), item.state, isPill(item.channel), r, words.bang)
        val off = side * (half + 0.5f * u)
        val tx = px(f, off)
        val ty = py(f, off)
        val drawn = sc.text(item.title, tx, ty, if (side > 0) 0f else 1f, if (side > 0) 0f else 1f, LABEL * u, strike = item.state == "done", maxWidth = 7f * u)
        if (drawn) sc.seg(px(f, side * r), py(f, side * r), tx, ty, sc.hair)
    }
}
