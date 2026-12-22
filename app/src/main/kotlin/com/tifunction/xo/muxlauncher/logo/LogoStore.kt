package com.tifunction.xo.muxlauncher.logo

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The id of the identity: built from code and type.yaml, never stored, never changed. */
const val IDENTITY_ID = "identity"

/** One named version of the logo. */
@Serializable
data class LogoVersion(val id: String, val name: String, val model: LogoModel)

/**
 * Every version the owner made, and which one the header draws ([live]). The identity is not
 * in [versions]: it is made fresh from the code each time, so the header follows type.yaml's
 * mu_weight and a launcher with no file draws exactly what it drew before the editor.
 */
@Serializable
data class LogoFile(val v: Int = 1, val live: String = IDENTITY_ID, val versions: List<LogoVersion> = emptyList()) {

    fun find(id: String): LogoVersion? = versions.firstOrNull { it.id == id }

    /** The live version's model, or the identity when the live one is missing. */
    fun liveModel(identity: LogoModel): LogoModel = find(live)?.model ?: identity

    /** The identity and the live version cannot be changed: the owner edits a copy. */
    fun locked(id: String): Boolean = id == IDENTITY_ID || id == live

    /** A copy of [model] named [name], added after the others. Returns the file and the new id. */
    fun duplicate(model: LogoModel, name: String): Pair<LogoFile, String> {
        val next = (versions.mapNotNull { it.id.removePrefix("v").toIntOrNull() }.maxOrNull() ?: 0) + 1
        val id = "v$next"
        return copy(versions = versions + LogoVersion(id, name.take(NAME_MAX), model)) to id
    }

    fun rename(id: String, name: String): LogoFile {
        val clean = name.trim().take(NAME_MAX)
        if (clean.isEmpty() || id == IDENTITY_ID) return this
        return copy(versions = versions.map { if (it.id == id) it.copy(name = clean) else it })
    }

    /** The version's new model. Refused for a locked version. */
    fun update(id: String, model: LogoModel): LogoFile =
        if (locked(id)) this else copy(versions = versions.map { if (it.id == id) it.copy(model = model) else it })

    /** Deletes a version. The live one and the identity cannot be deleted. */
    fun delete(id: String): LogoFile = if (locked(id)) this else copy(versions = versions.filter { it.id != id })

    fun makeLive(id: String): LogoFile = if (id == IDENTITY_ID || find(id) != null) copy(live = id) else this

    /** Back to the identity; the versions stay. */
    fun reset(): LogoFile = copy(live = IDENTITY_ID)

    companion object {
        /** The longest name, as μx allows. */
        const val NAME_MAX = 60
    }
}

// Unknown keys are skipped, so a file from a newer launcher still opens. Defaults are written,
// unlike dashboards.json, so the file shows every value of every design and reads on its own.
private val logoJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    prettyPrint = true
}

fun encodeLogo(file: LogoFile): String = logoJson.encodeToString(LogoFile.serializer(), file)

fun decodeLogo(text: String): LogoFile = logoJson.decodeFromString(LogoFile.serializer(), text)

/**
 * The logo versions, kept in logo.json in the app's own folder, as DashboardStore keeps the
 * dashboards: Compose state for the whole app, so the header redraws the moment a version goes
 * live, and the file written whole through a temporary file. A file that cannot be read is set
 * aside as logo.json.bad and the identity is live again.
 */
object LogoStore {
    private const val FILE = "logo.json"

    private var loaded by mutableStateOf<LogoFile?>(null)

    fun all(context: Context): LogoFile = loaded ?: read(context).also { loaded = it }

    fun save(context: Context, file: LogoFile) {
        loaded = file
        runCatching {
            val temp = File(context.filesDir, "$FILE.tmp")
            temp.writeText(encodeLogo(file))
            if (!temp.renameTo(File(context.filesDir, FILE))) error("could not replace $FILE")
        }.onFailure { Log.w("Logo", "The logo versions could not be saved", it) }
    }

    private fun read(context: Context): LogoFile {
        val file = File(context.filesDir, FILE)
        if (!file.exists()) return LogoFile()
        return runCatching { decodeLogo(file.readText()) }.getOrElse {
            Log.w("Logo", "logo.json could not be read; it is kept as logo.json.bad", it)
            file.renameTo(File(context.filesDir, "$FILE.bad"))
            LogoFile()
        }
    }
}
