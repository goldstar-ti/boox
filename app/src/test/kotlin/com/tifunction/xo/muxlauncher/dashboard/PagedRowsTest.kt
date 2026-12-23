package com.tifunction.xo.muxlauncher.dashboard

import com.tifunction.xo.muxlauncher.ui.dashboard.settingPages
import org.junit.Assert.assertEquals
import org.junit.Test

class PagedRowsTest {

    @Test
    fun settingsThatFitStayOnOnePage() {
        assertEquals(listOf(listOf(0, 1, 2)), settingPages(listOf(30, 30, 40), 100, 20))
    }

    @Test
    fun tooManySettingsPageAndLeaveRoomForThePager() {
        // 100 less a pager of 20 leaves 80 a page.
        assertEquals(listOf(listOf(0, 1), listOf(2, 3), listOf(4)), settingPages(listOf(40, 40, 40, 40, 40), 100, 20))
    }

    @Test
    fun aSettingTallerThanAPageHasAPageOfItsOwn() {
        assertEquals(listOf(listOf(0), listOf(1), listOf(2)), settingPages(listOf(30, 200, 30), 100, 20))
    }

    @Test
    fun noSettingsIsOneEmptyPage() {
        assertEquals(listOf(emptyList<Int>()), settingPages(emptyList(), 100, 20))
    }
}
