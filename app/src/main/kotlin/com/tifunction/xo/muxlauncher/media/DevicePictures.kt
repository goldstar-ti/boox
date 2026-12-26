package com.tifunction.xo.muxlauncher.media

import android.Manifest
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.MediaStore

/**
 * One picture as Android's media store lists it. [folder] is its folder from the top of the
 * tablet's storage, ending in "/", such as "Pictures/Screenshots/". [takenAt] and [modifiedAt]
 * are in milliseconds since 1970; [takenAt] is null when the picture does not say.
 */
data class PictureRow(
    val id: Long,
    val uri: String,
    val name: String,
    val folder: String,
    val mime: String,
    val takenAt: Long?,
    val modifiedAt: Long,
)

/**
 * The pictures on the tablet: screenshots, saved pictures and the calendar memo's pages. They
 * are read from the media store, Android's own index of the pictures in shared storage, so the
 * launcher reads no folder itself. Reading other apps' pictures needs the photos permission
 * (READ_MEDIA_IMAGES), which Android asks the owner for once.
 */
object DevicePictures {

    const val PERMISSION = Manifest.permission.READ_MEDIA_IMAGES

    fun allowed(context: Context): Boolean =
        context.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED

    /** Every picture the media store lists, newest first. A picture the store cannot read is left out. */
    fun all(resolver: ContentResolver): List<PictureRow> {
        val store = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val columns = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.RELATIVE_PATH,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_MODIFIED,
        )
        val rows = ArrayList<PictureRow>()
        resolver.query(store, columns, null, null, "${MediaStore.Images.Media.DATE_MODIFIED} DESC")?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                rows += PictureRow(
                    id = id,
                    uri = ContentUris.withAppendedId(store, id).toString(),
                    name = cursor.getString(1).orEmpty(),
                    folder = cursor.getString(2).orEmpty(),
                    mime = cursor.getString(3) ?: "image/*",
                    // DATE_TAKEN is in milliseconds and DATE_MODIFIED in seconds, as the media store keeps them.
                    takenAt = if (cursor.isNull(4)) null else cursor.getLong(4).takeIf { it > 0 },
                    modifiedAt = cursor.getLong(5) * 1000,
                )
            }
        }
        return rows
    }
}
