package com.tifunction.xo.muxlauncher.ui.dashboard

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.mux.CheckinCard
import com.tifunction.xo.muxlauncher.mux.HabitMark
import com.tifunction.xo.muxlauncher.mux.LocalMux
import com.tifunction.xo.muxlauncher.mux.MuxStatus
import com.tifunction.xo.muxlauncher.mux.habitWeek
import com.tifunction.xo.muxlauncher.mux.weekStartDay
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.home.startSafely
import com.tifunction.xo.muxlauncher.ui.status.rememberNow
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp
import com.tifunction.xo.muxlauncher.ui.widgets.tap
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.delay

// The routine of the D boards: the habits of the week and the day's check-ins with a timer.
// Both read Mux's check-ins (mux.local.yaml checkins). Nothing moves: the timer's minutes
// change once a minute.

/** The heading's height in cells, over the habits grid and over the routine's buttons. */
private const val HEADING_CELLS = 1.5

/**
 * Habits this week: a grid of the habits against the days of this week, a filled circle for a
 * day kept, a ring for one missed, a ring with a dot for a check-in partly done, and a small
 * dot for a day still to come. Today's name is set on ink. Option Days: down (the days are the
 * rows, as on D1) or across (the days are the columns, as on D4 tweaked).
 */
@Composable
fun HabitsWidget(spot: WidgetSpot) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val mux = LocalMux.current
    val today = rememberNow().value.toLocalDate()
    val answer = mux.habits
    Column(spot.modifier) {
        BoardHeading(spot.title(text.get("board_widgets", "habits_title")), Modifier.fillMaxWidth().height(cellsDp(HEADING_CELLS)))
        val message = when {
            !mux.habitsSetUp || mux.status == MuxStatus.NotSetUp -> text.get("board_widgets", "habits_not_set_up")
            answer == null && mux.status == MuxStatus.SignedOut -> text.get("mux", "sign_in_needed")
            answer == null -> ""
            else -> null
        }
        if (message != null || answer == null) {
            if (!message.isNullOrEmpty()) LText(message, role = "body")
            return@Column
        }
        val week = habitWeek(answer, today, weekStartDay(env.settings.launcher.dashboard.weekStart))
        if (week.habits.isEmpty()) {
            LText(text.get("board_widgets", "no_habits"), role = "body")
            return@Column
        }
        val dayNames = week.days.map { it.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH) }
        val todayAt = week.days.indexOf(today)
        val across = spot.option("days") == "across"
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (!across) {
                // Days down: a row of habit names, then a row for each day.
                val rowHeight = maxHeight / (week.days.size + 1)
                val first = cellsDp(2.6)
                val column = (maxWidth - first) / week.habits.size
                Column {
                    Row(Modifier.height(rowHeight)) {
                        Box(Modifier.width(first))
                        for (name in week.habits) {
                            Box(Modifier.width(column).height(rowHeight), contentAlignment = Alignment.Center) { LText(name, role = "meta", weight = 800.0) }
                        }
                    }
                    week.days.indices.forEach { d ->
                        Row(Modifier.height(rowHeight), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.width(first), contentAlignment = Alignment.CenterStart) { DayName(dayNames[d], d == todayAt, rowHeight) }
                            for (h in week.habits.indices) {
                                Box(Modifier.width(column).height(rowHeight), contentAlignment = Alignment.Center) { HabitDot(week.marks[h][d], rowHeight) }
                            }
                        }
                    }
                }
            } else {
                // Days across: a row of day names, then a row for each habit.
                val rowHeight = maxHeight / (week.habits.size + 1)
                val first = cellsDp(3.2)
                val column = (maxWidth - first) / week.days.size
                Column {
                    Row(Modifier.height(rowHeight), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(first))
                        week.days.indices.forEach { d ->
                            Box(Modifier.width(column), contentAlignment = Alignment.Center) { DayName(dayNames[d], d == todayAt, rowHeight) }
                        }
                    }
                    week.habits.forEachIndexed { h, name ->
                        Row(Modifier.height(rowHeight), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.width(first), contentAlignment = Alignment.CenterStart) { LText(name, role = "meta", weight = 800.0) }
                            week.days.indices.forEach { d ->
                                Box(Modifier.width(column).height(rowHeight), contentAlignment = Alignment.Center) { HabitDot(week.marks[h][d], rowHeight) }
                            }
                        }
                    }
                }
            }
        }
    }
}

