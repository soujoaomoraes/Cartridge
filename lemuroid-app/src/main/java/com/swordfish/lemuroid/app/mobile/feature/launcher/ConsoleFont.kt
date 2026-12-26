package com.swordfish.lemuroid.app.mobile.feature.launcher

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.swordfish.lemuroid.R

/**
 * Fonte do nome grande do console sobre o wallpaper, a mesma do tema Epic Noir: Bebas Neue (Dharma Type,
 * SIL Open Font License 1.1; licença em `assets/licenses/bebas-neue-OFL.txt`).
 */
internal val ConsoleFont = FontFamily(Font(R.font.bebas_neue))

/**
 * Tamanho que cabe [title] numa linha de [width] unidades (Bebas Neue tem letras de ~0,42 do tamanho),
 * nunca acima de [max] nem abaixo de [MIN_CONSOLE_NAME_SIZE].
 */
internal fun consoleNameSize(
    title: String,
    width: Float,
    max: Float,
): Float = (maxOf(width, 0f) / (maxOf(title.length, 1) * 0.42f)).coerceIn(MIN_CONSOLE_NAME_SIZE, max)

private const val MIN_CONSOLE_NAME_SIZE = 18f
