package com.swordfish.lemuroid.app.mobile.feature.java

import javax.microedition.shell.MicroActivity
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

/** Menu ☰ dos Jogos Java e o espaço do controle de toque (spec 0014, passo 6). */
class JavaGameMenuTest {
    @Test
    fun emPeOControleFicaEmbaixo() {
        // Tela 720x1600; cada lado com 360x468, presos nos cantos de baixo.
        val area =
            JavaGameMenu.controlsArea(
                720,
                1600,
                intArrayOf(0, 1132, 360, 1600),
                intArrayOf(360, 1132, 720, 1600),
            )
        assertArrayEquals(intArrayOf(0, 0, 0, 468), area)
    }

    @Test
    fun deitadoOControleFicaDosLados() {
        val area =
            JavaGameMenu.controlsArea(
                1600,
                720,
                intArrayOf(0, 122, 460, 720),
                intArrayOf(1140, 122, 1600, 720),
            )
        assertArrayEquals(intArrayOf(460, 0, 460, 0), area)
    }

    @Test
    fun ladoDeTamanhoDiferenteUsaOMaior() {
        val area =
            JavaGameMenu.controlsArea(
                720,
                1600,
                intArrayOf(0, 1200, 360, 1600),
                intArrayOf(360, 1100, 720, 1600),
            )
        assertArrayEquals(intArrayOf(0, 0, 0, 500), area)
    }

    @Test
    fun janelaPequenaNaoSomeComATela() {
        // Tela dividida deitada: os dois lados ocupariam a largura toda; o controle fica por cima.
        val deitada =
            JavaGameMenu.controlsArea(
                800,
                720,
                intArrayOf(0, 200, 400, 720),
                intArrayOf(400, 200, 800, 720),
            )
        assertArrayEquals(intArrayOf(0, 0, 0, 0), deitada)
        // Em pé numa janela baixa: sobraria menos de um terço da altura.
        val baixa =
            JavaGameMenu.controlsArea(
                720,
                600,
                intArrayOf(0, 132, 360, 600),
                intArrayOf(360, 132, 720, 600),
            )
        assertArrayEquals(intArrayOf(0, 0, 0, 0), baixa)
    }

    @Test
    fun girarATelaTemTresEscolhas() {
        assertEquals(0, JavaGameMenu.orientationIndex(MicroActivity.ORIENTATION_DEFAULT))
        assertEquals(0, JavaGameMenu.orientationIndex(MicroActivity.ORIENTATION_AUTO))
        assertEquals(1, JavaGameMenu.orientationIndex(MicroActivity.ORIENTATION_PORTRAIT))
        assertEquals(2, JavaGameMenu.orientationIndex(MicroActivity.ORIENTATION_LANDSCAPE))
        assertEquals(MicroActivity.ORIENTATION_DEFAULT, JavaGameMenu.orientationAt(0))
        assertEquals(MicroActivity.ORIENTATION_PORTRAIT, JavaGameMenu.orientationAt(1))
        assertEquals(MicroActivity.ORIENTATION_LANDSCAPE, JavaGameMenu.orientationAt(2))
    }

    @Test
    fun oTamanhoDoJogoGanhaAMarca() {
        val labels = JavaGameMenu.sizeLabels(intArrayOf(128, 128), "(do jogo)")
        assertEquals(7, labels.size)
        assertEquals("128x128 (do jogo)", labels[0])
        assertEquals("240x320", labels[4])
        val semManifesto = JavaGameMenu.sizeLabels(null, "(do jogo)")
        assertEquals(6, semManifesto.size)
        assertEquals("240x320", semManifesto[3])
        val comum = JavaGameMenu.sizeLabels(intArrayOf(176, 208), "(do jogo)")
        assertEquals("176x208 (do jogo)", comum[1])
    }
}
