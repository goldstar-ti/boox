package com.tifunction.xo.muxlauncher.ui.status

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Everything the battery indicators show, read together. [plugged] is BatteryManager's
 * BATTERY_PLUGGED_AC, _USB, _WIRELESS or _DOCK, or 0 on the battery. Null where the tablet does
 * not report a figure. [temperatureTenths] is in tenths of a degree Celsius and [voltageMv] in
 * millivolts, as the battery broadcast gives them.
 */
data class PowerReading(
    val percent: Int,
    val plugged: Int,
    val status: Int,
    val health: Int,
    val temperatureTenths: Int,
    val voltageMv: Int,
    val cycles: Int?,
    val chargeMah: Int?,
    val currentMa: Int?,
    val minutesToFull: Long?,
)

/** The values the battery broadcast changes rarely: when one changes the panel redraws at once. */
private fun PowerReading.sameState(other: PowerReading) =
    percent == other.percent && plugged == other.plugged && status == other.status && health == other.health

/**
 * Reads the battery now from the sticky broadcast. Registering with no receiver returns the
 * latest ACTION_BATTERY_CHANGED without listening for more.
 */
fun readPower(context: Context): PowerReading? {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    if (level < 0 || scale <= 0) return null
    val manager = context.getSystemService(BatteryManager::class.java)
    // As rememberBatteryReading reads them: microamp-hours and microamps, with MIN_VALUE or 0 meaning not reported.
    val chargeMicro = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
    val currentMicro = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
    // Milliseconds to full, or -1 when not charging or not known.
    val toFullMs = manager.computeChargeTimeRemaining()
    // Many tablets report 0 cycles when they do not count, so 0 is taken as not reported.
    val cycles = intent.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1)
    return PowerReading(
        percent = level * 100 / scale,
        plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0),
        status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN),
        health = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN),
        temperatureTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE),
        voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0),
        cycles = if (cycles > 0) cycles else null,
        chargeMah = if (chargeMicro > 0) chargeMicro / 1000 else null,
        currentMa = if (currentMicro != Int.MIN_VALUE) currentMicro / 1000 else null,
        minutesToFull = if (toFullMs >= 0) toFullMs / 60_000L else null,
    )
}

/**
 * The battery, for every battery indicator. The percent, the charger and the status and
 * health change a few times an hour and show at once, when the broadcast arrives. The
 * temperature, voltage, current, charge and time to full drift all the time, so they are read
 * again once a minute and the panel redraws no more often than that.
 */
@Composable
fun rememberPower(): PowerReading? {
    val context = LocalContext.current
    val state = remember { mutableStateOf(readPower(context)) }
    val minute = rememberMinute()

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val now = readPower(context) ?: return
                val shown = state.value
                if (shown == null || !now.sameState(shown)) state.value = now
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), Context.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }
    // The drifting values: published once a minute.
    LaunchedEffect(minute) { readPower(context)?.let { state.value = it } }
    return state.value
}

/** Battery saver on or off. Android announces a change, so it shows at once. */
@Composable
fun rememberBatterySaver(): Boolean {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(PowerManager::class.java) }
    val on by rememberOnBroadcast(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) { manager.isPowerSaveMode }
    return on
}
