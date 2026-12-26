package com.swordfish.lemuroid.app.mobile.feature.launcher.ps3

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherPalette

/**
 * Cores do tema C, tiradas da Paleta do app. Em "Cor do console" o fundo é um degradê da cor do
 * console escurecida (texto branco); nas outras paletas, o fundo e o texto da própria paleta.
 */
internal data class Ps3Colors(
    /** Três paradas do degradê diagonal do fundo. */
    val gradient: List<Color>,
    /** Texto, ícones e o círculo dos atalhos. */
    val ink: Color,
    /** Segunda linha da onda. */
    val waveAccent: Color,
) {
    /** Letra dentro do círculo do atalho e do botão da biblioteca vazia. */
    val badgeText: Color get() = gradient.first()

    /**
     * Opacidade mínima do véu sobre o wallpaper para o texto ter contraste 4,5:1 no pior caso: wallpaper
     * preto sob texto escuro (Claro, Retrô) ou cinza médio sob texto claro (os do Epic Noir são escuros).
     */
    val veilAlpha: Float get() {
        val worst = if (ink.luminance() < 0.5f) Color.Black else Color(WORST_WALLPAPER_UNDER_LIGHT_TEXT)
        var alpha = MIN_VEIL
        while (alpha < 1f && contrast(ink, badgeText.copy(alpha = alpha).compositeOver(worst)) < VEIL_CONTRAST) {
            alpha += 0.05f
        }
        return minOf(alpha, 1f)
    }
}

private fun contrast(
    a: Color,
    b: Color,
): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

private const val MIN_VEIL = 0.55f
private const val VEIL_CONTRAST = 4.6f
private const val WORST_WALLPAPER_UNDER_LIGHT_TEXT = 0xFF808080

internal fun ps3Colors(
    palette: LauncherPalette,
    console: Color,
): Ps3Colors {
    val background = palette.background
    val panel = palette.panel
    if (background == null || panel == null) {
        return Ps3Colors(
            gradient =
                listOf(
                    darkened(console, 0.55f),
                    darkened(console, 0.25f),
                    darkened(console, 0.7f),
                ),
            ink = Color.White,
            waveAccent = lerp(console, Color.White, 0.5f),
        )
    }
    val accent = Color(palette.accent)
    return Ps3Colors(
        gradient = listOf(Color(background), lerp(Color(panel), accent, 0.12f), Color(background)),
        ink = Color(palette.ink),
        waveAccent = accent,
    )
}

/**
 * Escurece a cor do console pelo menos [fraction] e, se ainda faltar, até o texto branco ter
 * contraste [MIN_WHITE_CONTRAST] (consoles claros, como o dourado dos Favoritos).
 */
private fun darkened(
    console: Color,
    fraction: Float,
): Color {
    var amount = fraction
    var color = lerp(console, Color.Black, amount)
    while (whiteContrast(color) < MIN_WHITE_CONTRAST && amount < 1f) {
        amount = minOf(1f, amount + 0.05f)
        color = lerp(console, Color.Black, amount)
    }
    return color
}

private fun whiteContrast(background: Color): Float = 1.05f / (background.luminance() + 0.05f)

/** Acima dos 4,5 da WCAG para sobrar contraste nos textos com transparência. */
private const val MIN_WHITE_CONTRAST = 5.5f

/** Troca de console ou de paleta com transição suave. */
@Composable
internal fun animatedPs3Colors(target: Ps3Colors): Ps3Colors {
    val spec = tween<Color>(COLOR_MILLIS)
    val start by animateColorAsState(target.gradient[0], spec, label = "ps3Start")
    val middle by animateColorAsState(target.gradient[1], spec, label = "ps3Middle")
    val end by animateColorAsState(target.gradient[2], spec, label = "ps3End")
    val ink by animateColorAsState(target.ink, spec, label = "ps3Ink")
    val wave by animateColorAsState(target.waveAccent, spec, label = "ps3Wave")
    return Ps3Colors(listOf(start, middle, end), ink, wave)
}

private const val COLOR_MILLIS = 450

internal val LocalPs3Colors = compositionLocalOf { ps3Colors(LauncherPalette.CONSOLE, Color(0xFF1A4AA8)) }
