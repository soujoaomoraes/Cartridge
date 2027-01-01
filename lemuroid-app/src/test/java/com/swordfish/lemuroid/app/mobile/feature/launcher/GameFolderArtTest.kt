package com.swordfish.lemuroid.app.mobile.feature.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** A pasta `_arte/jogos` (spec 0018): nomes dos arquivos e ordem das imagens. */
class GameFolderArtTest {
    private val box = "https://thumbnails.libretro.com/Nintendo - Game Boy Advance/Named_Boxarts/Pokemon.png"

    private fun file(
        name: String,
        modified: Long = 1,
    ) = GameFolderArt.FolderFile(name, "content://arte/$name", modified)

    @Test
    fun coverAndScreenOfEachGame() {
        val index =
            GameFolderArt.index(
                listOf(
                    file("Pokemon - Fire Red (BR).png"),
                    file("pokemon - fire red (br)-tela.JPG"),
                    file("Sonic.webp"),
                    file("leia-me.txt"),
                    file(".png"),
                ),
            )
        assertEquals(
            GameFolderArt.Art(cover = "content://arte/Pokemon - Fire Red (BR).png", screen = "content://arte/pokemon - fire red (br)-tela.JPG"),
            index["pokemon - fire red (br)"],
        )
        assertEquals(GameFolderArt.Art(cover = "content://arte/Sonic.webp"), index["sonic"])
        assertEquals(setOf("pokemon - fire red (br)", "sonic"), index.keys)
    }

    @Test
    fun twoFilesForTheSameImageKeepTheNewest() {
        val index = GameFolderArt.index(listOf(file("Sonic.png", modified = 5), file("Sonic.jpg", modified = 9), file("sonic.webp", modified = 2)))
        assertEquals("content://arte/Sonic.jpg", index["sonic"]?.cover)
    }

    @Test
    fun keyOfTheGameIsItsFileNameWithoutExtension() {
        assertEquals("pokemon - fire red (br)", GameFolderArt.keyOf("Pokemon - Fire Red (BR).gba"))
        assertEquals("mk", GameFolderArt.keyOf("MK.zip"))
        assertEquals("sem extensao", GameFolderArt.keyOf("Sem Extensao"))
    }

    @Test
    fun namesOfTheFilesTheAppWrites() {
        assertEquals("Pokemon - Fire Red (BR).png", GameFolderArt.fileName("Pokemon - Fire Red (BR).gba", screen = false, extension = "png"))
        assertEquals("Pokemon - Fire Red (BR)-tela.jpg", GameFolderArt.fileName("Pokemon - Fire Red (BR).gba", screen = true, extension = "jpg"))
    }

    @Test
    fun coverChosenInTheAppWinsOverTheFolder() {
        assertEquals("file:///capas/cover_1.png", LauncherArt.coverUrl("file:///capas/cover_1.png", folderCover = "content://arte/x.png"))
    }

    @Test
    fun folderCoverWinsOverLibretro() {
        assertEquals("content://arte/x.png", LauncherArt.coverUrl(box, folderCover = "content://arte/x.png"))
        assertEquals(box, LauncherArt.coverUrl(box, folderCover = null))
        assertNull(LauncherArt.coverUrl(null, folderCover = null))
    }

    @Test
    fun bigImageOrder() {
        // Escolhida no app › -tela da pasta › tela de título do libretro › capa (a da pasta, se houver).
        assertEquals(
            listOf("file:///tela.png", "content://arte/x-tela.png", LauncherArt.title(box), "content://arte/x.png"),
            LauncherArt.bigArt(box, custom = "file:///tela.png", folder = GameFolderArt.Art("content://arte/x.png", "content://arte/x-tela.png")),
        )
        assertEquals(
            listOf(LauncherArt.title(box), box),
            LauncherArt.bigArt(box, custom = null, folder = null),
        )
    }
}
