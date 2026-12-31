package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.library.Pico8Multicart
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.storage.local.GameCacheUtils
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * Jogos de PICO-8 com vários cartuchos: o fake-08 abre os outros (load) e os .lua (#include)
 * na mesma pasta do cartucho. O app copia só o jogo e os arquivos extras para o cache,
 * então os irmãos entram como arquivos extras do jogo.
 */
class Pico8MulticartTest {
    @Test
    fun cartsWithTheSameNameStartGoTogether() {
        val folder =
            listOf(
                "solitomb.p8.png",
                "solitomb_game.p8.png",
                "solitomb_shop.p8.png",
                "solitomb_title.p8.png",
            )
        assertEquals(
            listOf("solitomb_game.p8.png", "solitomb_shop.p8.png", "solitomb_title.p8.png"),
            Pico8Multicart.siblingsOf("solitomb.p8.png", folder),
        )
        assertEquals(
            listOf("solitomb.p8.png", "solitomb_game.p8.png", "solitomb_shop.p8.png"),
            Pico8Multicart.siblingsOf("solitomb_title.p8.png", folder),
        )
    }

    @Test
    fun luaFilesOfTheFolderAlwaysGoTogether() {
        val folder = listOf("poom_0.p8", "poom_1.p8", "poom_e1.p8", "main.lua", "title.lua", "readme.txt")
        assertEquals(
            listOf("poom_1.p8", "poom_e1.p8", "main.lua", "title.lua"),
            Pico8Multicart.siblingsOf("poom_0.p8", folder),
        )
    }

    @Test
    fun unrelatedCartsInTheSameFolderStayApart() {
        val folder =
            listOf("ascent.p8.png", "birds_with_guns.p8.png", "high_stakes.p8.png", "intoruins.p8.png", "intoruins_main.p8.png")
        assertEquals(emptyList<String>(), Pico8Multicart.siblingsOf("ascent.p8.png", folder))
        assertEquals(emptyList<String>(), Pico8Multicart.siblingsOf("birds_with_guns.p8.png", folder))
        assertEquals(listOf("intoruins_main.p8.png"), Pico8Multicart.siblingsOf("intoruins.p8.png", folder))
    }

    @Test
    fun nameStartIgnoresCaseAndDashes() {
        val folder = listOf("Game-Part1.P8", "game-part2.p8.png", "gamer.p8")
        assertEquals(listOf("game-part2.p8.png"), Pico8Multicart.siblingsOf("Game-Part1.P8", folder))
    }

    @Test
    fun theGameNameComesOnlyFromItsOwnCart() {
        // A busca procura o nome nos arquivos extras antes do principal; com irmãos, o título vinha do irmão.
        val siblings = listOf("solitomb_game.p8.png", "solitomb_title.p8.png")
        assertEquals(
            listOf("solitomb.p8.png"),
            Pico8Multicart.filesForMetadata("solitomb.p8.png", siblings) { it },
        )
        // Outros consoles (ex.: .cue com faixas .bin) continuam como no Lemuroid: extras em ordem, depois o principal.
        assertEquals(
            listOf("a.bin", "b.bin", "jogo.cue"),
            Pico8Multicart.filesForMetadata("jogo.cue", listOf("b.bin", "a.bin")) { it },
        )
    }

    @Test
    fun eachPico8GameHasItsOwnCacheFolder() {
        // Dois jogos com main.lua não podem dividir a mesma pasta de cache.
        assertEquals(File("cache-saf/pico8/3").path, GameCacheUtils.cachePath("cache-saf", game(3)))
        assertEquals(File("cache-saf/pico8/4").path, GameCacheUtils.cachePath("cache-saf", game(4)))
    }

    private fun game(id: Int) =
        Game(
            id = id,
            fileName = "poom_0.p8",
            fileUri = "content://jogos/$id/poom_0.p8",
            title = "Jogo $id",
            systemId = "pico8",
            developer = null,
            coverFrontUrl = null,
            lastIndexedAt = 0,
        )

    @Test
    fun onlyPico8CartsHaveSiblings() {
        val folder = listOf("sonic.md", "sonic_2.md", "main.lua")
        assertEquals(emptyList<String>(), Pico8Multicart.siblingsOf("sonic.md", folder))
        assertEquals(emptyList<String>(), Pico8Multicart.siblingsOf("main.lua", folder))
    }
}
