package com.tifunction.xo.muxlauncher.ui.status

import android.Manifest
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.tifunction.xo.muxlauncher.status.cleanSsid
import com.tifunction.xo.muxlauncher.status.roundedSpeed
import com.tifunction.xo.muxlauncher.status.signalLevel
import java.net.Inet4Address

/** The network the tablet uses for the internet now (Wi-Fi, or a VPN over it), or none. */
data class DefaultNetwork(
    val connected: Boolean = false,
    val validated: Boolean = false,
    val vpn: Boolean = false,
    val metered: Boolean = false,
    val ipAddress: String? = null,
)

/**
 * The default network: whether the internet works over it (Android's own check, VALIDATED),
 * whether it is a VPN or metered, and its first IPv4 address. A change shows at once: these
 * change when the owner joins or leaves a network, not as the signal drifts.
 *
 * One registerDefaultNetworkCallback gives the capabilities and the link properties of the
 * network in use. The Wi-Fi details come from [rememberWifiDetail] instead, because behind a
 * VPN the default network's transport info is the VPN's and holds no Wi-Fi signal.
 */
@Composable
fun rememberDefaultNetwork(): DefaultNetwork {
    val context = LocalContext.current
    val connectivity = remember { context.getSystemService(ConnectivityManager::class.java) }
    val state = remember { mutableStateOf(DefaultNetwork()) }

    DisposableEffect(connectivity) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                state.value = state.value.copy(connected = true)
            }

            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                state.value = state.value.copy(
                    connected = true,
                    validated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
                    vpn = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN),
                    metered = !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),
                )
            }

            override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
                state.value = state.value.copy(
                    ipAddress = linkProperties.linkAddresses.map { it.address }.filterIsInstance<Inet4Address>().firstOrNull()?.hostAddress,
                )
            }

            override fun onLost(network: Network) {
                state.value = DefaultNetwork()
            }
        }
        connectivity.registerDefaultNetworkCallback(callback)
        onDispose { connectivity.unregisterNetworkCallback(callback) }
    }
    return state.value
}

/**
 * Wi-Fi as the Wi-Fi indicators show it. [signalLevel] is 0 to 4 and [speedMbps] a rounded
 * link speed (status/IndicatorSources.kt), so neither changes with every small move of the
 * signal. [ssid] is null without the location permission, or while Location is off.
 */
data class WifiDetail(
    val on: Boolean = false,
    val connected: Boolean = false,
    val signalLevel: Int = 0,
    val speedMbps: Int? = null,
    val ssid: String? = null,
)

/**
 * Wi-Fi switched on, whether it is connected, its signal level, link speed and name.
 * On, off, connected and the name show at once. The signal and the speed change all the time,
 * so the callback keeps only the latest in a plain variable and it is published once a minute.
 *
 * The name needs the location permission: only when it is held is the callback made with
 * FLAG_INCLUDE_LOCATION_INFO (API 31), which is what makes Android put the name in the Wi-Fi
 * info. Without it Android returns WifiManager.UNKNOWN_SSID.
 */
@Composable
fun rememberWifiDetail(thresholds: List<Int>): WifiDetail {
    val context = LocalContext.current
    val wifi = remember { context.getSystemService(WifiManager::class.java) }
    val connectivity = remember { context.getSystemService(ConnectivityManager::class.java) }
    val withLocation = rememberGranted(Manifest.permission.ACCESS_FINE_LOCATION)
    val shown = remember { mutableStateOf(WifiDetail(on = wifi.isWifiEnabled)) }
    // The newest reading, written by the callback's thread and published on the minute.
    val latest = remember { LatestWifi(WifiDetail(on = wifi.isWifiEnabled)) }
    val minute = rememberMinute()

    DisposableEffect(connectivity, withLocation) {
        // Switched on or off comes as a broadcast.
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                latest.detail = latest.detail.copy(on = wifi.isWifiEnabled)
                shown.value = shown.value.copy(on = wifi.isWifiEnabled)
            }
        }
        context.registerReceiver(receiver, IntentFilter(WifiManager.WIFI_STATE_CHANGED_ACTION), Context.RECEIVER_NOT_EXPORTED)

        // Any Wi-Fi network, as rememberWifiReading asks for it.
        val request = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
        val flags = if (withLocation) ConnectivityManager.NetworkCallback.FLAG_INCLUDE_LOCATION_INFO else 0
        val callback = object : ConnectivityManager.NetworkCallback(flags) {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                val info = capabilities.transportInfo as? WifiInfo
                // The signal in dBm: the Wi-Fi info's, else the network's own figure when it gives one.
                val rssi = info?.rssi
                    ?: capabilities.signalStrength.takeIf { it != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED }
                    ?: Int.MIN_VALUE
                val next = latest.detail.copy(
                    on = wifi.isWifiEnabled,
                    connected = true,
                    signalLevel = signalLevel(rssi, thresholds),
                    speedMbps = info?.linkSpeed?.let { roundedSpeed(it) },
                    ssid = cleanSsid(info?.ssid),
                )
                latest.detail = next
                // Joining, leaving a network or a new name shows at once; the signal waits for the minute.
                val now = shown.value
                if (!now.connected || now.ssid != next.ssid) shown.value = next
            }

            override fun onLost(network: Network) {
                val next = latest.detail.copy(connected = false, signalLevel = 0, speedMbps = null, ssid = null)
                latest.detail = next
                shown.value = next
            }
        }
        connectivity.registerNetworkCallback(request, callback)
        onDispose {
            context.unregisterReceiver(receiver)
            connectivity.unregisterNetworkCallback(callback)
        }
    }
    LaunchedEffect(minute) { shown.value = latest.detail }
    return shown.value
}

