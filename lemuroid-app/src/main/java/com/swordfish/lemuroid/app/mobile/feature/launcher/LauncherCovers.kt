package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.library.MetaSystemID

/**
 * Formato das capas (largura/altura) de cada console, medido nas capas da libretro (versão americana).
 * A fileira de jogos usa uma caixa desse formato, para a capa ocupar o espaço todo.
 */
object LauncherCovers {
    const val MAX_WIDTH = 168f
    const val MAX_HEIGHT = 150f

    const val PORTRAIT = 0.72f
    const val SQUARE = 1f
    const val WIDE = 1.42f
    const val TALL = 0.58f

    private val wide = setOf(MetaSystemID.SNES, MetaSystemID.N64)
    private val square =
        setOf(
            MetaSystemID.GB,
            MetaSystemID.GBC,
            MetaSystemID.GBA,
            MetaSystemID.PSX,
            MetaSystemID.NDS,
            MetaSystemID.NINTENDO_3DS,
        )

    fun aspect(block: LauncherBlock): Float =
        when (block) {
            is LauncherBlock.Favorites -> SQUARE
            is LauncherBlock.System ->
                when (block.meta) {
                    in wide -> WIDE
                    in square -> SQUARE
                    MetaSystemID.PSP -> TALL
                    else -> PORTRAIT
                }
        }

    /** Largura e altura (em dp de referência) da maior caixa com esse formato que cabe no limite. */
    fun size(aspect: Float): Pair<Float, Float> =
        if (MAX_HEIGHT * aspect <= MAX_WIDTH) {
            MAX_HEIGHT * aspect to MAX_HEIGHT
        } else {
            MAX_WIDTH to MAX_WIDTH / aspect
        }
}
