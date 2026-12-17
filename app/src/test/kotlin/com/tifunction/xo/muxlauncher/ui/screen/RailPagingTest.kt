package com.tifunction.xo.muxlauncher.ui.screen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RailPagingTest {

    @Test
    fun aTurnInsideTheListMovesOnePage() {
        assertEquals(3, turnPage(2, 5, 1, wrap = false))
        assertEquals(1, turnPage(2, 5, -1, wrap = false))
    }

    @Test
    fun withoutWrapTheEndsStayPut() {
        assertEquals(5, turnPage(5, 5, 1, wrap = false))
        assertEquals(1, turnPage(1, 5, -1, wrap = false))
    }

    @Test
    fun withWrapTheEndsGoRound() {
        assertEquals(1, turnPage(5, 5, 1, wrap = true))
        assertEquals(5, turnPage(1, 5, -1, wrap = true))
    }

    @Test
    fun oneOrNoPagesIsAlwaysPageOne() {
        assertEquals(1, turnPage(1, 1, 1, wrap = true))
        assertEquals(1, turnPage(1, 0, -1, wrap = false))
    }

    @Test
    fun turnCallsTheListThatIsShowing() {
        val paging = RailPaging()
        assertFalse("no list showing lets the key through", paging.turn(1, wrap = false))
        var turnedTo = 0
        val owner = Any()
        paging.show(RailPage(owner, page = 1, pages = 3) { turnedTo = it })
        assertTrue(paging.turn(1, wrap = false))
        assertEquals(2, turnedTo)
        paging.clear(Any())
        assertTrue("another owner does not clear it", paging.current != null)
        paging.clear(owner)
        assertTrue(paging.current == null)
    }
}
