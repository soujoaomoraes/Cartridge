package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.app.shared.game.netplay.CaboLink
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.SystemID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/** Cabo link do GBA (spec 0016): o núcleo mGBA Splitscreen roda os GBAs ligados e mostra um só. */
class CaboLinkTest {
    private fun settings(players: Int, shownPlayer: Int) =
        CaboLink.coreConfig(players, shownPlayer).defaultSettings.associate { it.key to it.value }

    @Test
    fun splitscreenCoreIsBundledButNotAGbaChoice() {
        assertEquals("libmgba_splitscreen_libretro_android.so", CoreID.MGBA_SPLITSCREEN.libretroFileName)
        val gbaCores = GameSystem.findById(SystemID.GBA.dbname).systemCoreConfigs.map { it.coreID }
        assertEquals(listOf(CoreID.MGBA), gbaCores)
        assertFalse(GameSystem.findSystemForCore(CoreID.MGBA_SPLITSCREEN).isNotEmpty())
    }

    @Test
    fun linkModeOpensTheSplitscreenCoreWithTheGbaControls() {
        val config = CaboLink.coreConfig(players = 2, shownPlayer = 1)
        val gba = GameSystem.findById(SystemID.GBA.dbname).systemCoreConfigs.first()
        assertEquals(CoreID.MGBA_SPLITSCREEN, config.coreID)
        assertEquals(gba.controllerConfigs, config.controllerConfigs)
    }

    @Test
    fun eachPhoneShowsOnlyItsOwnGba() {
        assertEquals(
            mapOf(
                "splitscreen_players" to "3",
                "splitscreen_layout" to "focus",
                "splitscreen_focus_player" to "2",
                "splitscreen_audio" to "player 2",
                "splitscreen_overlays" to "off",
            ),
            settings(players = 3, shownPlayer = 2),
        )
    }

    @Test
    fun playersStayBetweenTwoAndFour() {
        assertEquals("2", settings(players = 1, shownPlayer = 1)["splitscreen_players"])
        assertEquals("4", settings(players = 9, shownPlayer = 1)["splitscreen_players"])
    }

    @Test
    fun theShownGbaIsOneOfThePlayers() {
        assertEquals("2", settings(players = 2, shownPlayer = 4)["splitscreen_focus_player"])
        assertEquals("1", settings(players = 2, shownPlayer = 0)["splitscreen_focus_player"])
    }

    @Test
    fun debugPropertyReadsPlayersAndShownGba() {
        assertEquals(CaboLink.Session(players = 2, shownPlayer = 1), CaboLink.parseDebugProperty("2"))
        assertEquals(CaboLink.Session(players = 3, shownPlayer = 2), CaboLink.parseDebugProperty(" 3:2 "))
        assertNull(CaboLink.parseDebugProperty(""))
        assertNull(CaboLink.parseDebugProperty("cabo"))
        assertNull(CaboLink.parseDebugProperty("2:x"))
    }
}
