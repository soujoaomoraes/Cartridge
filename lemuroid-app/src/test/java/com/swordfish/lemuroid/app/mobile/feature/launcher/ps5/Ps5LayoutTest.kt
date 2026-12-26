package com.swordfish.lemuroid.app.mobile.feature.launcher.ps5

import org.junit.Assert.assertEquals
import org.junit.Test

class Ps5LayoutTest {
    @Test
    fun firstIconKeepsSelectionInView() {
        assertEquals(0, Ps5Layout.firstIcon(selected = 0, size = 10, visible = 7))
        assertEquals(0, Ps5Layout.firstIcon(selected = 2, size = 10, visible = 7))
        assertEquals(3, Ps5Layout.firstIcon(selected = 5, size = 10, visible = 7))
        assertEquals(3, Ps5Layout.firstIcon(selected = 9, size = 10, visible = 7))
        assertEquals(0, Ps5Layout.firstIcon(selected = 2, size = 3, visible = 7))
    }

    @Test
    fun iconsAfterTheSelectedOneMakeRoomForIt() {
        fun x(i: Int) = Ps5Layout.iconX(i, first = 0, selected = 1, small = 56f, big = 92f, gap = 12f)
        assertEquals(0f, x(0))
        assertEquals(68f, x(1))
        assertEquals(172f, x(2))
        assertEquals(240f, x(3))
    }

    @Test
    fun iconsStartAtTheFirstVisible() =
        assertEquals(0f, Ps5Layout.iconX(3, first = 3, selected = 5, small = 56f, big = 92f, gap = 12f))

    @Test
    fun fittingCountsWholeItemsAndAtLeastOne() {
        assertEquals(6, Ps5Layout.fitting(available = 900f, item = 134f, gap = 14f))
        assertEquals(7, Ps5Layout.fitting(available = 1022f, item = 134f, gap = 14f))
        assertEquals(1, Ps5Layout.fitting(available = 50f, item = 134f, gap = 14f))
    }
}
