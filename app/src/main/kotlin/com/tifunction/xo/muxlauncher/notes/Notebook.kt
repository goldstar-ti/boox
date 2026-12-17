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

// Values read from the Notes code on 16 Dec 2026 (NoteModel, FolderStatus, NoteFavoriteMode).
// type: 0 is a folder, 1 a notebook. status: 1 is in use, 0 is in the recycle bin, 2 is
// deleted for good. favorite: 1 is a favourite. The Notes library shows only status 1.
const val FOLDER_TYPE = 0
const val NOTEBOOK_TYPE = 1
const val STATUS_IN_USE = 1

private fun List<Notebook>.inUse() = filter { it.status == STATUS_IN_USE }

/** Notebooks in every folder, most recently changed first, as the Notes library sorts by default. */
fun recentFirst(rows: List<Notebook>): List<Notebook> =
    rows.inUse().filter { it.type == NOTEBOOK_TYPE }.sortedByDescending { it.updatedAt }

/** The notebooks marked as favourites in Notes, in every folder, most recent first. */
fun favourites(rows: List<Notebook>): List<Notebook> = recentFirst(rows).filter { it.favorite == 1 }

/**
 * What one folder holds: its folders by name, then its notebooks, most recent first.
 * [folderId] null is the root folder.
 */
fun folderContents(rows: List<Notebook>, folderId: String?): List<Notebook> {
    val inside = rows.inUse().filter { it.parentId == folderId }
    return inside.filter { it.type == FOLDER_TYPE }.sortedBy { it.title.lowercase() } +
        inside.filter { it.type == NOTEBOOK_TYPE }.sortedByDescending { it.updatedAt }
}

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
