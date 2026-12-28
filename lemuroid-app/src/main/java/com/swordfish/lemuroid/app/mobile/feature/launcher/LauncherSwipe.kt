package com.swordfish.lemuroid.app.mobile.feature.launcher

import kotlin.math.abs

/**
 * Arrastar para os lados vira passos: meio passo de dedo já anda um. Passo positivo é o próximo
 * (dedo para a esquerda), como a seta ▶ do controle.
 */
object LauncherSwipe {
    data class Result(
        val acc: Float,
        val steps: Int,
    )

    /** Soma o movimento [dx] ao que sobrou do arrasto ([acc]) e diz quantos passos andar. */
    fun accumulate(
        acc: Float,
        dx: Float,
        step: Float,
    ): Result {
        var rest = acc + dx
        var steps = 0
        while (abs(rest) > step / 2) {
            steps += if (rest < 0) 1 else -1
            rest += if (rest < 0) step else -step
        }
        return Result(rest, steps)
    }

    fun nav(steps: Int): LauncherNav = if (steps > 0) LauncherNav.RIGHT else LauncherNav.LEFT
}
