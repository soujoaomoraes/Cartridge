package com.swordfish.lemuroid.app.mobile.feature.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherSwipeTest {
    private val step = 100f

    @Test
    fun `pouco movimento ainda nao anda`() {
        val r = LauncherSwipe.accumulate(acc = 0f, dx = -40f, step = step)
        assertEquals(0, r.steps)
        assertEquals(-40f, r.acc, 0.01f)
    }

    @Test
    fun `dedo para a esquerda anda para o proximo`() {
        val r = LauncherSwipe.accumulate(acc = -40f, dx = -20f, step = step)
        assertEquals(1, r.steps)
        assertEquals(40f, r.acc, 0.01f)
    }

    @Test
    fun `dedo para a direita volta para o anterior`() {
        val r = LauncherSwipe.accumulate(acc = 0f, dx = 60f, step = step)
        assertEquals(-1, r.steps)
    }

    @Test
    fun `movimento rapido soma varios passos de uma vez`() {
        val r = LauncherSwipe.accumulate(acc = 0f, dx = -260f, step = step)
        assertEquals(3, r.steps)
    }

    @Test
    fun `passos viram a seta do controle`() {
        assertEquals(LauncherNav.RIGHT, LauncherSwipe.nav(2))
        assertEquals(LauncherNav.LEFT, LauncherSwipe.nav(-1))
    }
}
