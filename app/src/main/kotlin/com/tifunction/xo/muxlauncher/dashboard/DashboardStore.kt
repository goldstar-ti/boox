package com.tifunction.xo.muxlauncher.dashboard

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import kotlinx.serialization.json.Json

/** The id of the dashboard Home shows, when config.yaml dashboard.home is on. */
const val HOME_DASHBOARD = "home"

// Unknown keys are skipped, so a file written by a newer launcher still opens in an older one.
// Values equal to their default are left out, which keeps the file short and readable.
private val dashboardJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = false
    prettyPrint = true
}

/** The dashboards as JSON, and back. Pure, for the tests. */
fun encodeDashboards(set: DashboardSet): String = dashboardJson.encodeToString(DashboardSet.serializer(), set)

fun decodeDashboards(text: String): DashboardSet = dashboardJson.decodeFromString(DashboardSet.serializer(), text)

/**
 * The owner's dashboards, kept in dashboards.json in the app's own folder. One object for the
 * whole app, holding Compose state as AppPins does, so every screen that shows a dashboard
 * redraws when one changes. A file that cannot be read is set aside as dashboards.json.bad
 * rather than lost, and the launcher starts again with none.
 */
object DashboardStore {
    private const val FILE = "dashboards.json"

    private var loaded by mutableStateOf<DashboardSet?>(null)

    fun all(context: Context): DashboardSet = loaded ?: read(context).also { loaded = it }

    /** Saves [set] and shows it at once. The file is written whole, through a temporary file, so a crash never leaves half of it. */
    fun save(context: Context, set: DashboardSet) {
        loaded = set
        val file = File(context.filesDir, FILE)
        runCatching {
            val temp = File(context.filesDir, "$FILE.tmp")
            temp.writeText(encodeDashboards(set))
            if (!temp.renameTo(file)) error("could not replace $FILE")
        }.onFailure { Log.w("Dashboards", "The dashboards could not be saved", it) }
    }

    fun put(context: Context, dashboard: Dashboard) = save(context, all(context).put(dashboard))

    /** Adds the presets of BoardPresets.kt the owner has never had, named by [name], and saves when that changes anything. */
    fun seed(context: Context, name: (String) -> String) {
        val set = all(context)
        val seeded = seedPresets(set, name)
        if (seeded != set) save(context, seeded)
    }

    private fun read(context: Context): DashboardSet {
        val file = File(context.filesDir, FILE)
        if (!file.exists()) return DashboardSet()
        return runCatching { decodeDashboards(file.readText()) }.getOrElse {
            Log.w("Dashboards", "dashboards.json could not be read; it is kept as dashboards.json.bad", it)
            file.renameTo(File(context.filesDir, "$FILE.bad"))
            DashboardSet()
        }
    }
}
