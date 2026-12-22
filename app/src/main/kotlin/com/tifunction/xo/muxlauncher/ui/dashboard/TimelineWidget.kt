package com.tifunction.xo.muxlauncher.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.calendar.CalendarLoad
import com.tifunction.xo.muxlauncher.calendar.rememberEvents
import com.tifunction.xo.muxlauncher.dashboard.timelineDay
import com.tifunction.xo.muxlauncher.mux.LocalMux
import com.tifunction.xo.muxlauncher.settings.TextCatalogue
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.pattern.patternBehind
import com.tifunction.xo.muxlauncher.ui.ruleBottom
import com.tifunction.xo.muxlauncher.ui.status.rememberNow
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The day drawn on a line of hours, in one of the forms of the E boards. The form and its choices
 * (orientation, where the labels go, the now mark, the Coming footer, the entries list) are the
 * widget's options. The forms are worked out in TimelineForms.kt as shapes and labels in device
 * pixels; this file reads the day, draws the header and border of the widget's look, and paints
 * the shapes with a Canvas.
 *
 * Words are not drawn inside the Canvas. A Canvas cannot lay out text the way the rest of the
 * launcher does (type roles, weights, caps), so each label is an LText placed over it at the
 * point the form chose.
 */
@Composable
fun TimelineWidget(spot: WidgetSpot) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val config = env.settings.launcher.dashboard.timeline
    val now = rememberNow().value
    val today = now.toLocalDate()
    val load = rememberEvents(today, today.plusDays(config.comingDays.toLong()))
    val events = (load as? CalendarLoad.Read)?.events.orEmpty()
    val mux = LocalMux.current
    // A day that is not today's (a stale copy kept on the tablet) is not drawn on today's line.
    val entries = mux.day?.takeIf { it.date == null || it.date == today }?.entries.orEmpty()
    val overdue = mux.list("overdue")?.map { it.title }.orEmpty()
    val day = timelineDay(today, now, events, entries, overdue, mux.coming, config)

    val options = TimelineOptions(
        form = spot.option("form"),
        vertical = spot.option("orientation") != "horizontal",
        after = spot.option("labels") != "before",
        bar = spot.option("now") != "line",
        coming = spot.option("coming") == "on",
        entries = spot.option("entries") == "on",
    )
    val words = timelineWords(text)

    val look = spot.look
    val ink = env.colours.ink
    val paper = env.colours.paper
    val padding = cellsDp(look.paddingCells)
    Column(spot.modifier.widgetBorder(spot)) {
        val title = spot.title(text.get("dashboard_widgets", "timeline"))
        // The same two headers as every widget: a black strip with paper words, or open words over a rule.
        when (look.header) {
            "strip" -> Row(
                Modifier.fillMaxWidth().height(cellsDp(2)).background(ink).patternBehind(look.headerPattern).padding(horizontal = padding.coerceAtLeast(4.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LText(title, role = "subheading", color = paper)
            }
            "open" -> Row(
                Modifier
                    .fillMaxWidth()
                    .height(cellsDp(2))
                    .patternBehind(look.headerPattern)
                    .then(look.headerRule?.let { Modifier.ruleBottom(it, ink) } ?: Modifier)
                    .padding(horizontal = padding.coerceAtLeast(4.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LText(title, role = "subheading")
            }
            else -> {}
        }
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
            val width = constraints.maxWidth.toFloat()
            val height = constraints.maxHeight.toFloat()
            // A widget this small has nothing to draw yet, and a Scene of no size would divide by it.
            if (width >= env.cellPx && height >= env.cellPx) {
                val row = env.rules.row.widthPx.toFloat()
                val scene = Scene(
                    w = width,
                    h = height,
                    u = env.cellPx.toFloat(),
                    // Never under 2 px: thinner lines vanish on the panel.
                    thin = max(2f, row * FUTURE_LINE_RATIO),
                    thick = max(2f, env.rules.group.widthPx * PAST_LINE_RATIO),
                    hair = max(2f, row),
                    caps = { env.type.caps(it) },
                )
                drawTimeline(scene, day, options, words)
                TimelineCanvas(scene)
            }
        }
    }
}

/** The words of the timeline, all from text.yaml. */
@Composable
private fun timelineWords(text: TextCatalogue): TimelineWords {
    val keys = text.keys("timeline")
    return TimelineWords(
        now = { time -> text.get("timeline", "now", mapOf("time" to time)) },
        next = { time, title -> text.get("timeline", "next", mapOf("time" to time, "title" to title)) },
        nextNone = text.get("timeline", "next_none"),
        channel = { key -> if ("channel_$key" in keys) text.get("timeline", "channel_$key") else key },
        hour = { hour -> text.get("timeline", "hour", mapOf("hour" to "%02d".format(hour))) },
        anyTime = text.get("timeline", "any_time"),
        more = { count -> text.get("timeline", "entries_more", mapOf("count" to "$count")) },
        coming = text.get("timeline", "coming"),
        comingNote = { day, title -> text.get("timeline", "coming_note", mapOf("day" to day, "title" to title)) },
        comingNone = text.get("timeline", "coming_none"),
        head = { name, count -> text.get("timeline", "channel_head", mapOf("name" to name, "count" to "$count")) },
        bang = text.get("timeline", "overdue_mark"),
    )
}

/** Paints a [Scene]: the shapes on a Canvas, then each label over them. */
@Composable
private fun TimelineCanvas(scene: Scene) {
    val env = LocalLauncher.current
    fun colour(tone: Tone): Color = when (tone) {
        Tone.Ink -> env.colours.ink
        Tone.Paper -> env.colours.paper
        Tone.Grey -> env.colours.divider
    }
    Canvas(Modifier.fillMaxSize()) {
        for (shape in scene.shapes) drawShape(shape, ::colour)
    }
    val density = LocalDensity.current
    for (tag in scene.tags) {
        PlacedLabel(tag, density.density) { colour(it) }
    }
}

private fun DrawScope.drawShape(shape: Shape, colour: (Tone) -> Color) {
    when (shape) {
        is Seg -> drawLine(colour(shape.tone), Offset(shape.x1, shape.y1), Offset(shape.x2, shape.y2), strokeWidth = shape.width)
        is Block -> {
            val radius = CornerRadius(shape.radius, shape.radius)
            shape.fill?.let { drawRoundRect(colour(it), Offset(shape.x, shape.y), Size(shape.w, shape.h), radius) }
            if (shape.stroke > 0f) {
                // Drawn inside the box, so a border never takes more room than the box was given.
                val inset = shape.stroke / 2f
                drawRoundRect(
                    colour(shape.strokeTone),
                    Offset(shape.x + inset, shape.y + inset),
                    Size(max(0f, shape.w - shape.stroke), max(0f, shape.h - shape.stroke)),
                    radius,
                    style = Stroke(shape.stroke),
                )
            }
        }
        is Disc -> {
            shape.fill?.let { drawCircle(colour(it), shape.r, Offset(shape.cx, shape.cy)) }
            if (shape.stroke > 0f) {
                drawCircle(colour(shape.strokeTone), max(0f, shape.r - shape.stroke / 2f), Offset(shape.cx, shape.cy), style = Stroke(shape.stroke))
            }
        }
        is Sweep -> drawArc(
            colour(shape.tone),
            shape.start,
            shape.sweep,
            useCenter = false,
            topLeft = Offset(shape.cx - shape.r, shape.cy - shape.r),
            size = Size(2f * shape.r, 2f * shape.r),
            style = Stroke(shape.width, cap = StrokeCap.Butt),
        )
        is Poly -> {
            val path = Path()
            shape.points.forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(x, y) else path.lineTo(x, y) }
            path.close()
            shape.fill?.let { drawPath(path, colour(it)) }
            if (shape.stroke > 0f) drawPath(path, colour(shape.tone), style = Stroke(shape.stroke))
        }
    }
}

/**
 * One label, put where the form chose. The label is measured as it is drawn, so [Tag.ax] and
 * [Tag.ay] (which part of the text sits on the point) are exact whatever the real width is.
 */
@Composable
private fun PlacedLabel(tag: Tag, density: Float, colour: (Tone) -> Color) {
    val sizeDp = (tag.size / density).toDouble()
    Layout(
        content = {
            val strike = if (tag.strike) {
                Modifier.drawBehind {
                    drawLine(colour(tag.tone), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = 2f)
                }
            } else {
                Modifier
            }
            val back = tag.background?.let { Modifier.background(colour(it), if (tag.pill) PillShape else RectangleShape) } ?: Modifier
            LText(
                tag.text,
                role = tag.role,
                modifier = back.then(strike).padding(horizontal = (tag.padX / density).dp),
                color = colour(tag.tone),
                sizeDp = sizeDp,
                weight = tag.weight,
            )
        },
        modifier = Modifier.fillMaxSize(),
    ) { measurables, constraints ->
        val placeable = measurables.first().measure(Constraints())
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.place(
                (tag.x - tag.ax * placeable.width).roundToInt(),
                (tag.y - tag.ay * placeable.height).roundToInt(),
            )
        }
    }
}
