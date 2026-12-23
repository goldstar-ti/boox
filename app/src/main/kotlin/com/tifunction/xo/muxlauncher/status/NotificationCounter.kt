package com.tifunction.xo.muxlauncher.status

import android.content.pm.PackageManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * What the Notifications indicator shows: how many notifications the owner can clear, the apps
 * they come from, and whether the listener is connected (Android connects it only once the
 * owner has granted Notification access).
 */
data class NotificationSummary(val count: Int, val apps: List<String>, val connected: Boolean)

/**
 * Counts the notifications on the tablet. A NotificationListenerService is the only way an app
 * may see other apps' notifications; the owner turns it on in Settings, Notification access.
 * The count lives in [summary], a StateFlow, so the screen can read the latest at any time
 * without this service knowing who is looking. The screen reads it once a minute, so a busy
 * notification bar does not redraw the e-ink panel.
 */
class NotificationCounter : NotificationListenerService() {

    override fun onListenerConnected() {
        refresh(connected = true)
    }

    override fun onListenerDisconnected() {
        mutableSummary.value = NotificationSummary(0, emptyList(), connected = false)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refresh(connected = true)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refresh(connected = true)
    }

    private fun refresh(connected: Boolean) {
        // Reading the list throws if Android has just disconnected the listener.
        val active = try {
            activeNotifications
        } catch (e: SecurityException) {
            null
        } ?: return
        // Not clearable counts as ongoing: a notification the owner cannot swipe away is not one to count.
        val records = active.map {
            NotificationRecord(it.packageName, ongoing = it.isOngoing || !it.isClearable, groupSummary = isGroupSummary(it))
        }
        val packages = countedPackages(records, packageName)
        mutableSummary.value = NotificationSummary(packages.size, packages.distinct().map { labelOf(it) }.sorted(), connected)
    }

    private fun isGroupSummary(sbn: StatusBarNotification) =
        sbn.notification.flags and android.app.Notification.FLAG_GROUP_SUMMARY != 0

    // The app's name, or its package name when Android hides the app from this one.
    private fun labelOf(packageName: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        packageName
    }

    companion object {
        private val mutableSummary = MutableStateFlow(NotificationSummary(0, emptyList(), connected = false))

        /** The latest count. Read only: the service is the one writer. */
        val summary: StateFlow<NotificationSummary> = mutableSummary
    }
}