/** Holds the newest Wi-Fi reading between publishes. Volatile because the network callback writes it from another thread. */
private class LatestWifi(@Volatile var detail: WifiDetail)

/** Data saver on or off, announced by ACTION_RESTRICT_BACKGROUND_CHANGED. */
@Composable
fun rememberDataSaver(): Boolean {
    val context = LocalContext.current
    val connectivity = remember { context.getSystemService(ConnectivityManager::class.java) }
    val on by rememberOnBroadcast(ConnectivityManager.ACTION_RESTRICT_BACKGROUND_CHANGED) {
        connectivity.restrictBackgroundStatus != ConnectivityManager.RESTRICT_BACKGROUND_STATUS_DISABLED
    }
    return on
}

/** Aeroplane mode on or off, announced by ACTION_AIRPLANE_MODE_CHANGED. Reading the setting needs no permission. */
@Composable
fun rememberAirplane(): Boolean {
    val context = LocalContext.current
    val on by rememberOnBroadcast(Intent.ACTION_AIRPLANE_MODE_CHANGED) {
        Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
    }
    return on
}

/**
 * The names of the Bluetooth devices connected now, or null when the permission to read them
 * (BLUETOOTH_CONNECT) is not held or the tablet has no Bluetooth. BluetoothManager's list for the
 * GATT profile holds only devices that use GATT, so the A2DP (audio) and headset profiles are
 * asked as well. The HID host profile is not public in the SDK, so a Bluetooth keyboard is not
 * listed here; the keyboard indicator finds it through the input system instead.
 *
 * A device joining or leaving is announced by the two profiles' connection broadcasts and by the
 * ACL broadcasts, and the list is read again on each.
 */
@Composable
fun rememberBluetoothPeers(): List<String>? {
    val context = LocalContext.current
    val granted = rememberGranted(Manifest.permission.BLUETOOTH_CONNECT)
    val adapter = remember { context.getSystemService(BluetoothManager::class.java)?.adapter }
    val names = remember { mutableStateOf<List<String>>(emptyList()) }

    DisposableEffect(adapter, granted) {
        if (adapter == null || !granted) return@DisposableEffect onDispose { }
        val proxies = mutableMapOf<Int, BluetoothProfile>()
        fun refresh() {
            names.value = proxies.values
                .flatMap { it.connectedDevices }
                .distinctBy { it.address }
                .map { it.name ?: it.address }
                .sorted()
        }
        val listener = object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                proxies[profile] = proxy
                refresh()
            }

            override fun onServiceDisconnected(profile: Int) {
                proxies.remove(profile)
                refresh()
            }
        }
        adapter.getProfileProxy(context, listener, BluetoothProfile.A2DP)
        adapter.getProfileProxy(context, listener, BluetoothProfile.HEADSET)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = refresh()
        }
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
        }
        context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        onDispose {
            context.unregisterReceiver(receiver)
            proxies.forEach { (profile, proxy) -> adapter.closeProfileProxy(profile, proxy) }
        }
    }
    return if (adapter != null && granted) names.value else null
}
