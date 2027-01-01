// Cartridge (GPLv3): cabo link com o jogo de cada um (spec 0017, passo 2).
package com.swordfish.lemuroid.app.shared.game.netplay

import android.content.Context
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.saves.SaveState
import com.swordfish.lemuroid.lib.saves.SavesCoherencyEngine
import com.swordfish.lemuroid.lib.saves.SavesManager
import com.swordfish.lemuroid.lib.saves.StatesManager
import com.swordfish.libretrodroid.session.LibretroDroidSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File

/**
 * O jogo de cada um no cabo link ([CaboSaves]): na entrada, o dono põe o próprio jogo no GBA 1 e o
 * convidado leva o dele no pedido de entrada (o dono recusa quem não conseguir pôr no GBA); na
 * saída, cada um grava só o próprio GBA no jogo normal (mGBA), para continuar sozinho do mesmo ponto.
 */
class CaboSession(
    private val appContext: Context,
    private val game: Game,
    private val savesManager: SavesManager,
    private val statesManager: StatesManager,
) {
    /** Só o dono: o próprio jogo já está no GBA 1 (antes disso, gravar o GBA 1 apagaria o progresso). */
    @Volatile
    private var hostGameLoaded = false

    /**
     * Cria ou entra na partida com o jogo deste celular. Chamar com o jogo já aberto. Devolve false
     * se não deu para ler o jogo deste celular: aí não entra (entrar sem ele e gravar na saída
     * apagaria o jogo).
     */
    suspend fun start(
        request: CaboLink.Request,
        gameId: String,
    ): Boolean {
        val entry =
            runCatching { ownEntry() }
                .onFailure { Timber.e(it, "cabo: não consegui ler o jogo deste celular") }
                .getOrNull() ?: return false
        when (request) {
            is CaboLink.Request.Host -> {
                hostGameLoaded = loadHostGame(entry)
                CartridgeNetplay.host(appContext, game, gameId)
            }
            is CaboLink.Request.Join ->
                CartridgeNetplay.join(game, request.address, request.port, gameId, entry)
        }
        return true
    }

    // O estado automático com as regras do jogo normal; sem ele, o save. Falha de leitura sobe.
    private suspend fun ownEntry(): CaboSaves.Entry =
        withContext(Dispatchers.IO) { readOwnEntry() }

    private suspend fun readOwnEntry(): CaboSaves.Entry {
        val sram = savesManager.getSaveRAM(game)
        val autoSave = statesManager.getAutoSave(game, CoreID.MGBA)
        val newerSave =
            SavesCoherencyEngine(savesManager, statesManager).shouldDiscardAutoSaveState(game, CoreID.MGBA)
        val state =
            CaboSaves.usableState(autoSave?.state, autoSave?.metadata?.version ?: -1, mgbaStatesVersion(), newerSave)
        runCatching { CaboSaves.backup(File(appContext.filesDir, CaboSaves.BACKUP_FOLDER), game.fileName, autoSave?.state, sram) }
            .onFailure { Timber.w(it, "cabo: cópia de segurança falhou") }
        return CaboSaves.entry(state, sram)
    }

    // O núcleo só monta os GBAs no primeiro quadro: tenta de novo por até 3 s. Estado recusado (outra
    // versão do núcleo) cai para o save.
    private suspend fun loadHostGame(entry: CaboSaves.Entry): Boolean {
        repeat(LOAD_TRIES) {
            if (LibretroDroidSession.caboLoad(1, entry.kind, entry.data)) {
                Timber.i("cabo: jogo do dono no GBA 1 (tipo %d, %d bytes)", entry.kind, entry.data.size)
                return true
            }
            if (entry.kind == CaboSaves.KIND_STATE) {
                val fallback = CaboSaves.entry(null, savesManager.getSaveRAM(game))
                if (LibretroDroidSession.caboLoad(1, fallback.kind, fallback.data)) {
                    Timber.w("cabo: estado recusado, GBA 1 com o save")
                    return true
                }
            }
            delay(LOAD_WAIT_MILLIS)
        }
        Timber.w("cabo: o jogo do dono não entrou no GBA 1; nada será gravado na saída")
        return false
    }

    /**
     * Grava o GBA [gba] (contado de 1) como o jogo normal deste celular: save e estado automático.
     * O dono só grava se o próprio jogo entrou no GBA 1.
     */
    suspend fun writeOwnGba(
        gba: Int,
        host: Boolean,
    ): Boolean {
        if (host && !hostGameLoaded) return false
        val parts = LibretroDroidSession.caboDump(gba)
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
