package com.tifunction.xo.muxlauncher.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.tifunction.xo.muxlauncher.mux.LocalMux
import com.tifunction.xo.muxlauncher.mux.MuxItem
import com.tifunction.xo.muxlauncher.mux.MuxStatus
import com.tifunction.xo.muxlauncher.mux.waitingDays
import com.tifunction.xo.muxlauncher.settings.TextCatalogue
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.ruleTop
import com.tifunction.xo.muxlauncher.ui.status.rememberNow
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp
import com.tifunction.xo.muxlauncher.ui.widgets.pageOf
import com.tifunction.xo.muxlauncher.ui.widgets.tap
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch

// The μx cards of the D boards: Tasks due today, Waiting and Important dates. Each shows one
// μx list by its key in mux.local.yaml: the widget's List option, or config.yaml
// dashboard.lists for its kind. Rows are 2 cells tall, as in every other widget; a list
// longer than the widget pages, and a tap on its heading turns to the next page.

/** The μx list [spot] shows: its own List option, or the one config.yaml dashboard.lists gives its kind. */
@Composable
fun boardListKey(spot: WidgetSpot): String {
    val lists = LocalLauncher.current.settings.launcher.dashboard.lists
    return spot.placement.options["list"] ?: lists[spot.placement.widget] ?: spot.placement.widget
}

/** The line a card shows in place of its rows, or null when it has rows to show. */
@Composable
private fun cardMessage(items: List<MuxItem>?, emptyKey: String): String? {
    val text = LocalLauncher.current.settings.text
    val mux = LocalMux.current
    return when {
        items == null || mux.status == MuxStatus.NotSetUp -> text.get("mux", "list_not_set_up")
        mux.status == MuxStatus.SignedOut && items.isEmpty() -> text.get("mux", "sign_in_needed")
        items.isEmpty() -> text.get("board_widgets", emptyKey)
        else -> null
    }
}

/** Tasks due today: a heading pill with the count, then the tasks with round tick boxes. A tick closes the task in μx; a done task is struck through. */
@Composable
fun TasksDueWidget(spot: WidgetSpot) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val mux = LocalMux.current
    val scope = rememberCoroutineScope()
    val noTick = env.settings.launcher.mux.noTickKinds
    val key = boardListKey(spot)
    val items = mux.list(key)
    val rows = ((spot.height - 2) / 2).coerceAtLeast(1)
    var page by rememberSaveable(spot.placement.id) { mutableIntStateOf(1) }
    val shown = pageOf(items.orEmpty(), page, rows)
    val turn = if (shown.pages > 1) ({ page = if (shown.page >= shown.pages) 1 else shown.page + 1 }) else null

    Column(spot.modifier) {
        Box(Modifier.fillMaxWidth().height(cellsDp(2)).padding(vertical = cellsDp(0.3)), contentAlignment = Alignment.CenterStart) {
            HeadingPill(spot.title(text.get("board_widgets", "tasks_due_title")), items?.size, turn, Modifier.fillMaxHeight())
        }
        val message = cardMessage(items, "no_tasks_due")
        if (message != null) {
            Box(Modifier.fillMaxWidth().height(cellsDp(2)), contentAlignment = Alignment.CenterStart) { LText(message, role = "body") }
        }
        for (item in shown.items) {
            val done = item.closedAt != null || item.doneToday
            val onTick = if (mux.canTick && item.id != null && item.kind !in noTick) ({ scope.launch { mux.setDone(item, !done) }; Unit }) else null
            Row(
                Modifier.fillMaxWidth().height(cellsDp(2)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(cellsDp(0.7)),
            ) {
                // The circle takes taps over 2 cells square, easier to hit than the circle itself.
                Box(Modifier.width(cellsDp(2)).fillMaxHeight().tap(onTick), contentAlignment = Alignment.Center) {
                    RoundButton(
                        icon = if (done) "check" else null,
                        label = null,
                        filled = done,
                        diameter = cellsDp(1.4),
                        description = item.title,
                        onClick = onTick,
                        iconShare = 0.7f,
                    )
                }
                LText(item.title, role = "title", weight = 560.0, struck = done, modifier = Modifier.weight(1f))
                if (mux.isWaiting(item)) LText(text.get("mux", "not_sent"), role = "meta")
            }
        }
    }
}

