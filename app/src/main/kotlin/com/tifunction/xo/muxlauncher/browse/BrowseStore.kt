package com.tifunction.xo.muxlauncher.browse

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

/**
 * What the owner makes on the Browse page and the launcher keeps: views saved on the tablet
 * (views.json) and tags set by hand (tags.json), in [folder]. The app gives its own files
 * folder, which a reinstall over the top keeps; a test gives a temporary one. Each file is
 * written to a second file and renamed over the first, as InkStore does, so a write cut short
 * leaves the old copy whole.
 */
class BrowseStore(private val folder: File) {
    private val viewsFile get() = File(folder, "views.json")
    private val tagsFile get() = File(folder, "tags.json")
    private val viewList = ListSerializer(BrowseView.serializer())
    private val tagMap = MapSerializer(String.serializer(), HandTags.serializer())

    fun views(): List<BrowseView> = readOr(viewsFile, emptyList()) { json.decodeFromString(viewList, it) }

    fun saveViews(views: List<BrowseView>) = write(viewsFile, json.encodeToString(viewList, views))

    fun tags(): Map<String, HandTags> = readOr(tagsFile, emptyMap()) { json.decodeFromString(tagMap, it) }

    fun saveTags(tags: Map<String, HandTags>) = write(tagsFile, json.encodeToString(tagMap, tags.filterValues { it != HandTags() }))

    // A file that is missing, cannot be read or does not parse counts as empty, so a damaged
    // file costs the saved views, not the launcher.
    private fun <T> readOr(file: File, empty: T, decode: (String) -> T): T {
        if (!file.isFile) return empty
        return try {
            decode(file.readText())
        } catch (e: IOException) {
            empty
        } catch (e: IllegalArgumentException) {
            empty
        }
    }

    private fun write(file: File, text: String) {
        folder.mkdirs()
        val draft = File(folder, file.name + ".new")
        draft.writeText(text)
        if (!draft.renameTo(file)) {
            file.delete()
            draft.renameTo(file)
        }
    }
}
