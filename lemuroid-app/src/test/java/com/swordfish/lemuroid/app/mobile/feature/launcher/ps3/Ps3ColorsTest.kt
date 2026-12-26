package com.swordfish.lemuroid.app.mobile.feature.launcher.ps3

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherPalette
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherSystems
import com.swordfish.lemuroid.lib.library.MetaSystemID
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

    @Test
    fun whiteTextReadsOnEveryConsoleColor() {
        val consoles =
            MetaSystemID.entries.mapNotNull { LauncherSystems.info(it)?.color } +
                listOf(LauncherSystems.FAVORITES_COLOR, LauncherSystems.UNKNOWN_COLOR, 0xFFFFFFFF)
        consoles.forEach { console ->
            val colors = ps3Colors(LauncherPalette.CONSOLE, Color(console))
            colors.gradient.forEach { stop ->
                val ratio = (colors.ink.luminance() + 0.05f) / (stop.luminance() + 0.05f)
                assertTrue("${console.toString(16)}: $ratio", ratio >= 4.5f)
            }
        }
    }

    @Test
    fun veilKeepsInkReadableOverTheWorstWallpaper() {
        val consoles = listOf(red, green, Color(LauncherSystems.FAVORITES_COLOR), Color(LauncherSystems.UNKNOWN_COLOR))
        LauncherPalette.entries.forEach { palette ->
            consoles.forEach { console ->
                val colors = ps3Colors(palette, console)
                val darkInk = colors.ink.luminance() < 0.5f
                // Wallpapers do Epic Noir são escuros: pior caso preto para texto escuro, cinza médio para texto claro.
                val wallpaper = if (darkInk) Color.Black else Color(0xFF808080)
                val veil = colors.gradient.first().copy(alpha = colors.veilAlpha)
                val shown = veil.compositeOver(wallpaper)
                val light = maxOf(colors.ink.luminance(), shown.luminance())
                val dark = minOf(colors.ink.luminance(), shown.luminance())
                val ratio = (light + 0.05f) / (dark + 0.05f)
                assertTrue("${palette.key}: $ratio", ratio >= 4.5f)
            }
        }
    }
}
