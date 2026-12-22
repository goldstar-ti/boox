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
class LauncherColours private constructor(
    /** Text, icons, rules, and the black blocks: the framed header, a selected button, a widget's strip. */
    val ink: Color,
    /** The screen behind everything, and text and icons on a black block. */
    val paper: Color,
    /** The fill of New note on the rail, Write on Diary and Create on New notebook (look.accent). */
    val accent: Color,
    /** Text and icons on the accent: the ink or the paper, whichever stands out more against it. */
    val onAccent: Color,
    /** The slashes between the header's items, at header.divider_opacity. */
    val divider: Color,
    /** The light rule under the header's run, and the stroke under the search field (header.rule_colour). */
    val lightRule: Color,
    /** The title at the top of an open rail menu and the rule under it, on the ink (rail.menu_title_colour). */
    val menuTitle: Color,
    /** The lines of the cell grid overlay (grid.show_overlay). */
    val overlay: Color,
    /** The logo when it is drawn in one colour on paper (logo.colour ink in type.yaml). */
    val logoInk: Color,
    /** The logo in the identity's three colours (logo.colour full in type.yaml). */
    val logoFull: LogoColours,
) {
    /**
     * The same colours with ink and paper swapped, for a widget set on ink (a dashboard
     * widget's Tone option): everything it draws in ink comes out in paper and the other way
     * round, so one drawing serves both tones.
     */
    fun inverted(): LauncherColours = LauncherColours(
        ink = paper,
        paper = ink,
        accent = accent,
        onAccent = onAccent,
        divider = divider,
        lightRule = lightRule,
        menuTitle = menuTitle,
        overlay = overlay,
        logoInk = paper,
        logoFull = logoFull,
    )

    companion object {
        // Called as LauncherColours(settings), like a constructor; a companion function is used
        // so that inverted() can build a copy from colours already worked out.
        operator fun invoke(settings: Settings): LauncherColours {
            val palette = settings.palette
            val launcher = settings.launcher
            fun swatch(name: String): Color = parseColour(palette.hex(name))
            fun fixed(hex: String): Color = parseColour(palette.fixed(hex))
            return LauncherColours(
                ink = swatch(launcher.colours.ink),
                paper = swatch(launcher.colours.paper),
                accent = swatch(launcher.look.accent),
                onAccent = parseColour(palette.textOn(launcher.look.accent)),
                divider = swatch(launcher.header.dividerColour).copy(alpha = launcher.header.dividerOpacity.toFloat()),
                lightRule = swatch(launcher.header.ruleColour),
                menuTitle = swatch(launcher.rail.menuTitleColour),
                overlay = swatch(settings.grid.overlayColour),
                logoInk = swatch(settings.type.logo.ink),
                logoFull = settings.type.logo.full.let { full -> LogoColours(fixed(full.mu), fixed(full.arms), fixed(full.bar)) },
            )
        }
    }
}
