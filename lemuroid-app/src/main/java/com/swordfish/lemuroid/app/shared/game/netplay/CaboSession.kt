// Cartridge (GPLv3): cabo link com o jogo de cada um (spec 0017, passo 2).
package com.swordfish.lemuroid.app.shared.game.netplay

import android.content.Context
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.saves.SaveState
import com.swordfish.lemuroid.lib.saves.SavesManager
import com.swordfish.lemuroid.lib.saves.StatesManager
import com.swordfish.libretrodroid.session.LibretroDroidSession
import kotlinx.coroutines.delay
import timber.log.Timber
import java.io.File

/**
 * O jogo de cada um no cabo link ([CaboSaves]): na entrada, o dono põe o próprio jogo no GBA 1 e o
 * convidado leva o dele no pedido de entrada; na saída, cada um grava só o próprio GBA no jogo normal
 * (mGBA), para continuar sozinho do mesmo ponto.
 */
class CaboSession(
    private val appContext: Context,
    private val game: Game,
    private val savesManager: SavesManager,
    private val statesManager: StatesManager,
) {
    /** Cria ou entra na partida com o jogo deste celular. Chamar com o jogo já aberto. */
    suspend fun start(
        request: CaboLink.Request,
        gameId: String,
    ) {
        val state = runCatching { statesManager.getAutoSave(game, CoreID.MGBA)?.state }.getOrNull()
        val sram = runCatching { savesManager.getSaveRAM(game) }.getOrNull()
        runCatching { CaboSaves.backup(File(appContext.filesDir, CaboSaves.BACKUP_FOLDER), game.fileName, state, sram) }
            .onFailure { Timber.w(it, "cabo: cópia de segurança falhou") }
        when (request) {
            is CaboLink.Request.Host -> {
                val entry = CaboSaves.entry(state, sram)
                if (entry != null) loadOwnGame(entry)
                CartridgeNetplay.host(appContext, game, gameId)
            }
            is CaboLink.Request.Join ->
                CartridgeNetplay.join(game, request.address, request.port, gameId, CaboSaves.entry(state, sram))
        }
    }

    // O núcleo só monta os GBAs no primeiro quadro: tenta de novo por até 3 s. Estado recusado (outra
    // versão do núcleo, outro jogo) cai para o save.
    private suspend fun loadOwnGame(entry: CaboSaves.Entry) {
        repeat(LOAD_TRIES) {
            if (LibretroDroidSession.caboLoad(1, entry.kind, entry.data)) {
                Timber.i("cabo: jogo do dono no GBA 1 (tipo %d, %d bytes)", entry.kind, entry.data.size)
                return
            }
            if (entry.kind == CaboSaves.KIND_STATE) {
                val sram = runCatching { savesManager.getSaveRAM(game) }.getOrNull()
                if (sram != null && sram.isNotEmpty() && LibretroDroidSession.caboLoad(1, CaboSaves.KIND_SAVE, sram)) {
                    Timber.w("cabo: estado recusado, GBA 1 com o save")
                    return
                }
            }
            delay(LOAD_WAIT_MILLIS)
        }
        Timber.w("cabo: o jogo do dono não entrou no GBA 1")
    }

    /** Grava o GBA [gba] (contado de 1) como o jogo normal deste celular: save e estado automático. */
    suspend fun writeOwnGba(gba: Int): Boolean {
        val parts = runCatching { LibretroDroidSession.caboDump(gba) }.getOrNull()
        if (parts == null || parts.size < 2 || parts[0].isEmpty()) {
            Timber.w("cabo: não consegui tirar o GBA %d", gba)
            return false
        }
        val (state, save) = parts[0] to parts[1]
        if (save.isNotEmpty()) savesManager.setSaveRAM(game, save)
        statesManager.setAutoSave(game, CoreID.MGBA, SaveState(state, SaveState.Metadata(0, mgbaStatesVersion())))
        Timber.i("cabo: GBA %d gravado no jogo normal (estado %d, save %d bytes)", gba, state.size, save.size)
        return true
    }

    private fun mgbaStatesVersion(): Int =
        GameSystem.findById(SystemID.GBA.dbname).systemCoreConfigs.first { it.coreID == CoreID.MGBA }.statesVersion

    private companion object {
        const val LOAD_TRIES = 30
        const val LOAD_WAIT_MILLIS = 100L
    }
}
