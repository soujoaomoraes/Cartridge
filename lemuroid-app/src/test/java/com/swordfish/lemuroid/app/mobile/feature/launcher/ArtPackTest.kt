package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.library.MetaSystemID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArtPackTest {
    private fun system(id: MetaSystemID) = LauncherBlock.System(id, "x", emptyList())

    @Test
    fun everySystemHasAName() {
        MetaSystemID.entries.forEach { assertEquals(true, ArtPack.name(system(it)) != null) }
    }

    @Test
    fun namesFollowArtBookNext() {
        assertEquals("genesis", ArtPack.name(system(MetaSystemID.GENESIS)))
        assertEquals("mastersystem", ArtPack.name(system(MetaSystemID.SMS)))
        assertEquals("wonderswancolor", ArtPack.name(system(MetaSystemID.WS)))
        assertEquals("auto-favorites", ArtPack.name(LauncherBlock.Favorites(emptyList())))
    }

    @Test
    fun downloadsCoverAllNamesOnce() {
        val names = ArtPack.downloads(ArtStyle.PIXEL).map { it.first }
        assertEquals(MetaSystemID.entries.size + 1, names.size)
        assertEquals(names.size, names.toSet().size)
    }

    @Test
    fun urlUsesStyleFolder() {
        val url = ArtPack.downloads(ArtStyle.OUTLINE).toMap()["snes"]
        assertEquals(
            "https://raw.githubusercontent.com/anthonycaccese/art-book-next-es-de/main/_inc/systems/artwork-outline/snes.png",
            url,
        )
    }

    @Test
    fun noirWithoutDosFallsBackToPixel() {
        val url = ArtPack.downloads(ArtStyle.NOIR).toMap()["dos"]
        assertEquals(
            "https://raw.githubusercontent.com/anthonycaccese/art-book-next-es-de/main/_inc/systems/artwork/dos.png",
            url,
        )
    }

    @Test
    fun noneDownloadsNothing() = assertEquals(emptyList<Pair<String, String>>(), ArtPack.downloads(ArtStyle.NONE))

    @Test
    fun customFolderWins() {
        val art =
            ArtPack.merge(
                downloaded = mapOf("snes" to "file:a", "gba" to "file:b"),
                custom =
                    mapOf(
                        "snes" to "content:c",
                    ),
            )
        assertEquals("content:c", art["snes"])
        assertEquals("file:b", art["gba"])
    }

    @Test
    fun customNamesAreMatchedWithoutExtensionAndCase() {
        assertEquals("snes", ArtPack.nameOfFile("SNES.png"))
        assertNull(ArtPack.nameOfFile("snes.jpg.txt"))
        assertNull(ArtPack.nameOfFile(".png"))
    }

    @Test
    fun unknownStyleIsNone() = assertEquals(ArtStyle.NONE, ArtStyle.parse("x"))
}
