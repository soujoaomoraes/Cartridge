/*
 *     Copyright (C) 2026  Cartridge (soujoaomoraes)
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.swordfish.lemuroid.app.shared.game.netplay

import android.content.Context
import android.util.Log
import com.swordfish.lemuroid.BuildConfig
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.libretrodroid.LibretroDroid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Cartridge (v2, spec 0015): jogar com amigos na mesma rede, até 4 jogadores.
 *
 * A partida em si roda no motor (cartridge-libretrodroid/src/netplay.cpp): quem cria é o dono e
 * jogador 1, e os outros celulares entram com o mesmo jogo aberto. Este objeto vive no processo do
 * jogo (":game", o mesmo do menu ☰), liga e desliga a partida, anuncia a partida na rede
 * ([NetplayDiscovery]), acompanha o estado e avisa o jogo do que mudou ([events]).
 *
 * Quem entra na partida de um amigo joga o jogo do amigo: daí em diante nada é salvo no celular
 * dele ([protectsSaves]). Durante a partida, carregar e reiniciar ficam bloqueados para ninguém
 * sair do passo ([blocksStateChanges]).
 */
object CartridgeNetplay {
    const val PORT = 55435
    const val MAX_PLAYERS = 4
    private const val TAG = "CartridgeNetplay"
    private const val POLL_MILLIS = 300L

    /**
     * Consoles com mais de um controle no mesmo aparelho e leves o bastante. Fora o Sega CD: a
     * memória interna dele é um arquivo só para todos os jogos, e o convidado a gravaria com a do dono.
     */
    private val SUPPORTED_SYSTEMS =
        setOf(
            "nes", "snes", "md", "sms", "n64", "psx", "atari2600", "atari7800", "pce",
            "fbneo", "mame2003plus", "tic80", "pico8",
        )

    enum class Phase { OFF, CONNECTING, WAITING, RUNNING, FAILED }

    // Na mesma ordem do motor (netplay.h). ENTRY_REFUSED: cabo link, o dono não conseguiu pôr o jogo de quem entra (spec 0017).
    // ROM_MISSING: cabo com jogos diferentes, falta a ROM de algum GBA (spec 0017, passo 4).
    enum class Error { NONE, PORT_BUSY, NOT_FOUND, CONNECTION_LOST, DIFFERENT_GAME, FULL, DIFFERENT_VERSION, STATE_FAILED, ENTRY_REFUSED, ROM_MISSING }

    data class Status(
        val phase: Phase = Phase.OFF,
        val host: Boolean = false,
        val player: Int = 0,
        val players: Int = 0,
        val frame: Int = 0,
        val stalls: Int = 0,
        val desyncFrame: Int = 0,
        val error: Error = Error.NONE,
    ) {
        val active: Boolean get() = phase == Phase.CONNECTING || phase == Phase.WAITING || phase == Phase.RUNNING
    }

    sealed interface Event {
        data object Created : Event

        data class PlayersChanged(val players: Int, val joined: Boolean) : Event

        data class Joined(val player: Int) : Event

        data class Failed(val error: Error) : Event

        data object Desync : Event
    }

    // Uma linha só, em ordem: ligar, desligar e ler o estado nunca se cruzam, e nada disso trava a
    // tela (desligar espera a conexão em andamento, até 3 s).
    @OptIn(ExperimentalCoroutinesApi::class)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private val mutableStatus = MutableStateFlow(Status())
    private val mutableEvents = MutableSharedFlow<Event>(extraBufferCapacity = 16)
    private var registration: NetplayDiscovery.Registration? = null
    private var polling: Job? = null
    @Volatile
    private var hosting = false

    val status: StateFlow<Status> = mutableStatus.asStateFlow()
    val events: SharedFlow<Event> = mutableEvents.asSharedFlow()

    @Volatile
    private var joinedSomeone = false

    // Cartridge (spec 0019): a última partida em que este celular entrou (fora do cabo), para Reconectar.
    private data class LastJoin(val address: String, val port: Int, val gameId: String)

    @Volatile
    private var lastJoin: LastJoin? = null

    /**
     * Este celular já recebeu o jogo de um dono: até fechar o jogo, nada é salvo nele. Lê o motor na
     * hora (e não só o estado de [status], que atrasa até 300 ms) e só liga quando o jogo do dono
     * chegou de fato: quem tentou entrar e foi recusado continua salvando o próprio jogo.
     */
    val protectsSaves: Boolean
        get() {
            if (!joinedSomeone && !hosting && runCatching { LibretroDroid.netplayInfo()[1] > 0 }.getOrDefault(false)) {
                joinedSomeone = true
            }
            return joinedSomeone
        }

    val blocksStateChanges: Boolean
        get() = protectsSaves || status.value.active

    fun isSupported(game: Game): Boolean = game.systemId in SUPPORTED_SYSTEMS

    /** Igual em todos os celulares com o mesmo jogo (o título vem da base do libretro). */
    fun gameId(game: Game): String = "${game.systemId}/${game.title}"

