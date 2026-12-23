package com.tifunction.xo.muxlauncher.mux

import java.io.File
import java.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

/**
 * A change made on the tablet that Mux has not taken yet: a tick ([DONE]), a tick undone
 * ([REOPEN]) or a line for the Inbox ([CAPTURE]). [tried] is true once it has been sent, even
 * if no answer came back: Mux may have it already.
 */
@Serializable
data class PendingWrite(
    val key: Long,
    val action: String,
    val item: Long? = null,
    val text: String = "",
    // When it was made, "2026-12-23T01:02:03Z".
    val madeAt: String = "",
    val tried: Boolean = false,
) {
    companion object {
        const val DONE = "done"
        const val REOPEN = "reopen"
        const val CAPTURE = "capture"
    }
}

/**
 * The changes waiting to be sent, oldest first, in a JSON file so they outlive the app being
 * closed. The file is written whole to a second file and then renamed over the first, so a
 * tablet that stops halfway never leaves half a list. The methods take turns
 * (@Synchronized), since a tap can add a change while a sync is sending others.
 */
class MuxOutbox(private val file: File) {
    private var writes: List<PendingWrite>? = null

    @Synchronized
    fun all(): List<PendingWrite> = writes ?: read().also { writes = it }

    /**
     * Adds a tick or its undoing for [item]. Undoing a tick that was never sent takes it out
     * again, and asking for what is already waiting adds nothing.
     */
    @Synchronized
    fun addAction(action: String, item: Long, now: Instant = Instant.now()) {
        val last = all().lastOrNull { it.item == item }
        when {
            last == null -> append(PendingWrite(nextKey(), action, item = item, madeAt = now.toString()))
            last.action == action -> Unit
            !last.tried -> remove(last.key)
            else -> append(PendingWrite(nextKey(), action, item = item, madeAt = now.toString()))
        }
    }

    /** Adds a line for the Inbox and gives back its key. */
    @Synchronized
    fun addCapture(text: String, now: Instant = Instant.now()): Long {
        val write = PendingWrite(nextKey(), PendingWrite.CAPTURE, text = text, madeAt = now.toString())
        append(write)
        return write.key
    }

    @Synchronized
    fun markTried(key: Long) = save(all().map { if (it.key == key) it.copy(tried = true) else it })

    @Synchronized
    fun remove(key: Long) = save(all().filter { it.key != key })

    private fun append(write: PendingWrite) = save(all() + write)

    private fun nextKey(): Long = (all().maxOfOrNull { it.key } ?: 0L).coerceAtLeast(lastKey).plus(1).also { lastKey = it }

    // The highest key given out since the app started, so a key is not used again once its change is sent.
    private var lastKey = 0L

    private fun save(changed: List<PendingWrite>) {
        if (changed == writes) return
        file.parentFile?.mkdirs()
        val next = File(file.path + ".new")
        next.writeText(muxJson.encodeToString(ListSerializer(PendingWrite.serializer()), changed))
        if (!next.renameTo(file)) throw java.io.IOException("could not replace ${file.name}")
        writes = changed
    }

    // A file that cannot be read is put aside under another name, not written over.
    private fun read(): List<PendingWrite> {
        if (!file.exists()) return emptyList()
        return runCatching { muxJson.decodeFromString(ListSerializer(PendingWrite.serializer()), file.readText()) }.getOrElse {
            file.renameTo(File(file.path + ".unreadable"))
            emptyList()
        }
    }
}

/** What sending the outbox came to: what Mux took, what it refused and why, and what stopped the sending, if anything did. */
data class OutboxReport(
    val sent: List<PendingWrite>,
    val refused: List<Pair<PendingWrite, MuxAnswer.Failed>>,
    val stoppedBy: MuxAnswer?,
)

// Answers that mean Mux read the request and will never take it: a bad request, no such item,
// a clash (the item needs a note or a file), too long, or not in the shape it reads.
private val refusals = setOf(400, 404, 409, 413, 422)

/**
 * Sends every waiting change in order with [send]. One Mux takes or refuses leaves the outbox.
 * No network, a gateway in the way or a sign-in stops the sending and keeps the rest. An error
 * inside Mux (500) keeps that change and the later ones for the same item, and goes on with the
 * others, so one bad item cannot hold up everything behind it.
 *
 * With [refusedMeansDone], a 400 to a tick or its undoing counts as sent: the API answers 400
 * when the item is already closed, or already open, which is what was asked for.
 */
fun sendOutbox(outbox: MuxOutbox, refusedMeansDone: Boolean, send: (PendingWrite) -> MuxAnswer): OutboxReport {
    val sent = mutableListOf<PendingWrite>()
    val refused = mutableListOf<Pair<PendingWrite, MuxAnswer.Failed>>()
    val held = mutableSetOf<Long>()
    for (write in outbox.all()) {
        if (write.item in held) continue
        outbox.markTried(write.key)
        when (val answer = send(write)) {
            is MuxAnswer.Ok -> {
                outbox.remove(write.key)
                sent += write
            }
            MuxAnswer.SignedOut -> return OutboxReport(sent, refused, answer)
            is MuxAnswer.Failed -> when {
                refusedMeansDone && answer.code == 400 && write.item != null -> {
                    outbox.remove(write.key)
                    sent += write
                }
                answer.code in refusals -> {
                    outbox.remove(write.key)
                    refused += write to answer
                }
                answer.code == 500 -> write.item?.let { held += it }
                else -> return OutboxReport(sent, refused, answer)
            }
        }
    }
    return OutboxReport(sent, refused, null)
}

/** [items] as they will be once the [pending] ticks are sent, so a tick shows at once and with no network. */
fun withPending(items: List<MuxItem>, pending: List<PendingWrite>): List<MuxItem> {
    if (pending.isEmpty()) return items
    val last = pending.filter { it.item != null }.associateBy { it.item }
    return items.map { item -> last[item.id]?.let { item.after(it) } ?: item }
}

/** This item once Mux has taken [write]. */
fun MuxItem.after(write: PendingWrite): MuxItem = when (write.action) {
    PendingWrite.DONE -> copy(closedAt = write.madeAt, doneToday = true)
    PendingWrite.REOPEN -> copy(closedAt = null, doneToday = false)
    else -> this
}
