package com.tifunction.xo.muxlauncher.ui.widgets

import org.junit.Assert.assertEquals
import org.junit.Test

class PagingTest {

    private val items = (1..25).toList()

    @Test
    fun pagesSplitTheList() {
        val second = pageOf(items, page = 2, perPage = 12)
        assertEquals((13..24).toList(), second.items)
        assertEquals(2, second.page)
        assertEquals(3, second.pages)
        assertEquals(listOf(25), pageOf(items, 3, 12).items)
    }

    @Test
    fun aPagePastTheEndShowsTheLastPage() {
        assertEquals(3, pageOf(items, 9, 12).page)
        assertEquals(1, pageOf(items, 0, 12).page)
    }

    @Test
    fun anEmptyListIsOneEmptyPage() {
        val page = pageOf(emptyList<Int>(), 1, 12)
        assertEquals(1, page.pages)
        assertEquals(emptyList<Int>(), page.items)
    }

    @Test
    fun perPageFitsOrAsks() {
        assertEquals(12, perPage("fit", 12))
        assertEquals(8, perPage("8", 12))
        assertEquals(12, perPage("20", 12))
    }

    @Test
    fun widgetSizes() {
        assertEquals(22, widgetCells(10))
        assertEquals(10, rowsThatFit(22))
        assertEquals(10, rowsThatFit(23))
    }
}
