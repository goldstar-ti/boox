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
