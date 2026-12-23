package com.tifunction.xo.muxlauncher.mux

import com.charleskorn.kaml.Yaml
import com.charleskorn.kaml.YamlConfiguration
import com.charleskorn.kaml.YamlNamingStrategy
import java.io.File
import kotlinx.serialization.Serializable

/**
 * What the launcher needs to reach Mux, read from mux.local.yaml in the app's private files.
 * The repo is public, so none of this is in config.yaml: the address, the routes, the
 * access token and the sign-in form's field names live only on the tablet.
 * scripts/push-mux-local.sh puts the file there; scripts/mux.local.example.yaml shows its shape.
 */
@Serializable
data class MuxLocal(
    // The address Mux answers on, with no slash at the end. Every path below follows it.
    val url: String,
    // The access gateway's service token, sent as two headers with every request. Empty
    // when no gateway stands in front of Mux: then the headers are not sent.
    val accessClientId: String = "",
    val accessClientSecret: String = "",
    // A device token made on Mux's Devices page, sent with the api routes below and with
    // nothing else, since Mux takes it nowhere else. Empty: those routes use the session cookie.
    val token: String = "",
    val signIn: SignInForm,
    // A list key (tasks, waiting, overdue and the rest) to the path and query that fetch it.
    // With api set, only a list the snapshot is not asked for is fetched from its path here.
    val lists: Map<String, String> = emptyMap(),
    // Mux's launcher API. Left out, every list is fetched from its own path, as before.
    val api: MuxApiRoutes = MuxApiRoutes(),
    // The routes that tick a task done and undo it. Left out, the tick boxes do nothing.
    val actions: MuxActions = MuxActions(),
    // The routes of Mux's Today module. Left out, Today is made from the lists above.
    val today: MuxTodayRoutes = MuxTodayRoutes(),
    // The routes of Mux's check-ins. Left out, the routine and habits widgets say they are not set up.
    val checkins: MuxCheckinRoutes = MuxCheckinRoutes(),
)

/**
 * Mux's launcher API: [snapshot] answers with the day, the coming days, the saved lists
 * ([views]) and the lists worked out from dates ([dated]), at most [size] rows of each.
 * [about] says which version of the API is there. [act] ticks an item done or undoes it: a path
 * with {id} for the item's number and {action} for done or reopen. [capture] adds a line to
 * the Inbox. An empty act or capture leaves that to the route under actions.
 */
@Serializable
data class MuxApiRoutes(
    val about: String = "",
    val snapshot: String = "",
    val act: String = "",
    val capture: String = "",
    val views: List<String> = emptyList(),
    val dated: List<String> = emptyList(),
    val size: Int = 200,
) {
    /** The lists the snapshot brings, or none when there is no snapshot route. */
    val listKeys: Set<String> get() = if (snapshot.isEmpty()) emptySet() else (views + dated).toSet()
}

/**
 * Mux's check-ins: [today] gives the day's check-in cards, [habits] a few weeks of check-ins
 * (or of one set of chips) for the habits widget, and [page] is the check-ins page opened in
 * the browser for a check-in that has no page of its own yet. Each is a path, like the lists.
 */
@Serializable
data class MuxCheckinRoutes(
    val today: String = "",
    val habits: String = "",
    val page: String = "",
)

/**
 * Mux's Today module: [day] gives today's timed and any-time entries, [coming] the days
 * after it that have something due or planned. Each is a path, like the lists.
 */
@Serializable
data class MuxTodayRoutes(
    val day: String = "",
    val coming: String = "",
)

/**
 * Writing to Mux. [close] and [reopen] tick a task done and undo it: paths with {id} where
 * the item's number goes, and [closeBody] is sent as a JSON object with the close, such as
 * the resolution Mux records. [create] makes a new item, sent [createBody] (such as the kind
 * of item) with its title and dates. [capture] adds a line to the Inbox. A path left empty
 * turns its button off.
 */
@Serializable
data class MuxActions(
    val close: String = "",
    val closeBody: Map<String, String> = emptyMap(),
    val reopen: String = "",
    val create: String = "",
    val createBody: Map<String, String> = emptyMap(),
    val capture: String = "",
)

@Serializable
data class SignInForm(
    val path: String,
    val userField: String,
    val passwordField: String,
    // Fields sent as they are, such as the kind of device signing in.
    val extraFields: Map<String, String> = emptyMap(),
    // The name of the session cookie the sign-in sets.
    val cookie: String,
)

const val MUX_LOCAL_FILE = "mux.local.yaml"

/** The file in [filesDir], or null when it has not been pushed to the tablet. A broken file throws, naming the key. */
fun readMuxLocal(filesDir: File): MuxLocal? {
    val file = File(filesDir, MUX_LOCAL_FILE)
    if (!file.exists()) return null
    return parseMuxLocal(file.readText())
}

fun parseMuxLocal(text: String): MuxLocal =
    Yaml(configuration = YamlConfiguration(strictMode = true, yamlNamingStrategy = YamlNamingStrategy.SnakeCase))
        .decodeFromString(MuxLocal.serializer(), text)

/** [path] with {today} and {tomorrow} replaced by those dates, as 2026-12-16. */
fun fillDates(path: String, today: java.time.LocalDate): String =
    path.replace("{today}", today.toString()).replace("{tomorrow}", today.plusDays(1).toString())
