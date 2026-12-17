package com.tifunction.xo.muxlauncher.ui.status

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.StatFs
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.tifunction.xo.muxlauncher.ui.screen.LocalWake
import java.time.LocalDateTime
import kotlinx.coroutines.delay

/** The current time, refreshed each time the minute changes. */
@Composable
fun rememberNow(): State<LocalDateTime> = produceState(LocalDateTime.now()) {
    while (true) {
        val now = LocalDateTime.now()
        value = now
        // Sleep until the next whole minute, so the clock never shows a stale minute for long.
        delay(60_000L - (now.second * 1000L + now.nano / 1_000_000L))
    }
}

/**
 * The time the header clock shows, as config.yaml status.clock_update asks: "minute" moves
 * with every minute, "five_minutes" only on each fifth minute, and "on_wake" only when the
 * launcher comes back to the front. A clock that moves less often redraws less on e-ink.
 */
@Composable
fun rememberClockTime(update: String): LocalDateTime {
    val now by rememberNow()
    val wake = LocalWake.current
    val atWake = remember(wake) { LocalDateTime.now() }
    return if (update == "on_wake") atWake else clockShown(now, update)
}

/** [now] as the clock shows it: to the minute, or down to the fifth minute. Pure, for the tests. */
fun clockShown(now: LocalDateTime, update: String): LocalDateTime {
    val minute = now.withSecond(0).withNano(0)
    return if (update == "five_minutes") minute.withMinute(now.minute / 5 * 5) else minute
}

/** The battery level in percent, or null until Android reports it. */
@Composable
fun rememberBatteryPercent(): Int? {
    val context = LocalContext.current
    var percent by remember { mutableIntStateOf(-1) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (level >= 0 && scale > 0) percent = level * 100 / scale
            }
        }
        // This broadcast is "sticky": registering returns the latest one at once.
        val latest = context.registerReceiver(
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            Context.RECEIVER_NOT_EXPORTED,
        )
        if (latest != null) receiver.onReceive(context, latest)
        onDispose { context.unregisterReceiver(receiver) }
    }
    return if (percent >= 0) percent else null
}

/** What the header's battery item shows. Charge and current are null when the tablet does not report them. */
data class BatteryReading(val percent: Int, val chargeMah: Int?, val currentMa: Int?)

/**
 * The battery level, charge left and current. It is read when the battery broadcast arrives
 * and when the minute changes, so the header item adds no redraws of its own.
 */
@Composable
fun rememberBatteryReading(): BatteryReading? {
    val context = LocalContext.current
    val percent = rememberBatteryPercent() ?: return null
    val minute = rememberNow().value.withSecond(0).withNano(0)
    return remember(percent, minute) {
        val manager = context.getSystemService(BatteryManager::class.java)
        // The charge counter is in microampere-hours. Integer.MIN_VALUE, or 0 and below,
        // means the tablet does not report it.
        val chargeMicro = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        val currentMicro = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        BatteryReading(
            percent = percent,
            chargeMah = if (chargeMicro > 0) chargeMicro / 1000 else null,
            currentMa = if (currentMicro != Int.MIN_VALUE) currentMicro / 1000 else null,
        )
    }
}

/** Wi-Fi switched on, and whether it is connected. The network's name is not read. */
data class WifiReading(val on: Boolean, val connected: Boolean)

@Composable
fun rememberWifiReading(): WifiReading {
    val context = LocalContext.current
    val wifi = remember { context.getSystemService(WifiManager::class.java) }
    val connectivity = remember { context.getSystemService(ConnectivityManager::class.java) }
    var on by remember { mutableStateOf(wifi.isWifiEnabled) }
    var connected by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        // On or off comes as a broadcast.
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                on = wifi.isWifiEnabled
            }
        }
        context.registerReceiver(
            receiver,
            IntentFilter(WifiManager.WIFI_STATE_CHANGED_ACTION),
            Context.RECEIVER_NOT_EXPORTED,
        )

        // Connected or not comes from a callback on any Wi-Fi network.
        val request = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { connected = true }
            override fun onLost(network: Network) { connected = false }
        }
        connectivity.registerNetworkCallback(request, callback)

        onDispose {
            context.unregisterReceiver(receiver)
            connectivity.unregisterNetworkCallback(callback)
        }
    }
    return WifiReading(on, connected)
}

/**
 * Bluetooth switched on or off, or null when the tablet has no Bluetooth.
 * Neither isEnabled nor the state broadcast needs a permission on Android 12 and later.
 */
@Composable
fun rememberBluetoothOn(): Boolean? {
    val context = LocalContext.current
    val adapter = remember { context.getSystemService(BluetoothManager::class.java)?.adapter }
    var on by remember { mutableStateOf(adapter?.isEnabled) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                on = adapter?.isEnabled
            }
        }
        context.registerReceiver(
            receiver,
            IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED),
            Context.RECEIVER_NOT_EXPORTED,
        )
        onDispose { context.unregisterReceiver(receiver) }
    }
    return on
}

/** Free and total space for the app's own data, in whole GB (10^9 bytes). */
data class StorageReading(val freeGb: Long, val totalGb: Long)

@Composable
fun rememberStorage(): StorageReading {
    val context = LocalContext.current
    val minute = rememberNow().value.withSecond(0).withNano(0)
    return remember(minute) {
        val stats = StatFs(context.filesDir.path)
        StorageReading(
            freeGb = stats.availableBytes / 1_000_000_000L,
            totalGb = (stats.totalBytes + 500_000_000L) / 1_000_000_000L,
        )
    }
}
