package com.swordfish.lemuroid.app.mobile.feature.launcher

enum class LauncherNav { LEFT, RIGHT, UP, DOWN }

/** O que uma seta faz no launcher. */
sealed interface LauncherMove {
    data class System(
        val delta: Int,
    ) : LauncherMove

    data class Game(
        val delta: Int,
    ) : LauncherMove

    data object Open : LauncherMove

    data object Close : LauncherMove

    /** Sai da lista de jogos e vai para o console vizinho. */
    data class CloseAndSystem(
        val delta: Int,
    ) : LauncherMove

    data object None : LauncherMove
}

/**
 * Setas do controle. Nos temas com jogos em fileira (Artflix, PS5), ◀ ▶ andam na fileira aberta,
 * ▼ abre e ▲ fecha o console. Com jogos em coluna (PS3), ▲ ▼ andam nos jogos (▲ no primeiro
 * volta aos consoles) e ◀ ▶ sempre trocam de console.
 */
object LauncherNavigation {
    fun move(
        nav: LauncherNav,
        inGames: Boolean,
        verticalGames: Boolean,
        selectedGame: Int,
    ): LauncherMove {
        val side =
            when (nav) {
                LauncherNav.LEFT -> -1
                LauncherNav.RIGHT -> 1
                else -> 0
            }
        if (!inGames) {
            return when (nav) {
                LauncherNav.DOWN -> LauncherMove.Open
                LauncherNav.UP -> LauncherMove.None
                else -> LauncherMove.System(side)
            }
        }
        if (!verticalGames) {
            return when (nav) {
                LauncherNav.UP -> LauncherMove.Close
                LauncherNav.DOWN -> LauncherMove.None
                else -> LauncherMove.Game(side)
            }
        }
        return when (nav) {
            LauncherNav.DOWN -> LauncherMove.Game(1)
            LauncherNav.UP -> if (selectedGame <= 0) LauncherMove.Close else LauncherMove.Game(-1)
            else -> LauncherMove.CloseAndSystem(side)
        }
    }
}
