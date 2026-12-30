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

package com.swordfish.lemuroid.app.shared.savesync

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper

/**
 * Cartridge (spec 0015): recebe, no processo principal, os avisos do Google Drive.
 * - [ACTION_SYNC]: o jogo salvou (ao sair ou ao ir para o fundo). Agenda o envio no
 *   WorkManager, que só existe no processo principal e roda mesmo se o app for fechado logo depois.
 * - [ACTION_CONNECTED]: a conta acabou de ser ligada. Liga as opções que ainda não
 *   foram escolhidas (saves, envio automático e os estados dos consoles leves) e sincroniza já.
 */
class CartridgeDriveReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val appContext = context.applicationContext
        when (intent.action) {
            ACTION_SYNC -> SaveSyncWork.enqueueAfterGameWork(appContext)
            ACTION_CONNECTED -> {
                applyDefaults(appContext)
                SaveSyncWork.enqueueManualWork(appContext)
            }
        }
    }

    private fun applyDefaults(context: Context) {
        val prefs = SharedPreferencesHelper.getSharedPreferences(context)
        val saves = context.getString(R.string.pref_key_save_sync_enable)
        val auto = context.getString(R.string.pref_key_save_sync_auto)
        val cores = context.getString(R.string.pref_key_save_sync_cores)
        prefs.edit().apply {
            if (!prefs.contains(saves)) putBoolean(saves, true)
            if (!prefs.contains(auto)) putBoolean(auto, true)
            if (!prefs.contains(cores)) putStringSet(cores, LIGHT_STATE_CORES.map { it.coreName }.toSet())
        }.apply()
    }

    companion object {
        // Os mesmos de CartridgeDrive (lemuroid-app-ext-free); repetidos para o app não depender do módulo.
        const val ACTION_SYNC = "com.soujoaomoraes.cartridge.DRIVE_SYNC"
        const val ACTION_CONNECTED = "com.soujoaomoraes.cartridge.DRIVE_CONNECTED"

        // Estados pequenos (até uns 16 MB): os pesados (PS2, GameCube, Wii, PSP, 3DS, Saturn,
        // Dreamcast, DOS) ficam de fora até a pessoa marcar, para não gastar o Drive e a rede.
        private val LIGHT_STATE_CORES =
            listOf(
                CoreID.STELLA,
                CoreID.FCEUMM,
                CoreID.SNES9X,
                CoreID.GENESIS_PLUS_GX,
                CoreID.GAMBATTE,
                CoreID.MGBA,
                CoreID.MUPEN64_PLUS_NEXT,
                CoreID.PCSX_REARMED,
                CoreID.FBNEO,
                CoreID.MAME2003PLUS,
                CoreID.DESMUME,
                CoreID.MELONDS,
                CoreID.HANDY,
                CoreID.MEDNAFEN_PCE_FAST,
                CoreID.PROSYSTEM,
                CoreID.MEDNAFEN_NGP,
                CoreID.MEDNAFEN_WSWAN,
                CoreID.TIC80,
                CoreID.FAKE08,
            )
    }
}
