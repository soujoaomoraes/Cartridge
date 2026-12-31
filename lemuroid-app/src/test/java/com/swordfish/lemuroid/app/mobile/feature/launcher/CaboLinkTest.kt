package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.app.shared.game.netplay.CaboLink
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.SystemID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    @Test
    fun cableMatchNameCarriesTheNumberOfGbas() {
        val id = CaboLink.gameId("gba/Super Mario Advance", players = 3)
        assertEquals("cabo3:gba/Super Mario Advance", id)
        assertEquals(3, CaboLink.playersFromGameId(id))
        assertEquals(
            listOf("cabo2:gba/Kirby", "cabo3:gba/Kirby", "cabo4:gba/Kirby"),
            CaboLink.gameIds("gba/Kirby"),
        )
    }

    @Test
    fun normalMatchesAndBrokenNamesAreNotCableMatches() {
        assertNull(CaboLink.playersFromGameId("gba/Super Mario Advance"))
        assertNull(CaboLink.playersFromGameId("cabo1:gba/Kirby"))
        assertNull(CaboLink.playersFromGameId("cabo5:gba/Kirby"))
        assertNull(CaboLink.playersFromGameId("caboX:gba/Kirby"))
        assertNull(CaboLink.playersFromGameId("cabo2"))
    }

    @Test
    fun theChoiceSurvivesTheGameReopening() {
        val requests =
            listOf(
                CaboLink.Request.Host(players = 3),
                CaboLink.Request.Join(players = 2, address = "192.168.1.4", port = 55435),
            )
        requests.forEach { assertEquals(it, roundTrip(it)) }
    }

    @Test
    fun theGuestSeesAndHearsTheGbaTheHostGaveHim() {
        assertEquals(
            mapOf("splitscreen_focus_player" to "2", "splitscreen_audio" to "player 2"),
            CaboLink.shownGbaVariables(player = 2).associate { it.key to it.value },
        )
    }

    @Test
    fun theHostAlwaysShowsTheFirstGbaAndTheGuestStartsThereToo() {
        val host = CaboLink.coreConfig(CaboLink.Request.Host(players = 4))
        val guest = CaboLink.coreConfig(CaboLink.Request.Join(players = 2, address = "10.0.0.2", port = 55435))
        assertEquals("4", host.defaultSettings.first { it.key == "splitscreen_players" }.value)
        assertEquals("1", host.defaultSettings.first { it.key == "splitscreen_focus_player" }.value)
        assertEquals("2", guest.defaultSettings.first { it.key == "splitscreen_players" }.value)
    }

    private fun roundTrip(value: java.io.Serializable): Any {
        val bytes = java.io.ByteArrayOutputStream()
        java.io.ObjectOutputStream(bytes).use { it.writeObject(value) }
        return java.io.ObjectInputStream(bytes.toByteArray().inputStream()).use { it.readObject() }
    }

    @Test
    fun cableLinkIsOfferedOnlyInGbaGames() {
        assertTrue(CaboLink.isAvailable(SystemID.GBA.dbname))
        assertFalse(CaboLink.isAvailable(SystemID.GB.dbname))
        assertFalse(CaboLink.isAvailable(SystemID.SNES.dbname))
    }

    @Test
    fun aGuestBeyondTheGbasOfTheMatchDoesNotFit() {
        assertTrue(CaboLink.fits(players = 2, player = 2))
        assertFalse(CaboLink.fits(players = 2, player = 3))
        assertFalse(CaboLink.fits(players = 3, player = 4))
        assertTrue(CaboLink.fits(players = 4, player = 4))
        assertFalse(CaboLink.fits(players = 2, player = 0))
    }

    @Test
    fun theOpenMatchKnowsHowManyGbasItHas() {
        assertEquals(3, CaboLink.playersOf(CaboLink.coreConfig(CaboLink.Request.Host(3))))
        val normal = GameSystem.findById(SystemID.GBA.dbname).systemCoreConfigs.first()
        assertNull(CaboLink.playersOf(normal))
    }

    @Test
    fun onlyRealAddressesCanBeTyped() {
        assertTrue(CaboLink.isAddress("192.168.1.4"))
        assertTrue(CaboLink.isAddress(" 10.0.0.255 "))
        assertFalse(CaboLink.isAddress("..."))
        assertFalse(CaboLink.isAddress("192.168.1"))
        assertFalse(CaboLink.isAddress("192.168.1.256"))
        assertFalse(CaboLink.isAddress("a.b.c.d"))
    }
}
