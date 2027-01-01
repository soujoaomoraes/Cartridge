package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.app.mobile.feature.launcher.GameFolderArt.Art
import com.swordfish.lemuroid.app.mobile.feature.launcher.GameFolderArt.FolderFile
import com.swordfish.lemuroid.lib.storage.local.GameArtFiles
import com.swordfish.lemuroid.lib.storage.local.GameArtFiles.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Spec 0018: `capa` e `tela` junto do jogo (na pasta dele ou dentro do zip). */
class GameFolderArtTest {
    private val box = "https://thumbnails.libretro.com/Nintendo - Game Boy Advance/Named_Boxarts/Pokemon.png"
    private val title = "https://thumbnails.libretro.com/Nintendo - Game Boy Advance/Named_Titles/Pokemon.png"

    @Test
    fun acceptsPortugueseAndEnglishNamesInAnyCase() {
        assertEquals(Kind.COVER, GameFolderArt.kindOf("capa.png"))
        assertEquals(Kind.COVER, GameFolderArt.kindOf("Cover.JPG"))
        assertEquals(Kind.COVER, GameFolderArt.kindOf("capa.jpeg"))
        assertEquals(Kind.SCREEN, GameFolderArt.kindOf("tela.webp"))
        assertEquals(Kind.SCREEN, GameFolderArt.kindOf("SCREEN.png"))
    }

    @Test
    fun ignoresOtherFiles() {
        assertNull(GameFolderArt.kindOf("Pokemon Fire Red.gba"))
        assertNull(GameFolderArt.kindOf("capa.gif"))
        assertNull(GameFolderArt.kindOf("capa2.png"))
        assertNull(GameFolderArt.kindOf("capa"))
        // Um cartucho de PICO-8 não é capa.
        assertNull(GameFolderArt.kindOf("capa.p8.png"))
        // Caminho dentro do zip: vale o nome do arquivo.
        assertEquals(Kind.COVER, GameFolderArt.kindOf("imagens/capa.png"))
    }

    @Test
    fun indexesCoverAndScreenNewestWins() {
        val art =
            GameFolderArt.index(
                listOf(
                    FolderFile("capa.png", "uri/capa.png", modified = 2),
                    FolderFile("cover.jpg", "uri/cover.jpg", modified = 1),
                    FolderFile("tela.png", "uri/tela.png", modified = 1),
                    FolderFile("jogo.gba", "uri/jogo.gba", modified = 3),
                ),
            )
        assertEquals(Art(cover = "uri/capa.png", screen = "uri/tela.png"), art)
    }

    @Test
    fun emptyFolderHasNoArt() {
        assertTrue(GameFolderArt.index(listOf(FolderFile("jogo.gba", "u", 1))).isEmpty)
    }

    @Test
    fun onlyFoldersWithASingleGameLendTheirArt() {
        val games =
            mapOf(
                1 to "primary:Jogos/gba/Pokemon/Pokemon.gba",
                2 to "primary:Jogos/gba/Mario.gba",
                3 to "primary:Jogos/gba/Zelda.gba",
            )
        assertEquals(setOf(1), GameFolderArt.singleGameFolders(games) { GameFolderArt.parentDocumentId(it) }.values.toSet())
    }

    @Test
    fun parentOfADocument() {
        assertEquals("primary:Jogos/gba/Pokemon", GameFolderArt.parentDocumentId("primary:Jogos/gba/Pokemon/Pokemon.gba"))
        // Na raiz, ou com id sem caminho (Downloads: `msf:1234`), o jogo não tem pasta própria.
        assertNull(GameFolderArt.parentDocumentId("primary:Pokemon.gba"))
        assertNull(GameFolderArt.parentDocumentId("msf:1234"))
        assertNull(GameFolderArt.parentDocumentId("sem-pasta"))
    }

