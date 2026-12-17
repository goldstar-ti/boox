package com.tifunction.xo.muxlauncher.ui

import androidx.compose.ui.graphics.Color
import com.tifunction.xo.muxlauncher.settings.Settings
import com.tifunction.xo.muxlauncher.ui.logo.LogoColours

/**
 * Every colour the launcher draws, read once from the settings. Each is a swatch named in
 * config.yaml (launcher.colours), which the Palette turns into the colour the panel gets: a
 * neutral grey unless the settings let the swatch keep its tint. The one exception is the
 * logo's three identity colours in type.yaml, which are not swatches but still go grey when
 * eink.colour is none. Components take their colours from here (LocalLauncher.current.colours),
 * never from Color.Black or a hex value of their own.
 */
class LauncherColours(settings: Settings) {
    private val palette = settings.palette
    private val launcher = settings.launcher

    /** Text, icons, rules, and the black blocks: the framed header, a selected button, a widget's strip. */
    val ink = swatch(launcher.colours.ink)

    /** The screen behind everything, and text and icons on a black block. */
    val paper = swatch(launcher.colours.paper)

    /** The fill of New note on the rail, Write on Diary and Create on New notebook (look.accent). */
    val accent = swatch(launcher.look.accent)

    /** Text and icons on the accent: the ink or the paper, whichever stands out more against it. */
    val onAccent = parseColour(palette.textOn(launcher.look.accent))

    /** The slashes between the header's items, at header.divider_opacity. */
    val divider = swatch(launcher.header.dividerColour).copy(alpha = launcher.header.dividerOpacity.toFloat())

    /** The light rule under the header's run, and the stroke under the search field (header.rule_colour). */
    val lightRule = swatch(launcher.header.ruleColour)

    /** The title at the top of an open rail menu and the rule under it, on the ink (rail.menu_title_colour). */
    val menuTitle = swatch(launcher.rail.menuTitleColour)

    /** The lines of the cell grid overlay (grid.show_overlay). */
    val overlay = swatch(settings.grid.overlayColour)

    /** The logo when it is drawn in one colour on paper (logo.colour ink in type.yaml). */
    val logoInk = swatch(settings.type.logo.ink)

    /** The logo in the identity's three colours (logo.colour full in type.yaml). */
    val logoFull = settings.type.logo.full.let { full ->
        LogoColours(fixed(full.mu), fixed(full.arms), fixed(full.bar))
    }

    private fun swatch(name: String): Color = parseColour(palette.hex(name))

    private fun fixed(hex: String): Color = parseColour(palette.fixed(hex))
}
