// Cartridge (GPLv3): cabo link do GBA (spec 0016).
package com.swordfish.lemuroid.app.shared.game.netplay

import com.swordfish.lemuroid.BuildConfig
import com.swordfish.lemuroid.lib.core.CoreVariable
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.SystemCoreConfig
import com.swordfish.lemuroid.lib.library.SystemID
import java.io.Serializable

/**
 * Modo cabo do GBA: o jogo abre no núcleo mGBA Splitscreen, que roda de 2 a 4 GBAs ligados pelo cabo
 * dentro de um núcleo só. Cada celular mostra só o próprio GBA (vista "focus" do núcleo); pela rede
 * passam só os botões (jogar com amigos: a porta do jogador N vira os botões do GBA N).
 * O GBA de sempre continua no mGBA; este núcleo não aparece na escolha de núcleos.
 */
object CaboLink {
    const val MIN_PLAYERS = 2
    const val MAX_PLAYERS = 4

    data class Session(
        val players: Int,
        val shownPlayer: Int,
    )

    /**
     * O que o jogador escolheu em ☰ › Cabo link: o jogo fecha e reabre no modo cabo, e esta escolha
     * vai junto (nos extras do intent) para criar ou entrar na partida assim que o jogo carregar.
     */
    sealed interface Request : Serializable {
        val players: Int

        data class Host(override val players: Int) : Request

        data class Join(override val players: Int, val address: String, val port: Int) : Request
    }

    private const val GAME_ID_PREFIX = "cabo"

    /** ☰ › Cabo link só nos jogos de GBA. */
    fun isAvailable(systemId: String): Boolean = systemId == SystemID.GBA.dbname

    /**
     * Nome da partida de cabo: o número de GBAs vai no começo (`cabo2:gba`), para o convidado saber
     * quantos GBAs abrir antes de entrar. Sem o título desde a spec 0017 (passo 4): cada um pode
     * levar outro jogo, e as ROMs são combinadas pela pergunta ao dono ([CaboSession]).
     * Partida normal e de cabo nunca se misturam.
     */
    fun gameId(
        baseGameId: String,
        players: Int,
    ): String = "$GAME_ID_PREFIX$players:$baseGameId"

    /** As partidas de cabo possíveis deste jogo (2, 3 e 4 GBAs), para a busca na rede. */
    fun gameIds(baseGameId: String): List<String> = (MIN_PLAYERS..MAX_PLAYERS).map { gameId(baseGameId, it) }

    /** Número de GBAs de uma partida de cabo, ou nulo se o nome não for de cabo. */
    fun playersFromGameId(gameId: String): Int? {
        if (!gameId.startsWith(GAME_ID_PREFIX)) return null
        val colon = gameId.indexOf(':')
        if (colon < 0) return null
        val players = gameId.substring(GAME_ID_PREFIX.length, colon).toIntOrNull() ?: return null
        return players.takeIf { it in MIN_PLAYERS..MAX_PLAYERS }
    }

    /**
     * O jogador [player] (contado de 1) cabe numa partida de [players] GBAs? O motor aceita até 4
     * celulares em qualquer partida; quem passa do número de GBAs sai sozinho.
     */
    fun fits(
        players: Int,
        player: Int,
    ): Boolean = player in 1..players

    /** Número de GBAs do núcleo aberto no modo cabo, ou nulo se não for o modo cabo. */
    fun playersOf(coreConfig: SystemCoreConfig): Int? {
        if (coreConfig.coreID != CoreID.MGBA_SPLITSCREEN) return null
        return coreConfig.defaultSettings.firstOrNull { it.key == "splitscreen_players" }?.value?.toIntOrNull()
    }

    /** Endereço IPv4 completo (quatro números de 0 a 255), para não fechar o jogo à toa. */
    fun isAddress(text: String): Boolean {
        val parts = text.trim().split('.')
        return parts.size == 4 && parts.all { part -> part.length in 1..3 && part.all { it.isDigit() } && part.toInt() <= 255 }
    }

    /** Opções que trocam a tela e o som para o GBA [player] (contado de 1) com o jogo rodando. */
    fun shownGbaVariables(player: Int): List<CoreVariable> =
        listOf(
            CoreVariable("splitscreen_focus_player", "$player"),
            CoreVariable("splitscreen_audio", "player $player"),
        )

    /** Abre sempre no GBA 1; quem entra passa para o próprio GBA quando o dono o aceita. */
    fun coreConfig(request: Request): SystemCoreConfig = coreConfig(request.players, 1)

    /** Núcleo Splitscreen com [players] GBAs, mostrando (e tocando o som do) GBA [shownPlayer], contado de 1. */
    fun coreConfig(
        players: Int,
        shownPlayer: Int,
    ): SystemCoreConfig {
        val count = players.coerceIn(MIN_PLAYERS, MAX_PLAYERS)
        val shown = shownPlayer.coerceIn(1, count)
        val gba = GameSystem.findById(SystemID.GBA.dbname).systemCoreConfigs.first { it.coreID == CoreID.MGBA }
        return SystemCoreConfig(
            CoreID.MGBA_SPLITSCREEN,
            controllerConfigs = gba.controllerConfigs,
            defaultSettings =
                listOf(
                    CoreVariable("splitscreen_players", "$count"),
                    CoreVariable("splitscreen_layout", "focus"),
                ) + shownGbaVariables(shown) + CoreVariable("splitscreen_overlays", "off"),
        )
    }

    /** "N" ou "N:P" (N GBAs, mostrando o P); qualquer outra coisa não liga o modo cabo. */
    fun parseDebugProperty(value: String): Session? {
        val parts = value.trim().split(":")
        val players = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val shown = if (parts.size > 1) parts[1].toIntOrNull() ?: return null else 1
        if (parts.size > 2) return null
        return Session(players, shown)
    }

    /**
     * Só para testes no computador (versão de desenvolvimento): com `adb shell setprop debug.cartridge.cabo 2`
     * (ou `2:2` para ver o GBA 2), os jogos de GBA abrem no modo cabo. **Limpe depois** (`setprop ... ""`).
     */
    fun debugCoreConfig(system: GameSystem): SystemCoreConfig? {
        if (!BuildConfig.DEBUG || system.id != SystemID.GBA) return null
        val session = parseDebugProperty(systemProperty("debug.cartridge.cabo")) ?: return null
        return coreConfig(session.players, session.shownPlayer)
    }

    private fun systemProperty(name: String): String =
        runCatching {
            Class.forName("android.os.SystemProperties")
                .getMethod("get", String::class.java)
                .invoke(null, name) as String
        }.getOrDefault("")
}
