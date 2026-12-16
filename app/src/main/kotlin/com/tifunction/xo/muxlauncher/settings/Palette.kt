package com.tifunction.xo.muxlauncher.settings

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * The colour system in config.yaml (launcher.colours): twelve greys and eight muted accents,
 * each a swatch with a name. Every colour the launcher draws is asked for here by its name,
 * and comes back as the "#RRGGBB" to draw.
 *
 * Black and white first. A swatch keeps its tint only when the panel may show colour: a grey
 * when tint_greys is true, an accent unless eink.colour is none. Otherwise it comes back as
 * the neutral grey of the same lightness (see [neutralGrey]), which the panel draws at its
 * full 300 ppi instead of through its colour layer at 150 ppi.
 *
 * It is plain Kotlin, with no Android or Compose types, so a unit test can check it. The UI
 * turns the result into a Compose Color in LauncherColours.
 */
class Palette(private val colours: ColoursConfig, einkColour: String) {

    // eink.colour none keeps the whole screen free of colour, accents included.
    private val colourShown = einkColour != "none"

    /** True when [name] is a swatch under greys or accents. */
    fun has(name: String): Boolean = name in colours.greys || name in colours.accents

    /** The "#RRGGBB" to draw for the swatch [name]. A name that is not a swatch is an error. */
    fun hex(name: String): String {
        val grey = colours.greys[name]
        if (grey != null) return if (colours.tintGreys && colourShown) grey else neutralGrey(grey)
        val accent = colours.accents[name]
        if (accent != null) return if (colourShown) accent else neutralGrey(accent)
        throw IllegalArgumentException("\"$name\" is not a swatch under launcher.colours in config.yaml")
    }

    /**
     * A colour that is not a swatch, such as the logo's identity colours: kept unless
     * eink.colour is none, which draws it as its neutral grey like everything else.
     */
    fun fixed(hex: String): String = if (colourShown) hex else neutralGrey(hex)

    /**
     * The colour for text on a block filled with the swatch [name]: the ink or the paper,
     * whichever stands out more against it. A dark accent gets paper and a light one, such as
     * sunlit_wash, gets ink, so any swatch can be the accent and its button stays readable.
     */
    fun textOn(name: String): String {
        val fill = hex(name)
        val ink = hex(colours.ink)
        val paper = hex(colours.paper)
        return if (contrast(fill, paper) >= contrast(fill, ink)) paper else ink
    }
}

/**
 * The neutral grey that looks as light as [hex]. How light a colour looks (CIE L*) depends
 * only on its relative luminance, so this is the grey with the same luminance.
 * "#EAEFF4" (paper_tint, L* 94) gives "#EEEEEE".
 */
fun neutralGrey(hex: String): String {
    val level = (toSrgb(luminance(hex)) * 255).roundToInt().coerceIn(0, 255)
    val two = level.toString(16).padStart(2, '0').uppercase()
    return "#$two$two$two"
}

/** CIE L*: how light a colour looks, from 0 for black to 100 for white. */
fun lightness(hex: String): Double {
    val y = luminance(hex)
    // Below this the curve is a straight line, as CIE defines it, so very dark colours stay exact.
    return if (y <= 216.0 / 24389) y * 24389.0 / 27 else 116 * y.pow(1.0 / 3) - 16
}

/** The contrast ratio between two colours, from 1 (the same) to 21 (black on white), as WCAG defines it. */
fun contrast(a: String, b: String): Double {
    val la = luminance(a)
    val lb = luminance(b)
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}

/** Relative luminance, from 0 for black to 1 for white: the share of light the colour gives off. */
fun luminance(hex: String): Double {
    val rgb = hex.removePrefix("#").toInt(16)
    val red = toLinear((rgb shr 16) and 0xFF)
    val green = toLinear((rgb shr 8) and 0xFF)
    val blue = toLinear(rgb and 0xFF)
    // The eye takes green as far brighter than red, and blue as the darkest.
    return 0.2126 * red + 0.7152 * green + 0.0722 * blue
}

// One channel of 0 to 255, as stored, to the light it stands for, 0 to 1. Stored values are
// gamma encoded: more of the 256 steps go to the dark end, where the eye tells more apart.
private fun toLinear(channel: Int): Double {
    val c = channel / 255.0
    return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
}

// Light of 0 to 1 back to a stored value of 0 to 1: the reverse of toLinear.
private fun toSrgb(light: Double): Double =
    if (light <= 0.0031308) light * 12.92 else 1.055 * light.pow(1 / 2.4) - 0.055
