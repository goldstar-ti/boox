package com.tifunction.xo.muxlauncher.notes

import android.content.ComponentName
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import org.json.JSONObject
import java.util.UUID

/**
 * The routes into the Boox Notes app. Boox publishes no API for it: these were read from the
 * app's own code and tried with adb on 14 Dec 2026. See "Boox Notes app" in the design
 * README. A Notes update can change any of them, so each call fails softly.
 */
object BooxNotes {
    const val PACKAGE = "com.onyx.android.note"

    // The notebook table. The provider asks for no permission.
    private val notebooks: Uri = Uri.parse("content://com.onyx.android.sdk.note.ContentProvider/NoteModel")

    // A notebook's thumbnail, the PNG the Notes library shows, served read-only by the same
    // provider (NoteShapeDatabaseContentProvider.openFile, pattern NoteThumbnail/*).
    fun thumbnailUri(notebook: Notebook): Uri =
        Uri.parse("content://com.onyx.android.sdk.note.ContentProvider/NoteThumbnail/${notebook.id}")

    private val columns = arrayOf(
        "uniqueId", "parentUniqueId", "title", "type", "pageCount", "createdAt", "updatedAt", "status", "favorite",
    )

    /** Every row of the table, or null if the provider cannot be read (Notes missing or changed). */
    fun list(resolver: ContentResolver): List<Notebook>? = try {
        resolver.query(notebooks, columns, null, null, null)?.use { cursor ->
            val rows = ArrayList<Notebook>(cursor.count)
            // Columns are looked up by name, so a change in their order does no harm.
            val id = cursor.getColumnIndexOrThrow("uniqueId")
            val parent = cursor.getColumnIndexOrThrow("parentUniqueId")
            val title = cursor.getColumnIndexOrThrow("title")
            val type = cursor.getColumnIndexOrThrow("type")
            val pages = cursor.getColumnIndexOrThrow("pageCount")
            val created = cursor.getColumnIndexOrThrow("createdAt")
            val updated = cursor.getColumnIndexOrThrow("updatedAt")
            val status = cursor.getColumnIndexOrThrow("status")
            val favorite = cursor.getColumnIndexOrThrow("favorite")
            while (cursor.moveToNext()) {
                rows += Notebook(
                    id = cursor.getString(id) ?: continue,
                    parentId = cursor.getString(parent)?.takeIf { it.isNotEmpty() },
                    title = cursor.getString(title).orEmpty(),
                    type = cursor.getInt(type),
                    pageCount = cursor.getInt(pages),
                    createdAt = cursor.getLong(created),
                    updatedAt = cursor.getLong(updated),
                    status = cursor.getInt(status),
                    favorite = cursor.getInt(favorite),
                )
            }
            rows
        }
    } catch (e: RuntimeException) {
        // SecurityException, IllegalArgumentException for a missing column, and the like.
        null
    }

    /** Opens a notebook in the Notes editor by its ID. */
    fun openIntent(notebook: Notebook): Intent =
        Intent()
            .setComponent(ComponentName(PACKAGE, "$PACKAGE.note.ui.OpenNoteByDocIdActivity"))
            .putExtra("note_document_id", notebook.id)
            .putExtra("note_title", notebook.title)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /**
     * Opens the Notes app's new notebook screen with [title] filled in, in the folder
     * [folderId] or the root folder. The owner picks the template there and taps Create.
     */
    fun createIntent(title: String, folderId: String? = null): Intent {
        // The app reads this with fastjson, so the keys are the bean's field names.
        val bean = JSONObject().put("title", title).put("create", true)
        if (folderId != null) bean.put("parentUniqueId", folderId)
        return Intent()
            .setComponent(ComponentName(PACKAGE, "$PACKAGE.note.ui.ScribbleActivity"))
            .putExtra("OPEN_NOTE_BEAN", bean.toString())
            .putExtra("CREATE_NOTE_INTENT_ID", UUID.randomUUID().toString())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
