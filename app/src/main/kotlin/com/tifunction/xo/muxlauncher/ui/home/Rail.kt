package com.tifunction.xo.muxlauncher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.tifunction.xo.muxlauncher.eink.EinkChoices
import com.tifunction.xo.muxlauncher.eink.LightReading
import com.tifunction.xo.muxlauncher.eink.Onyx
import com.tifunction.xo.muxlauncher.eink.matchingPreset
import com.tifunction.xo.muxlauncher.eink.refreshModes
import com.tifunction.xo.muxlauncher.ui.screen.LocalWake
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.icons.ChromeIcon
import com.tifunction.xo.muxlauncher.ui.screen.ExtraScreen
import com.tifunction.xo.muxlauncher.ui.screen.LocalNavigator
import com.tifunction.xo.muxlauncher.ui.screen.LocalRailPaging
import com.tifunction.xo.muxlauncher.ui.widgets.tap

/**
 * The rail: a column of square buttons, 3 cells wide, with the menus and shortcuts at the
 * top, the screens in the middle, paging below them and the New note button at the bottom.
 * It stands on the right for a right-handed stylus (look.hand). It has no rules: the clear
 * space between the two groups and the black of the selected button are enough to read it.
 *
 * The top buttons come from config.yaml rail.top. A menu button opens its list beside the
 * rail (RailMenuPanel, drawn by LauncherFrame so it lies over the screen); a shortcut button
 * runs its shortcut. The screen buttons switch screens through [onSelect]. Back and Next
 * turn the page of the screen's main list, and the count between them is that list's (see
 * RailPaging). New opens what config.yaml rail.new_button names (the New menu: a task, an
 * Inbox line, a notebook, an event); left empty, it opens the New notebook screen, or makes
 * a Quick notebook when the name builder is off.
 */
@Composable
fun Rail(selected: RailScreen, onSelect: (RailScreen) -> Unit, modifier: Modifier = Modifier) {
    val navigator = LocalNavigator.current
    // A menu opened from the rail stands beside the button that opened it.
    val opener: RailMenuOpener = { key, index, _ -> navigator.toggleMenu(key, index) }
    Column(modifier.fillMaxSize()) {
        RailTopButtons(across = false, openMenu = opener)
        // The spare space between the two groups.
        Box(Modifier.weight(1f).fillMaxWidth())
        RailScreenButtons(selected, onSelect, across = false)
        RailNavButtons(across = false, openMenu = opener)
    }
}

/**
 * Opens a rail menu: [key] the menu, [index] its button's place among the rail's top buttons,
 * [offsetCells] the cells from the start of the run of buttons to that button. The rail uses
 * the index; a rail widget, which can stand anywhere, uses the offset.
 */
typealias RailMenuOpener = (key: String, index: Int, offsetCells: Int) -> Unit

/**
 * The menus and shortcuts of config.yaml rail.top, one button each, one after another down
 * the rail, or [across] it. They are emitted into the caller's Column or Row.
 */
