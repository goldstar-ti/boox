package com.tifunction.xo.muxlauncher.ui.status

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDateTime

// The two ways an indicator keeps its reading current without redrawing the e-ink panel more
// than once a minute. A value that Android announces (a broadcast) is read when the broadcast
// arrives. A value Android does not announce, or one that drifts, is read once a minute.

/** The current time cut to the minute: a key that changes once a minute and not more often. */
@Composable
fun rememberMinute(): LocalDateTime = rememberNow().value.withSecond(0).withNano(0)

/** [read] run now and again each time the minute changes. For a value Android does not announce. */
@Composable
fun <T> rememberOnMinute(read: () -> T): T {
    val minute = rememberMinute()
    return remember(minute) { read() }
}

/**
 * [read] run now and again each time one of [actions] is broadcast. The broadcasts are system
 * ones, so the receiver is registered as not exported, as the existing readers do. Those
 * broadcasts are rare (a setting changed), so a change is shown at once.
 */
@Composable
fun <T> rememberOnBroadcast(vararg actions: String, read: () -> T): State<T> {
    val context = LocalContext.current
    val latestRead = rememberUpdatedState(read)
    val state = remember { mutableStateOf(read()) }
    DisposableEffect(context, actions.toList()) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                state.value = latestRead.value()
            }
        }
        val filter = IntentFilter().also { f -> actions.forEach { f.addAction(it) } }
        context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        // A change between the first read and the registration would be missed, so read again.
        state.value = latestRead.value()
        onDispose { context.unregisterReceiver(receiver) }
    }
    return state
}
