package com.tifunction.xo.muxlauncher.ui.widgets

import com.tifunction.xo.muxlauncher.ui.dashboard.PanelPlace
import com.tifunction.xo.muxlauncher.ui.dashboard.PanelRoom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SliderMathTest {
    @Test
    fun aValueLandsOnTheNearestStepWithNoFloatingPointTail() {
        assertEquals(30.05, snapToStep(30.06, 0.0, 100.0, 0.05), 0.0)
        assertEquals("30.05", sliderWords(snapToStep(30.049, 0.0, 100.0, 0.05)))
        assertEquals(100.0, snapToStep(140.0, 0.0, 100.0, 0.05), 0.0)
        assertEquals(0.0, snapToStep(-3.0, 0.0, 100.0, 0.05), 0.0)
    }

    @Test
    fun theSliderMapsItsWidthOntoTheRange() {
        assertEquals(50.0, valueAt(0.5f, 0.0, 100.0, 0.05), 0.0)
        assertEquals(12.0, valueAt(0.5f, 6.0, 18.0, 1.0), 0.0)
        assertEquals(0.25f, fractionOf(25.0, 0.0, 100.0))
    }

    @Test
    fun aTypedValueIsReadWithACommaOrAPercentSign() {
        assertEquals(12.5, readTyped(" 12,5 ")!!, 0.0)
        assertEquals(40.0, readTyped("40%")!!, 0.0)
        assertNull(readTyped("forty"))
        assertEquals("30", sliderWords(30.0))
    }

    @Test
    fun theEditorPanelStaysInsideItsRoomAndAboveItsLeastSize() {
        val room = PanelRoom(firstColumn = 1, lastColumn = 55, firstRow = 3, lastRow = 70, minWidth = 24, minHeight = 16)
        assertEquals(PanelPlace(32, 3, 24, 16), room.fit(PanelPlace(50, -4, 10, 5)))
        assertEquals(PanelPlace(1, 3, 55, 68), room.fit(PanelPlace(1, 1, 99, 99)))
    }
}