    @Test
    fun artInsideTheZipDoesNotCountAsPartOfTheGame() {
        // NES de 40 KB com uma capa de 300 KB: sem descontar, a ROM seria 12% do zip e o jogo sumiria.
        val entries = listOf("Jogo.nes" to 40_000L, "capa.png" to 300_000L, "imagens/tela.jpg" to 100_000L)
        assertEquals(40_000L, GameArtFiles.sizeWithoutArt(440_000L, entries))
        assertEquals(440_000L, GameArtFiles.sizeWithoutArt(440_000L, listOf("Jogo.nes" to 440_000L)))
    }

    @Test
    fun pico8CartIsItsOwnCover() {
        // O cartucho .p8.png já é a imagem do jogo (a etiqueta): vira a capa quando não há outra.
        assertEquals("content://x/jogo.p8.png", GameFolderArt.ownCover("jogo.p8.png", "content://x/jogo.p8.png"))
        assertEquals("u", GameFolderArt.ownCover("Jogo.P8.PNG", "u"))
        assertNull(GameFolderArt.ownCover("jogo.p8", "u"))
        assertNull(GameFolderArt.ownCover("jogo.gba", "u"))
    }

    @Test
    fun blankPico8LabelIsNotACover() {
        // Cartucho convertido da versão web: a etiqueta é uma cor só (os 2 bits baixos guardam o jogo).
        val blank = IntArray(128 * 128) { 0xFF1D2B53.toInt() or (it % 4) }
        assertTrue(GameFolderArt.isBlankLabel(blank))
        // Etiqueta de verdade: várias cores.
        val label = IntArray(128 * 128) { if (it % 3 == 0) 0xFFFF004D.toInt() else 0xFF29ADFF.toInt() }
        assertFalse(GameFolderArt.isBlankLabel(label))
    }

    @Test
    fun folderBeatsZipFieldByField() {
        val folder = Art(cover = "pasta/capa.png")
        val zip = Art(cover = "zip/capa.png", screen = "zip/tela.png")
        assertEquals(Art(cover = "pasta/capa.png", screen = "zip/tela.png"), folder.orElse(zip))
    }

    @Test
    fun onlyZipsAreOpened() {
        assertTrue(GameFolderArt.isZip("content://x/tree/primary%3AJogos/document/primary%3AJogos%2Ffbneo%2Fmslug.zip"))
        assertTrue(GameFolderArt.isZip("file:///sdcard/Jogos/gba/Pokemon.ZIP"))
        assertFalse(GameFolderArt.isZip("file:///sdcard/Jogos/gba/Pokemon.gba"))
    }

    @Test
    fun folderCoverComesBeforeLibretro() {
        assertEquals("pasta/capa.png", LauncherArt.coverUrl(box, "pasta/capa.png"))
        assertEquals(box, LauncherArt.coverUrl(box, null))
        assertNull(LauncherArt.coverUrl(null, null))
    }

    @Test
    fun bigArtOrder() {
        // tela da pasta › tela de título do libretro › capa (a da pasta, se houver)
        assertEquals(listOf("tela", title, "capa"), LauncherArt.bigArt(box, Art(cover = "capa", screen = "tela")))
        assertEquals(listOf(title, box), LauncherArt.bigArt(box, null))
        assertEquals(listOf("capa"), LauncherArt.bigArt(null, Art(cover = "capa")))
    }

    @Test
    fun javaIconIsNotShownBigButFolderArtIs() {
        val icon = "file:///data/files/cartridge-java-icones/jogo.png"
        assertEquals(emptyList<String>(), LauncherArt.bigArt(icon, null))
        assertEquals(listOf("capa"), LauncherArt.bigArt(icon, Art(cover = "capa")))
        // Na fileira, a capa da pasta vence o ícone.
        assertEquals("capa", LauncherArt.coverUrl(icon, "capa"))
    }

    @Test
    fun tileUsesFolderCover() {
        val snap = "https://thumbnails.libretro.com/Nintendo - Game Boy Advance/Named_Snaps/Pokemon.png"
        assertEquals(listOf(snap, "capa"), LauncherArt.tileArt(box, "capa"))
        assertEquals(listOf("capa"), LauncherArt.tileArt(null, "capa"))
    }
}
