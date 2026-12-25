package com.swordfish.lemuroid.app.mobile.feature.launcher

/**
 * Paletas do tema Artflix. Em CONSOLE, background/panel são nulos: usa a cor do console.
 * Cores em ARGB.
 */
enum class LauncherPalette(
    val key: String,
    val background: Long?,
    val panel: Long?,
    val ink: Long,
    val muted: Long,
    val accent: Long,
    val track: Long,
    val darkIcons: Boolean,
) {
    CLARO("claro", 0xFFF4F4F6, 0xFFF4F4F6, 0xFF16182A, 0xFF555B6E, 0xFF2EC4E6, 0xFFD8D9DF, true),
    ESCURO("escuro", 0xFF16171C, 0xFF1D1F26, 0xFFF2F3F7, 0xFF9AA0AD, 0xFFFF4D6D, 0xFF2C2F38, false),
    NOITE("noite", 0xFF0B1633, 0xFF0F1F47, 0xFFEEF3FF, 0xFF9FB0D8, 0xFFFFD166, 0xFF1D2D5A, false),
    CONSOLE("console", null, null, 0xFFFFFFFF, 0xB0FFFFFF, 0xFFFFFFFF, 0x40FFFFFF, false),
    RETRO("retro", 0xFFE8DCC4, 0xFFEFE5D0, 0xFF3A2F2A, 0xFF7A6A5C, 0xFFC0392B, 0xFFD4C5A8, true),
    ;

    companion object {
        fun parse(key: String?): LauncherPalette = entries.firstOrNull { it.key == key } ?: CONSOLE
    }
}
