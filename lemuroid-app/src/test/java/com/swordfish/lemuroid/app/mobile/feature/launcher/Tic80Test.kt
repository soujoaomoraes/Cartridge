package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.MetaSystemID
import com.swordfish.lemuroid.lib.library.SystemID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/** TIC-80 (spec 0007): cartuchos `.tic`, núcleo `tic80` empacotado pelo módulo `cartridge-cores`. */
class Tic80Test {
    @Test
    fun ticFilesBelongToTic80() {
        assertEquals(SystemID.TIC80, GameSystem.findByUniqueFileExtension("tic")?.id)
        assertEquals(SystemID.TIC80, GameSystem.findByUniqueFileExtension("TIC")?.id)
    }

    @Test
    fun commonImagesAreNotGames() = assertNull(GameSystem.findByUniqueFileExtension("png"))

    @Test
    fun usesTheBundledTic80Core() {
        val core =
            GameSystem
                .findById("tic80")
                .systemCoreConfigs
                .single()
                .coreID
        assertEquals(CoreID.TIC80, core)
        // O Android só empacota bibliotecas com prefixo "lib"; o módulo cartridge-cores renomeia o arquivo do buildbot.
        assertEquals("libtic80_libretro_android.so", core.libretroFileName)
    }

    @Test
    fun onlyOnArchitecturesWithACore() =
        assertEquals(
            setOf("arm64-v8a", "x86_64"),
            GameSystem
                .findById("tic80")
                .systemCoreConfigs
                .single()
                .supportedOnlyArchitectures,
        )

    @Test
    fun appearsAsItsOwnConsole() = assertEquals(MetaSystemID.TIC80, MetaSystemID.fromSystemID(SystemID.TIC80))

    @Test
    fun launcherKnowsMakerAndYear() {
        val info = LauncherSystems.info(MetaSystemID.TIC80)!!
        assertEquals("Nesbox", info.manufacturer)
        assertEquals(2017, info.year)
    }

    @Test
    fun usesArtBookNextName() =
        assertEquals("tic80", ArtPack.name(LauncherBlock.System(MetaSystemID.TIC80, "x", emptyList())))

    @Test
    fun epicNoirHasNoTic80WallpaperSoItIsNotDownloaded() =
        assertFalse(Wallpapers.downloads().any { it.first == "tic80" })
}
