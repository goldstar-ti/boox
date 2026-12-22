package com.tifunction.xo.muxlauncher.mux

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import java.io.File
import java.time.Instant
import java.time.LocalDate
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
    private val dayFile = File(folder, "today-day.json")
    private val comingFile = File(folder, "today-coming.json")
    private val checkinsFile = File(folder, "checkins-today.json")
    private val habitsFile = File(folder, "checkins-habits.json")

    val lists = mutableStateMapOf<String, List<MuxItem>>()

    /** Today from Mux's Today module, or null when mux.local.yaml has no today routes or nothing has synced. */
    var day by mutableStateOf<MuxDay?>(null)
        private set

    /** The coming days from Mux's Today module, or null like [day]. */
    var coming by mutableStateOf<MuxComing?>(null)
        private set

    /** The day's check-ins, or null when mux.local.yaml has no check-ins today route or nothing has synced. */
    var checkins by mutableStateOf<MuxCheckins?>(null)
        private set

    /** The habits of the last weeks, or null like [checkins]. */
    var habits by mutableStateOf<MuxHabits?>(null)
        private set
    var status by mutableStateOf(MuxStatus.NotSetUp)
        private set
    var syncedAt by mutableStateOf<LocalDateTime?>(null)
        private set
    var signingIn by mutableStateOf(false)
        private set

    /**
     * A line for the owner after a tick did not go through, as a key in text.yaml's mux
     * group, or null. Shown where the sync time goes, until the next tick or sync.
     */
    var notice by mutableStateOf<String?>(null)
        private set

    // Items with a tick on its way to Mux, so a second tap does not send it twice.
    private val changing = mutableStateMapOf<Long, Boolean>()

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
        val (savedDay, savedComing) = withContext(Dispatchers.IO) {
            val routes = read?.today
            Pair(
                dayFile.takeIf { routes?.day?.isNotEmpty() == true && it.exists() }?.let { runCatching { parseMuxDay(it.readText()) }.getOrNull() },
                comingFile.takeIf { routes?.coming?.isNotEmpty() == true && it.exists() }?.let { runCatching { parseMuxComing(it.readText()) }.getOrNull() },
            )
        }
        val (savedCheckins, savedHabits) = withContext(Dispatchers.IO) {
            val routes = read?.checkins
            Pair(
                checkinsFile.takeIf { routes?.today?.isNotEmpty() == true && it.exists() }?.let { runCatching { parseMuxCheckins(it.readText()) }.getOrNull() },
                habitsFile.takeIf { routes?.habits?.isNotEmpty() == true && it.exists() }?.let { runCatching { parseMuxHabits(it.readText()) }.getOrNull() },
            )
        }
        local = read
        lists.putAll(saved)
        day = savedDay
        coming = savedComing
        checkins = savedCheckins
        habits = savedHabits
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
            // Mux's Today module and its check-ins, each read like a list and saved the same way.
            var fetchedDay: MuxDay? = null
            var fetchedComing: MuxComing? = null
            var fetchedCheckins: MuxCheckins? = null
            var fetchedHabits: MuxHabits? = null
            val routes = listOf(
                local.today.day to dayFile,
                local.today.coming to comingFile,
                local.checkins.today to checkinsFile,
                local.checkins.habits to habitsFile,
            )
            for ((path, file) in routes) {
                if (path.isEmpty()) continue
                when (val answer = client.get(path, cookie)) {
                    is MuxAnswer.Ok -> {
                        answer.newCookie?.let { cookie = it; sessionFile.writeText(it) }
                        val parsed = runCatching {
                            when (file) {
                                dayFile -> fetchedDay = parseMuxDay(answer.body)
                                comingFile -> fetchedComing = parseMuxComing(answer.body)
                                checkinsFile -> fetchedCheckins = parseMuxCheckins(answer.body)
                                else -> fetchedHabits = parseMuxHabits(answer.body)
                            }
                        }
                        if (parsed.isFailure) {
                            Log.w(TAG, "Today route $path did not parse: ${parsed.exceptionOrNull()}")
                            return@withContext SyncResult.Failed
                        }
                        file.writeText(answer.body)
                    }
                    MuxAnswer.SignedOut -> return@withContext SyncResult.SignedOut
                    is MuxAnswer.Failed -> {
                        Log.w(TAG, "Sync stopped at $path: ${answer.why}")
                        return@withContext SyncResult.Failed
                    }
                }
            }
            syncedFile.writeText(System.currentTimeMillis().toString())
            SyncResult.Synced(fetched, fetchedDay, fetchedComing, fetchedCheckins, fetchedHabits)
        }

        when (result) {
            is SyncResult.Synced -> {
                lists.putAll(result.lists)
                result.day?.let { day = it }
                result.coming?.let { coming = it }
                result.checkins?.let { checkins = it }
                result.habits?.let { habits = it }
                notice = null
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

    /** True when mux.local.yaml names the routes that tick a task done and undo it. */
    val canTick: Boolean
        get() = local?.actions?.let { it.close.isNotEmpty() && it.reopen.isNotEmpty() } == true &&
            status != MuxStatus.SignedOut && status != MuxStatus.NotSetUp

    /**
     * Ticks [item] done, or undoes the tick when [done] is false: one request to Mux, then
     * every list that holds the item shows the change, then a sync brings the lists up to
     * date. When Mux says no (the task needs a note or a file, say) the lists are left as
     * they were and [notice] says why.
     */
    suspend fun setDone(item: MuxItem, done: Boolean) {
        val local = local ?: return
        val id = item.id ?: return
        if (!canTick || changing[id] == true) return
        changing[id] = true
        notice = null
        val actions = local.actions
        val answer = withContext(Dispatchers.IO) {
            val cookie = sessionFile.takeIf { it.exists() }?.readText()?.trim() ?: return@withContext MuxAnswer.SignedOut
            val client = MuxClient(local)
            if (done) {
                client.postJson(actions.close.replace("{id}", "$id"), cookie, actions.closeBody)
            } else {
                client.postJson(actions.reopen.replace("{id}", "$id"), cookie, emptyMap())
            }
        }
        changing.remove(id)
        when (answer) {
            is MuxAnswer.Ok -> {
                val closedAt = if (done) Instant.now().toString() else null
                for ((key, items) in lists.toMap()) {
                    if (items.any { it.id == id }) {
                        lists[key] = items.map { if (it.id == id) it.copy(closedAt = closedAt, doneToday = done) else it }
                    }
                }
                sync()
            }
            MuxAnswer.SignedOut -> {
                withContext(Dispatchers.IO) { sessionFile.delete() }
                status = MuxStatus.SignedOut
            }
            is MuxAnswer.Failed -> {
                Log.w(TAG, "Tick on $id not sent: ${answer.why}")
                notice = if (answer.refused) "tick_refused" else "tick_offline"
            }
        }
    }

    /** True when mux.local.yaml names the route that makes a new item, and the launcher is signed in. */
    val canCreate: Boolean
        get() = local?.actions?.create?.isNotEmpty() == true && status != MuxStatus.SignedOut && status != MuxStatus.NotSetUp

    /** True when mux.local.yaml names the route that adds a line to the Inbox, and the launcher is signed in. */
    val canCapture: Boolean
        get() = local?.actions?.capture?.isNotEmpty() == true && status != MuxStatus.SignedOut && status != MuxStatus.NotSetUp

    /**
     * Makes a task in Mux called [title], due on [due] (or with no date) and picked for today
     * when [pick] is on. One request, never repeated by itself, so a slow network cannot make
     * the task twice. A sync follows, so the new task shows in the lists.
     */
    suspend fun addTask(title: String, due: LocalDate?, pick: Boolean): AddResult {
        val local = local ?: return AddResult.Offline
        if (!canCreate) return AddResult.Offline
        val fields = newTaskFields(title, due, pick, LocalDate.now(), local.actions.createBody)
        return afterAdd(send(local) { client, cookie -> client.postJson(local.actions.create, cookie, fields) })
    }

    /** Adds [text] as a line in Mux's Inbox, to be sorted there later. Like [addTask], one request and then a sync. */
    suspend fun capture(text: String): AddResult {
        val local = local ?: return AddResult.Offline
        if (!canCapture) return AddResult.Offline
        return afterAdd(send(local) { client, cookie -> client.postJson(local.actions.capture, cookie, mapOf("text" to text.trim())) })
    }

    // One request with the saved session, off the main thread.
    private suspend fun send(local: MuxLocal, call: (MuxClient, String) -> MuxAnswer): MuxAnswer = withContext(Dispatchers.IO) {
        val cookie = sessionFile.takeIf { it.exists() }?.readText()?.trim() ?: return@withContext MuxAnswer.SignedOut
        call(MuxClient(local), cookie)
    }

    private suspend fun afterAdd(answer: MuxAnswer): AddResult = when (answer) {
        is MuxAnswer.Ok -> {
            sync()
            AddResult.Added
        }
        MuxAnswer.SignedOut -> {
            withContext(Dispatchers.IO) { sessionFile.delete() }
            status = MuxStatus.SignedOut
            AddResult.SignedOut
        }
        is MuxAnswer.Failed -> {
            Log.w(TAG, "New item not added: ${answer.why}")
            if (answer.refused) AddResult.Refused(muxDetail(answer.why)) else AddResult.Offline
        }
    }

    /** True when mux.local.yaml names the check-ins route the routine widget reads. */
    val checkinsSetUp: Boolean get() = local?.checkins?.today?.isNotEmpty() == true

    /** True when mux.local.yaml names the habits route. */
    val habitsSetUp: Boolean get() = local?.checkins?.habits?.isNotEmpty() == true

    /**
     * The address of [card]'s page in Mux, to open in the browser: its own page, or the
     * check-ins page of mux.local.yaml for one with none yet. Null when there is neither.
     * The card's path is resolved against Mux's address as a browser resolves a link, so a
     * path from the server's root and one under Mux's base path both come out right.
     */
    fun checkinAddress(card: CheckinCard): String? {
        val local = local ?: return null
        val path = card.url.ifEmpty { local.checkins.page }
        if (path.isEmpty()) return null
        return runCatching { java.net.URL(java.net.URL(local.url + "/"), path).toString() }.getOrNull()
    }

    /** True when mux.local.yaml names the list [key]. */
    fun hasList(key: String): Boolean = local?.lists?.containsKey(key) == true

    /** The keys of every list mux.local.yaml names, for the dashboard's choice of list. Empty when μx is not set up. */
    val listKeys: List<String> get() = local?.lists?.keys?.toList().orEmpty()

    /** The list for [key], or null when mux.local.yaml does not name it. */
    fun list(key: String): List<MuxItem>? = if (local?.lists?.containsKey(key) == true) lists[key].orEmpty() else null

    private sealed interface SyncResult {
        data class Synced(
            val lists: Map<String, List<MuxItem>>,
            val day: MuxDay?,
            val coming: MuxComing?,
            val checkins: MuxCheckins?,
            val habits: MuxHabits?,
        ) : SyncResult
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
