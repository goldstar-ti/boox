package com.tifunction.xo.muxlauncher.mux

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One item of a Mux list: a task, a project, a duty and so on. Only the fields the launcher shows. */
@Serializable
data class MuxItem(
    // Null for a group heading, which the launcher skips.
    val id: Long? = null,
    val kind: String = "",
    val title: String = "",
    val status: String = "",
    // Dates as Mux writes them, "2026-12-16", or null.
    @SerialName("due_on") val dueOn: String? = null,
    @SerialName("planned_on") val plannedOn: String? = null,
    @SerialName("closed_at") val closedAt: String? = null,
    @SerialName("done_today") val doneToday: Boolean = false,
    // The time of day the item is due, "08:00:00", or null. Shown by the Important dates widget.
    @SerialName("due_time") val dueTime: String? = null,
    // Who or what a waiting item waits on, and the day it started waiting, "2026-12-16".
    @SerialName("waiting_on") val waitingOn: String? = null,
    @SerialName("waiting_since") val waitingSince: String? = null,
)

/** A page of a list, as Mux sends it. */
@Serializable
data class MuxPage(
    val data: List<MuxItem> = emptyList(),
    val total: Int? = null,
)

// Mux sends more fields than the launcher reads. Those are skipped, not an error.
val muxJson = Json { ignoreUnknownKeys = true }

/** The items of one page of JSON, without group headings. */
fun parseMuxPage(json: String): List<MuxItem> =
    muxJson.decodeFromString(MuxPage.serializer(), json).data.filter { it.id != null }
