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
                downloaded = mapOf("snes" to ArtRef("file:a", 1), "gba" to ArtRef("file:b", 1)),
                custom = mapOf("snes" to ArtRef("content:c", 1)),
            )
        assertEquals("content:c", art["snes"]?.uri)
        assertEquals("file:b", art["gba"]?.uri)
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

class ArtDownloadTest {
    private val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3)

    private fun copy(
        bytes: ByteArray,
        max: Long = 1_000,
        stopped: () -> Boolean = { false },
    ): Pair<Boolean, ByteArray> {
        val out = java.io.ByteArrayOutputStream()
        val ok = ArtPack.copyImage(java.io.ByteArrayInputStream(bytes), out, max, isStopped = stopped)
        return ok to out.toByteArray()
    }

    private val jpeg =
        byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0, 0x10, 0x4A, 0x46, 1, 2)

    private fun copyJpeg(bytes: ByteArray): Boolean =
        ArtPack.copyImage(
            java.io.ByteArrayInputStream(bytes),
            java.io.ByteArrayOutputStream(),
            signatures = listOf(ArtPack.JPEG),
        ) { false }

    @Test
    fun acceptsJpegWhenAsked() = assertEquals(true, copyJpeg(jpeg))

    @Test
    fun jpegModeRejectsPng() = assertEquals(false, copyJpeg(png))

    @Test
    fun pngModeRejectsJpeg() = assertEquals(false, copy(jpeg).first)

    @Test
    fun copiesPng() {
        val (ok, out) = copy(png)
        assertEquals(true, ok)
        assertEquals(png.toList(), out.toList())
    }

    @Test
    fun rejectsNonPng() = assertEquals(false, copy("<html>404</html>".toByteArray()).first)

    @Test
    fun rejectsTooBig() = assertEquals(false, copy(png, max = 5).first)

    @Test
    fun stopsWhenCancelled() = assertEquals(false, copy(png, stopped = { true }).first)

    @Test
    fun workNamePerStyle() {
        assertEquals("ArtPackWork-pixel", ArtPack.workName(ArtStyle.PIXEL))
        assertEquals(
            listOf("ArtPackWork-outline", "ArtPackWork-noir"),
            ArtPack.otherWorkNames(ArtStyle.PIXEL),
        )
        assertEquals(3, ArtPack.otherWorkNames(ArtStyle.NONE).size)
    }

    @Test
    fun artRefKeyChangesWithVersion() {
        val a = ArtRef("content://x/snes.png", 1)
        val b = ArtRef("content://x/snes.png", 2)
        assertEquals(false, a.cacheKey == b.cacheKey)
    }
}
