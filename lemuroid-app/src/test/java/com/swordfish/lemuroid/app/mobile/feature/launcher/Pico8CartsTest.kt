package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.app.mobile.feature.launcher.Pico8Carts.Cart
import org.junit.Assert.assertEquals
import org.junit.Test

/** Jogo de PICO-8 com vários cartuchos numa pasta: a biblioteca mostra só o principal. */
class Pico8CartsTest {
    private fun cart(
        id: Int,
        name: String,
        folder: String? = "primary:jogos/pico8/poom",
    ) = Cart(id, name, folder)

    @Test
    fun cartNamedLikeTheFolderIsTheMainOne() {
        val carts =
            listOf(
                cart(1, "solitomb.p8.png", "primary:jogos/pico8/solitomb"),
                cart(2, "solitomb_game.p8.png", "primary:jogos/pico8/solitomb"),
                cart(3, "Solitomb_Shop.p8.png", "primary:jogos/pico8/solitomb"),
            )
        assertEquals(setOf(2, 3), Pico8Carts.hidden(carts))
    }

    @Test
    fun withoutOneNamedLikeTheFolderTheFirstNumberedCartIsTheMainOne() {
        val carts = listOf(cart(1, "poom_1.p8"), cart(2, "poom_0.p8"), cart(3, "poom_e1.p8"))
        assertEquals(setOf(1, 3), Pico8Carts.hidden(carts))
    }

    @Test
    fun folderNameIgnoresCase() {
        val carts = listOf(cart(1, "POOM_0.P8", "primary:jogos/pico8/Poom"), cart(2, "poom_1.p8", "primary:jogos/pico8/Poom"))
        assertEquals(setOf(2), Pico8Carts.hidden(carts))
    }

    @Test
    fun withoutAMainCartEverythingStaysVisible() {
        val carts = listOf(cart(1, "a.p8"), cart(2, "b.p8"))
        assertEquals(emptySet<Int>(), Pico8Carts.hidden(carts))
    }

    @Test
    fun onlyCartsNamedAfterTheFolderAreHidden() {
        // Na pasta geral do PICO-8, um jogo que não começa com o nome da pasta nunca some.
        val carts =
            listOf(
                cart(1, "pico8_0.p8", "primary:jogos/pico8"),
                cart(2, "ascent.p8.png", "primary:jogos/pico8"),
                cart(3, "pico8_1.p8", "primary:jogos/pico8"),
            )
        assertEquals(setOf(3), Pico8Carts.hidden(carts))
    }

    @Test
    fun aCartWithoutFolderIsNeverHidden() {
        val carts = listOf(cart(1, "x.p8", null), cart(2, "x_0.p8", null))
        assertEquals(emptySet<Int>(), Pico8Carts.hidden(carts))
    }

    @Test
    fun fileFoldersWork() {
        val carts =
            listOf(
                cart(1, "intoruins.p8.png", "/storage/emulated/0/jogos/pico8/intoruins"),
                cart(2, "intoruins_main.p8.png", "/storage/emulated/0/jogos/pico8/intoruins"),
            )
        assertEquals(setOf(2), Pico8Carts.hidden(carts))
    }

    @Test
    fun mainCartIsNamedAfterTheFolder() {
        val carts =
            listOf(
                cart(1, "poom_0.p8", "primary:jogos/pico8/Poom"),
                cart(2, "poom_1.p8", "primary:jogos/pico8/Poom"),
                cart(3, "ascent.p8.png", "primary:jogos/pico8"),
                cart(4, "a.p8", "primary:jogos/pico8/x"),
                cart(5, "b.p8", "primary:jogos/pico8/x"),
            )
        assertEquals(mapOf(1 to "Poom"), Pico8Carts.mainTitles(carts))
    }
}
