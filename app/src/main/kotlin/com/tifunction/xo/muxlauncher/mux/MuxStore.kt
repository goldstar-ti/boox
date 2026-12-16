package com.tifunction.xo.muxlauncher.mux

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Where the launcher stands with Mux. */
enum class MuxStatus {
    /** mux.local.yaml is not on the tablet, so there is nowhere to connect to. */
    NotSetUp,

    /** Mux wants the owner to sign in. */
    SignedOut,

    /** The last sync worked. */
    Synced,

    /** The last sync failed (no network, the gateway said no). The saved copy is shown. */
    Offline,
}

/**
 * The Mux lists the widgets show, and the saved copy of each. Lists are saved in the app's
 * private files after every sync (config.yaml mux.offline: saved_copy), so the widgets have
 * something to show with no network and straight after the tablet starts.
 *
 * The state is Compose state, so a widget that reads a list redraws when a sync changes it.
 * It is only changed on the main thread; the network work runs on the IO dispatcher.
 */
class MuxStore(private val filesDir: File) {
    private val folder = File(filesDir, "mux")
    private val sessionFile = File(folder, "session")
    private val syncedFile = File(folder, "synced")

    val lists = mutableStateMapOf<String, List<MuxItem>>()
    var status by mutableStateOf(MuxStatus.NotSetUp)
        private set
    var syncedAt by mutableStateOf<LocalDateTime?>(null)
        private set
    var signingIn by mutableStateOf(false)
        private set

    private var local: MuxLocal? = null

    /** Reads mux.local.yaml and the saved lists. Called once when the launcher starts. */
    suspend fun open() {
        val (read, saved, synced) = withContext(Dispatchers.IO) {
            folder.mkdirs()
            val read = try {
                readMuxLocal(filesDir)
            } catch (e: Exception) {
                Log.w(TAG, "mux.local.yaml could not be read: $e")
                null
            }
            val saved = read?.lists?.keys.orEmpty().mapNotNull { key ->
                val file = File(folder, "$key.json")
                if (!file.exists()) null else runCatching { key to parseMuxPage(file.readText()) }.getOrNull()
            }
            val synced = syncedFile.takeIf { it.exists() }?.readText()?.trim()?.toLongOrNull()
            Triple(read, saved, synced)
        }
        local = read
        lists.putAll(saved)
        syncedAt = synced?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault()) }
        status = when {
            read == null -> MuxStatus.NotSetUp
            !sessionFile.exists() -> MuxStatus.SignedOut
            else -> MuxStatus.Offline
        }
    }

    /** Fetches every list mux.local.yaml names. Does nothing until the owner has signed in. */
    suspend fun sync() {
        val local = local ?: return
        if (status == MuxStatus.SignedOut) return
        val client = MuxClient(local)

        val result = withContext(Dispatchers.IO) {
            var cookie = sessionFile.takeIf { it.exists() }?.readText()?.trim() ?: return@withContext SyncResult.SignedOut
            val fetched = HashMap<String, List<MuxItem>>()
            for ((key, path) in local.lists) {
                when (val answer = client.get(fillDates(path, java.time.LocalDate.now()), cookie)) {
                    is MuxAnswer.Ok -> {
                        // Mux renews the cookie now and then. Keep the newest one.
                        answer.newCookie?.let { cookie = it; sessionFile.writeText(it) }
                        val items = runCatching { parseMuxPage(answer.body) }.getOrElse {
                            Log.w(TAG, "List $key did not parse: $it")
                            return@withContext SyncResult.Failed
                        }
                        File(folder, "$key.json").writeText(answer.body)
                        fetched[key] = items
                    }
                    MuxAnswer.SignedOut -> return@withContext SyncResult.SignedOut
                    is MuxAnswer.Failed -> {
                        Log.w(TAG, "Sync stopped at $key: ${answer.why}")
                        return@withContext SyncResult.Failed
                    }
                }
            }
            syncedFile.writeText(System.currentTimeMillis().toString())
            SyncResult.Synced(fetched)
        }

        when (result) {
            is SyncResult.Synced -> {
                lists.putAll(result.lists)
                syncedAt = LocalDateTime.now()
                status = MuxStatus.Synced
            }
            SyncResult.SignedOut -> {
                withContext(Dispatchers.IO) { sessionFile.delete() }
                status = MuxStatus.SignedOut
            }
            SyncResult.Failed -> status = MuxStatus.Offline
        }
    }

    /**
     * One sign-in attempt, then a sync. Returns false for a wrong name or password, or no
     * network. Only the cookie is kept: the password is not saved anywhere.
     */
    suspend fun signIn(user: String, password: String): SignInResult {
        val local = local ?: return SignInResult.Unreachable
        signingIn = true
        val answer = withContext(Dispatchers.IO) { MuxClient(local).signIn(user, password) }
        signingIn = false
        val cookie = when (answer) {
            is MuxAnswer.Ok -> answer.newCookie ?: return SignInResult.Refused
            MuxAnswer.SignedOut -> return SignInResult.Refused
            is MuxAnswer.Failed -> {
                Log.w(TAG, "Sign-in failed: ${answer.why}")
                return if (answer.gateway) SignInResult.Gateway else SignInResult.Unreachable
            }
        }
        withContext(Dispatchers.IO) { sessionFile.writeText(cookie) }
        status = MuxStatus.Offline
        sync()
        return SignInResult.Done
    }

    /** The list for [key], or null when mux.local.yaml does not name it. */
    fun list(key: String): List<MuxItem>? = if (local?.lists?.containsKey(key) == true) lists[key].orEmpty() else null

    private sealed interface SyncResult {
        data class Synced(val lists: Map<String, List<MuxItem>>) : SyncResult
        data object SignedOut : SyncResult
        data object Failed : SyncResult
    }

    private companion object {
        const val TAG = "MuxStore"
    }
}

/**
 * How a sign-in ended. Only [Refused] means Mux checked the password and said no; the
 * other two mean the password never reached Mux, so they do not count towards the lock.
 */
enum class SignInResult { Done, Refused, Gateway, Unreachable }

val LocalMux = staticCompositionLocalOf<MuxStore> { error("MuxStore is missing above this component") }
