package com.tifunction.xo.muxlauncher.shortcuts

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Process
import android.provider.CalendarContract
import android.provider.Settings
import android.util.Log
import com.tifunction.xo.muxlauncher.eink.EinkChoices
import com.tifunction.xo.muxlauncher.eink.Onyx
import com.tifunction.xo.muxlauncher.settings.LightPreset
import com.tifunction.xo.muxlauncher.settings.Shortcut

/**
 * Runs the shortcuts of config.yaml: opening an app, one of its screens or a link, sending
 * an action to another app, flipping a setting, and the launcher's own light, refresh and
 * screen shortcuts. All the Android calls for shortcuts are in this one file.
 *
 * Another app can change or go away, so every run is wrapped: a failure is logged and
 * [run] returns false, and the rail says the shortcut could not be opened.
 */
class ShortcutRunner(
    private val context: Context,
    private val shortcuts: Map<String, Shortcut>,
    private val presets: Map<String, LightPreset>,
    // Opens a launcher screen by its name in config.yaml (see shortcutScreens in RailCheck.kt).
    private val openScreen: (String) -> Unit,
) {
    /** Runs the shortcut called [key]. False when it could not be run. A light or refresh shortcut that ran is remembered in EinkChoices, for the rail's buttons. */
    fun run(key: String, shortcut: Shortcut): Boolean = run(shortcut).also { ran ->
        if (ran && shortcut.open == "light") EinkChoices.light = key
        if (ran && shortcut.open == "refresh") EinkChoices.refresh = shortcut.mode
    }

    /** Runs [shortcut]. False when it could not be run. */
    fun run(shortcut: Shortcut): Boolean = try {
        when (shortcut.open) {
            "app" -> openApp(shortcut)
            "link" -> start(Intent(Intent.ACTION_VIEW, Uri.parse(shortcut.link)).setPackage(shortcut.`package`))
            "app_shortcut" -> appShortcut(shortcut)
            "settings" -> start(Intent(shortcut.action))
            "broadcast" -> send(shortcut, shortcut.action)
            "switch" -> send(shortcut, if (isOn(shortcut) == true) shortcut.offAction else shortcut.onAction)
            "global_setting" -> globalSetting(shortcut)
            "light" -> light(shortcut.preset)
            "refresh" -> Onyx.setRefreshMode(shortcut.mode)
            "screen" -> openScreen(shortcut.screen)
            // The calendar app's own new event screen. Android's documented way to add an
            // event without the permission to write the calendar: the owner saves it there.
            "calendar_event" -> start(Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI))
            // The app Android has as the default of a kind, such as the browser: the documented
            // selector intent, so no package is named and the owner's own choice opens.
            "app_category" -> start(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, shortcut.category))
            else -> error("No shortcut kind called ${shortcut.open}")
        }
        true
    } catch (e: Exception) {
        // ActivityNotFoundException (the app or screen is gone), SecurityException (the
        // screen is not open to other apps) and the like.
        Log.w(TAG, "Shortcut ${shortcut.open} did not run", e)
        false
    }

    /**
     * Whether what [shortcut] controls is on now: a switch or global setting, the light for
     * the Off preset, the refresh mode in use. Null for a shortcut that has no on or off.
     */
    fun isOn(shortcut: Shortcut): Boolean? = try {
        when (shortcut.open) {
            // Reading a global setting needs no permission; only writing one does.
            "switch", "global_setting" -> Settings.Global.getInt(context.contentResolver, shortcut.setting, 0) == 1
            "light" -> if (shortcut.preset == "off") Onyx.lightOn(context) == false else null
            "refresh" -> Onyx.refreshMode() == shortcut.mode
            else -> null
        }
    } catch (e: Exception) {
        null
    }

    private fun openApp(shortcut: Shortcut) {
        val intent = if (shortcut.activity.isNotEmpty()) {
            Intent(Intent.ACTION_MAIN).setComponent(ComponentName(shortcut.`package`, shortcut.activity))
        } else {
            // The screen the app's own icon opens.
            context.packageManager.getLaunchIntentForPackage(shortcut.`package`) ?: error("${shortcut.`package`} has no screen to open")
        }
        start(intent)
    }

    // An app's own shortcuts are open only to the Home app. Until this launcher holds that
    // role Android refuses, and the app itself is opened in its place.
    private fun appShortcut(shortcut: Shortcut) {
        val apps = context.getSystemService(LauncherApps::class.java)
        try {
            apps.startShortcut(shortcut.`package`, shortcut.id, null, null, Process.myUserHandle())
        } catch (e: Exception) {
            Log.w(TAG, "App shortcut ${shortcut.id} refused, opening the app", e)
            openApp(shortcut)
        }
    }

    // Android delivers an action to a receiver declared in another app's manifest only when
    // the receiver is named, so the component is set.
    private fun send(shortcut: Shortcut, action: String) {
        context.sendBroadcast(Intent(action).setComponent(ComponentName(shortcut.`package`, shortcut.receiver)))
    }

    // Writing a global setting needs WRITE_SECURE_SETTINGS, which only adb can grant
    // (make grant-secure-settings). Without it Android throws, and the fallback runs.
    private fun globalSetting(shortcut: Shortcut) {
        val next = if (isOn(shortcut) == true) 0 else 1
        try {
            Settings.Global.putInt(context.contentResolver, shortcut.setting, next)
        } catch (e: SecurityException) {
            val fallback = shortcuts[shortcut.fallback] ?: throw e
            if (!run(fallback)) throw e
        }
    }

    private fun light(preset: String) {
        when (preset) {
            "off" -> Onyx.lightsOff(context)
            "custom" -> Onyx.lightsOn(context)
            else -> presets.getValue(preset).let { Onyx.setLight(context, it.brightness, it.warmth) }
        }
    }

    // NEW_TASK because the launcher's context starts the other app in a task of its own.
    private fun start(intent: Intent) {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private companion object {
        const val TAG = "Shortcuts"
    }
}
