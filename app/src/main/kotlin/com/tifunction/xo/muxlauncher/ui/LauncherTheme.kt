package com.tifunction.xo.muxlauncher.ui

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.settings.Settings
import com.tifunction.xo.muxlauncher.ui.type.LauncherType

/**
 * What every screen needs to draw: the settings, the text styles, the colours, and the sizes in device pixels.
 * It is passed down with a CompositionLocal, so a component does not need these as parameters.
 */
class LauncherEnv(
    val settings: Settings,
    val type: LauncherType,
    // Device pixels in one grid cell.
    val cellPx: Int,
    // The five kinds of line, from config.yaml launcher.rules.
    val rules: LauncherRules,
    // Every colour the launcher draws, each a swatch from config.yaml.
    val colours: LauncherColours,
) {
    // Device pixels in the frame's rule, for a component that keeps its content clear of its own frame.
    val rulePx: Int get() = rules.frame.widthPx

    /** The same, with ink and paper swapped: for a widget drawn on ink (see LauncherColours.inverted). */
    fun inverted(): LauncherEnv = LauncherEnv(settings, type, cellPx, rules, colours.inverted())
}

val LocalLauncher = staticCompositionLocalOf<LauncherEnv> {
    error("LauncherTheme is missing above this component")
}

@Composable
fun LauncherTheme(settings: Settings, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val env = remember(settings, density) {
        LauncherEnv(
            settings = settings,
            type = LauncherType(
                config = settings.type,
                assets = context.assets,
                density = density,
                extraTextScale = settings.launcher.size.textScale,
            ),
            cellPx = settings.grid.cellPx,
            rules = LauncherRules(settings.launcher.rules, settings.grid.cellPx),
            colours = LauncherColours(settings),
        )
    }
    // config.yaml pen.hold_ms: how long a press must last to count as press and hold.
    val base = LocalViewConfiguration.current
    val holdMs = settings.launcher.pen.holdMs.toLong()
    val viewConfiguration = remember(base, holdMs) {
        object : ViewConfiguration by base {
            override val longPressTimeoutMillis: Long = holdMs
        }
    }
    CompositionLocalProvider(LocalLauncher provides env, LocalViewConfiguration provides viewConfiguration, content = content)
}

// "#RRGGBB" to a Color. The colours to draw come from LauncherColours, which uses this.
fun parseColour(hex: String): Color {
    val rgb = hex.removePrefix("#").toLong(16)
    return Color((0xFF000000L or rgb))
}

/**
 * One line of text in one of the ten roles. Capitals come from the role. [sizeDp], [weight],
 * [trackingEm] and [lineHeight] change the role's values for this use only, as the design
 * does for the bold date, the page count and the header clock. The text is in the ink
 * unless [color] says otherwise.
 */
@Composable
fun LText(
    text: String,
    role: String,
    modifier: Modifier = Modifier,
    color: Color = LocalLauncher.current.colours.ink,
    sizeDp: Double? = null,
    weight: Double? = null,
    trackingEm: Double? = null,
    lineHeight: Double? = null,
    // A line through the words, for a task that is done.
    struck: Boolean = false,
    // Lines it may take, wrapping at spaces; past the last the words end in an ellipsis.
    maxLines: Int = 1,
) {
    val env = LocalLauncher.current
    BasicText(
        text = if (env.type.caps(role)) inCapitals(text) else text,
        modifier = modifier,
        style = env.type.style(role, sizeDp, weight, trackingEm, lineHeight).copy(
            color = color,
            textDecoration = if (struck) TextDecoration.LineThrough else null,
        ),
        maxLines = maxLines,
        softWrap = maxLines > 1,
        overflow = TextOverflow.Ellipsis,
    )
}
