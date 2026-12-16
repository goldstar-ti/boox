package com.tifunction.xo.muxlauncher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.tifunction.xo.muxlauncher.eink.Onyx
import com.tifunction.xo.muxlauncher.eink.nextRefreshMode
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
import com.tifunction.xo.muxlauncher.ui.ruleBottom
import com.tifunction.xo.muxlauncher.ui.ruleStart
import com.tifunction.xo.muxlauncher.ui.screen.ExtraScreen
import com.tifunction.xo.muxlauncher.ui.screen.LocalNavigator
import com.tifunction.xo.muxlauncher.ui.screen.LocalRailPaging
import com.tifunction.xo.muxlauncher.ui.widgets.tap

/**
 * The rail: a column of square buttons, 3 cells wide, with the screen buttons at the top,
 * the screens in the middle, paging below them and the New note button at the bottom.
 * It stands on the right for a right-handed stylus (look.hand).
 * The screen buttons switch screens through [onSelect]. Back and Next turn the page of the
 * screen's main list, and the count between them is that list's (see RailPaging). New note
 * opens the New notebook screen, or makes a Quick notebook when the name builder is off.
 * Light, the refresh mode and Clean call the Onyx SDK (eink/Onyx.kt): Light turns the front
 * light on or off and is drawn selected while it is on, the refresh mode button steps this
 * app through the modes and names the one in use, and Clean does one full refresh.
 * Tune does nothing yet.
 */
@Composable
fun Rail(selected: RailScreen, onSelect: (RailScreen) -> Unit, modifier: Modifier = Modifier) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val eink = env.settings.launcher.eink
    val paging = LocalRailPaging.current
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    // The rule stands on the edge that faces the content: the left edge for a right-hand rail.
    val rightHanded = env.settings.launcher.look.hand == "right"

    Column(modifier.fillMaxSize().then(if (rightHanded) Modifier.ruleStart(env.rulePx, env.colours.ink) else Modifier)) {
        // What the tablet reports: this app's refresh mode and whether the front light is on.
        // Both are read when the launcher comes back to the front (another app or the Boox
        // control panel may have changed them) and again a moment after a tap here, since
        // the tablet takes a moment to apply a change. Onyx's demo waits 100 ms the same way.
        val wake = LocalWake.current
        var mode by remember { mutableStateOf<String?>(null) }
        var lightOn by remember { mutableStateOf(false) }
        var taps by remember { mutableIntStateOf(0) }
        LaunchedEffect(wake, taps) {
            if (taps > 0) delay(150)
            mode = Onyx.refreshMode()
            lightOn = Onyx.lightOn(context) == true
        }

        RailButton("tune", text.get("rail", "tune"))
        // config.yaml eink.front_light.show_in_rail: false leaves the button out.
        if (eink.frontLight.showInRail) {
            RailButton(
                "light",
                text.get("rail", "light"),
                selected = lightOn,
                description = text.get("rail", if (lightOn) "light_off" else "light_on"),
                onClick = {
                    Onyx.toggleLight(context)
                    // Show the change at once; the read after the tap puts it right if the tablet said no.
                    lightOn = !lightOn
                    taps += 1
                },
            )
        }
        // This button names the refresh mode in use. Until the tablet reports one, or when the
        // tablet reports a mode this launcher has no word for, it shows eink.home_refresh.
        val shown = mode?.takeIf { it in refreshModes } ?: eink.homeRefresh
        RailButton(
            "regal",
            text.get("refresh_modes", shown),
            description = text.get("rail", "refresh_mode", mapOf("mode" to text.get("refresh_modes", shown))),
            onClick = {
                val next = nextRefreshMode(mode)
                Onyx.setRefreshMode(next)
                mode = next
                taps += 1
            },
        )
        RailButton("clean", text.get("rail", "clean"), description = text.get("rail", "clean_long"), onClick = { Onyx.clean() })

        // The spare space between the groups, closed by a rule like every button.
        Box(Modifier.weight(1f).fillMaxWidth().ruleBottom(env.rulePx, env.colours.ink))

        for (screen in RailScreen.entries) {
            RailButton(
                icon = screen.icon,
                label = text.get("mux", screen.textKey),
                selected = selected == screen,
                onClick = { onSelect(screen) },
            )
        }
        val listPage = paging.current
        val wrap = env.settings.launcher.paging.wrap
        RailButton(
            "back",
            text.get("rail", "back"),
            description = text.get("rail", "previous_page"),
            onClick = listPage?.let { { paging.turn(-1, wrap) } },
        )
        PageCount(text.get("rail", "page", mapOf("page" to "${listPage?.page ?: 1}", "pages" to "${listPage?.pages ?: 1}")))
        RailButton(
            "next",
            text.get("rail", "next"),
            description = text.get("rail", "next_page"),
            onClick = listPage?.let { { paging.turn(1, wrap) } },
        )
        // The accent button is 5 cells tall and has no rule under it.
        RailButton(
            icon = "new",
            label = text.get("rail", "new_note_short"),
            description = text.get("rail", "new_note"),
            heightCells = env.settings.grid.rail.newNote[1],
            background = env.colours.accent,
            foreground = env.colours.onAccent,
            ruleUnder = false,
            onClick = {
                if (env.settings.launcher.notebooks.nameBuilder) {
                    navigator.open(ExtraScreen.NewNotebook("pen"))
                } else {
                    context.startQuickNotebook(env.settings.taxonomy)
                }
            },
        )
    }
}

/** The screens the rail switches between, in rail order, with their icon and text.yaml key. */
enum class RailScreen(val icon: String, val textKey: String) {
    Home("home", "nav_home"),
    Today("today", "nav_today"),
    Tasks("tasks", "nav_tasks"),
    Diary("diary", "nav_diary"),
}

@Composable
private fun RailButton(
    icon: String,
    label: String,
    selected: Boolean = false,
    description: String = label,
    heightCells: Int = LocalLauncher.current.settings.grid.rail.button[1],
    background: Color = if (selected) LocalLauncher.current.colours.ink else LocalLauncher.current.colours.paper,
    foreground: Color = if (selected) LocalLauncher.current.colours.paper else LocalLauncher.current.colours.ink,
    ruleUnder: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val env = LocalLauncher.current
    val iconPx = env.cellPx * 3 / 2
    val gap: Dp = 3.dp
    Box(
        Modifier
            .fillMaxWidth()
            .height(with(LocalDensity.current) { (heightCells * env.cellPx).toDp() })
            .background(background)
            .then(if (ruleUnder) Modifier.ruleBottom(env.rulePx, env.colours.ink) else Modifier)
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

// "1 / 1": the page of the list beside the rail. It is 2 cells tall.
@Composable
private fun PageCount(label: String) {
    val env = LocalLauncher.current
    Box(
        Modifier
            .fillMaxWidth()
            .height(with(LocalDensity.current) { (env.settings.grid.rail.pageCount[1] * env.cellPx).toDp() })
            .ruleBottom(env.rulePx, env.colours.ink)
            .padding(horizontal = 0.dp),
        contentAlignment = Alignment.Center,
    ) {
        LText(label, role = "label", sizeDp = 13.0)
    }
}
