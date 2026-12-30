package com.tifunction.xo.muxlauncher.mux

import kotlinx.serialization.Serializable

/** The version of Mux's launcher API this launcher reads. A version only gains fields, so any other number is one it cannot read. */
const val MUX_API_VERSION = 1

/** The answer of the API's about route: which version of the API is there. */
@Serializable
data class MuxAbout(val api: Int = 0)

/** One list of the snapshot. [total] counts every match, so it can be more than the rows sent. */
@Serializable
data class SnapshotList(val items: List<MuxItem> = emptyList(), val total: Int = 0)

/**
 * Everything the launcher shows from Mux in one answer: the day, the coming days, the saved
 * lists ([views]) and the lists Mux works out from dates ([dated]). One request in place of
 * one for each list, so every list is from the same moment. [unknown] holds the names the
 * launcher asked for that Mux has no list for.
 */
@Serializable
data class MuxSnapshot(
    val api: Int = 0,
    val day: MuxDay? = null,
    val coming: MuxComing? = null,
    val views: Map<String, SnapshotList> = emptyMap(),
    val dated: Map<String, SnapshotList> = emptyMap(),
    val unknown: List<String> = emptyList(),
) {
    /** Every list by its key, as the widgets ask for them. */
    val lists: Map<String, List<MuxItem>>
        get() = (views + dated).mapValues { (_, list) -> list.items.filter { it.id != null } }
}

fun parseMuxAbout(json: String): MuxAbout = muxJson.decodeFromString(MuxAbout.serializer(), json)

fun parseMuxSnapshot(json: String): MuxSnapshot = muxJson.decodeFromString(MuxSnapshot.serializer(), json)

/** The snapshot's path with the lists to send. The names are always sent, so Mux does not send lists nothing shows. */
fun snapshotPath(routes: MuxApiRoutes): String =
    "${routes.snapshot}?views=${routes.views.joinToString(",")}&dated=${routes.dated.joinToString(",")}&size=${routes.size}"
