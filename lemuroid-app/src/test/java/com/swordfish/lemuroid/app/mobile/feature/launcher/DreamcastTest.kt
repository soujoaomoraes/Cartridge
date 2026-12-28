package com.swordfish.lemuroid.app.mobile.feature.launcher

import android.view.KeyEvent
import com.swordfish.lemuroid.lib.bios.CartridgeBios
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.GdiTracks
import com.swordfish.lemuroid.lib.library.MetaSystemID
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.storage.local.GameCacheUtils
import com.swordfish.touchinput.radial.layouts.DreamcastKeys
import com.swordfish.touchinput.radial.settings.TouchControllerID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Dreamcast pelo Flycast (spec 0013). */
class DreamcastTest {
    private val dc get() = GameSystem.findById("dc")
    private val flycast get() = dc.systemCoreConfigs.single()

    @Test
    fun dreamcastUsesFlycastOn64Bits() {
        assertEquals(SystemID.DREAMCAST, dc.id)
        assertEquals(CoreID.FLYCAST, flycast.coreID)
        assertEquals("libflycast_libretro_android.so", CoreID.FLYCAST.libretroFileName)
        assertEquals(setOf("arm64-v8a", "x86_64"), flycast.supportedOnlyArchitectures)
        assertEquals(MetaSystemID.DC, MetaSystemID.fromSystemID(SystemID.DREAMCAST))
    }

    @Test
    fun gdiAndCdiAreFoundAnywhereButChdNeedsTheDcFolder() {
        assertEquals(dc, GameSystem.findByUniqueFileExtension("gdi"))
        assertEquals(dc, GameSystem.findByUniqueFileExtension("cdi"))
        assertNull(GameSystem.findByUniqueFileExtension("chd"))
        assertEquals(listOf("gdi", "cdi", "chd", "m3u"), dc.supportedExtensions)
        assertTrue(dc.scanOptions.scanByPathAndSupportedExtensions)
        assertTrue(dc.scanOptions.scanByUniqueExtension)
        assertTrue(dc.hasMultiDiskSupport)
    }

    @Test
    fun biosIsOptionalAndGoesToTheDcFolder() {
        assertTrue(flycast.requiredBIOS.isNullOrEmpty())
        val boot = CartridgeBios.ALL.single { it.libretroFileName == "dc/dc_boot.bin" }
        assertEquals(SystemID.DREAMCAST, boot.systemID)
        assertEquals("89F2B1A1", boot.externalCRC32)
        val flash = CartridgeBios.ALL.single { it.libretroFileName == "dc/dc_flash.bin" }
        assertEquals("C611B498", flash.externalCRC32)
    }

    @Test
    fun controllerIsTheDreamcastPad() {
        val pad = flycast.controllerConfigs.getValue(0).single()
        assertEquals(TouchControllerID.DREAMCAST, pad.touchControllerID)
        assertEquals(1, pad.libretroId)
        assertTrue(pad.mergeDPADAndLeftStickEvents.not())
    }

    @Test
    fun buttonsFollowFlycastRetroPadMap() {
        // Flycast: JOYPAD_B = A, JOYPAD_A = B, JOYPAD_Y = X, JOYPAD_X = Y; L2/R2 = gatilhos (digital vira 100%).
        assertEquals(KeyEvent.KEYCODE_BUTTON_B, DreamcastKeys.A)
        assertEquals(KeyEvent.KEYCODE_BUTTON_A, DreamcastKeys.B)
        assertEquals(KeyEvent.KEYCODE_BUTTON_Y, DreamcastKeys.X)
        assertEquals(KeyEvent.KEYCODE_BUTTON_X, DreamcastKeys.Y)
        assertEquals(KeyEvent.KEYCODE_BUTTON_L2, DreamcastKeys.L)
        assertEquals(KeyEvent.KEYCODE_BUTTON_R2, DreamcastKeys.R)
        assertEquals(
            mapOf(
                DreamcastKeys.A to "A",
                DreamcastKeys.B to "B",
                DreamcastKeys.X to "X",
                DreamcastKeys.Y to "Y",
            ),
            DreamcastKeys.LABELS,
        )
    }

    @Test
    fun gdiListsItsTracks() {
        val gdi =
            listOf(
                "3",
                "1 0 4 2352 track01.bin 0",
                "2 756 0 2352 track02.raw 0",
                "3 45000 4 2352 \"Track 03.bin\" 0",
                "",
            )
        assertEquals(listOf("track01.bin", "track02.raw", "Track 03.bin"), GdiTracks.parse(gdi))
    }

    @Test
    fun brokenGdiHasNoTracks() {
        assertEquals(emptyList<String>(), GdiTracks.parse(listOf("not a gdi")))
        assertFalse(GdiTracks.parse(listOf("1", "1 0 4 2352 a.bin 0")).isEmpty())
    }

    @Test
    fun launcherShowsSegaDreamcast() {
        val info = LauncherSystems.info(MetaSystemID.DC)!!
        assertEquals("Sega", info.manufacturer)
        assertEquals(1998, info.year)
        assertEquals("dreamcast", ArtPack.name(LauncherBlock.System(MetaSystemID.DC, "x", emptyList())))
        assertTrue(Wallpapers.downloads().any { it.first == "dreamcast" })
    }

    private fun game(id: Int, systemId: String) =
        Game(
            id = id,
            fileName = "disc.gdi",
            fileUri = "content://jogos/$id/disc.gdi",
            title = "Jogo $id",
            systemId = systemId,
            developer = null,
            coverFrontUrl = null,
            lastIndexedAt = 0,
        )

    @Test
    fun eachDreamcastGameHasItsOwnCacheFolder() {
        // Muitos .gdi se chamam disc.gdi com faixas track01.bin...: na mesma pasta, o segundo jogo
        // abriria os arquivos do primeiro.
        assertEquals(File("cache-saf/dc/7").path, GameCacheUtils.cachePath("cache-saf", game(7, "dc")))
        assertEquals(File("cache-saf/dc/8").path, GameCacheUtils.cachePath("cache-saf", game(8, "dc")))
        // Os outros consoles continuam como no Lemuroid.
        assertEquals(File("cache-saf/psx").path, GameCacheUtils.cachePath("cache-saf", game(7, "psx")))
    }

    @Test
    fun flashFromARealConsoleIsFoundByName() {
        // O dc_flash.bin de um console de verdade guarda data e idioma: o CRC muda.
        val flash = CartridgeBios.ALL.single { it.libretroFileName == "dc/dc_flash.bin" }
        assertEquals("dc_flash.bin", flash.externalName)
        assertEquals("C611B498", flash.externalCRC32)
    }
}
