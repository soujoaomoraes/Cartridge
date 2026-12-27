package com.swordfish.lemuroid.app.mobile.feature.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class EmptyScreenTest {
    @Test
    fun nothingBeforeLibraryLoads() {
        assertEquals(EmptyScreen.NOTHING, LauncherState(loaded = false).emptyScreen)
    }

    @Test
    fun pickFolderWhenLoadedAndIdle() {
        assertEquals(EmptyScreen.PICK_FOLDER, LauncherState(loaded = true).emptyScreen)
    }

    @Test
    fun searchingWhileFolderIsIndexed() {
        assertEquals(EmptyScreen.SEARCHING, LauncherState(loaded = true, scanning = true).emptyScreen)
    }

    @Test
    fun searchingEvenBeforeFirstLoad() {
        assertEquals(EmptyScreen.SEARCHING, LauncherState(loaded = false, scanning = true).emptyScreen)
    }
}