@Composable
fun RailTopButtons(across: Boolean, openMenu: RailMenuOpener) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val eink = env.settings.launcher.eink
    val rail = env.settings.launcher.rail
    val shortcuts = env.settings.launcher.shortcuts
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val runner = rememberShortcutRunner()
    val step = env.settings.grid.rail.button[1]

    // What the tablet reports: this app's refresh mode and whether the front light is on.
    // Both are read when the launcher comes back to the front (another app or the Boox
    // control panel may have changed them) and again a moment after a menu closes, since
    // the tablet takes a moment to apply a change. Onyx's demo waits 100 ms the same way.
    val wake = LocalWake.current
    var mode by remember { mutableStateOf<String?>(null) }
    var lightOn by remember { mutableStateOf<Boolean?>(null) }
    var light by remember { mutableStateOf<LightReading?>(null) }
    // EinkChoices.looked: the window got the focus back, as when the Boox control centre closes.
    LaunchedEffect(wake, navigator.menu, EinkChoices.looked) {
        if (navigator.menu == null) delay(150)
        mode = Onyx.refreshMode()
        lightOn = Onyx.lightOn(context)
        light = Onyx.light(context)
    }

    rail.top.forEachIndexed { index, key ->
        val menu = rail.menus[key]
        if (menu != null) {
            val kinds = menu.items.map { shortcuts.getValue(it).open }.distinct()
            // A menu of refresh modes shows the mode in use in place of its name: the one the
            // tablet reports, so the button and the menu's marked row always agree (owner,
            // 22 Dec 2026), else the one last chosen, else eink.home_refresh.
            // A menu of light presets shows what the tablet's light is set to (see lightLabel);
            // it is drawn selected while the light is on.
            val label = when (kinds) {
                listOf("refresh") -> text.get(
                    "refresh_modes",
                    mode?.takeIf { it in refreshModes } ?: EinkChoices.refresh ?: eink.homeRefresh,
                )
                listOf("light") -> lightLabel(menu.items, text.get("rail_menus", key), lightOn, light) { text.get("shortcuts", it) }
                else -> text.get("rail_menus", key)
            }
            val open = navigator.menu?.first == key
            RailButton(
                icon = menu.icon,
                label = label,
                selected = open || (kinds == listOf("light") && lightOn == true),
                description = if (open) text.get("rail", "menu_close") else text.get("rail", "menu_open", mapOf("menu" to text.get("rail_menus", key))),
                across = across,
                onClick = { openMenu(key, index, index * step) },
            )
        } else {
            // checkRail made sure that a key that is not a menu is a shortcut with an icon and a short name.
            RailButton(
                icon = rail.icons.getValue(key),
                label = text.get("shortcuts", "${key}_short"),
                description = text.get("shortcuts", key),
                across = across,
                onClick = {
                    navigator.closeMenu()
                    runner.runAndSay(key)
                },
            )
        }
    }
}

/** A button for each screen: Home, Today, Tasks, Diary and Boards. */
@Composable
fun RailScreenButtons(selected: RailScreen?, onSelect: (RailScreen) -> Unit, across: Boolean) {
    val text = LocalLauncher.current.settings.text
    for (screen in RailScreen.entries) {
        RailButton(
            icon = screen.icon,
            label = text.get("mux", screen.textKey),
            selected = selected == screen,
            across = across,
            onClick = { onSelect(screen) },
        )
    }
}

/**
 * Back and Next, which turn the page of the screen's main list, the count between them (see
 * RailPaging), and the New button. New opens what config.yaml rail.new_button names (the New
 * menu: a task, an Inbox line, a notebook, an event); left empty, it opens the New notebook
 * screen, or makes a Quick notebook when the name builder is off.
 */
@Composable
fun RailNavButtons(across: Boolean, openMenu: RailMenuOpener) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val rail = env.settings.launcher.rail
    val paging = LocalRailPaging.current
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val runner = rememberShortcutRunner()
    val sizes = env.settings.grid.rail
    val listPage = paging.current
    val wrap = env.settings.launcher.paging.wrap
    RailButton(
        "back",
        text.get("rail", "back"),
        description = text.get("rail", "previous_page"),
        across = across,
        onClick = listPage?.let { { paging.turn(-1, wrap) } },
    )
    PageCount(text.get("rail", "page", mapOf("page" to "${listPage?.page ?: 1}", "pages" to "${listPage?.pages ?: 1}")), across)
    RailButton(
        "next",
        text.get("rail", "next"),
        description = text.get("rail", "next_page"),
        across = across,
        onClick = listPage?.let { { paging.turn(1, wrap) } },
    )
    // The accent button is 5 cells tall.
    RailButton(
        icon = "new",
        label = text.get("rail", if (rail.newButton.isEmpty()) "new_note_short" else "new_short"),
        description = text.get("rail", if (rail.newButton.isEmpty()) "new_note" else "new_long"),
        heightCells = sizes.newNote[1],
        background = env.colours.accent,
        foreground = env.colours.onAccent,
        across = across,
        onClick = {
            when {
                // The menu opens beside the button: on the rail its place is past the last top
                // button, and the panel is kept above the screen's last row (menuFirstRow).
                rail.newButton in rail.menus -> openMenu(rail.newButton, NEW_BUTTON_PLACE, 2 * sizes.button[1] + (if (across) sizes.button[0] else sizes.pageCount[1]))
                rail.newButton.isNotEmpty() -> runner.runAndSay(rail.newButton)
                env.settings.launcher.notebooks.nameBuilder -> navigator.open(ExtraScreen.NewNotebook("pen"))
                else -> context.startQuickNotebook(env.settings.taxonomy)
            }
        },
    )
}

