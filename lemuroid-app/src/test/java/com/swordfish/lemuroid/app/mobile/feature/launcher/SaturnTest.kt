package com.swordfish.lemuroid.app.mobile.feature.launcher

import android.view.KeyEvent
import com.swordfish.lemuroid.lib.bios.CartridgeBios
import com.swordfish.lemuroid.lib.library.db.entity.DataFile
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.library.BiosRequirement
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.MetaSystemID
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.touchinput.radial.layouts.SaturnKeys
import com.swordfish.touchinput.radial.settings.TouchControllerID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Sega Saturn (spec 0010): YabaSanshiro (padrão, precisa de BIOS) e Yabause (sem BIOS). */
class SaturnTest {
    private val saturn get() = GameSystem.findById("saturn")

    @Test
    fun discImagesNeedTheSaturnFolder() {
        // .cue/.chd/.iso também são de PS1, Sega CD etc.: só contam numa pasta "saturn".
        assertNull(GameSystem.findByUniqueFileExtension("cue"))
        assertTrue(saturn.scanOptions.scanByPathAndSupportedExtensions)
        assertFalse(saturn.scanOptions.scanByUniqueExtension)
        assertEquals(listOf("cue", "chd", "m3u", "iso"), saturn.supportedExtensions)
    }

    @Test
    fun discFormatsWithSideFilesTheAppCannotCopyAreLeftOut() {
        // Pela pasta do Android (SAF) o app só copia o .ccd/.mds, sem o .img/.mdf ao lado: não abriria.
        assertFalse("ccd" in saturn.supportedExtensions)
        assertFalse("mds" in saturn.supportedExtensions)
    }

    @Test
    fun remembersTheDiscInSaveStates() = assertTrue(saturn.hasMultiDiskSupport)

    @Test
    fun binTracksAreNotListedAsGames() {
        // O .bin é a trilha apontada pelo .cue; listá-lo daria um jogo repetido (como no PS1).
        assertFalse("bin" in saturn.supportedExtensions)
    }

    @Test
    fun yabauseIsTheDefaultUntilYabaSanshiroIsTestedWithABios() {
        // O padrão abre sem BIOS; o YabaSanshiro (mais rápido, com BIOS) fica em Alterar Núcleos.
        assertEquals(listOf(CoreID.YABAUSE, CoreID.YABASANSHIRO), saturn.systemCoreConfigs.map { it.coreID })
        assertEquals("libyabasanshiro_libretro_android.so", CoreID.YABASANSHIRO.libretroFileName)
        assertEquals("libyabause_libretro_android.so", CoreID.YABAUSE.libretroFileName)
    }

    @Test
    fun onlyYabaSanshiroRequiresTheBios() {
        val bios = saturn.systemCoreConfigs.associate { it.coreID to it.requiredBIOS }
        assertEquals(listOf(BiosRequirement(listOf("sega_101.bin", "mpr-17933.bin"))), bios[CoreID.YABASANSHIRO])
        assertEquals(emptyList<BiosRequirement>(), bios[CoreID.YABAUSE])
    }

    @Test
    fun onlyOnArchitecturesWithACore() =
        saturn.systemCoreConfigs.forEach {
            assertEquals(setOf("arm64-v8a", "x86_64"), it.supportedOnlyArchitectures)
        }

    @Test
    fun padIsPluggedByDeviceTypeNotByName() {
        // Os núcleos só ligam o controle quando o app informa o tipo (RETRO_DEVICE_JOYPAD = 1).
        saturn.systemCoreConfigs.flatMap { it.controllerConfigs.values.flatten() }.forEach {
            assertEquals(1, it.libretroId)
        }
    }

    @Test
    fun eachCoreHasTheTouchLayoutWithItsButtons() {
        val touch = saturn.systemCoreConfigs.associate { it.coreID to it.controllerConfigs.getValue(0).single().touchControllerID }
        assertEquals(TouchControllerID.SATURN, touch[CoreID.YABAUSE])
        assertEquals(TouchControllerID.SATURN_YABASANSHIRO, touch[CoreID.YABASANSHIRO])
    }

