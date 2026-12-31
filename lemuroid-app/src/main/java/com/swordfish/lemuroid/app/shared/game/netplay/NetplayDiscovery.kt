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
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.provider.Settings
import android.util.Log
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.net.Inet4Address
import java.net.NetworkInterface
import kotlin.coroutines.resume

/**
 * Cartridge (v2, spec 0015): acha as partidas na mesma rede sem digitar endereço, pelo NSD do
 * Android (mDNS/DNS-SD, o mesmo das impressoras e Chromecasts). Quem cria a partida anuncia o
 * serviço `_cartridge._tcp` com o jogo no atributo `game`; quem procura vê só as do mesmo jogo.
 */
object NetplayDiscovery {
    private const val TAG = "CartridgeNetplay"
    private const val SERVICE_TYPE = "_cartridge._tcp."
    private const val ATTRIBUTE_GAME = "game"

    data class Found(val name: String, val address: String, val port: Int, val gameId: String = "")

    class Registration(
        private val manager: NsdManager,
        private val listener: NsdManager.RegistrationListener,
    ) {
        fun unregister() {
            runCatching { manager.unregisterService(listener) }
        }
    }

    fun register(
        context: Context,
        gameId: String,
        port: Int,
    ): Registration? {
        val manager = context.getSystemService(NsdManager::class.java) ?: return null
        val info =
            runCatching {
                NsdServiceInfo().apply {
                    serviceName = deviceName(context)
                    serviceType = SERVICE_TYPE
                    setPort(port)
                    setAttribute(ATTRIBUTE_GAME, attribute(gameId))
                }
            }.getOrElse { return null }
        val listener =
            object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(info: NsdServiceInfo) {
                    Log.i(TAG, "partida anunciada como ${info.serviceName}")
                }

                override fun onRegistrationFailed(
                    info: NsdServiceInfo,
                    errorCode: Int,
                ) {
                    Log.w(TAG, "não anunciou a partida (erro $errorCode)")
                }

                override fun onServiceUnregistered(info: NsdServiceInfo) = Unit

                override fun onUnregistrationFailed(
                    info: NsdServiceInfo,
                    errorCode: Int,
                ) = Unit
            }
        return runCatching {
            manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
            Registration(manager, listener)
        }.getOrNull()
    }

    /** As partidas do mesmo jogo na rede, atualizadas enquanto alguém estiver olhando. */
    fun discover(
        context: Context,
        gameId: String,
    ): Flow<List<Found>> = discover(context, listOf(gameId))

    /** Partidas com qualquer um dos [gameIds] (o cabo link procura as de 2, 3 e 4 GBAs). */
    fun discover(
        context: Context,
        gameIds: Collection<String>,
    ): Flow<List<Found>> =
        callbackFlow {
            val wanted = gameIds.associateBy { attribute(it) }
            val manager = context.getSystemService(NsdManager::class.java)
            if (manager == null) {
                trySend(emptyList())
                awaitClose { }
                return@callbackFlow
            }

            // Tudo passa por um canal: o NSD resolve um serviço de cada vez.
            val changes = Channel<Pair<NsdServiceInfo, Boolean>>(Channel.UNLIMITED)
            val listener =
                object : NsdManager.DiscoveryListener {
                    override fun onServiceFound(info: NsdServiceInfo) {
                        changes.trySend(info to true)
                    }

                    override fun onServiceLost(info: NsdServiceInfo) {
                        changes.trySend(info to false)
                    }

                    override fun onDiscoveryStarted(serviceType: String) = Unit

                    override fun onDiscoveryStopped(serviceType: String) = Unit

                    override fun onStartDiscoveryFailed(
                        serviceType: String,
                        errorCode: Int,
                    ) {
                        Log.w(TAG, "não começou a procurar partidas (erro $errorCode)")
                    }

                    override fun onStopDiscoveryFailed(
                        serviceType: String,
                        errorCode: Int,
                    ) = Unit
                }

            val found = linkedMapOf<String, Found>()
            trySend(emptyList())
            launch {
                for ((info, present) in changes) {
                    if (!present) {
                        if (found.remove(info.serviceName) != null) send(found.values.toList())
                        continue
                    }
                    val resolved = resolve(manager, info) ?: continue
                    val game = resolved.attributes[ATTRIBUTE_GAME]?.toString(Charsets.UTF_8)
                    val address = ipv4(resolved) ?: continue
                    val gameId = wanted[game] ?: continue
                    found[info.serviceName] = Found(resolved.serviceName, address, resolved.port, gameId)
                    send(found.values.toList())
                }
            }
            runCatching { manager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener) }
            awaitClose {
                runCatching { manager.stopServiceDiscovery(listener) }
                changes.close()
            }
        }

    /** O atributo cabe em 255 bytes; o título vai cortado em 200 bytes, sem partir uma letra. */
    private fun attribute(gameId: String): String {
        var text = gameId
        while (text.toByteArray(Charsets.UTF_8).size > 200) text = text.dropLast(1)
        return text
    }

    @Suppress("DEPRECATION")
    private suspend fun resolve(
        manager: NsdManager,
        info: NsdServiceInfo,
    ): NsdServiceInfo? =
        withTimeoutOrNull(5000) {
            suspendCancellableCoroutine { continuation ->
                val listener =
                    object : NsdManager.ResolveListener {
                        override fun onResolveFailed(
                            info: NsdServiceInfo,
                            errorCode: Int,
                        ) {
                            if (continuation.isActive) continuation.resume(null)
                        }

                        override fun onServiceResolved(info: NsdServiceInfo) {
                            if (continuation.isActive) continuation.resume(info)
                        }
                    }
                runCatching { manager.resolveService(info, listener) }
                    .onFailure { if (continuation.isActive) continuation.resume(null) }
            }
        }

    @Suppress("DEPRECATION")
    private fun ipv4(info: NsdServiceInfo): String? {
        val addresses =
            if (Build.VERSION.SDK_INT >= 34) info.hostAddresses else listOfNotNull(info.host)
        return addresses.firstOrNull { it is Inet4Address }?.hostAddress
    }

    private fun deviceName(context: Context): String =
        runCatching { Settings.Global.getString(context.contentResolver, "device_name") }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: Build.MODEL

    /** O endereço deste celular na rede local (Wi-Fi ou roteador do celular), para mostrar ao dono. */
    fun localAddress(): String? =
        runCatching {
            NetworkInterface.getNetworkInterfaces().toList()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList() }
                .firstOrNull { it is Inet4Address && it.isSiteLocalAddress }
                ?.hostAddress
        }.getOrNull()
}
