package com.tifunction.xo.muxlauncher.mux

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// What Mux's Today module sends: the day (timed and any-time entries) and the coming days.
// Only the fields the launcher shows are read; the rest are skipped by muxJson.

/** One line of a day in Mux: a picked or due task, a duty, an appointment, a sitting. */
@Serializable
data class DayEntry(
    val source: String = "",
    val id: String = "",
    val title: String = "",
    // Times as Mux writes them, with the offset: "2026-12-16T09:30:00+08:00", or null.
    val start: String? = null,
    val end: String? = null,
    @SerialName("all_day") val allDay: Boolean = false,
    // todo, now, done or missed.
    val state: String = "todo",
) {
    /** The start on the tablet's clock, or null for an entry with no time of day. */
    fun startAt(zone: ZoneId = ZoneId.systemDefault()): LocalDateTime? = start?.let { localTime(it, zone) }
}

/** The day, as Mux's Today shows it. */
@Serializable
data class MuxDay(
    val day: String = "",
    val ended: Boolean = false,
    val timed: List<DayEntry> = emptyList(),
    @SerialName("any") val anyTime: List<DayEntry> = emptyList(),
    @SerialName("free_minutes") val freeMinutes: Int = 0,
) {
    /** The date this answer is for, or null when Mux sent something unreadable. */
    val date: LocalDate? get() = runCatching { LocalDate.parse(day) }.getOrNull()

    /** Timed entries first, in Mux's order, then the any-time ones. */
    val entries: List<DayEntry> get() = timed + anyTime
}

@Serializable
data class ComingDay(
    val day: String = "",
    val entries: List<DayEntry> = emptyList(),
) {
    val date: LocalDate? get() = runCatching { LocalDate.parse(day) }.getOrNull()
}

/** The days after today that have something due or planned, as Mux's Coming widget shows them. */
@Serializable
data class MuxComing(val days: List<ComingDay> = emptyList()) {
    /** The entries Mux has for [day], or none. */
    fun on(day: LocalDate): List<DayEntry> = days.firstOrNull { it.date == day }?.entries.orEmpty()
}

fun parseMuxDay(json: String): MuxDay = muxJson.decodeFromString(MuxDay.serializer(), json)

fun parseMuxComing(json: String): MuxComing = muxJson.decodeFromString(MuxComing.serializer(), json)

private fun localTime(text: String, zone: ZoneId): LocalDateTime? =
    runCatching { OffsetDateTime.parse(text).atZoneSameInstant(zone).toLocalDateTime() }.getOrNull()
