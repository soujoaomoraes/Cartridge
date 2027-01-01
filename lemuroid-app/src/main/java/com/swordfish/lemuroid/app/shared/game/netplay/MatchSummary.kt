package com.swordfish.lemuroid.app.shared.game.netplay

/**
 * Cartridge (spec 0017): o status da partida mostrado no ☰ (cabo link e jogar com amigos). [total] é
 * quantos cabem na partida (GBAs do cabo); em "jogar com amigos", os que já estão.
 */
object MatchSummary {
    sealed interface Line {
        data object Connecting : Line

        data class Waiting(val joined: Int, val total: Int) : Line

        /** [me] conta a partir de 1 (GBA 1 = quem criou). */
        data class Playing(val me: Int, val joined: Int, val total: Int) : Line
    }

    fun of(
        status: CartridgeNetplay.Status,
        total: Int,
    ): Line? =
        when (status.phase) {
            CartridgeNetplay.Phase.CONNECTING -> Line.Connecting
            CartridgeNetplay.Phase.WAITING -> Line.Waiting(status.players, total)
            CartridgeNetplay.Phase.RUNNING -> Line.Playing(status.player + 1, status.players, total)
            else -> null
        }
}
