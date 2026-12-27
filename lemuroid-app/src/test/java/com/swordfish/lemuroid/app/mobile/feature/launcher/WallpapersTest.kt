package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.library.MetaSystemID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WallpapersTest {
    private val a = ArtRef("file:///w/snes.jpg", 1)
    private val d = ArtRef("file:///w/_default.jpg", 1)
    private val c = ArtRef("content://x/snes-fundo.jpg", 1)

    @Test
    fun downloadsEveryConsoleButDosAndTic80PlusDefault() {
        val names = Wallpapers.downloads().map { it.first }
        assertEquals(names.distinct(), names)
        assertEquals(true, "snes" in names && "_default" in names)
        // Favoritos têm arte própria no APK (spec 0011): não baixa a do Epic Noir.
        assertEquals(false, "dos" in names || "tic80" in names || ArtPack.FAVORITES in names)
        // Todos os nomes, menos os dois sem wallpaper no Epic Noir e os Favoritos, mais o padrão.
        assertEquals(ArtPack.allNames().size - 2, names.size)
    }

    @Test
    fun urlPointsToEpicNoir() {
        val url = Wallpapers.downloads().toMap().getValue("snes")
        assertEquals(
            "https://raw.githubusercontent.com/anthonycaccese/epic-noir-revisited-es-de/master/_inc/systems/artwork/snes.jpg",
            url,
        )
    }

    @Test
    fun customWallpaperWins() =
        assertEquals(
            c,
            Wallpapers.pick(
                "snes",
                mapOf("snes" to a, "_default" to d),
                mapOf(
                    "snes-fundo" to c,
                ),
            ),
        )

    @Test
    fun downloadedThenDefault() {
        assertEquals(a, Wallpapers.pick("snes", mapOf("snes" to a, "_default" to d), emptyMap()))
        assertEquals(d, Wallpapers.pick("dos", mapOf("_default" to d), emptyMap()))
        assertEquals(d, Wallpapers.pick(null, mapOf("_default" to d), emptyMap()))
    }

    @Test
    fun chosenInTheAppBeatsArtFolderAndDownload() {
        val chosen = ArtRef("file:///chosen/snes.jpg", 5)
        assertEquals(
            chosen,
            Wallpapers.pick("snes", mapOf("snes" to a), mapOf("snes-fundo" to c), mapOf("snes" to chosen)),
        )
    }

    @Test
    fun stateUsesWallpaperChosenInTheApp() {
        val chosen = ArtRef("file:///chosen/snes.jpg", 5)
        val block = LauncherBlock.System(MetaSystemID.SNES, "x", emptyList())
        val state = LauncherState(wallpapers = mapOf("snes" to a), chosenWallpapers = mapOf("snes" to chosen))
        assertEquals(chosen, state.wallpaperOf(block))
        assertEquals(true, state.hasChosenWallpaper(block))
        assertEquals(false, LauncherState().hasChosenWallpaper(block))
    }

    @Test
    fun nothingDownloadedIsNull() = assertNull(Wallpapers.pick("snes", emptyMap(), emptyMap()))

    @Test
    fun customStripIsNotAWallpaper() = assertNull(Wallpapers.pick("snes", emptyMap(), mapOf("snes" to c)))

    @Test
    fun stateUsesCustomFromArtFolder() {
        val block = LauncherBlock.System(MetaSystemID.SNES, "x", emptyList())
        val state = LauncherState(wallpapers = mapOf("snes" to a), systemArt = mapOf("snes-fundo" to c))
        assertEquals(c, state.wallpaperOf(block))
    }
}

class LauncherThemeChoiceTest {
    @Test
    fun parsesKeys() {
        assertEquals(LauncherThemeChoice.PS5, LauncherThemeChoice.parse("ps5"))
        assertEquals(LauncherThemeChoice.PS3, LauncherThemeChoice.parse("ps3"))
        assertEquals(LauncherThemeChoice.ARTFLIX, LauncherThemeChoice.parse("artflix"))
    }

    @Test
    fun allThemesUseWallpapers() {
        // Spec 0011: fundos como o PS5 em todos os temas, inclusive o Artflix.
        LauncherThemeChoice.entries.forEach { assertEquals(it.name, true, it.usesWallpapers) }
    }

    @Test
    fun unknownIsArtflix() {
        assertEquals(LauncherThemeChoice.ARTFLIX, LauncherThemeChoice.parse(null))
        assertEquals(LauncherThemeChoice.ARTFLIX, LauncherThemeChoice.parse("x"))
    }
}
