package com.swordfish.lemuroid.app.mobile.feature.launcher.ps3

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Ps3ColorsTest {
    private val red = Color(0xFFE53935)
    private val green = Color(0xFF43A047)

    @Test
    fun consolePaletteFollowsTheConsoleColor() {
        val forRed = ps3Colors(LauncherPalette.CONSOLE, red)
        val forGreen = ps3Colors(LauncherPalette.CONSOLE, green)
        assertNotEquals(forRed.gradient, forGreen.gradient)
        assertEquals(3, forRed.gradient.size)
    }

    @Test
    fun consolePaletteIsDarkerThanTheConsoleSoWhiteTextReads() {
        val colors = ps3Colors(LauncherPalette.CONSOLE, red)
        colors.gradient.forEach { assertTrue(it.luminance() < red.luminance()) }
        assertEquals(Color.White, colors.ink)
    }

    @Test
    fun fixedPalettesIgnoreTheConsoleAndUseTheirOwnInk() {
        val palette = LauncherPalette.CLARO
        val colors = ps3Colors(palette, red)
        assertEquals(colors, ps3Colors(palette, green))
        assertEquals(Color(palette.ink), colors.ink)
        assertEquals(Color(palette.background!!), colors.gradient.first())
    }

    @Test
    fun badgeTextContrastsWithTheInkCircle() {
        LauncherPalette.entries.forEach { palette ->
            val colors = ps3Colors(palette, red)
            val gap = kotlin.math.abs(colors.ink.luminance() - colors.badgeText.luminance())
            assertTrue("${palette.key}: $gap", gap > 0.4f)
        }
    }
}
