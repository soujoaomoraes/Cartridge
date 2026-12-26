package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.library.db.entity.Game
import org.junit.Assert.assertEquals
import org.junit.Test

class FavoriteTogglesTest {
    private fun game(favorite: Boolean) =
        Game(
            id = 7,
            fileName = "f",
            fileUri = "u",
            title = "T",
            systemId = "snes",
            developer = null,
            coverFrontUrl = null,
            lastIndexedAt = 0,
            isFavorite = favorite,
        )

    @Test
    fun secondPressBeforeRefreshUndoes() {
        val toggles = FavoriteToggles()
        val stale = game(favorite = false)
        assertEquals(true, toggles.next(stale))
        assertEquals(false, toggles.next(stale))
    }

    @Test
    fun staleListKeepsPendingValue() {
        val toggles = FavoriteToggles()
        toggles.next(game(favorite = false))
        toggles.sync(listOf(game(favorite = false)))
        assertEquals(false, toggles.next(game(favorite = false)))
    }

    @Test
    fun refreshedListClearsPending() {
        val toggles = FavoriteToggles()
        toggles.next(game(favorite = false))
        toggles.sync(listOf(game(favorite = true)))
        assertEquals(false, toggles.next(game(favorite = true)))
        toggles.sync(listOf(game(favorite = false)))
        assertEquals(true, toggles.next(game(favorite = false)))
    }
}