// A day's short name; today's is paper on an ink pill.
@Composable
private fun DayName(name: String, today: Boolean, rowHeight: Dp) {
    val env = LocalLauncher.current
    val size = (rowHeight.value * 0.62).coerceIn(8.0, 13.0)
    if (today) {
        Box(Modifier.background(env.colours.ink, PillShape).padding(horizontal = 5.dp)) {
            LText(name, role = "meta", color = env.colours.paper, sizeDp = size, weight = 800.0)
        }
    } else {
        LText(name, role = "meta", sizeDp = size, weight = 500.0, modifier = Modifier.padding(horizontal = 5.dp))
    }
}

// One mark of the habits grid, drawn in the ink: filled, a ring, a ring with a dot, or a small dot.
@Composable
private fun HabitDot(mark: HabitMark, rowHeight: Dp) {
    val env = LocalLauncher.current
    val ink = env.colours.ink
    val ruleWidth = env.rules.frame.widthPx.toFloat()
    val size = rowHeight * 0.8f
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension / 2
        val centre = Offset(this.size.width / 2, this.size.height / 2)
        when (mark) {
            HabitMark.Done -> drawCircle(ink, r, centre)
            HabitMark.Open -> drawCircle(ink, r - ruleWidth / 2, centre, style = Stroke(ruleWidth))
            HabitMark.Part -> {
                drawCircle(ink, r - ruleWidth / 2, centre, style = Stroke(ruleWidth))
                drawCircle(ink, r * 0.4f, centre)
            }
            HabitMark.Future -> drawCircle(ink, r * 0.25f, centre)
        }
    }
}

/**
 * Routine: a round button for each of the day's check-ins, then the timer. A check-in done
 * today is ink with a tick and the time it was done; one still to do is a ring that says
 * Check in, with its time. A tap opens the check-in's page of μx in the browser. Option
 * Layout: row (all in one row) or grid (two by two, as on D6).
 */
