package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherHint.Action
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherHintsTest {
    private fun actions(hints: List<LauncherHint>) = hints.map { it.action }

    @Test
    fun gamepadOnConsolesShowsButtonsAndWhichOneOpensSettings() {
        val hints = LauncherHints.of(onGame = false, gamepad = true)
        assertEquals(listOf(Action.OPEN, Action.SURPRISE, Action.SETTINGS), actions(hints))
        assertEquals(listOf("A", "Y", "START"), hints.map { it.badge })
    }

    @Test
    fun gamepadOnGamesShowsTheButtonsAndSelectEditsTheGame() {
        val hints = LauncherHints.of(onGame = true, gamepad = true)
        assertEquals(listOf(Action.PLAY, Action.BACK, Action.FAVORITE, Action.SURPRISE, Action.EDIT), actions(hints))
        assertEquals(listOf("A", "B", "X", "Y", LauncherHints.EDIT_BUTTON), hints.map { it.badge })
    }

    @Test
    fun withoutGamepadOnlyTouchButtonsAndNoBadges() {
        assertEquals(listOf(Action.SURPRISE), actions(LauncherHints.of(onGame = false, gamepad = false)))
        val games = LauncherHints.of(onGame = true, gamepad = false)
        assertEquals(listOf(Action.PLAY, Action.FAVORITE, Action.EDIT, Action.SURPRISE), actions(games))
        assertTrue(games.all { it.badge == null })
    }

    @Test
    fun themeWithOwnPlayAndFavoriteButtonsDoesNotRepeatThem() {
        val hints = LauncherHints.of(onGame = true, gamepad = false, ownPlayButtons = true)
        assertEquals(listOf(Action.SURPRISE), actions(hints))
        // Com controle as dicas continuam, para ensinar os botões.
        assertEquals(5, LauncherHints.of(onGame = true, gamepad = true, ownPlayButtons = true).size)
    }
}
