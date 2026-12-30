package com.swordfish.lemuroid.app.shared.game

import android.content.Context
import android.util.Log
import android.widget.Toast
import com.swordfish.libretrodroid.LibretroDroid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Cartridge (v2, teste descartável): jogo em dupla na mesma rede, feito no motor
 * (cartridge-libretrodroid/patches/0001-netplay.patch). Por enquanto só liga pelo adb:
 * `adb shell setprop debug.cartridge.np host` no aparelho que cria a partida (jogador 1) e
 * `adb shell setprop debug.cartridge.np guest:<ip do outro>` no que entra (jogador 2).
 * O estado aparece num aviso na tela e no logcat (tag CartridgeNetplay).
 */
object CartridgeNetplay {
    private const val PORT = 55435
    private const val TAG = "CartridgeNetplay"

    fun startIfRequested(
        context: Context,
        scope: CoroutineScope,
    ) {
        val value = systemProperty("debug.cartridge.np").trim()
        val host = value == "host"
        val address = value.removePrefix("guest:")
        if (!host && (value.isEmpty() || address == value)) return

        LibretroDroid.netplayStart(host, if (host) "" else address, PORT)
        scope.launch {
            var lastPhase = ""
            var lastLog = 0L
            while (isActive) {
                val status = LibretroDroid.netplayStatus()
                val phase = status.substringBefore(",") + if (status.contains("DESSINCRONIZOU")) "!" else ""
                if (phase != lastPhase) {
                    lastPhase = phase
                    Toast.makeText(context, "Em dupla: $status", Toast.LENGTH_LONG).show()
                }
                if (System.currentTimeMillis() - lastLog > 5000) {
                    lastLog = System.currentTimeMillis()
                    Log.i(TAG, status)
                }
                delay(500)
            }
        }
    }

    private fun systemProperty(key: String): String =
        runCatching {
            Class.forName("android.os.SystemProperties")
                .getMethod("get", String::class.java)
                .invoke(null, key) as String
        }.getOrDefault("")
}
