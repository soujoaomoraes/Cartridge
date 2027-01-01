// Cartridge (GPLv3): a tela do convidado no "Jogar com amigos" (spec 0019).
package com.swordfish.lemuroid.app.shared.game.netplay

import com.swordfish.lemuroid.app.shared.game.netplay.CartridgeNetplay.Phase
import com.swordfish.lemuroid.app.shared.game.netplay.CartridgeNetplay.Status

/**
 * O que cobre o jogo de quem entra na partida de um amigo (fora do cabo link):
 * - [CONNECTING]: "Entrando na partida…" com Cancelar, até o jogo do amigo chegar;
 * - [LOST]: a conexão caiu; jogo pausado, com Reconectar e Fechar o jogo;
 * - [LEFT]: a pessoa saiu da partida; jogo pausado, com Reconectar e Reiniciar jogo (volta ao próprio save).
 * Quem já recebeu o jogo do amigo não volta a jogar solto: nada seria salvo.
 */
enum class NetplayScreen {
    NONE,
    CONNECTING,
    LOST,
    LEFT,
    ;

    val pausesGame: Boolean get() = this == LOST || this == LEFT

    companion object {
        /**
         * A tela depois de o estado da partida ir de [previous] para [current]. [exiting]: o jogo está
         * fechando (uma tela que pausa continua, para o jogo do amigo não voltar a rodar enquanto fecha).
         * [joinedBefore]: este celular já recebeu o jogo de um dono (não salva mais nada). [origin]: a
         * tela de onde partiu o Reconectar; se ele falhar, volta para ela.
         */
        fun next(
            screen: NetplayScreen,
            previous: Status,
            current: Status,
            exiting: Boolean,
            joinedBefore: Boolean,
            origin: NetplayScreen = NONE,
        ): NetplayScreen {
            if (exiting) return if (screen.pausesGame) screen else NONE
            if (current.host) return NONE
            val wasPlaying = previous.phase == Phase.RUNNING && !previous.host
            return when (current.phase) {
                Phase.CONNECTING -> CONNECTING
                Phase.RUNNING, Phase.WAITING -> NONE
                Phase.FAILED ->
                    when {
                        screen == CONNECTING && origin == LEFT -> LEFT
                        wasPlaying || joinedBefore || screen == LOST -> LOST
                        else -> NONE
                    }
                Phase.OFF ->
                    when {
                        wasPlaying -> LEFT
                        screen == LOST || screen == LEFT -> screen
                        screen == CONNECTING && joinedBefore -> LEFT
                        else -> NONE
                    }
            }
        }

        /**
         * Aviso "a conexão caiu" em texto: só na primeira entrada (volta ao próprio jogo). Depois de
         * jogar o jogo do amigo, quem avisa é a tela "A conexão caiu".
         */
        fun warnsConnectionLost(joinedBefore: Boolean): Boolean = !joinedBefore
    }
}
