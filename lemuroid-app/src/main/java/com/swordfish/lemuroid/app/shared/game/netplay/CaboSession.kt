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
import com.swordfish.libretrodroid.LibretroDroid
import com.swordfish.libretrodroid.session.LibretroDroidSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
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
    private val roms: CaboRoms? = null, // Cartridge (spec 0017, passo 4): jogos diferentes
    private val scope: CoroutineScope? = null, // onde roda a troca de ROMs durante a partida
) {
    /** Como terminou a tentativa de criar ou entrar na partida. */
    sealed interface Start {
        data object Started : Start

        /** Não deu para ler o jogo deste celular: não entra, para não estragá-lo na saída. */
        data object ReadFailed : Start

        /** O dono não tem o jogo deste celular. */
        data object FriendLacksYourGame : Start

        /** Este celular não tem o jogo do dono. */
        data class YouLackFriendsGame(val title: String, val code: String) : Start

        /** O dono não terminou de procurar o jogo a tempo. */
        data object NoAnswer : Start
    }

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
    ): Start {
        val entry =
            runCatching { ownEntry() }
                .onFailure { Timber.e(it, "cabo: não consegui ler o jogo deste celular") }
                .getOrNull() ?: return Start.ReadFailed
        // A ROM deste celular: cada um pode levar outro jogo, então sem ela não dá para entrar.
        val romId =
            withContext(Dispatchers.IO) {
                val rom = roms?.read(game) ?: return@withContext null
                RomFingerprint.of(rom)?.also { LibretroDroid.caboPrepareRom(it.text, rom) }
            }
        if (roms != null && romId == null) return Start.ReadFailed
        // Quantos GBAs o núcleo abriu: o dono manda a ROM dos 4 e quem entra só troca a desses.
        LibretroDroid.netplaySetRomSlots(request.players.coerceIn(CaboLink.MIN_PLAYERS, CaboLink.MAX_PLAYERS))
        when (request) {
            is CaboLink.Request.Host -> {
                hostGameLoaded = loadHostGame(entry)
                if (romId != null) serveRoms(romId)
                CartridgeNetplay.host(appContext, game, gameId, romId?.text.orEmpty())
            }
            is CaboLink.Request.Join -> {
                if (romId != null) {
                    val ready = prepareFriendsRoms(request, romId)
                    if (ready != Start.Started) return ready
                }
                CartridgeNetplay.join(game, request.address, request.port, gameId, entry, romId?.text.orEmpty())
            }
        }
        return Start.Started
    }

    /** O jogo fechou: solta as ROMs preparadas (cada uma ocupa até 32 MB). */
    fun close() {
        // Fora da linha principal: a limpeza espera uma troca de ROM em andamento.
        Thread { runCatching { LibretroDroid.caboClearRoms() } }.start()
    }

    // Dono: responde a quem pergunta com as ROMs que tem e procura na biblioteca cada ROM perguntada.
    private fun serveRoms(own: RomFingerprint.Id) {
        var info = CaboMatchInfo(base = own.text, ready = setOf(own.text))
        LibretroDroid.netplaySetMatchInfo(info.text())
        scope?.launch(Dispatchers.IO) {
            while (isActive) {
                runCatching {
                    for (asked in LibretroDroid.netplayTakeQueries().orEmpty().distinct()) {
                        if (info.answerFor(asked) != CaboMatchInfo.Answer.PENDING) continue
                        val id = RomFingerprint.parse(asked)
                        val bytes = id?.let { roms?.find(it) }
                        if (bytes != null) LibretroDroid.caboPrepareRom(asked, bytes)
                        info = info.withAnswer(asked, found = bytes != null)
                        LibretroDroid.netplaySetMatchInfo(info.text())
                    }
                }.onFailure { Timber.w(it, "cabo: falha ao responder as perguntas") }
                delay(QUERY_POLL_MILLIS)
            }
        }
    }

    // Convidado: pergunta ao dono até ele dizer se tem o jogo deste celular, prepara as ROMs dos
    // GBAs do dono e continua preparando as de quem entrar depois (o motor troca na hora certa).
    private suspend fun prepareFriendsRoms(
        request: CaboLink.Request.Join,
        own: RomFingerprint.Id,
    ): Start {
        val tried = mutableMapOf(own.text to true)
        var info: CaboMatchInfo? = null
        val deadline = System.currentTimeMillis() + ANSWER_TIMEOUT_MILLIS
        var answered = false
        while (System.currentTimeMillis() < deadline) {
            val reply = ask(request, own) ?: break // dono não responde (versão antiga, longe): o motor avisa
            answered = true
            // Texto vazio: o dono ainda não terminou de abrir a partida.
            val current = CaboMatchInfo.parse(reply)
            if (current != null) {
                info = current
                if (current.answerFor(own.text) != CaboMatchInfo.Answer.PENDING) break
            }
            delay(ANSWER_POLL_MILLIS)
        }
        if (info == null) return if (answered) Start.NoAnswer else Start.Started
        when (info.answerFor(own.text)) {
            CaboMatchInfo.Answer.MISSING -> return Start.FriendLacksYourGame
            CaboMatchInfo.Answer.PENDING -> return Start.NoAnswer
            CaboMatchInfo.Answer.READY -> Unit
        }
        if (!prepare(info.base, tried)) {
            val base = RomFingerprint.parse(info.base)
            return Start.YouLackFriendsGame(base?.title.orEmpty(), base?.code.orEmpty())
        }
        info.ready.forEach { prepare(it, tried) }
        scope?.launch(Dispatchers.IO) {
            while (isActive) {
                delay(REFRESH_MILLIS)
                if (!CartridgeNetplay.status.value.active) continue
                ask(request, own)?.let { CaboMatchInfo.parse(it) }?.ready?.forEach { prepare(it, tried) }
            }
        }
        // Com outro jogo, quem já está na partida precisa preparar a ROM deste celular antes de ele
        // entrar (cada um confere a cada segundo): espera um pouco. Limite conhecido: quem não a tiver cai.
        if (own.text != info.base) delay(JOIN_GRACE_MILLIS)
        return Start.Started
    }

    private suspend fun ask(
        request: CaboLink.Request.Join,
        own: RomFingerprint.Id,
    ): String? =
        withContext(Dispatchers.IO) {
            runCatching { LibretroDroid.netplayQuery(request.address.trim(), request.port, own.text) }.getOrNull()
        }

    // Prepara a ROM [romId] se este celular a tiver. Cada ROM é procurada uma vez só (procurar lê o
    // começo de todos os jogos de GBA): a que falta não é procurada de novo a cada segundo.
    private suspend fun prepare(
        romId: String,
        tried: MutableMap<String, Boolean>,
    ): Boolean {
        tried[romId]?.let { return it }
        val bytes = RomFingerprint.parse(romId)?.let { roms?.find(it) }
        if (bytes != null) withContext(Dispatchers.IO) { LibretroDroid.caboPrepareRom(romId, bytes) }
        tried[romId] = bytes != null
        return bytes != null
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
        const val QUERY_POLL_MILLIS = 200L
        const val ANSWER_POLL_MILLIS = 300L
        const val ANSWER_TIMEOUT_MILLIS = 10_000L
        const val REFRESH_MILLIS = 1_000L
        const val JOIN_GRACE_MILLIS = 2_500L
    }
}
