package com.tifunction.xo.muxlauncher.ui.status

import android.app.NotificationManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * The Do not disturb filter, one of NotificationManager's INTERRUPTION_FILTER_ALL, _PRIORITY,
 * _ALARMS, _NONE or _UNKNOWN. Reading it needs no permission. Android announces a change.
 */
@Composable
fun rememberInterruptionFilter(): Int {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(NotificationManager::class.java) }
    val filter by rememberOnBroadcast(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED) { manager.currentInterruptionFilter }
    return filter
}

/** The ringer mode: AudioManager's RINGER_MODE_NORMAL, _VIBRATE or _SILENT. Android announces a change. */
@Composable
fun rememberRingerMode(): Int {
    val context = LocalContext.current
    val audio = remember { context.getSystemService(AudioManager::class.java) }
    val mode by rememberOnBroadcast(AudioManager.RINGER_MODE_CHANGED_ACTION) { audio.ringerMode }
    return mode
}

/**
 * The media volume as a percent of its maximum. Android has no public broadcast for it (the
 * one the system sends is hidden), so it is read once a minute, which also keeps the panel
 * from redrawing as the owner drags the volume.
 */
@Composable
fun rememberVolumePercent(): Int {
    val context = LocalContext.current
    val audio = remember { context.getSystemService(AudioManager::class.java) }
    return rememberOnMinute {
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (max > 0) audio.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / max else 0
    }
}

// The output types that are headphones: wired, Bluetooth audio and USB.
private val headphoneTypes = setOf(
    AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
    AudioDeviceInfo.TYPE_WIRED_HEADSET,
    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
    AudioDeviceInfo.TYPE_USB_HEADSET,
)

/** Whether headphones are plugged in or connected, kept current by an AudioDeviceCallback. */
@Composable
fun rememberHeadphones(): Boolean {
    val context = LocalContext.current
    val audio = remember { context.getSystemService(AudioManager::class.java) }
    fun read() = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type in headphoneTypes }
    val state = remember { mutableStateOf(read()) }

    DisposableEffect(audio) {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                state.value = read()
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                state.value = read()
            }
        }
        // A null handler runs the callback on the main thread.
        audio.registerAudioDeviceCallback(callback, null)
        onDispose { audio.unregisterAudioDeviceCallback(callback) }
    }
    return state.value
}
