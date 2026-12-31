// Cartridge (GPLv3): cabo link do GBA (spec 0016).
package com.swordfish.lemuroid.app.shared.game.netplay

import com.swordfish.lemuroid.BuildConfig
import com.swordfish.lemuroid.lib.core.CoreVariable
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.SystemCoreConfig
import com.swordfish.lemuroid.lib.library.SystemID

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
                    CoreVariable("splitscreen_focus_player", "$shown"),
                    CoreVariable("splitscreen_audio", "player $shown"),
                    CoreVariable("splitscreen_overlays", "off"),
                ),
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
