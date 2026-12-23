package com.tifunction.xo.muxlauncher.apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.Settings
import android.util.LruCache
import android.view.inputmethod.InputMethodManager

/**
 * The apps on the tablet, read from the package manager. Android 11 and later show a
 * launcher only the apps its manifest asks about, so the manifest's <queries> names the
 * launcher, home, keyboard and settings intents read here.
 */
object DeviceApps {

    /** Every app with a launcher screen, one entry per screen, with its own label. */
    fun launchable(context: Context): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != context.packageName }
            .map { info ->
                AppEntry(
                    label = info.loadLabel(pm).toString(),
                    packageName = info.activityInfo.packageName,
                    activity = info.activityInfo.name,
                )
            }
    }

    /**
     * The packages that hold each role config.yaml's groups can match on: "home" (launchers),
     * "input_method" (keyboards) and "settings" (the settings app).
     */
    fun roles(context: Context): Map<String, Set<String>> {
        val pm = context.packageManager
        fun packagesFor(intent: Intent) = pm.queryIntentActivities(intent, 0).map { it.activityInfo.packageName }.toSet()
        val keyboards = context.getSystemService(InputMethodManager::class.java)
            ?.inputMethodList?.map { it.packageName }?.toSet().orEmpty()
        return mapOf(
            "home" to packagesFor(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)),
            "input_method" to keyboards,
            "settings" to packagesFor(Intent(Settings.ACTION_SETTINGS)),
        )
    }

    /** The intent that opens [entry]: its launcher screen, or the settings screen it names. */
    fun intent(entry: AppEntry): Intent {
        val intent = if (entry.action.isNotEmpty()) {
            Intent(entry.action)
        } else {
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(ComponentName(entry.packageName, entry.activity))
                // Brings the app's open task forward instead of starting a second copy.
                .addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        return intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    // Icons are drawn small and often, so keep the last ones drawn. 96 covers two pages.
    private val icons = LruCache<String, Bitmap>(96)

    /** The icon if it is already drawn, without touching the package manager. */
    fun peek(entry: AppEntry, sizePx: Int): Bitmap? = icons.get("${entry.packageName}/${entry.activity}/$sizePx")

    /** The app's icon as a bitmap [sizePx] square, or null for a settings entry or an icon that will not load. */
    fun icon(pm: PackageManager, entry: AppEntry, sizePx: Int): Bitmap? {
        if (entry.activity.isEmpty()) return null
        val key = "${entry.packageName}/${entry.activity}/$sizePx"
        icons.get(key)?.let { return it }
        val drawable = try {
            pm.getActivityIcon(ComponentName(entry.packageName, entry.activity))
        } catch (e: PackageManager.NameNotFoundException) {
            return null
        }
        // Draw the icon into a bitmap of the size it is shown at, so Compose draws it as is.
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(Canvas(bitmap))
        icons.put(key, bitmap)
        return bitmap
    }
}