@Composable
fun RoutineWidget(spot: WidgetSpot) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val mux = LocalMux.current
    val context = LocalContext.current
    val grid = spot.option("layout") == "grid"
    Column(spot.modifier) {
        BoardHeading(spot.title(text.get("board_widgets", "routine_title")), Modifier.fillMaxWidth().height(cellsDp(HEADING_CELLS)))
        val message = when {
            !mux.checkinsSetUp || mux.status == MuxStatus.NotSetUp -> text.get("board_widgets", "checkins_not_set_up")
            mux.checkins == null && mux.status == MuxStatus.SignedOut -> text.get("mux", "sign_in_needed")
            mux.checkins?.all?.isEmpty() == true -> text.get("board_widgets", "no_checkins")
            else -> null
        }
        val perRow = if (grid) 2 else 4
        val rows = if (grid) 2 else 1
        // The timer takes the last place; the check-ins fill the others.
        val cards = mux.checkins?.all.orEmpty().take(perRow * rows - 1)
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val slotWidth = maxWidth / perRow
            val slotHeight = maxHeight / rows
            // Room under each button for its name and its note.
            val words = cellsDp(2.4)
            val diameter = minOf(slotWidth * 0.86f, slotHeight - words).coerceAtLeast(cellsDp(2))
            Column {
                if (message != null) LText(message, role = "meta")
                for (r in 0 until rows) {
                    Row(Modifier.height(slotHeight - if (message != null && r == 0) cellsDp(1) else 0.dp)) {
                        for (c in 0 until perRow) {
                            Box(Modifier.width(slotWidth).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                // Slot by slot: the check-ins first, then the timer in the place after them.
                                val i = r * perRow + c
                                val card = cards.getOrNull(i)
                                if (card != null) {
                                    CheckinSlot(card, diameter) {
                                        mux.checkinAddress(card)?.let { context.startSafely(Intent(Intent.ACTION_VIEW, Uri.parse(it))) }
                                    }
                                } else if (i == cards.size) {
                                    TimerSlot(diameter, spot.placement.id)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// A check-in: the round button over its name and a note (done 09:02, at 21:30, due).
@Composable
private fun CheckinSlot(card: CheckinCard, diameter: Dp, onClick: () -> Unit) {
    val text = LocalLauncher.current.settings.text
    val note = when {
        card.done && card.doneAt.isNotEmpty() -> text.get("board_widgets", "checkin_done_at", mapOf("time" to card.doneAt))
        card.progress != null && card.progress.count > 0 ->
            text.get("board_widgets", "checkin_progress", mapOf("done" to "${card.progress.done}", "count" to "${card.progress.count}"))
        card.dueAt.isNotEmpty() -> text.get("board_widgets", "checkin_due_at", mapOf("time" to card.dueAt))
        else -> text.get("board_widgets", "checkin_due")
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RoundButton(
            icon = if (card.done) "check" else null,
            label = if (card.done) null else text.get("board_widgets", "checkin_open"),
            filled = card.done,
            diameter = diameter,
            description = card.label,
            onClick = onClick,
        )
        LText(card.label, role = "title", weight = 700.0)
        LText(note, role = "meta")
    }
}

/**
 * The timer: an ink square with a play mark. A tap starts it for config.yaml
 * dashboard.timer_minutes; the square then shows the minutes left, changed once a minute,
 * and a tap stops it. At the end it says Done. It lives in the launcher only, so it stops if
 * Android closes the launcher; it makes no sound.
 */
@Composable
private fun TimerSlot(diameter: Dp, id: String) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val minutes = env.settings.launcher.dashboard.timerMinutes
    // When the timer ends, in milliseconds since 1970, or 0 when it is not running. Kept
    // across a turn of the tablet, which makes a new activity.
    var endsAt by rememberSaveable(id) { mutableLongStateOf(0L) }
    var done by rememberSaveable(id) { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(endsAt) {
        while (endsAt > 0) {
            now = System.currentTimeMillis()
            val left = endsAt - now
            if (left <= 0) {
                endsAt = 0
                done = true
                break
            }
            // Wake when the minutes shown next change, not before: the panel is redrawn once a minute.
            delay(left % 60_000L + 1)
        }
    }
    val running = endsAt > 0
    val left = ((endsAt - now + 59_999L) / 60_000L).coerceAtLeast(0)
    val note = when {
        running -> text.get("board_widgets", "timer_left", mapOf("minutes" to "$left"))
        done -> text.get("board_widgets", "timer_done")
        else -> text.get("board_widgets", "timer_length", mapOf("minutes" to "$minutes"))
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(diameter)
                .background(env.colours.ink, RoundedCornerShape(diameter * 0.08f))
                .tap {
                    if (running) {
                        endsAt = 0
                    } else {
                        done = false
                        now = System.currentTimeMillis()
                        endsAt = now + minutes * 60_000L
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (running) {
                LText("$left", role = "numeral", color = env.colours.paper, sizeDp = diameter.value * 0.42, weight = 800.0)
            } else {
                val iconPx = with(LocalDensity.current) { (diameter * 0.45f).roundToPx() }
                com.tifunction.xo.muxlauncher.ui.icons.ChromeIcon(if (done) "check" else "play", iconPx, env.settings.launcher.icons.tablerStroke, env.colours.paper)
            }
        }
        LText(text.get("board_widgets", "timer"), role = "title", weight = 700.0)
        LText(note, role = "meta")
    }
}
