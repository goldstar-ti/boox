package com.tifunction.xo.muxlauncher.ui.home

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.tifunction.xo.muxlauncher.settings.Shortcut
import com.tifunction.xo.muxlauncher.settings.TextCatalogue
import com.tifunction.xo.muxlauncher.shortcuts.ShortcutRunner
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.ruleBottom
import com.tifunction.xo.muxlauncher.ui.ruleBox
import com.tifunction.xo.muxlauncher.ui.screen.ExtraScreen
import com.tifunction.xo.muxlauncher.ui.screen.LocalNavigator
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp
import com.tifunction.xo.muxlauncher.ui.widgets.tap

/** What a shortcut is called: a refresh shortcut by its mode's name, every other by its own key. */
fun shortcutLabel(text: TextCatalogue, key: String, shortcut: Shortcut): String =
    if (shortcut.open == "refresh") text.get("refresh_modes", shortcut.mode) else text.get("shortcuts", key)

/** The first row of a menu so that it starts beside its button but never runs past [lastRow]. */
fun menuFirstRow(buttonRow: Int, menuRows: Int, firstRow: Int, lastRow: Int): Int =
    minOf(buttonRow, lastRow - menuRows + 1).coerceAtLeast(firstRow)

/** Runs shortcuts for the rail and its menus, and says so on the screen when one cannot run. */
class RailShortcuts(
    private val runner: ShortcutRunner,
    private val shortcuts: Map<String, Shortcut>,
    private val say: (String) -> Unit,
    private val text: TextCatalogue,
) {
    fun isOn(key: String): Boolean? = runner.isOn(shortcuts.getValue(key))

    fun runAndSay(key: String) {
        val shortcut = shortcuts.getValue(key)
        if (!runner.run(key, shortcut)) say(text.get("rail", "shortcut_failed", mapOf("name" to shortcutLabel(text, key, shortcut))))
    }
}

@Composable
fun rememberShortcutRunner(): RailShortcuts {
    val env = LocalLauncher.current
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    return remember(env.settings, navigator) {
        val launcher = env.settings.launcher
        val runner = ShortcutRunner(context.applicationContext, launcher.shortcuts, launcher.eink.frontLight.presets) { screen ->
            when (screen) {
                "pinned" -> navigator.open(ExtraScreen.Apps(ExtraScreen.Apps.PINNED))
                "apps" -> navigator.open(ExtraScreen.Apps(null))
                "new_task" -> navigator.open(ExtraScreen.NewTask(inbox = false))
                "capture" -> navigator.open(ExtraScreen.NewTask(inbox = true))
                "new_notebook" -> navigator.open(ExtraScreen.NewNotebook("pen"))
                // The Notes app is started from this activity, so it opens over the launcher.
                "quick_notebook" -> context.startQuickNotebook(env.settings.taxonomy)
                "edit_dashboard" -> navigator.edit()
                "edit_logo" -> navigator.open(ExtraScreen.Logo)
                "today" -> navigator.go(RailScreen.Today)
                "tasks" -> navigator.go(RailScreen.Tasks)
                "diary" -> navigator.go(RailScreen.Diary)
                "search" -> navigator.startSearch()
                "rail_pin" -> navigator.railMode("pin")
                "rail_show" -> navigator.railMode("show")
                "rail_hide" -> navigator.railMode("hide")
            }
        }
        RailShortcuts(runner, launcher.shortcuts, { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }, env.settings.text)
    }
}

/**
 * The open rail menu: an ink panel beside the rail, level with the button that opened it.
 * It is placed on the screen's cell grid, after everything else, so it lies over the screen.
 * A tap on a row runs its shortcut and closes the menu; a tap anywhere else closes it.
 *
 * The panel is ink with paper words so it stands out from the screen under it (the owner's
 * choice of 17 Dec 2026, mock-up 4). A grey title in capitals sits over a grey rule; the rows
 * have no rule between them. A row whose shortcut is on (a switch, the refresh mode in use,
 * Off while the light is off) is drawn on paper, inset from the panel's edges, with a dot at
 * its right.
 *
 * [railColumn] and [railFirstRow] are where the rail stands, [columns] and [lastRow] the
 * size of the grid.
 */
@Composable
fun RailMenuPanel(railColumn: Int, railFirstRow: Int, columns: Int, lastRow: Int) {
    val env = LocalLauncher.current
    val navigator = LocalNavigator.current
    val (key, index) = navigator.menu ?: return
    val rail = env.settings.launcher.rail
    val menu = rail.menus[key] ?: return
    val shortcuts = env.settings.launcher.shortcuts
    val text = env.settings.text
    val runner = rememberShortcutRunner()

    // Under the menu and over the screen: catches the tap that closes the menu.
    Box(
        Modifier
            .cell(1, 1, columns, lastRow)
            .tap { navigator.closeMenu() }
            .semantics { contentDescription = text.get("rail", "menu_close") },
    )

    val rows = rail.menuTitle + menu.items.size * rail.menuRow
    // A menu opened off the rail (the control wheel) starts at the cell it was given, moved in
    // as far as it must be to stay on the screen. One opened by the rail stands beside its button.
    val at = navigator.menuAt
    val panelColumn = at?.first?.coerceIn(1, maxOf(1, columns - rail.menuWidth + 1)) ?: (railColumn - rail.menuWidth)
    val panelRow = if (at != null) {
        menuFirstRow(at.second, rows, 1, lastRow)
    } else {
        menuFirstRow(railFirstRow + index * env.settings.grid.rail.button[1], rows, railFirstRow, lastRow)
    }
    // The words start this far in from the panel's left edge, in a row that is on or off alike.
    val inset = cellsDp(0.25)
    val textStart = cellsDp(0.75)
    Column(
        Modifier
            .cell(panelColumn, panelRow, rail.menuWidth, rows)
            .background(env.colours.ink)
            .ruleBox(env.rules.frame, env.colours.ink),
    ) {
        // The title. The rule under it is a row rule, since it stands over the first row.
        Box(
            Modifier
                .fillMaxWidth()
                .height(cellsDp(rail.menuTitle))
                .padding(horizontal = textStart)
                .ruleBottom(env.rules.row, env.colours.menuTitle),
            contentAlignment = Alignment.CenterStart,
        ) {
            LText(text.get("rail_menu_titles", key), role = "subheading", color = env.colours.menuTitle)
        }
        for (item in menu.items) {
            val shortcut = shortcuts.getValue(item)
            // Read each time the menu opens: another app may have changed it.
            val read = remember(item) { runner.isOn(item) } == true
            // The rail's own rows say which is in force: pinned, shown, or neither.
            val on = when (shortcut.screen.takeIf { shortcut.open == "screen" }) {
                "rail_pin" -> navigator.railPinned
                "rail_show" -> navigator.railShown
                "rail_hide" -> !navigator.railPinned && !navigator.railShown
                else -> read
            }
            val words = if (on) env.colours.ink else env.colours.paper
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(cellsDp(rail.menuRow))
                    .tap {
                        navigator.closeMenu()
                        runner.runAndSay(item)
                    }
                    .padding(horizontal = inset, vertical = inset / 2),
            ) {
                Row(
                    Modifier
                        .fillMaxSize()
                        .background(if (on) env.colours.paper else env.colours.ink)
                        .padding(horizontal = textStart - inset),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LText(shortcutLabel(text, item, shortcut), role = "menu", color = words, modifier = Modifier.weight(1f))
                    // The row that is on says so with a mark as well as by its colour.
                    if (on) LText(text.get("shortcuts", "on_mark"), role = "menu", color = words)
                }
            }
        }
    }
}
