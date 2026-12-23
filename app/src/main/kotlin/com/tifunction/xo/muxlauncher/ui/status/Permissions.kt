package com.tifunction.xo.muxlauncher.ui.status

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.tifunction.xo.muxlauncher.status.NOTIFICATION_ACCESS
import com.tifunction.xo.muxlauncher.ui.screen.LocalWake

// Asking the owner for what an indicator needs (status/Indicators.kt, IndicatorSpec.permission).
// Android shows its own dialog for a runtime permission. Notification access is not a runtime
// permission: the owner grants it on a settings screen, so asking opens that screen.

/** Whether the app holds [permission] (or, for [NOTIFICATION_ACCESS], the notification access). */
fun isGranted(context: Context, permission: String): Boolean =
    if (permission == NOTIFICATION_ACCESS) {
        // The same list Android's own settings screen keeps: the packages that may read notifications.
        Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            ?.split(":")
            ?.any { it.substringBefore("/") == context.packageName } == true
    } else {
        context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    }

/**
 * Whether [permission] is granted, checked again each time the launcher comes back to the
 * front (LocalWake), which is when the owner returns from the dialog or the settings screen.
 */
@Composable
fun rememberGranted(permission: String): Boolean {
    val context = LocalContext.current
    val wake = LocalWake.current
    return remember(permission, wake) { isGranted(context, permission) }
}

/**
 * What a tap does to get [permission]: Android's dialog for a runtime permission, the
 * notification access screen for [NOTIFICATION_ACCESS]. Location is asked for with the coarse
 * permission too, as Android requires. When the location permission is held and the Location
 * switch is off (the name of a Wi-Fi network stays hidden), the tap opens the Location settings.
 */
@Composable
fun rememberAskFor(permission: String): () -> Unit {
    val context = LocalContext.current
    // Both launchers are made whatever the permission is: a launcher must be registered
    // unconditionally, in the same order, and unused ones cost nothing.
    val askOne = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val askSeveral = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
    return remember(permission, context, askOne, askSeveral) {
        {
            when {
                permission == NOTIFICATION_ACCESS -> openSettings(context, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                permission == Manifest.permission.ACCESS_FINE_LOCATION && isGranted(context, permission) ->
                    openSettings(context, Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                permission == Manifest.permission.ACCESS_FINE_LOCATION ->
                    askSeveral.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                else -> askOne.launch(permission)
            }
        }
    }
}

/** True when the Location switch is on. */
fun locationOn(context: Context): Boolean = context.getSystemService(LocationManager::class.java).isLocationEnabled

private fun openSettings(context: Context, action: String) {
    context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