    @Test
    fun touchButtonsFollowTheRetroPadMapOfTheCores() {
        // Yabause e Beetle: B→A, A→B, R1→C, Y→X, X→Y, L1→Z, L2→L, R2→R (código-fonte dos núcleos).
        val standard = SaturnKeys.STANDARD
        assertEquals(KeyEvent.KEYCODE_BUTTON_B, standard.a)
        assertEquals(KeyEvent.KEYCODE_BUTTON_A, standard.b)
        assertEquals(KeyEvent.KEYCODE_BUTTON_R1, standard.c)
        assertEquals(KeyEvent.KEYCODE_BUTTON_Y, standard.x)
        assertEquals(KeyEvent.KEYCODE_BUTTON_X, standard.y)
        assertEquals(KeyEvent.KEYCODE_BUTTON_L1, standard.z)
        assertEquals(KeyEvent.KEYCODE_BUTTON_L2, standard.l)
        assertEquals(KeyEvent.KEYCODE_BUTTON_R2, standard.r)
    }

    @Test
    fun yabaSanshiroSwapsCAndZ() {
        val sanshiro = SaturnKeys.YABASANSHIRO
        assertEquals(KeyEvent.KEYCODE_BUTTON_L1, sanshiro.c)
        assertEquals(KeyEvent.KEYCODE_BUTTON_R1, sanshiro.z)
        assertEquals(SaturnKeys.STANDARD.copy(c = sanshiro.c, z = sanshiro.z), sanshiro)
    }

    private fun game(fileName: String) =
        Game(
            fileName = fileName,
            fileUri = "uri/$fileName",
            title = "x",
            systemId = "saturn",
            developer = null,
            coverFrontUrl = null,
            lastIndexedAt = 0,
        )

    private fun data(fileName: String) = DataFile(gameId = 1, fileName = fileName, fileUri = "uri/$fileName", lastIndexedAt = 0, path = null)

    @Test
    fun yabaSanshiroOpensTheFirstDiscOfAPlaylist() {
        // O YabaSanshiro não lê .m3u: abre o disco 1 (o primeiro .cue em ordem de nome).
        val files = listOf(data("Jogo (Disc 2).cue"), data("Jogo (Disc 2).bin"), data("Jogo (Disc 1).cue"), data("Jogo (Disc 1).bin"))
        val (loaded, rest) = CoreID.getGameFileProcessor(CoreID.YABASANSHIRO).process(game("Jogo.m3u"), files)
        assertEquals("Jogo (Disc 1).cue", loaded.fileName)
        assertEquals("uri/Jogo (Disc 1).cue", loaded.fileUri)
        assertEquals(setOf("Jogo (Disc 2).cue", "Jogo (Disc 2).bin", "Jogo (Disc 1).bin"), rest.map { it.fileName }.toSet())
    }

    @Test
    fun yabaSanshiroLeavesSingleDiscsAlone() {
        val files = listOf(data("Jogo.bin"))
        val result = CoreID.getGameFileProcessor(CoreID.YABASANSHIRO).process(game("Jogo.cue"), files)
        assertEquals(game("Jogo.cue") to files, result)
    }

    @Test
    fun yabauseReadsPlaylistsItself() {
        val files = listOf(data("Jogo (Disc 1).cue"))
        val result = CoreID.getGameFileProcessor(CoreID.YABAUSE).process(game("Jogo.m3u"), files)
        assertEquals(game("Jogo.m3u") to files, result)
    }

    @Test
    fun recognizesTheOfficialSaturnBiosFiles() {
        val bios = CartridgeBios.ALL.filter { it.systemID == SystemID.SATURN }
        assertEquals(
            mapOf("sega_101.bin" to "224B752C", "mpr-17933.bin" to "4AFCF0FA"),
            bios.associate { it.libretroFileName to it.externalCRC32 },
        )
        assertEquals(
            setOf("85EC9CA47D8F6807718151CBCCA8B964", "3240872C70984B6CBFDA1586CAB68DBE"),
            bios.map { it.md5 }.toSet(),
        )
    }

    @Test
    fun appearsAsItsOwnConsole() = assertEquals(MetaSystemID.SATURN, MetaSystemID.fromSystemID(SystemID.SATURN))

    @Test
    fun launcherKnowsMakerAndYear() {
        val info = LauncherSystems.info(MetaSystemID.SATURN)!!
        assertEquals("Sega", info.manufacturer)
        assertEquals(1994, info.year)
    }

    @Test
    fun usesArtBookNextAndEpicNoirName() {
        assertEquals("saturn", ArtPack.name(LauncherBlock.System(MetaSystemID.SATURN, "x", emptyList())))
        assertTrue(Wallpapers.downloads().any { it.first == "saturn" })
    }
}
