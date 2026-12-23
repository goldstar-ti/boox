package com.tifunction.xo.muxlauncher.ui.status

import android.app.ActivityManager
import android.app.AlarmManager
import android.content.Context
import android.database.ContentObserver
import android.hardware.input.InputManager
import android.location.LocationManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.InputDevice
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.tifunction.xo.muxlauncher.eink.LightReading
import com.tifunction.xo.muxlauncher.eink.Onyx
import com.tifunction.xo.muxlauncher.status.NotificationCounter
import com.tifunction.xo.muxlauncher.status.NotificationSummary
import com.tifunction.xo.muxlauncher.ui.screen.LocalWake

// The readers for the device indicators. Each follows the rule in Sampling.kt: a value Android
// announces is read when announced, and a value that drifts is read once a minute.

/** Free and total memory in bytes. Read once a minute: the free figure moves all the time. */
data class MemoryReading(val availBytes: Long, val totalBytes: Long)

@Composable
fun rememberMemory(): MemoryReading {
    val context = LocalContext.current
    return rememberOnMinute {
        val info = ActivityManager.MemoryInfo()
        context.getSystemService(ActivityManager::class.java).getMemoryInfo(info)
        MemoryReading(info.availMem, info.totalMem)
    }
}

/** Minutes since the tablet started, counting the time asleep (elapsedRealtime does). Read once a minute. */
@Composable
fun rememberUptimeMinutes(): Long = rememberOnMinute { SystemClock.elapsedRealtime() / 60_000L }

/** Whether the Location switch is on, announced by LocationManager.MODE_CHANGED_ACTION. */
@Composable
fun rememberLocationOn(): Boolean {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(LocationManager::class.java) }
    val on by rememberOnBroadcast(LocationManager.MODE_CHANGED_ACTION) { manager.isLocationEnabled }
    return on
}

/**
 * The names of the attached keyboards: input devices that are not virtual and have a full
 * letter keyboard (KEYBOARD_TYPE_ALPHABETIC), kept current by an InputDeviceListener.
 */
@Composable
fun rememberKeyboards(): List<String> {
    val context = LocalContext.current
    val input = remember { context.getSystemService(InputManager::class.java) }
    fun read() = input.inputDeviceIds.toList()
        .mapNotNull { InputDevice.getDevice(it) }
        .filter { !it.isVirtual && it.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC }
        .map { it.name }
    val state = remember { mutableStateOf(read()) }

    DisposableEffect(input) {
        val listener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) { state.value = read() }
            override fun onInputDeviceRemoved(deviceId: Int) { state.value = read() }
            override fun onInputDeviceChanged(deviceId: Int) { state.value = read() }
        }
        input.registerInputDeviceListener(listener, null)
        onDispose { input.unregisterInputDeviceListener(listener) }
    }
    return state.value
}

/** USB debugging on or off. There is no broadcast for it, so it is read once a minute. */
@Composable
fun rememberUsbDebugging(): Boolean {
    val context = LocalContext.current
    return rememberOnMinute { Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1 }
}

/**
 * Wireless debugging on or off, read once a minute. [setting] is the global setting's name,
 * which is not a public constant: it is the one config.yaml's wireless_debugging shortcut
 * writes ("adb_wifi_enabled"), so the indicator and the switch always agree.
 */
@Composable
fun rememberWirelessDebugging(setting: String): Boolean {
    val context = LocalContext.current
    return rememberOnMinute { setting.isNotEmpty() && Settings.Global.getInt(context.contentResolver, setting, 0) == 1 }
}

/** A system setting, read again when Android says it changed (a ContentObserver on its address). */
@Composable
private fun <T> rememberSystemSetting(uri: Uri, read: () -> T): State<T> {
    val context = LocalContext.current
    val latestRead = rememberUpdatedState(read)
    val state = remember { mutableStateOf(read()) }
    DisposableEffect(context, uri) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                state.value = latestRead.value()
            }
        }
        context.contentResolver.registerContentObserver(uri, false, observer)
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    return state
}

/** True when auto-rotate is off: Settings.System.ACCELEROMETER_ROTATION is 0. */
@Composable
fun rememberRotationLocked(): Boolean {
    val context = LocalContext.current
    val locked by rememberSystemSetting(Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION)) {
        Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 0
    }
    return locked
}

/** The screen timeout in milliseconds (Settings.System.SCREEN_OFF_TIMEOUT). */
@Composable
fun rememberScreenTimeoutMs(): Int {
    val context = LocalContext.current
    val ms by rememberSystemSetting(Settings.System.getUriFor(Settings.System.SCREEN_OFF_TIMEOUT)) {
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 0)
    }
    return ms
}

/** When the next alarm rings, in milliseconds since 1970, or null with none set. Android announces a change. */
@Composable
fun rememberNextAlarm(): Long? {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(AlarmManager::class.java) }
    val at by rememberOnBroadcast(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED) { manager.nextAlarmClock?.triggerTime }
    return at
}

/**
 * The front light as the Onyx SDK reports it, read when the launcher comes back to the front
 * and each minute: the rail's Light button reads it the same way, and the SDK has no callback.
 */
@Composable
fun rememberLight(): LightReading? {
    val context = LocalContext.current
    val wake = LocalWake.current
    val minute = rememberMinute()
    val state = remember { mutableStateOf<LightReading?>(null) }
    LaunchedEffect(wake, minute) { state.value = Onyx.light(context) }
    return state.value
}

/** This app's refresh mode as a name from refresh_modes, read when the launcher wakes and each minute. */
@Composable
fun rememberRefreshMode(): String? {
    val wake = LocalWake.current
    val minute = rememberMinute()
    val state = remember { mutableStateOf<String?>(null) }
    LaunchedEffect(wake, minute) { state.value = Onyx.refreshMode() }
    return state.value
}

/**
 * How many notifications wait and from which apps, from the notification listener
 * (status/NotificationCounter.kt). Notifications arrive at any moment, so the figure is taken
 * from the listener once a minute and the panel redraws no more often than that.
 */
@Composable
fun rememberNotifications(): NotificationSummary = rememberOnMinute { NotificationCounter.summary.value }
