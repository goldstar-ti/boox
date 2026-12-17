package com.tifunction.xo.muxlauncher.apps

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The apps pinned by pressing and holding them (config.yaml pen.hold_action: pin_menu). They
 * come after the packages config.yaml lists under apps.pinned, which stay pinned whatever is
 * held. Kept in the launcher's preferences, in the order they were pinned.
 *
 * One object for the whole app, holding Compose state, so every list that shows pins
 * redraws when one changes.
 */
object AppPins {
    private const val PREFS = "app_pins"
    private const val KEY = "held"

    private var held by mutableStateOf<List<String>?>(null)

    /** The packages pinned by hand, read from the preferences the first time. */
    fun held(context: Context): List<String> =
        held ?: context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null)?.split(" ")?.filter { it.isNotEmpty() }.orEmpty()
            .also { held = it }

    /** Pins [packageName], or unpins it when it is already pinned by hand. */
    fun toggle(context: Context, packageName: String) {
        val now = held(context)
        val next = if (packageName in now) now - packageName else now + packageName
        held = next
        // Package names hold no spaces, so a space separates them.
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, next.joinToString(" ")).apply()
    }
}

/** Every pinned package, in order: config.yaml's list, then those pinned by hand. Pure, for the tests. */
fun allPinned(fromConfig: List<String>, held: List<String>): List<String> = (fromConfig + held).distinct()
