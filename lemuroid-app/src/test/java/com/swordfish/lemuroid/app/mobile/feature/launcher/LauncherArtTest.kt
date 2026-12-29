package com.swordfish.lemuroid.app.mobile.feature.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val BOX =
    "https://thumbnails.libretro.com/Nintendo%20-%20Super%20Nintendo%20Entertainment%20System/" +
        "Named_Boxarts/Chrono%20Trigger%20(USA).png"

class LauncherArtTest {
    @Test
    fun titleSwapsFolder() = assertEquals(BOX.replace("/Named_Boxarts/", "/Named_Titles/"), LauncherArt.title(BOX))

    @Test
    fun snapSwapsFolder() = assertEquals(BOX.replace("/Named_Boxarts/", "/Named_Snaps/"), LauncherArt.snap(BOX))

    @Test
    fun coverIsUnchanged() = assertEquals(BOX, LauncherArt.cover(BOX))

    @Test
    fun customCoverIsKept() {
        val f = "file:///storage/emulated/0/capa.png"
        assertEquals(f, LauncherArt.title(f))
        assertEquals(f, LauncherArt.snap(f))
    }

    @Test
    fun contentUriIsKept() = assertEquals("content://x/y", LauncherArt.title("content://x/y"))

    @Test
    fun nullStaysNull() {
        assertNull(LauncherArt.title(null))
        assertNull(LauncherArt.snap(null))
        assertNull(LauncherArt.cover(null))
    }

    @Test
    fun blankIsNull() = assertNull(LauncherArt.title("  "))

    @Test
    fun bigArtFallsBackToCover() = assertEquals(listOf(LauncherArt.title(BOX), BOX), LauncherArt.bigArt(BOX))

    @Test
    fun tileArtFallsBackToCover() = assertEquals(listOf(LauncherArt.snap(BOX), BOX), LauncherArt.tileArt(BOX))

    @Test
    fun customCoverHasSingleCandidate() =
        assertEquals(listOf("file:///capa.png"), LauncherArt.bigArt("file:///capa.png"))

    @Test
    fun nullCoverHasNoCandidates() = assertEquals(emptyList<String>(), LauncherArt.tileArt(null))

    @Test
    fun javaIconIsNotStretchedAsBigArt() {
        // O ícone de um jogo Java (32 px) ampliado ficava todo quadriculado: no lugar, o wallpaper do console.
        val icon = "file:///data/user/0/app/files/cartridge-java-icones/abc.png"
        assertEquals(emptyList<String>(), LauncherArt.bigArt(icon))
        assertEquals(listOf(icon), LauncherArt.tileArt(icon))
        assertEquals(icon, LauncherArt.cover(icon))
    }
}
