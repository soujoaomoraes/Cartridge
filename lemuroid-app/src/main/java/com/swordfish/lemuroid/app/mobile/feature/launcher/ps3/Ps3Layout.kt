package com.swordfish.lemuroid.app.mobile.feature.launcher.ps3

/** Contas da coluna do tema C, em unidades do mockup (lado menor = 540). */
internal object Ps3Layout {
    const val LIST_TOP = 190
    const val BAR_HEIGHT = 40
    const val THUMB_SMALL = 54
    const val THUMB_BIG = 78
    const val ITEM_GAP = 12

    /** Espaço do nome grande do console, acima da barra (em pé ele é maior). */
    const val NAME_PORTRAIT = 140
    const val NAME_LANDSCAPE = 80

    /** Tamanho máximo do nome (uma linha); com fabricante/ano cabe na reserva acima (há teste). */
    const val NAME_SIZE_PORTRAIT = 76
    const val NAME_SIZE_LANDSCAPE = 54

    /** Altura para os jogos entre a linha dos consoles e o nome do console. */
    fun listSpace(
        refHeight: Float,
        portrait: Boolean,
    ): Float {
        val name = if (portrait) NAME_PORTRAIT else NAME_LANDSCAPE
        return maxOf(0f, refHeight - LIST_TOP - BAR_HEIGHT - 12 - (THUMB_BIG - THUMB_SMALL) - name)
    }
}