    fun host(
        context: Context,
        game: Game,
        gameId: String = gameId(game), // Cartridge (spec 0016): o cabo link usa um nome próprio
        romId: String = "", // Cartridge (spec 0017, passo 4): a ROM do jogo aberto, no cabo
    ) {
        val appContext = context.applicationContext
        scope.launch {
            stopNative()
            hosting = true
            if (romId.isNotEmpty()) LibretroDroid.netplayHostWithRom(PORT, gameId, romId) else LibretroDroid.netplayHost(PORT, gameId)
            val started = readStatus()
            if (started.phase == Phase.FAILED) {
                mutableStatus.value = started
                mutableEvents.tryEmit(Event.Failed(started.error))
                return@launch
            }
            registration = NetplayDiscovery.register(appContext, gameId, PORT)
            mutableEvents.tryEmit(Event.Created)
            startPolling()
        }
    }

    fun join(
        game: Game,
        address: String,
        port: Int = PORT,
        gameId: String = gameId(game), // Cartridge (spec 0016): o cabo link usa um nome próprio
        entry: CaboSaves.Entry? = null, // Cartridge (spec 0017): o jogo de quem entra no cabo link
        romId: String = "", // Cartridge (spec 0017, passo 4): a ROM do jogo de quem entra
    ) {
        if (entry == null && romId.isEmpty()) lastJoin = LastJoin(address, port, gameId) // Cartridge (spec 0019)
        scope.launch {
            stopNative(publishOff = false) // Cartridge (spec 0019): sem um "desligado" de passagem (a tela do convidado o leria como saída)
            hosting = false
            if (entry != null) {
                LibretroDroid.netplayJoinWithRom(address.trim(), port, gameId, entry.kind, entry.data, romId)
            } else {
                LibretroDroid.netplayJoin(address.trim(), port, gameId)
            }
            startPolling()
        }
    }

    /** Cartridge (spec 0019): entra de novo na última partida (a conexão caiu ou a pessoa saiu). */
    fun rejoin(game: Game): Boolean {
        val last = lastJoin ?: return false
        join(game, last.address, last.port, last.gameId)
        return true
    }

    fun leave() {
        scope.launch { stopNative() }
    }

    private fun stopNative(publishOff: Boolean = true) {
        if (!hosting) joinedSomeone = protectsSaves // guarda antes de o motor esquecer
        polling?.cancel()
        polling = null
        registration?.unregister()
        registration = null
        if (mutableStatus.value.phase != Phase.OFF) {
            runCatching { LibretroDroid.netplayStop() }
        }
        if (publishOff) mutableStatus.value = Status()
    }

    private fun readStatus(): Status {
        val info = LibretroDroid.netplayInfo()
        return Status(
            phase = Phase.entries.getOrElse(info[0]) { Phase.OFF },
            host = hosting,
            player = info[1],
            players = info[2],
            frame = info[3],
            stalls = info[4],
            desyncFrame = info[5],
            error = Error.entries.getOrElse(info[6]) { Error.NONE },
        )
    }

    private fun startPolling() {
        mutableStatus.value = readStatus()
        // Cartridge (spec 0017): uma falha antes da primeira leitura (endereço inválido) também é avisada.
        if (mutableStatus.value.phase == Phase.FAILED) mutableEvents.tryEmit(Event.Failed(mutableStatus.value.error))
        polling =
            scope.launch {
                var previous = mutableStatus.value
                var lastLog = 0L
                while (isActive) {
                    val current = readStatus()
                    emitChanges(previous, current)
                    mutableStatus.value = current
                    val now = System.currentTimeMillis()
                    if (now - lastLog > 5000) {
                        Log.i(TAG, "estado: $current")
                        lastLog = now
                    }
                    previous = current
                    delay(POLL_MILLIS)
                }
            }
    }

    private fun emitChanges(
        previous: Status,
        current: Status,
    ) {
        if (current.phase == Phase.FAILED && previous.phase != Phase.FAILED) {
            mutableEvents.tryEmit(Event.Failed(current.error))
            registration?.unregister()
            registration = null
            return
        }
        if (current.host && previous.players > 0 && current.players != previous.players) {
            mutableEvents.tryEmit(Event.PlayersChanged(current.players, current.players > previous.players))
        }
        if (!current.host && previous.phase == Phase.CONNECTING && current.phase == Phase.RUNNING) {
            mutableEvents.tryEmit(Event.Joined(current.player + 1))
        }
        if (current.desyncFrame != 0 && previous.desyncFrame == 0) {
            mutableEvents.tryEmit(Event.Desync)
        }
    }

    /**
     * Só para testes no computador (versão de desenvolvimento): `adb shell setprop debug.cartridge.np host`
     * cria a partida e `adb shell setprop debug.cartridge.np guest:<ip>` entra, sem passar pelo menu.
     */
    fun startFromDebugProperty(
        context: Context,
        game: Game,
    ) {
        if (!BuildConfig.DEBUG) return
        val value = systemProperty("debug.cartridge.np").trim()
        when {
            value == "host" -> host(context, game)
            value.startsWith("guest:") -> join(game, value.removePrefix("guest:"))
        }
    }

    private fun systemProperty(name: String): String =
        runCatching {
            Class.forName("android.os.SystemProperties")
                .getMethod("get", String::class.java)
                .invoke(null, name) as String
        }.getOrDefault("")
}
