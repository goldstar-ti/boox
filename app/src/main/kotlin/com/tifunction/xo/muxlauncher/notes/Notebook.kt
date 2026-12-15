package com.tifunction.xo.muxlauncher.notes

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * One row of the Boox Notes notebook table, as its content provider gives it. Field names
 * follow the provider's columns (see "Boox Notes app" in the design README).
 */
data class Notebook(
    val id: String,
    // The folder's ID. Null for a notebook in the root folder.
    val parentId: String?,
    val title: String,
    // 1 for a notebook.
    val type: Int,
    val pageCount: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val status: Int,
    val favorite: Int,
) {
    fun updated(zone: ZoneId): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(updatedAt), zone)
}

// The value of `type` for a notebook. Every row seen on the tablet had it.
const val NOTEBOOK_TYPE = 1

/** Notebooks, most recently changed first. */
fun recentFirst(rows: List<Notebook>): List<Notebook> =
    rows.filter { it.type == NOTEBOOK_TYPE }.sortedByDescending { it.updatedAt }

/**
 * Which meta line a tile shows under its title, as a key in text.yaml's notebooks section:
 * the time for a notebook changed today, the weekday for one changed in the last six days,
 * and the date for anything older.
 */
fun metaKey(updated: LocalDate, today: LocalDate): String {
    val days = ChronoUnit.DAYS.between(updated, today)
    return when {
        days <= 0L -> "meta_today"
        days < 7L -> "meta_this_week"
        else -> "meta_dated"
    }
}
