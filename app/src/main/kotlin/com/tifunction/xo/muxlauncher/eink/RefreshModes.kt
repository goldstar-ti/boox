package com.tifunction.xo.muxlauncher.eink

// The refresh modes an app can ask for itself, in the order the rail's button steps through
// them. The names are the Onyx SDK's UpdateOption values in lower case, and text.yaml's
// refresh_modes section holds the word shown for each. Pure, so the unit tests can check it.

val refreshModes = listOf("normal", "fast_quality", "regal", "fast", "fast_x")

/** The mode after [current], going round to the first after the last. An unknown or missing mode gives the first. */
fun nextRefreshMode(current: String?): String {
    val index = refreshModes.indexOf(current)
    return refreshModes[(index + 1) % refreshModes.size]
}

/**
 * The step of a light for [percent] of its range, where [max] is the highest step the tablet
 * allows. Out-of-range percentages are pulled in, so a slip in config.yaml cannot ask for a
 * step the light does not have.
 */
fun lightIndex(percent: Int, max: Int): Int = (percent.coerceIn(0, 100) * max + 50) / 100

/** The share of its range, 0 to 100, that a light at step [index] of [max] gives. The reverse of [lightIndex]. */
fun lightPercent(index: Int, max: Int): Int = if (max <= 0) 0 else ((index.coerceIn(0, max) * 100 + max / 2) / max)

/**
 * The name of the preset in [presets] that [brightness] and [warmth] (each 0 to 100) stand for,
 * each within [within] of it, or null when none is that close. A null [warmth] (a light with no
 * warmth) matches on the brightness alone.
 */
fun matchingPreset(brightness: Int, warmth: Int?, presets: Map<String, Pair<Int, Int>>, within: Int): String? =
    presets.entries.firstOrNull { (_, preset) ->
        kotlin.math.abs(preset.first - brightness) <= within && (warmth == null || kotlin.math.abs(preset.second - warmth) <= within)
    }?.key
