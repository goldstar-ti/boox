package com.tifunction.xo.muxlauncher.notes

import com.tifunction.xo.muxlauncher.settings.StampEntry
import java.time.LocalDate

/** A diary page: the notebook for one day, found by its name. */
data class DiaryPage(val date: LocalDate, val notebook: Notebook)

/**
 * The diary pages among [rows]: notebooks in use whose name fits [pattern], newest day first.
 * If two notebooks claim one day, the one changed last wins.
 */
fun diaryPages(rows: List<Notebook>, pattern: String, stamps: List<StampEntry>): List<DiaryPage> =
    recentFirst(rows)
        .mapNotNull { book -> dateFromName(book.title, pattern, stamps)?.let { DiaryPage(it, book) } }
        .distinctBy { it.date }
        .sortedByDescending { it.date }

/** The ID of the folder called [name], or null for the root folder (an empty name, or no such folder). */
fun folderNamed(rows: List<Notebook>, name: String): String? =
    if (name.isEmpty()) null else rows.firstOrNull { it.type == FOLDER_TYPE && it.status == STATUS_IN_USE && it.title == name }?.id
