package com.tifunction.xo.muxlauncher.ink

import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.util.concurrent.Executors

// One thread does every save, in the order the saves were asked for, so an older copy of a
// page can never land on top of a newer one. It belongs to the app, not to a screen, so a
// save still finishes when the owner leaves the Diary screen straight after a stroke.
private val writer = Executors.newSingleThreadExecutor()

/**
 * The diary pages written in the launcher: one file a day in [folder], named by the date,
 * such as 2026-12-17.ink. The folder is given by the caller, so a unit test can use a
 * temporary one.
 */
class InkStore(private val folder: File) {
    private fun file(date: LocalDate) = File(folder, "$date.ink")

    /** The page written for [date], or null when there is none or the file cannot be read. */
    fun read(date: LocalDate): InkPage? {
        val file = file(date)
        if (!file.isFile) return null
        return try {
            decodeInk(file.readText())
        } catch (e: IOException) {
            null
        }
    }

    /**
     * Saves [page] as the page for [date]. A page with no strokes removes the file, so the
     * day counts as not written. The page is written to a second file and renamed over the
     * first, so a write that is cut short does not leave half a page.
     */
    fun write(date: LocalDate, page: InkPage) {
        val file = file(date)
        if (page.strokes.isEmpty()) {
            file.delete()
            return
        }
        folder.mkdirs()
        val draft = File(folder, "$date.ink.new")
        draft.writeText(encodeInk(page))
        if (!draft.renameTo(file)) {
            file.delete()
            draft.renameTo(file)
        }
    }

    /** Saves [page] for [date] off the main thread, so writing is not held up. [onFailed] hears of a save that did not work. */
    fun writeLater(date: LocalDate, page: InkPage, onFailed: (IOException) -> Unit) {
        writer.execute {
            try {
                write(date, page)
            } catch (e: IOException) {
                onFailed(e)
            }
        }
    }

    /** The days that have a page. */
    fun dates(): Set<LocalDate> =
        folder.list().orEmpty()
            .filter { it.endsWith(".ink") }
            .mapNotNull { name -> runCatching { LocalDate.parse(name.removeSuffix(".ink")) }.getOrNull() }
            .toSet()
}
