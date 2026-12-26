package com.swordfish.lemuroid.app.mobile.feature.launcher.ps5

/** Contas da fileira de ícones do tema PS5 (sem Compose, para testar). */
object Ps5Layout {
    /** Quantos ícones ficam antes do selecionado quando a fileira precisa rolar. */
    private const val LEAD = 2

    /** Primeiro ícone desenhado: a fileira só rola quando o selecionado passaria do [LEAD]º lugar. */
    fun firstIcon(
        selected: Int,
        size: Int,
        visible: Int,
    ): Int = if (size <= visible) 0 else (selected - LEAD).coerceIn(0, size - visible)

    /** Quantos itens de largura [item], separados por [gap], cabem inteiros em [available] (pelo menos 1). */
    fun fitting(
        available: Float,
        item: Float,
        gap: Float,
    ): Int = maxOf(1, ((available + gap) / (item + gap)).toInt())

    /** Posição X do ícone [index]: todos têm [small] de largura, menos o selecionado, que tem [big]. */
    fun iconX(
        index: Int,
        first: Int,
        selected: Int,
        small: Float,
        big: Float,
        gap: Float,
    ): Float {
        val base = (index - first) * (small + gap)
        return if (index > selected) base + (big - small) else base
    }
}
