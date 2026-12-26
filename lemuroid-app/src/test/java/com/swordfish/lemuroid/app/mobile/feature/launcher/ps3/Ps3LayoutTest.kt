package com.swordfish.lemuroid.app.mobile.feature.launcher.ps3

import com.swordfish.lemuroid.app.mobile.feature.launcher.consoleNameSize
import com.swordfish.lemuroid.app.mobile.feature.launcher.ps5.Ps5Layout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Ps3LayoutTest {
    @Test
    fun landscapeStillFitsThreeGamesAboveTheConsoleName() {
        // Deitado, a tela tem 540 unidades: a coluna perde no máximo um jogo para o nome.
        val space = Ps3Layout.listSpace(540f, portrait = false)
        assertTrue(Ps5Layout.fitting(space, 54f, 12f) >= 3)
    }

    @Test
    fun portraitReservesMoreRoomForTheBiggerName() {
        val portrait = Ps3Layout.listSpace(1170f, portrait = true)
        val landscapeOnSameHeight = Ps3Layout.listSpace(1170f, portrait = false)
        assertTrue(portrait < landscapeOnSameHeight)
    }

    @Test
    fun neverNegativeOnTinyWindows() {
        assertEquals(0f, Ps3Layout.listSpace(100f, portrait = false), 0f)
    }

    @Test
    fun nameFitsInTheReservedRoom() {
        // Nome (uma linha) + fabricante/ano (~16) + folga de baixo (4) cabem no espaço reservado.
        assertTrue(Ps3Layout.NAME_SIZE_PORTRAIT + 16 + 4 <= Ps3Layout.NAME_PORTRAIT)
        assertTrue(Ps3Layout.NAME_SIZE_LANDSCAPE + 16 + 4 <= Ps3Layout.NAME_LANDSCAPE)
    }

    @Test
    fun longNamesShrinkShortNamesKeepTheMaximum() {
        assertEquals(76f, consoleNameSize("SNES", 464f, 76f), 0f)
        assertTrue(consoleNameSize("NINTENDO ENTERTAINMENT SYSTEM", 464f, 76f) < 76f)
        assertEquals(76f, consoleNameSize("", 464f, 76f), 0f)
    }

    @Test
    fun nameSizeNeverDropsToZero() {
        assertTrue(consoleNameSize("GAME BOY ADVANCE", 0f, 76f) > 0f)
        assertTrue(consoleNameSize("GAME BOY ADVANCE", -50f, 76f) > 0f)
    }
}
