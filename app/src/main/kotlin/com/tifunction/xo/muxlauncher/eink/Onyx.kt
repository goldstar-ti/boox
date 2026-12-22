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
 * FrontLightFactory with its light models for the front light. Setting a brightness is not in
 * the demo; those calls were read from the SDK's own classes.
 *
 * The SDK works by reflection on Boox's own additions to Android, so on another device, or
 * after a firmware change, a call can fail in ways the compiler cannot see. Every call here
 * is wrapped: a failure is logged and the button does nothing, and the launcher stays up.
 */
/** The front light as [Onyx.light] reads it: on or off, and its brightness and warmth from 0 to 100. */
data class LightReading(val on: Boolean, val brightness: Int, val warmth: Int?)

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
        safely(Unit) {
            val device = Device.currentDevice()
            val before = device.appScopeRefreshMode
            device.setAppScopeRefreshMode(UpdateOption.valueOf(name.uppercase()))
            Log.i(TAG, "Refresh mode asked $name on ${device.javaClass.simpleName}: was $before, now ${device.appScopeRefreshMode}")
        }
    }

    /** True when any front light is on, false when all are off, null when the tablet has none or does not say. */
    fun lightOn(context: Context): Boolean? = safely(null) {
        val lights = lights(context)
        if (lights.isEmpty()) null else lights.any { it.isLightOn }
    }

    /**
     * The front light as the tablet has it now: whether it is on, its brightness and, for a
     * light with a colour temperature or a warm and a cold part, its warmth, each 0 to 100.
     * Null when the tablet has no light or does not say. The steps are read with the SDK's
     * getIndex and getMaxIndex (BaseBrightnessProvider), the same steps setLight writes.
     */
    fun light(context: Context): LightReading? = safely(null) {
        fun percent(type: Int): Int? {
            val part = BrightnessController.getBrightnessProvider(context, type) ?: return null
            val index = part.index ?: return null
            return lightPercent(index, part.maxIndex)
        }
        val on = lightOn(context) ?: return@safely null
        when (BrightnessController.getBrightnessType(context)) {
            BrightnessType.CTM -> percent(BaseDevice.LIGHT_TYPE_CTM_BRIGHTNESS)?.let {
                LightReading(on, it, percent(BaseDevice.LIGHT_TYPE_CTM_TEMPERATURE))
            }
            BrightnessType.WARM_AND_COLD -> {
                val warm = percent(BaseDevice.LIGHT_TYPE_CTM_WARM) ?: return@safely null
                val cold = percent(BaseDevice.LIGHT_TYPE_CTM_COLD) ?: return@safely null
                val total = (warm + cold).coerceAtMost(100)
                LightReading(on, total, if (warm + cold == 0) null else warm * 100 / (warm + cold))
            }
            BrightnessType.FL -> percent(BaseDevice.LIGHT_TYPE_FL)?.let { LightReading(on, it, null) }
            else -> null
        }
    }

    /**
     * Sets the front light to [brightness] and [warmth], each from 0 to 100, and turns it on.
     * How that maps to the tablet's lights depends on the kind it has: one with a brightness
     * and a colour temperature takes the two as they are; one with a warm and a cold light
     * shares the brightness between them by the warmth; one with a single light takes the
     * brightness alone. The SDK's setIndex takes a step from 0 to getMaxIndex, read from its
     * classes (BaseBrightnessProvider and the CTM providers).
     */
    fun setLight(context: Context, brightness: Int, warmth: Int) {
        safely(Unit) {
            when (BrightnessController.getBrightnessType(context)) {
                BrightnessType.CTM -> {
                    setPart(context, BaseDevice.LIGHT_TYPE_CTM_TEMPERATURE, warmth)
                    setPart(context, BaseDevice.LIGHT_TYPE_CTM_BRIGHTNESS, brightness)
                }
                BrightnessType.WARM_AND_COLD -> {
                    setPart(context, BaseDevice.LIGHT_TYPE_CTM_WARM, brightness * warmth / 100)
                    setPart(context, BaseDevice.LIGHT_TYPE_CTM_COLD, brightness * (100 - warmth) / 100)
                }
                BrightnessType.FL -> setPart(context, BaseDevice.LIGHT_TYPE_FL, brightness)
                else -> Unit
            }
            // Setting a value may leave the light off on some firmware, so open what is still dark.
            val lights = lights(context)
            if (lights.none { it.isLightOn }) lights.forEach { it.open() }
        }
    }

    /** Turns the front light on at the values the tablet last had. Does nothing if it is on. */
    fun lightsOn(context: Context) {
        safely(Unit) {
            val lights = lights(context)
            if (lights.none { it.isLightOn }) lights.forEach { it.open() }
        }
    }

    /** Turns every part of the front light off. */
    fun lightsOff(context: Context) {
        safely(Unit) { lights(context).filter { it.isLightOn }.forEach { it.close() } }
    }

    private fun setPart(context: Context, type: Int, percent: Int) {
        val part = BrightnessController.getBrightnessProvider(context, type) ?: return
        part.setIndex(lightIndex(percent, part.maxIndex))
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
