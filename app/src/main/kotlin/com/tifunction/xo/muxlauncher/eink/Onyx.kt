package com.tifunction.xo.muxlauncher.eink

import android.content.Context
import android.util.Log
import com.onyx.android.sdk.api.device.brightness.BaseBrightnessProvider
import com.onyx.android.sdk.api.device.brightness.BrightnessController
import com.onyx.android.sdk.api.device.brightness.BrightnessType
import com.onyx.android.sdk.api.device.epd.EpdController
import com.onyx.android.sdk.api.device.epd.UpdateMode
import com.onyx.android.sdk.api.device.epd.UpdateOption
import com.onyx.android.sdk.device.BaseDevice
import com.onyx.android.sdk.device.Device

/**
 * The calls into the Onyx SDK (onyxsdk-device), kept in one file so the rest of the app
 * never imports the SDK. Each call copies Onyx's demo app (github.com/onyx-intl/OnyxAndroidDemo):
 * EpdDemoActivity for the full refresh, RefreshModeDemoActivity for the refresh mode and
 * FrontLightFactory with its light models for the front light.
 *
 * The SDK works by reflection on Boox's own additions to Android, so on another device, or
 * after a firmware change, a call can fail in ways the compiler cannot see. Every call here
 * is wrapped: a failure is logged and the button does nothing, and the launcher stays up.
 */
object Onyx {
    private const val TAG = "Onyx"

    /** One full refresh of the whole screen (the GC update mode), which clears ghosting. */
    fun clean() {
        safely(Unit) { EpdController.repaintEveryThing(UpdateMode.GC) }
    }

    /** This app's refresh mode as a name from [refreshModes], or null if the tablet does not say. */
    fun refreshMode(): String? = safely(null) {
        Device.currentDevice().appScopeRefreshMode?.name?.lowercase()
    }

    /** Sets this app's refresh mode to [name], one of [refreshModes]. Other apps keep theirs. */
    fun setRefreshMode(name: String) {
        safely(Unit) { Device.currentDevice().setAppScopeRefreshMode(UpdateOption.valueOf(name.uppercase())) }
    }

    /** True when any front light is on, false when all are off, null when the tablet has none or does not say. */
    fun lightOn(context: Context): Boolean? = safely(null) {
        val lights = lights(context)
        if (lights.isEmpty()) null else lights.any { it.isLightOn }
    }

    /**
     * Turns the front light off if any part of it is on, and on if not. A tablet with a warm
     * and a cold light has two parts; both go together. Each part comes back at the
     * brightness it had, which the tablet remembers.
     */
    fun toggleLight(context: Context) {
        safely(Unit) {
            val lights = lights(context)
            val lit = lights.filter { it.isLightOn }
            // toggle() is the call the demo uses. Toggle the lit parts to turn all off, or every part to turn all on.
            (if (lit.isNotEmpty()) lit else lights).forEach { it.toggle() }
        }
    }

    // The parts of the front light this tablet has, by the kind of light the SDK reports.
    private fun lights(context: Context): List<BaseBrightnessProvider> {
        val types = when (BrightnessController.getBrightnessType(context)) {
            BrightnessType.FL -> listOf(BaseDevice.LIGHT_TYPE_FL)
            BrightnessType.WARM_AND_COLD -> listOf(BaseDevice.LIGHT_TYPE_CTM_WARM, BaseDevice.LIGHT_TYPE_CTM_COLD)
            BrightnessType.CTM -> listOf(BaseDevice.LIGHT_TYPE_CTM_BRIGHTNESS)
            else -> emptyList()
        }
        return types.mapNotNull { BrightnessController.getBrightnessProvider(context, it) }
    }

    // Runs [call] and gives [fallback] if it fails. LinkageError covers a class or method the
    // tablet's Android does not have, which is an Error, not an Exception, so it is named too.
    private inline fun <T> safely(fallback: T, call: () -> T): T = try {
        call()
    } catch (e: Exception) {
        Log.w(TAG, "Onyx SDK call failed", e)
        fallback
    } catch (e: LinkageError) {
        Log.w(TAG, "Onyx SDK call failed", e)
        fallback
    }
}
