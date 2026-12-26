package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.common.files.CompoundExtensions
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.MetaSystemID
import com.swordfish.lemuroid.lib.library.SystemID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** PICO-8 (spec 0007): cartuchos `.p8` e `.p8.png`, núcleo livre `fake08` (nada da Lexaloffle no app). */
class Pico8Test {
    @Test
    fun p8PngIsOneExtension() {
        assertEquals("p8.png", CompoundExtensions.extension("celeste.p8.png"))
        assertEquals("p8.png", CompoundExtensions.extension("Celeste.P8.PNG"))
        assertEquals("celeste", CompoundExtensions.discard("celeste.p8.png"))
    }

    @Test
    fun otherNamesKeepTheLastExtension() {
        assertEquals("png", CompoundExtensions.extension("pico8.png"))
        assertEquals("p8", CompoundExtensions.extension("jelpi.p8"))
        assertEquals("zip", CompoundExtensions.extension("a.p8.png.zip"))
        assertEquals("", CompoundExtensions.extension("sem-extensao"))
        assertEquals("jelpi", CompoundExtensions.discard("jelpi.p8"))
        assertEquals("sem-extensao", CompoundExtensions.discard("sem-extensao"))
    }

    @Test
    fun cartridgesBelongToPico8() {
        assertEquals(SystemID.PICO8, GameSystem.findByUniqueFileExtension("p8")?.id)
        assertEquals(SystemID.PICO8, GameSystem.findByUniqueFileExtension("p8.png")?.id)
    }

    @Test
    fun commonImagesAreNotGames() {
        assertNull(GameSystem.findByUniqueFileExtension("png"))
        assertTrue("png" !in GameSystem.findById("pico8").supportedExtensions)
    }

    @Test
    fun usesTheBundledFake08Core() {
        val core =
            GameSystem
                .findById("pico8")
                .systemCoreConfigs
                .single()
                .coreID
        assertEquals(CoreID.FAKE08, core)
        assertEquals("libfake08_libretro_android.so", core.libretroFileName)
    }

    @Test
    fun onlyOnArchitecturesWithACore() =
        assertEquals(
            setOf("arm64-v8a", "x86_64"),
            GameSystem
                .findById("pico8")
                .systemCoreConfigs
                .single()
                .supportedOnlyArchitectures,
        )

    @Test
    fun appearsAsItsOwnConsole() = assertEquals(MetaSystemID.PICO8, MetaSystemID.fromSystemID(SystemID.PICO8))

    @Test
    fun launcherKnowsMakerAndYear() {
        val info = LauncherSystems.info(MetaSystemID.PICO8)!!
        // Sem o nome da Lexaloffle no launcher: o núcleo é livre e não tem ligação com ela (spec 0007).
        assertEquals("Console de fantasia", info.manufacturer)
        assertEquals(2015, info.year)
    }

    @Test
    fun usesArtBookNextAndEpicNoirName() {
        assertEquals("pico8", ArtPack.name(LauncherBlock.System(MetaSystemID.PICO8, "x", emptyList())))
        assertTrue(Wallpapers.downloads().any { it.first == "pico8" })
    }
}
