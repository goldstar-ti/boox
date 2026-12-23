package com.tifunction.xo.muxlauncher.notes

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import java.io.IOException

/**
 * Notebook thumbnails, read from the Notes provider and scaled down to the tile. Kept in a
 * small cache keyed by notebook and change time, so paging back and forth does not read
 * them again, and a notebook written in since is read afresh.
 */
object Thumbnails {
    private val cache = LruCache<String, Bitmap>(48)

    /** The thumbnail at about [widthPx] wide, or null if Notes has none. Blocks, so call it off the main thread. */
    fun load(resolver: ContentResolver, notebook: Notebook, widthPx: Int): Bitmap? {
        val key = "${notebook.id}/${notebook.updatedAt}"
        cache.get(key)?.let { return it }
        return try {
            val uri = BooxNotes.thumbnailUri(notebook)
            // Read the size first, then decode at the largest power of two that still covers the tile.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            // This pass only fills in the size: decodeStream gives back null by design.
            val stream = resolver.openInputStream(uri) ?: return null
            stream.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0) return null
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= widthPx) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                ?.also { cache.put(key, it) }
        } catch (e: IOException) {
            null
        } catch (e: RuntimeException) {
            // SecurityException or a provider that changed.
            null
        }
    }
}
