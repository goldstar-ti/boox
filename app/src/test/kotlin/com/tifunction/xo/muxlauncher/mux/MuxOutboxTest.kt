package com.tifunction.xo.muxlauncher.mux

import java.io.File
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class MuxOutboxTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file get() = File(folder.root, "mux/outbox.json")
    private val now = Instant.parse("2026-12-23T01:02:03Z")
    private val ok = MuxAnswer.Ok("{}", null)
    private val noNetwork = MuxAnswer.Failed("no network")

    private fun outbox() = MuxOutbox(file)
    private fun MuxOutbox.actions() = all().map { it.action to it.item }

    @Test
    fun waitingChangesOutliveTheApp() {
        val key = outbox().run {
            addAction("done", 7, now)
            addCapture("Buy \"milk\"", now)
        }
        val read = outbox().all()
        assertEquals(listOf("done", "capture"), read.map { it.action })
        assertEquals("Buy \"milk\"", read[1].text)
        assertEquals(key, read[1].key)
        assertEquals("2026-12-23T01:02:03Z", read[0].madeAt)
    }

    @Test
    fun undoingATickThatWasNeverSentTakesItOut() {
        val box = outbox()
        box.addAction("done", 7)
        box.addAction("reopen", 7)
        assertTrue(box.all().isEmpty())
    }

    // Mux may have the first tick, so its undoing has to be sent as well.
    @Test
    fun undoingATickThatWasTriedIsKept() {
        val box = outbox()
        box.addAction("done", 7)
        box.markTried(box.all().single().key)
        box.addAction("reopen", 7)
        assertEquals(listOf("done" to 7L, "reopen" to 7L), box.actions())
        // Ticking again takes the unsent undoing out, and the first tick still stands.
        box.addAction("done", 7)
        box.addAction("done", 7)
        assertEquals(listOf("done" to 7L), box.actions())
    }

    @Test
    fun aKeyIsNotUsedAgain() {
        val box = outbox()
        val first = box.addCapture("one")
        box.remove(first)
        assertNotEquals(first, box.addCapture("two"))
    }

    @Test
    fun anUnreadableFileIsPutAside() {
        file.parentFile!!.mkdirs()
        file.writeText("[{half")
        assertTrue(outbox().all().isEmpty())
        assertEquals("[{half", File(file.path + ".unreadable").readText())
    }

    @Test
    fun changesAreSentInOrderAndLeaveTheOutbox() {
        val box = outbox()
        box.addAction("done", 7)
        box.addCapture("line")
        box.addAction("done", 3)
        val order = mutableListOf<Long?>()
        val report = sendOutbox(box, refusedMeansDone = true) { order += it.item; ok }
        assertEquals(listOf(7L, null, 3L), order)
        assertNull(report.stoppedBy)
        assertTrue(outbox().all().isEmpty())
    }

    @Test
    fun aRefusedChangeIsDroppedAndTheRestGoOn() {
        for (code in listOf(400, 404, 409)) {
            val box = outbox()
            box.addCapture("refused")
            box.addAction("done", 3)
            val report = sendOutbox(box, refusedMeansDone = false) { if (it.item == null) MuxAnswer.Failed("no", code = code) else ok }
            assertEquals("$code", listOf("refused"), report.refused.map { it.first.text })
            assertEquals(1, report.sent.size)
            assertTrue(box.all().isEmpty())
        }
    }

    @Test
    fun noNetworkOrGatewayOrSignInKeepsEverything() {
        val stops = listOf(noNetwork, MuxAnswer.Failed("redirect", gateway = true), MuxAnswer.Failed("no", code = 403), MuxAnswer.Failed("down", code = 503), MuxAnswer.SignedOut)
        for (stop in stops) {
            file.delete()
            val box = outbox()
            box.addAction("done", 7)
            box.addAction("done", 3)
            var calls = 0
            val report = sendOutbox(box, refusedMeansDone = true) { calls++; stop }
            assertEquals(1, calls)
            assertEquals(stop, report.stoppedBy)
            assertEquals(listOf(true, false), outbox().all().map { it.tried })
        }
    }

    // A tick whose answer was lost is sent again; Mux then says 400, since the item is closed already.
    @Test
    fun aTickMuxAlreadyHasCountsAsSent() {
        val box = outbox()
        box.addAction("done", 7)
        val report = sendOutbox(box, refusedMeansDone = true) { MuxAnswer.Failed("closed", code = 400) }
        assertEquals(1, report.sent.size)
        assertTrue(report.refused.isEmpty() && box.all().isEmpty())
        // A 409, for an item that needs a note, is still a refusal.
        box.addAction("done", 7)
        assertEquals(1, sendOutbox(box, refusedMeansDone = true) { MuxAnswer.Failed("proof", code = 409) }.refused.size)
    }

    @Test
    fun anErrorInMuxHoldsOnlyThatItem() {
        val box = outbox()
        box.addAction("done", 7)
        box.markTried(box.all().single().key)
        box.addAction("reopen", 7)
        box.addAction("done", 3)
        val report = sendOutbox(box, refusedMeansDone = true) { if (it.item == 7L) MuxAnswer.Failed("broken", code = 500) else ok }
        assertEquals(listOf(3L), report.sent.map { it.item })
        assertEquals(listOf("done" to 7L, "reopen" to 7L), box.actions())
    }

    @Test
    fun listsShowWaitingTicks() {
        val items = listOf(MuxItem(id = 7), MuxItem(id = 8, closedAt = "2026-12-22T00:00:00Z", doneToday = true), MuxItem(id = 9))
        val shown = withPending(
            items,
            listOf(PendingWrite(1, "done", 7, madeAt = "$now"), PendingWrite(2, "reopen", 8), PendingWrite(3, "capture", text = "x")),
        )
        assertTrue(shown[0].doneToday && shown[0].closedAt != null)
        assertFalse(shown[1].doneToday)
        assertNull(shown[1].closedAt)
        assertEquals(items[2], shown[2])
    }
}