/**
 * The words on the Light button, from what the tablet's light is set to, so a change made in
 * the Boox control centre shows too (owner, 22 Dec 2026). [items] are the menu's shortcut keys.
 * While the light is off it is the Off row's name. While it is on, the name of the preset its
 * brightness and warmth match (within eink.front_light.match_within), else its brightness as
 * a percentage (text.yaml rail.light_level). When the tablet does not say, the row last chosen,
 * else the menu's own [name].
 */
@Composable
private fun lightLabel(items: List<String>, name: String, lightOn: Boolean?, light: LightReading?, words: (String) -> String): String {
    val env = LocalLauncher.current
    val shortcuts = env.settings.launcher.shortcuts
    val frontLight = env.settings.launcher.eink.frontLight
    val offKey = items.firstOrNull { shortcuts[it]?.preset == "off" }
    val chosen = EinkChoices.light?.takeIf { it in items }
    if ((light?.on ?: lightOn) == false && offKey != null) return words(offKey)
    if (light != null && light.on) {
        val presets = frontLight.presets.mapValues { (_, p) -> p.brightness to p.warmth }
        val preset = matchingPreset(light.brightness, light.warmth, presets, frontLight.matchWithin)
        val key = items.firstOrNull { preset != null && shortcuts[it]?.preset == preset }
        return if (key != null) words(key) else env.settings.text.get("rail", "light_level", mapOf("brightness" to "${light.brightness}"))
    }
    return if (chosen != null && chosen != offKey) words(chosen) else name
}

// A place far down the rail, for the New button's menu: the panel then sits at the foot of the screen, beside the button.
private const val NEW_BUTTON_PLACE = 99

/** The screens the rail switches between, in rail order, with their icon and text.yaml key. */
enum class RailScreen(val icon: String, val textKey: String) {
    Home("home", "nav_home"),
    Today("today", "nav_today"),
    Tasks("tasks", "nav_tasks"),
    Diary("diary", "nav_diary"),
    Boards("dashboard", "nav_boards"),
}

@Composable
internal fun RailButton(
    icon: String,
    label: String,
    selected: Boolean = false,
    description: String = label,
    heightCells: Int = LocalLauncher.current.settings.grid.rail.button[1],
    background: Color = if (selected) LocalLauncher.current.colours.ink else LocalLauncher.current.colours.paper,
    foreground: Color = if (selected) LocalLauncher.current.colours.paper else LocalLauncher.current.colours.ink,
    // Across: the buttons stand side by side, each as wide as it is tall on the rail.
    across: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val env = LocalLauncher.current
    val iconPx = env.cellPx * 3 / 2
    val gap: Dp = 3.dp
    val length = with(LocalDensity.current) { (heightCells * env.cellPx).toDp() }
    Box(
        (if (across) Modifier.width(length).fillMaxHeight() else Modifier.fillMaxWidth().height(length))
            .background(background)
            .tap(onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(gap)) {
            ChromeIcon(icon, iconPx, env.settings.launcher.icons.tablerStroke, foreground)
            LText(label, role = "label", color = foreground)
        }
    }
}

// "1 / 1": the page of the list beside the rail. It is 2 cells tall, or a button's width across.
@Composable
private fun PageCount(label: String, across: Boolean) {
    val env = LocalLauncher.current
    val sizes = env.settings.grid.rail
    val length = with(LocalDensity.current) { ((if (across) sizes.button[0] else sizes.pageCount[1]) * env.cellPx).toDp() }
    Box(
        if (across) Modifier.width(length).fillMaxHeight() else Modifier.fillMaxWidth().height(length),
        contentAlignment = Alignment.Center,
    ) {
        LText(label, role = "label", sizeDp = 13.0)
    }
}
