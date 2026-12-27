// Cartridge: os 6 botões do Saturn dentro de um círculo, em duas fileiras (X Y Z em cima, A B C embaixo).
package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.touchinput.radial.layouts.SaturnKeys
import com.swordfish.touchinput.radial.layouts.SaturnPad
import gg.padkit.ids.Id
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SaturnPadTest {
    private val keys = SaturnKeys.STANDARD
    private val anchors = SaturnPad.anchors(rotation = 0f, keys = keys)

    @Test
    fun `seis botoes na ordem X Y Z e A B C`() {
        val ids = anchors.map { it.buttons.single() }
        val expected = listOf(keys.x, keys.y, keys.z, keys.a, keys.b, keys.c).map { Id.Key(it) }
        assertEquals(expected, ids)
    }

    @Test
    fun `todos os botoes ficam dentro do circulo`() {
        // A PadKit põe o centro do botão em posição * (1 - tamanho) / 2 do diâmetro:
        // com |posição| <= 1 o botão inteiro cabe no círculo de fundo.
        anchors.forEach { assertTrue("${it.position} sai do círculo", it.position.getDistance() <= 1f) }
    }

    @Test
    fun `botoes nao se encostam`() {
        for (i in anchors.indices) {
            for (j in i + 1 until anchors.size) {
                val a = anchors[i]
                val b = anchors[j]
                val centers = (a.position - b.position).getDistance() * (1f - a.size) / 2f
                assertTrue("botões $i e $j se sobrepõem", centers >= a.size)
            }
        }
    }

    @Test
    fun `fileira de cima acima da de baixo e da esquerda para a direita`() {
        val top = anchors.take(3)
        val bottom = anchors.drop(3)
        assertTrue(top.maxOf { it.position.y } < bottom.minOf { it.position.y })
        listOf(top, bottom).forEach { row ->
            assertTrue(row[0].position.x < row[1].position.x && row[1].position.x < row[2].position.x)
        }
    }

    @Test
    fun `botoes com tamanho bom para o dedo`() {
        anchors.forEach { assertTrue(it.size >= 0.27f) }
    }

    @Test
    fun `YabaSanshiro usa as teclas dele`() {
        val ids = SaturnPad.anchors(0f, SaturnKeys.YABASANSHIRO).map { it.buttons.single() }
        assertEquals(Id.Key(SaturnKeys.YABASANSHIRO.z), ids[2])
        assertEquals(Id.Key(SaturnKeys.YABASANSHIRO.c), ids[5])
    }
}
