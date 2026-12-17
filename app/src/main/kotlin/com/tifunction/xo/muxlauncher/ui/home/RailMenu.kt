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
        if (!runner.run(shortcut)) say(text.get("rail", "shortcut_failed", mapOf("name" to shortcutLabel(text, key, shortcut))))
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
            navigator.open(ExtraScreen.Apps(if (screen == "pinned") ExtraScreen.Apps.PINNED else null))
        }
        RailShortcuts(runner, launcher.shortcuts, { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }, env.settings.text)
    }
}

/**
 * The open rail menu: a list of rows beside the rail, level with the button that opened it.
 * It is placed on the screen's cell grid, after everything else, so it lies over the screen.
 * A tap on a row runs its shortcut and closes the menu; a tap anywhere else closes it.
 * A row whose shortcut is on (a switch, the refresh mode in use, Off while the light is off)
 * is drawn black, like a selected tab.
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

    val buttonRow = railFirstRow + index * env.settings.grid.rail.button[1]
    val rows = menu.items.size * rail.menuRow
    Column(
        Modifier
            .cell(railColumn - rail.menuWidth, menuFirstRow(buttonRow, rows, railFirstRow, lastRow), rail.menuWidth, rows)
            .background(env.colours.paper)
            .ruleBox(env.rules.frame, env.colours.ink),
    ) {
        for (item in menu.items) {
            val shortcut = shortcuts.getValue(item)
            // Read each time the menu opens: another app may have changed it.
            val on = remember(item) { runner.isOn(item) } == true
            val ink = if (on) env.colours.paper else env.colours.ink
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(cellsDp(rail.menuRow))
                    .background(if (on) env.colours.ink else env.colours.paper)
                    .ruleBottom(env.rules.row, env.colours.ink)
                    .tap {
                        navigator.closeMenu()
                        runner.runAndSay(item)
                    }
                    .padding(horizontal = cellsDp(0.5)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LText(shortcutLabel(text, item, shortcut), role = "body", color = ink, modifier = Modifier.weight(1f))
                // A switch that is on says so in words as well as by its colour.
                if (on && shortcut.open in listOf("switch", "global_setting")) {
                    LText(text.get("shortcuts", "on_mark"), role = "meta", color = ink)
                }
            }
        }
    }
}
