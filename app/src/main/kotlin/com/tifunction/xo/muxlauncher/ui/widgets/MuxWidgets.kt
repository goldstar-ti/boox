package com.tifunction.xo.muxlauncher.ui.widgets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.tifunction.xo.muxlauncher.mux.LocalMux
import com.tifunction.xo.muxlauncher.mux.MuxItem
import com.tifunction.xo.muxlauncher.mux.MuxStatus
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * A widget showing one Mux list by its key in mux.local.yaml, [rows] rows a page. Tapping
 * the strip turns to the next page, and from the last page back to the first.
 */
@Composable
fun MuxListWidget(title: String, key: String, rows: Int, modifier: Modifier) {
    val text = LocalLauncher.current.settings.text
    val items = LocalMux.current.list(key)
    MuxItemsWidget(
        title = title,
        items = items.orEmpty(),
        rows = rows,
        modifier = modifier,
        empty = when {
            items == null -> text.get("mux", "list_not_set_up")
            LocalMux.current.status == MuxStatus.SignedOut -> text.get("mux", "sign_in_needed")
            else -> text.get("mux", "list_empty")
        },
    )
}

/** A widget of Mux items, paged by tapping its strip. Used for lists and for lists made from several. */
@Composable
fun MuxItemsWidget(title: String, items: List<MuxItem>, rows: Int, modifier: Modifier, empty: String) {
    val text = LocalLauncher.current.settings.text
    val mux = LocalMux.current
    val scope = rememberCoroutineScope()
    val noTick = LocalLauncher.current.settings.launcher.mux.noTickKinds
    var page by rememberSaveable(title) { mutableIntStateOf(1) }
    // config.yaml paging.tasks_per_page: "fit" fills the rows, a number shows at most that many a page.
    val shown = pageOf(items, page, perPage(LocalLauncher.current.settings.launcher.paging.tasksPerPage, rows))
    val right = when {
        shown.pages > 1 -> text.get("mux", "page_short", mapOf("page" to "${shown.page}", "pages" to "${shown.pages}"))
        items.isNotEmpty() -> "${items.size}"
        else -> ""
    }
    Widget(
        title = title,
        right = right,
        rows = shown.items.map { item ->
            val done = item.closedAt != null || item.doneToday
            WidgetRow(
                title = item.title,
                note = if (mux.isWaiting(item)) text.get("mux", "not_sent") else dueNote(item),
                done = done,
                // The box ticks the task done in Mux, and a second tap undoes it.
                onTick = if (mux.canTick && item.id != null && item.kind !in noTick) ({ scope.launch { mux.setDone(item, !done) } }) else null,
            )
        },
        rowCount = rows,
        kind = RowKind.Tick,
        modifier = modifier,
        empty = if (items.isEmpty() && LocalMux.current.status != MuxStatus.NotSetUp) empty else null,
        onStrip = if (shown.pages > 1) ({ page = if (shown.page >= shown.pages) 1 else shown.page + 1 }) else null,
    )
}

// "16 Dec" for a task with a due date, or nothing.
@Composable
private fun dueNote(item: MuxItem): String {
    val due = item.dueOn?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() } ?: return ""
    return LocalLauncher.current.settings.text.get(
        "mux",
        "due_short",
        mapOf("day" to "${due.dayOfMonth}", "month" to due.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)),
    )
}

/** The words on the right of a Mux view's title: when it last synced, or that it is not set up. */
@Composable
fun muxSyncWords(): String {
    val text = LocalLauncher.current.settings.text
    val mux = LocalMux.current
    val time = mux.syncedAt?.let { "%02d:%02d".format(it.hour, it.minute) }
    mux.notice?.let { return text.get("mux", it.key, it.values) }
    return when {
        mux.status == MuxStatus.NotSetUp || mux.status == MuxStatus.SignedOut -> ""
        time == null -> text.get("mux", "never_synced")
        mux.status == MuxStatus.Synced -> text.get("mux", "synced_at", mapOf("time" to time))
        else -> text.get("mux", "synced_short", mapOf("time" to time))
    }
}
