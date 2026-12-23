package com.tifunction.xo.muxlauncher.ui.newtask

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.mux.AddResult
import com.tifunction.xo.muxlauncher.mux.LocalMux
import com.tifunction.xo.muxlauncher.mux.MuxStatus
import com.tifunction.xo.muxlauncher.mux.dueChoices
import com.tifunction.xo.muxlauncher.mux.dueDate
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.ruleBox
import com.tifunction.xo.muxlauncher.ui.screen.LocalNavigator
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.tasks.SignInPanel
import com.tifunction.xo.muxlauncher.ui.widgets.ViewTitle
import com.tifunction.xo.muxlauncher.ui.widgets.tap
import java.time.LocalDate
import kotlinx.coroutines.launch

// The screen's parts are at most this many cells wide, so the field is not a long thin line in landscape.
private const val WIDTH = 44

/**
 * A new task in Mux, or a line for its Inbox when [inbox] is true. The title is typed (the
 * Boox keyboard also takes handwriting). A task can be given a due day and be picked for
 * today. Add sends it and clears the field, so several can be added in a row; Back or Cancel
 * closes the screen. The line under the buttons says what happened to the last one.
 */
@Composable
fun NewTaskScreen(area: ScreenArea, inbox: Boolean) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val mux = LocalMux.current
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()

    // Whether this is an Inbox line can change on the screen, when both routes are set up.
    var toInbox by remember { mutableStateOf(inbox && mux.canCapture || !mux.canCreate && mux.canCapture) }
    var title by remember { mutableStateOf("") }
    var due by remember { mutableStateOf("none") }
    var pick by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    // What the last Add did, as words for the line under the buttons.
    var said by remember { mutableStateOf("") }

    val first = area.firstColumn
    val width = minOf(WIDTH, area.columns)
    ViewTitle(
        title = text.get("new_task", if (toInbox) "title_inbox" else "title_task"),
        right = "",
        modifier = Modifier.cell(first, area.firstRow, area.titleWidth(first), 2),
    )
    val top = area.firstRow + 2

    when {
        mux.status == MuxStatus.NotSetUp -> {
            Column(Modifier.cell(first, top, width, 6), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LText(text.get("mux", "not_set_up"), role = "title")
                LText(text.get("mux", "not_set_up_hint"), role = "body")
            }
            return
        }
        // A task still needs a session, even when the device token does the rest.
        mux.status == MuxStatus.SignedOut || !inbox && mux.createNeedsSession -> {
            SignInPanel(Modifier.cell(first, top, 24, 20))
            return
        }
        !mux.canCreate && !mux.canCapture -> {
            Column(Modifier.cell(first, top, width, 6), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LText(text.get("new_task", "no_route"), role = "title")
                LText(text.get("new_task", "no_route_hint"), role = "body")
            }
            return
        }
    }

    val add: () -> Unit = add@{
        val words = title.trim()
        if (words.isEmpty() || busy) return@add
        busy = true
        scope.launch {
            val result = if (toInbox) mux.capture(words) else mux.addTask(words, dueDate(due, LocalDate.now()), pick)
            busy = false
            said = when (result) {
                AddResult.Added -> {
                    title = ""
                    text.get("new_task", if (toInbox) "added_inbox" else "added_task", mapOf("title" to words))
                }
                is AddResult.Refused -> text.get("new_task", "refused", mapOf("detail" to result.detail.ifEmpty { text.get("new_task", "no_detail") }))
                AddResult.Queued -> {
                    title = ""
                    text.get("new_task", "queued_inbox", mapOf("title" to words))
                }
                AddResult.Offline -> text.get("new_task", "offline")
                // The screen shows the sign-in in place of the form, so there is nothing to say here.
                AddResult.SignedOut -> ""
            }
        }
    }

    var row = top + 1
    // Task or Inbox, when both can be sent.
    if (mux.canCreate && mux.canCapture) {
        Row(Modifier.cell(first, row, width, 3), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Choice(text.get("new_task", "to_task"), selected = !toInbox) { toInbox = false }
            Choice(text.get("new_task", "to_inbox"), selected = toInbox) { toInbox = true }
        }
        row += 4
    }

    TitleField(
        label = text.get("new_task", "field"),
        value = title,
        onValueChange = {
            title = it
            said = ""
        },
        onDone = add,
        modifier = Modifier.cell(first, row, width, 4),
    )
    row += 5

    if (!toInbox) {
        LText(text.get("new_task", "due"), role = "label", modifier = Modifier.cell(first, row, width, 2))
        row += 2
        Row(Modifier.cell(first, row, width, 3), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (choice in dueChoices) Choice(text.get("new_task", "due_$choice"), selected = due == choice) { due = choice }
        }
        row += 4
        Row(Modifier.cell(first, row, width, 3), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Choice(text.get("new_task", "pick_today"), selected = pick) { pick = !pick }
            // Two empty places keep the pick button the width of one due choice.
            Box(Modifier.weight(1f))
            Box(Modifier.weight(1f))
            Box(Modifier.weight(1f))
        }
        row += 4
    } else {
        LText(text.get("new_task", "inbox_hint"), role = "body", modifier = Modifier.cell(first, row, width, 2))
        row += 3
    }

    Row(Modifier.cell(first, row, width, 3), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Choice(text.get("new_task", "cancel"), selected = false) { navigator.back() }
        Box(Modifier.weight(1f))
        val ready = title.isNotBlank() && !busy
        Box(
            Modifier
                .weight(1f)
                .fillMaxSize()
                .background(env.colours.accent)
                .tap(if (ready) add else null),
            contentAlignment = Alignment.Center,
        ) {
            LText(text.get("new_task", if (busy) "adding" else "add"), role = "button", color = env.colours.onAccent)
        }
    }
    row += 4
    if (said.isNotEmpty()) LText(said, role = "body", modifier = Modifier.cell(first, row, width, 2))
}

/** A button that is one of a set: drawn in ink when it is the one chosen. */
@Composable
private fun RowScope.Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    val env = LocalLauncher.current
    Box(
        Modifier
            .weight(1f)
            .fillMaxSize()
            .background(if (selected) env.colours.ink else env.colours.paper)
            .ruleBox(env.rules.frame, env.colours.ink)
            .tap(onClick),
        contentAlignment = Alignment.Center,
    ) {
        LText(label, role = "button", color = if (selected) env.colours.paper else env.colours.ink)
    }
}

/**
 * The field the title is typed in, boxed, with its label. It takes the focus when the screen
 * opens, so the keyboard comes up at once. The keyboard's Done key adds the task.
 */
@Composable
private fun TitleField(label: String, value: String, onValueChange: (String) -> Unit, onDone: () -> Unit, modifier: Modifier) {
    val env = LocalLauncher.current
    val focus = remember { FocusRequester() }
    Row(
        modifier.ruleBox(env.rules.frame, env.colours.ink).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LText(label, role = "label")
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = env.type.style("title").copy(color = env.colours.ink),
            cursorBrush = SolidColor(env.colours.ink),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier.weight(1f).focusRequester(focus),
        )
    }
    LaunchedEffect(Unit) { focus.requestFocus() }
}
