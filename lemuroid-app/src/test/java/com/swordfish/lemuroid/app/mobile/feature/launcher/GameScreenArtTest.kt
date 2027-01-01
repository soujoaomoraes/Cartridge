package com.swordfish.lemuroid.app.mobile.feature.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

/** A imagem do jogo escolhida na tela de edição (spec 0018): ordem das imagens e arquivos guardados. */
class GameScreenArtTest {
    private val box = "https://thumbnails.libretro.com/Nintendo - Game Boy Advance/Named_Boxarts/Pokemon.png"

    @Test
    fun chosenImageComesFirst() {
        assertEquals(
            listOf("file:///tela.png", LauncherArt.title(box), box),
            LauncherArt.bigArt(box, custom = "file:///tela.png"),
        )
    }

    @Test
    fun withoutChosenImageItIsTheLibretroOne() {
        assertEquals(LauncherArt.bigArt(box), LauncherArt.bigArt(box, custom = null))
    }

    @Test
    fun javaGameWithChosenImageShowsIt() {
        val icon = "file:///data/jogos-java-icones/x.png".replace("jogos-java-icones", com.swordfish.lemuroid.lib.storage.local.JarInfo.ICONS_DIR)
        assertEquals(listOf("file:///tela.png"), LauncherArt.bigArt(icon, custom = "file:///tela.png"))
    }

    @Test
    fun indexReadsTheGameOfEachFile() {
        val index =
            GameScreenArt.index(
                listOf("tela_12.aaaa.png", "tela_7.bbbb.jpg", "outro.png", "tela_x.cccc.png", "tela_12"),
                folder = "/imagens",
            )
        assertEquals(mapOf(12 to "file:///imagens/tela_12.aaaa.png", 7 to "file:///imagens/tela_7.bbbb.jpg"), index)
    }

    @Test
    fun twoImagesForTheSameGameKeepTheNewest() {
        // O app pode morrer entre gravar a nova e apagar a antiga: o nome começa pela hora da gravação.
        val index =
            GameScreenArt.index(
                listOf("tela_3.1800000000000-bbbb.png", "tela_3.1700000000000-zzzz.png"),
                folder = "/imagens",
            )
        assertEquals(mapOf(3 to "file:///imagens/tela_3.1800000000000-bbbb.png"), index)
    }
}
