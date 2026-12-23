package com.tifunction.xo.muxlauncher.pattern

import com.tifunction.xo.muxlauncher.dashboard.PatternChoice
import com.tifunction.xo.muxlauncher.settings.PatternsConfig
import com.tifunction.xo.muxlauncher.settings.Settings

/**
 * A pattern ready to draw: its [kind], its colour as "#RRGGBB" (already turned grey where the
 * colour system says so), its [strength] from 0 to 1, the device pixels from one sign or line to
 * the next, the direction of the lines kind, and the widths of its lines and dots.
 *
 * A data class, so two looks that draw the same picture are equal and the drawing code can keep
 * one picture for both.
 */
data class PatternLook(
    val kind: String,
    val colour: String,
    val strength: Float,
    val pitchPx: Float,
    val angle: String,
    val linePx: Float,
    val dotPx: Float,
) {
    fun tile(): PatternTile = patternTile(kind, pitchPx, linePx, dotPx, angle)
}

/**
 * The swatch [choice] is drawn in: the owner's, or the default from config.yaml when the owner
 * has not picked one or picked a name that is no longer a swatch. [onInk] is a pattern on a
 * widget's black strip, which has a lighter default, since a dark pattern would not show there.
 */
fun patternSwatch(choice: PatternChoice, config: PatternsConfig, settings: Settings, onInk: Boolean): String =
    choice.colour.takeIf { settings.palette.has(it) } ?: if (onInk) config.colourOnInk else config.colour

/** The strength [choice] is drawn at: [underText] keeps a pattern behind words at text_cap or lighter. */
fun patternStrength(choice: PatternChoice, config: PatternsConfig, underText: Boolean): Double {
    val strength = (choice.strength ?: config.strength).coerceIn(0.0, 1.0)
    return if (underText) minOf(strength, config.textCap) else strength
}

/** Cells from one sign or line to the next in [choice]. A value from a hand-edited file that is not above 0 takes the default. */
fun patternScale(choice: PatternChoice, config: PatternsConfig): Double = choice.scale?.takeIf { it > 0 } ?: config.scale

/**
 * The look of [choice], or null when it draws nothing: no kind, or a kind this launcher does not
 * offer (from a newer launcher's file, or taken out of config.yaml).
 */
fun patternLook(choice: PatternChoice, settings: Settings, cellPx: Int, underText: Boolean, onInk: Boolean): PatternLook? {
    val config = settings.launcher.patterns
    if (choice.kind !in config.kinds) return null
    return PatternLook(
        kind = choice.kind,
        colour = settings.palette.hex(patternSwatch(choice, config, settings, onInk)),
        strength = patternStrength(choice, config, underText).toFloat(),
        pitchPx = (patternScale(choice, config) * cellPx).toFloat(),
        angle = choice.angle.takeIf { it in config.angles } ?: config.angle,
        linePx = config.linePx.toFloat(),
        dotPx = config.dotPx.toFloat(),
    )
}