/** Waiting: an ink card, its heading and count, then each item and how many days it has waited, with a rule between rows. */
@Composable
fun WaitingWidget(spot: WidgetSpot) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val mux = LocalMux.current
    val today = rememberNow().value.toLocalDate()
    val items = mux.list(boardListKey(spot))
    val rows = ((spot.height - 3) / 2).coerceAtLeast(1)
    var page by rememberSaveable(spot.placement.id) { mutableIntStateOf(1) }
    val shown = pageOf(items.orEmpty(), page, rows)
    val turn = if (shown.pages > 1) ({ page = if (shown.page >= shown.pages) 1 else shown.page + 1 }) else null
    val paper = env.colours.paper

    Column(
        spot.modifier
            .background(env.colours.ink, RoundedCornerShape(cellsDp(1.2)))
            .padding(horizontal = cellsDp(1), vertical = cellsDp(0.5)),
    ) {
        Row(
            Modifier.fillMaxWidth().height(cellsDp(2)).tap(turn),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LText(spot.title(text.get("board_widgets", "waiting_title")), role = "subheading", color = paper, weight = 800.0, modifier = Modifier.weight(1f))
            if (items != null) CountBadge(items.size, onInk = true)
        }
        val message = cardMessage(items, "no_waiting")
        if (message != null) {
            Box(Modifier.fillMaxWidth().height(cellsDp(2)).ruleTop(env.rules.row, paper), contentAlignment = Alignment.CenterStart) {
                LText(message, role = "body", color = paper)
            }
        }
        for (item in shown.items) {
            val days = waitingDays(item, today)
            Row(
                Modifier.fillMaxWidth().height(cellsDp(2)).ruleTop(env.rules.row, paper),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(cellsDp(0.5)),
            ) {
                LText(item.title, role = "title", color = paper, weight = 600.0, modifier = Modifier.weight(1f))
                LText(
                    if (days == null) text.get("board_widgets", "age_none") else text.get("board_widgets", "age_days", mapOf("days" to "$days")),
                    role = "numeral",
                    color = paper,
                    weight = 800.0,
                )
            }
        }
    }
}

/** Important dates: a framed card, each item's title on the left and its date (and time) on the right. */
@Composable
fun ImportantDatesWidget(spot: WidgetSpot) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val items = LocalMux.current.list(boardListKey(spot))
    val rows = ((spot.height - 3) / 2).coerceAtLeast(1)
    var page by rememberSaveable(spot.placement.id) { mutableIntStateOf(1) }
    val shown = pageOf(items.orEmpty(), page, rows)
    val turn = if (shown.pages > 1) ({ page = if (shown.page >= shown.pages) 1 else shown.page + 1 }) else null
    val shape = RoundedCornerShape(cellsDp(1.2))

    Column(spot.modifier.outline(shape).padding(horizontal = cellsDp(1), vertical = cellsDp(0.5))) {
        Box(Modifier.fillMaxWidth().height(cellsDp(2)).tap(turn), contentAlignment = Alignment.CenterStart) {
            LText(spot.title(text.get("board_widgets", "important_title")), role = "subheading", weight = 800.0)
        }
        val message = cardMessage(items, "no_dates")
        if (message != null) {
            Box(Modifier.fillMaxWidth().height(cellsDp(2)), contentAlignment = Alignment.CenterStart) { LText(message, role = "body") }
        }
        for (item in shown.items) {
            Row(
                Modifier.fillMaxWidth().height(cellsDp(2)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(cellsDp(0.5)),
            ) {
                LText(item.title, role = "title", weight = 700.0, modifier = Modifier.weight(1f))
                LText(importantDate(text, item), role = "meta")
            }
        }
    }
}

/** "Mon 21 Dec, 08:00", "Mon 21 Dec", or "No date", from the item's due_on and due_time. */
fun importantDate(text: TextCatalogue, item: MuxItem): String {
    val day = item.dueOn?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() } ?: return text.get("board_widgets", "no_date")
    val values = mapOf(
        "weekday" to day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
        "day" to "${day.dayOfMonth}",
        "month" to day.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
    )
    val time = item.dueTime?.take(5)?.takeIf { it.length == 5 }
    return if (time == null) {
        text.get("board_widgets", "due_date", values)
    } else {
        text.get("board_widgets", "due_date_time", values + ("time" to time))
    }
}
