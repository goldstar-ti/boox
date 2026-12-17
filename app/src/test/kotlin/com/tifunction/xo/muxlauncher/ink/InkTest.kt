package com.tifunction.xo.muxlauncher.ink

import java.nio.file.Files
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InkTest {
    private fun stroke(vararg xy: Pair<Float, Float>) = InkStroke(xy.map { InkPoint(it.first, it.second, 0.5f) })

    private val page = InkPage(1000, 800, listOf(stroke(10f to 10f, 20.5f to 12.3f), stroke(500f to 500f)))

    @Test
    fun aPageSurvivesBeingSavedAsText() {
        assertEquals(page, decodeInk(encodeInk(page)))
    }

    @Test
    fun textThatIsNotAPageIsRefused() {
        assertNull(decodeInk(""))
        assertNull(decodeInk("ink 2 10 10\n"))
        assertNull(decodeInk("ink 1 10 10\n1,2\n"))
        assertNull(decodeInk("ink 1 10 10\n1,2,x\n"))
    }

    @Test
    fun undoTakesTheLastStroke() {
        assertEquals(listOf(page.strokes[0]), page.undone().strokes)
        assertEquals(emptyList<InkStroke>(), InkPage(10, 10, emptyList()).undone().strokes)
    }

    @Test
    fun anEmptyStrokeIsNotKept() {
        assertEquals(page, page.plus(InkStroke(emptyList())))
        assertEquals(3, page.plus(stroke(1f to 1f)).strokes.size)
    }

    @Test
    fun rubbingTakesOnlyTheStrokesItPassesNear() {
        val rubbed = listOf(InkPoint(22f, 12f, 0f))
        assertEquals(listOf(page.strokes[1]), page.erased(rubbed, 5f).strokes)
        assertEquals(page.strokes, page.erased(rubbed, 1f).strokes)
    }

    @Test
    fun aPageIsShrunkToFitButNeverEnlarged() {
        assertEquals(0.5f, fitScale(1000, 800, 500, 800), 0.0001f)
        assertEquals(0.5f, fitScale(1000, 800, 2000, 400), 0.0001f)
        assertEquals(1f, fitScale(1000, 800, 2000, 1600), 0.0001f)
    }

    @Test
    fun theStoreKeepsOnePageADay() {
        val folder = Files.createTempDirectory("ink").toFile()
        val store = InkStore(java.io.File(folder, "diary"))
        val day = LocalDate.of(2026, 12, 17)
        assertNull(store.read(day))
        assertEquals(emptySet<LocalDate>(), store.dates())

        store.write(day, page)
        assertEquals(page, store.read(day))
        assertEquals(setOf(day), store.dates())

        // Saving over a page replaces it.
        store.write(day, page.undone())
        assertEquals(page.undone(), store.read(day))

        // A page with nothing on it is not a written day.
        store.write(day, InkPage(1000, 800, emptyList()))
        assertNull(store.read(day))
        assertEquals(emptySet<LocalDate>(), store.dates())
        folder.deleteRecursively()
    }
}
