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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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

    private val snapshotFile = File(folder, "snapshot.json")
    private val outbox = MuxOutbox(File(folder, "outbox.json"))

    // The lists as Mux last sent them. The widgets read them through list(), which adds the changes waiting to be sent.
    private val lists = mutableStateMapOf<String, List<MuxItem>>()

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
     * A line for the owner when Mux refused a change or its API is one the launcher cannot
     * read, or null. Shown where the sync time goes, until the next sync that goes through.
     */
    var notice by mutableStateOf<MuxNotice?>(null)
        private set

    /** The changes waiting to be sent, as the outbox holds them. */
    private var pending by mutableStateOf<List<PendingWrite>>(emptyList())

    // The waiting changes a sync has already failed to send. Only these are marked on their
    // rows: with a network a change is gone in a moment, and marking it would redraw the row twice.
    private var unsent by mutableStateOf<Set<Long>>(emptySet())

    // True when a session cookie is saved.
    private var hasSession by mutableStateOf(false)

    // True once Mux has answered 401 to the device token. The session cookie is used in its place until the launcher starts again.
    @Volatile
    private var tokenRefused = false

    // True once the API has said it is a version this launcher reads. Asked once each time the launcher starts.
    private var versionChecked = false

    // One sync at a time, so a change is never sent by two of them.
    private val syncing = Mutex()

    // How each Inbox line that left the outbox ended, by its key, for capture() to read.
    private val captured = HashMap<Long, AddResult>()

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
            val saved = read?.let { it.lists.keys + it.api.listKeys }.orEmpty().mapNotNull { key ->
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
        // The saved snapshot is newer than any list saved on its own by an earlier version.
        val snapshot = withContext(Dispatchers.IO) {
            snapshotFile.takeIf { read?.api?.snapshot?.isNotEmpty() == true && it.exists() }?.let { runCatching { parseMuxSnapshot(it.readText()) }.getOrNull() }
        }
        val (waiting, session) = withContext(Dispatchers.IO) { outbox.all() to sessionFile.exists() }
        pending = waiting
        unsent = waiting.map { it.key }.toSet()
        hasSession = session
        local = read
        lists.putAll(saved)
        snapshot?.let { lists.putAll(it.lists) }
        day = snapshot?.day ?: savedDay
        coming = snapshot?.coming ?: savedComing
        checkins = savedCheckins
        habits = savedHabits
        syncedAt = synced?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault()) }
        status = when {
            read == null -> MuxStatus.NotSetUp
            !session && read.token.isEmpty() -> MuxStatus.SignedOut
            else -> MuxStatus.Offline
        }
    }

    /**
     * Sends the changes waiting in the outbox, then fetches everything again. Does nothing
     * until there is a session cookie or a device token to show Mux.
     */
    suspend fun sync() = syncing.withLock {
        val local = local ?: return@withLock
        if (status == MuxStatus.SignedOut) return@withLock
        val client = MuxClient(local)

        // Nothing is sent to an API of another version: it may read a change differently.
        val version = withContext(Dispatchers.IO) { checkVersion(local, client) }
        if (version != null) {
            unsent = pending.map { it.key }.toSet()
            return@withLock finish(version, refused = null)
        }

        val report = withContext(Dispatchers.IO) {
            sendOutbox(outbox, refusedMeansDone = local.api.act.isNotEmpty()) { send(local, client, it) }
        }
        val refused = applyReport(report)
        when (report.stoppedBy) {
            null -> finish(withContext(Dispatchers.IO) { fetch(local, client) }, refused)
            MuxAnswer.SignedOut -> finish(SyncResult.SignedOut, refused)
            else -> {
                Log.w(TAG, "Outbox stopped: ${(report.stoppedBy as? MuxAnswer.Failed)?.why}")
                finish(SyncResult.Failed, refused)
            }
        }
    }

    // Null when the API can be used (or none is set up), else how the sync ends.
    private fun checkVersion(local: MuxLocal, client: MuxClient): SyncResult? {
        if (versionChecked || local.api.about.isEmpty()) return null
        return when (val answer = callApi(local) { client.get(local.api.about, it) }) {
            is MuxAnswer.Ok -> {
                val version = runCatching { parseMuxAbout(answer.body).api }.getOrDefault(0)
                if (version != MUX_API_VERSION) return SyncResult.OtherVersion
                versionChecked = true
                null
            }
            MuxAnswer.SignedOut -> SyncResult.SignedOut
            is MuxAnswer.Failed -> {
                Log.w(TAG, "Sync stopped at the API's version: ${answer.why}")
                SyncResult.Failed
            }
        }
    }

    // One waiting change as a request: through the API when mux.local.yaml names its route, else through the older one.
    private fun send(local: MuxLocal, client: MuxClient, write: PendingWrite): MuxAnswer {
        val api = local.api
        val actions = local.actions
        if (write.action == PendingWrite.CAPTURE) {
            val body = mapOf("text" to write.text)
            return if (api.capture.isNotEmpty()) callApi(local) { client.postJson(api.capture, it, body) }
            else callSession { client.postJson(actions.capture, it, body) }
        }
        if (api.act.isNotEmpty()) {
            val path = api.act.replace("{id}", "${write.item}").replace("{action}", write.action)
            return callApi(local) { client.postJson(path, it, emptyMap()) }
        }
        return if (write.action == PendingWrite.DONE) {
            callSession { client.postJson(actions.close.replace("{id}", "${write.item}"), it, actions.closeBody) }
        } else {
            callSession { client.postJson(actions.reopen.replace("{id}", "${write.item}"), it, emptyMap()) }
        }
    }

    // Shows what sending the outbox did. Gives back a notice when Mux refused something.
    private fun applyReport(report: OutboxReport): MuxNotice? {
        // The change goes into the lists before it leaves pending, so the row does not flick back in between.
        for (write in report.sent) {
            if (write.item == null) captured[write.key] = AddResult.Added
            for ((key, items) in lists.toMap()) {
                if (items.any { it.id == write.item }) lists[key] = items.map { if (it.id == write.item) it.after(write) else it }
            }
        }
        var notice: MuxNotice? = null
        for ((write, answer) in report.refused) {
            Log.w(TAG, "Mux refused ${write.action} on ${write.item}: ${answer.why}")
            if (write.item == null) captured[write.key] = AddResult.Refused(muxDetail(answer.why))
            notice = if (write.item == null) MuxNotice("capture_refused", mapOf("text" to write.text)) else MuxNotice("tick_refused")
        }
        pending = outbox.all()
        unsent = pending.map { it.key }.toSet()
        return notice
    }

    // Everything the screens show: the snapshot when the API is set up, then the lists and routes it does not cover.
    private fun fetch(local: MuxLocal, client: MuxClient): SyncResult {
        val fetched = HashMap<String, List<MuxItem>>()
        var fetchedDay: MuxDay? = null
        var fetchedComing: MuxComing? = null
        var fetchedCheckins: MuxCheckins? = null
        var fetchedHabits: MuxHabits? = null

        val usesApi = local.api.snapshot.isNotEmpty()
        if (usesApi) {
            when (val answer = callApi(local) { client.get(snapshotPath(local.api), it) }) {
                is MuxAnswer.Ok -> {
                    val snapshot = runCatching { parseMuxSnapshot(answer.body) }.getOrElse {
                        Log.w(TAG, "The snapshot did not parse: $it")
                        return SyncResult.Failed
                    }
                    if (snapshot.api != MUX_API_VERSION) return SyncResult.OtherVersion
                    if (snapshot.unknown.isNotEmpty()) Log.w(TAG, "Mux has no list called ${snapshot.unknown}")
                    snapshotFile.writeText(answer.body)
                    fetched.putAll(snapshot.lists)
                    fetchedDay = snapshot.day
                    fetchedComing = snapshot.coming
                }
                MuxAnswer.SignedOut -> return SyncResult.SignedOut
                is MuxAnswer.Failed -> {
                    Log.w(TAG, "Sync stopped at the snapshot: ${answer.why}")
                    return SyncResult.Failed
                }
            }
        }

        // The routes only the session cookie reaches: a path, and what to do with its answer.
        val rest = buildList<Pair<String, (String) -> Unit>> {
            for ((key, path) in local.lists) {
                if (key in local.api.listKeys) continue
                add(fillDates(path, LocalDate.now()) to { body ->
                    fetched[key] = parseMuxPage(body)
                    File(folder, "$key.json").writeText(body)
                })
            }
            if (!usesApi) {
                add(local.today.day to { body -> fetchedDay = parseMuxDay(body); dayFile.writeText(body) })
                add(local.today.coming to { body -> fetchedComing = parseMuxComing(body); comingFile.writeText(body) })
            }
            add(local.checkins.today to { body -> fetchedCheckins = parseMuxCheckins(body); checkinsFile.writeText(body) })
            add(local.checkins.habits to { body -> fetchedHabits = parseMuxHabits(body); habitsFile.writeText(body) })
        }.filter { (path, _) -> path.isNotEmpty() }

        var needsSession = false
        for ((path, take) in rest) {
            when (val answer = callSession { client.get(path, it) }) {
                is MuxAnswer.Ok -> runCatching { take(answer.body) }.onFailure {
                    Log.w(TAG, "$path did not parse: $it")
                    return SyncResult.Failed
                }
                MuxAnswer.SignedOut -> {
                    // With the API the snapshot is here already, so only these lists stay as they were.
                    if (!usesApi) return SyncResult.SignedOut
                    needsSession = true
                    break
                }
                is MuxAnswer.Failed -> {
                    Log.w(TAG, "Sync stopped at $path: ${answer.why}")
                    return SyncResult.Failed
                }
            }
        }
        syncedFile.writeText(System.currentTimeMillis().toString())
        return SyncResult.Synced(fetched, fetchedDay, fetchedComing, fetchedCheckins, fetchedHabits, needsSession)
    }

    private suspend fun finish(result: SyncResult, refused: MuxNotice?) {
        when (result) {
            is SyncResult.Synced -> {
                lists.putAll(result.lists)
                result.day?.let { day = it }
                result.coming?.let { coming = it }
                result.checkins?.let { checkins = it }
                result.habits?.let { habits = it }
                if (result.needsSession) loseSession()
                notice = refused ?: if (result.needsSession) MuxNotice("session_needed") else null
                syncedAt = LocalDateTime.now()
                status = MuxStatus.Synced
            }
            SyncResult.SignedOut -> {
                loseSession()
                status = MuxStatus.SignedOut
                refused?.let { notice = it }
            }
            SyncResult.OtherVersion -> {
                status = MuxStatus.Offline
                notice = MuxNotice("api_version")
            }
            SyncResult.Failed -> {
                status = MuxStatus.Offline
                refused?.let { notice = it }
            }
        }
    }

    // A request to one of the API's routes, with the device token when there is one. A token Mux
    // turns down gives way to the session cookie.
    private fun callApi(local: MuxLocal, call: (MuxKey) -> MuxAnswer): MuxAnswer {
        if (local.token.isNotEmpty() && !tokenRefused) {
            val answer = call(MuxKey.Token(local.token))
            if (answer != MuxAnswer.SignedOut) return answer
            Log.w(TAG, "Mux did not accept the device token")
            tokenRefused = true
        }
        return callSession(call)
    }

    // A request with the session cookie. Mux renews the cookie now and then, and the newest one is kept.
    private fun callSession(call: (MuxKey) -> MuxAnswer): MuxAnswer {
        val cookie = sessionFile.takeIf { it.exists() }?.readText()?.trim() ?: return MuxAnswer.SignedOut
        val answer = call(MuxKey.Cookie(cookie))
        if (answer is MuxAnswer.Ok) answer.newCookie?.let { sessionFile.writeText(it) }
        return answer
    }

    private suspend fun loseSession() {
        withContext(Dispatchers.IO) { sessionFile.delete() }
        hasSession = false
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
        hasSession = true
        status = MuxStatus.Offline
        sync()
        return SignInResult.Done
    }

    private val signedIn: Boolean get() = status != MuxStatus.SignedOut && status != MuxStatus.NotSetUp

    /** True when mux.local.yaml names the routes that tick a task done and undo it. */
    val canTick: Boolean
        get() = signedIn && local?.let { it.api.act.isNotEmpty() || it.actions.close.isNotEmpty() && it.actions.reopen.isNotEmpty() } == true

    /**
     * Ticks [item] done, or undoes the tick when [done] is false. The change goes into the
     * outbox, so the row shows it at once, and a sync sends it. With no network it waits there
     * for the next sync. When Mux refuses it (the task needs a note or a file, say) the row
     * goes back to what it was and [notice] says why.
     */
    suspend fun setDone(item: MuxItem, done: Boolean) {
        val id = item.id ?: return
        // A second tap while the first is on its way does nothing.
        if (!canTick || syncing.isLocked && pending.any { it.item == id }) return
        pending = withContext(Dispatchers.IO) {
            outbox.addAction(if (done) PendingWrite.DONE else PendingWrite.REOPEN, id)
            outbox.all()
        }
        sync()
    }

    /** True when a change to [item] could not be sent yet, for its row to say so. */
    fun isWaiting(item: MuxItem): Boolean = item.id != null && pending.any { it.item == item.id && it.key in unsent }

    /** True when mux.local.yaml names the route that makes a new item, and there is a session to use it with. */
    val canCreate: Boolean
        get() = signedIn && hasSession && local?.actions?.create?.isNotEmpty() == true

    /**
     * True when the launcher reaches Mux with its device token but has no session, which a new
     * task still needs: Mux's API has no route for one yet.
     */
    val createNeedsSession: Boolean
        get() = signedIn && !hasSession && local?.actions?.create?.isNotEmpty() == true

    /** True when mux.local.yaml names the route that adds a line to the Inbox, and the launcher can use it. */
    val canCapture: Boolean
        get() = signedIn && local?.let { it.api.capture.isNotEmpty() || it.actions.capture.isNotEmpty() && hasSession } == true

    /**
     * Makes a task in Mux called [title], due on [due] (or with no date) and picked for today
     * when [pick] is on. One request, never repeated by itself, so a slow network cannot make
     * the task twice. A sync follows, so the new task shows in the lists.
     */
    suspend fun addTask(title: String, due: LocalDate?, pick: Boolean): AddResult {
        val local = local ?: return AddResult.Offline
        if (!canCreate) return AddResult.Offline
        val fields = newTaskFields(title, due, pick, LocalDate.now(), local.actions.createBody)
        val answer = withContext(Dispatchers.IO) { callSession { MuxClient(local).postJson(local.actions.create, it, fields) } }
        return when (answer) {
            is MuxAnswer.Ok -> {
                sync()
                AddResult.Added
            }
            MuxAnswer.SignedOut -> {
                loseSession()
                // The device token still reads and ticks without a session.
                if (local.token.isEmpty() || tokenRefused) status = MuxStatus.SignedOut
                AddResult.SignedOut
            }
            is MuxAnswer.Failed -> {
                Log.w(TAG, "New item not added: ${answer.why}")
                if (answer.refused) AddResult.Refused(muxDetail(answer.why)) else AddResult.Offline
            }
        }
    }

    /**
     * Adds [text] as a line in Mux's Inbox, to be sorted there later. With no network it waits
     * in the outbox. If Mux took the line and its answer was lost, it is sent again and the
     * Inbox has it twice: Mux has no way yet to know the two are one, and a line twice is
     * better than a line lost.
     */
    suspend fun capture(text: String): AddResult {
        if (!canCapture) return AddResult.Offline
        val key = withContext(Dispatchers.IO) { outbox.addCapture(text.trim()) }
        pending = outbox.all()
        sync()
        return captured.remove(key) ?: AddResult.Queued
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

    /** True when mux.local.yaml names the list [key], in its own right or as part of the snapshot. */
    fun hasList(key: String): Boolean = key in listKeys

    /** The keys of every list mux.local.yaml names, for the dashboard's choice of list. Empty when μx is not set up. */
    val listKeys: List<String> get() = local?.let { it.lists.keys + it.api.listKeys }?.toList().orEmpty()

    /** The list for [key] with the changes still to be sent, or null when mux.local.yaml does not name it. */
    fun list(key: String): List<MuxItem>? = if (hasList(key)) withPending(lists[key].orEmpty(), pending) else null

    private sealed interface SyncResult {
        /** [needsSession]: the snapshot came, and a list outside it needs a sign-in. */
        data class Synced(
            val lists: Map<String, List<MuxItem>>,
            val day: MuxDay?,
            val coming: MuxComing?,
            val checkins: MuxCheckins?,
            val habits: MuxHabits?,
            val needsSession: Boolean,
        ) : SyncResult
        data object SignedOut : SyncResult

        /** Mux's API is a version this launcher does not read. */
        data object OtherVersion : SyncResult
        data object Failed : SyncResult
    }

    private companion object {
        const val TAG = "MuxStore"
    }
}

/** A line for the owner: a key in text.yaml's mux group and the values for its placeholders. */
data class MuxNotice(val key: String, val values: Map<String, String> = emptyMap())

/**
 * How a sign-in ended. Only [Refused] means Mux checked the password and said no; the
 * other two mean the password never reached Mux, so they do not count towards the lock.
 */
enum class SignInResult { Done, Refused, Gateway, Unreachable }

val LocalMux = staticCompositionLocalOf<MuxStore> { error("MuxStore is missing above this component") }
