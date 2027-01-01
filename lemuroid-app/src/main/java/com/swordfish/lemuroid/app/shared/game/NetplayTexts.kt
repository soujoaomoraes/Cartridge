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

package com.swordfish.lemuroid.app.shared.game

import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.shared.game.netplay.CartridgeNetplay

/** Cartridge: o texto de cada problema do jogo com amigos (spec 0015). */
object NetplayTexts {
    fun error(error: CartridgeNetplay.Error): Int =
        when (error) {
            CartridgeNetplay.Error.PORT_BUSY -> R.string.cartridge_netplay_error_port
            CartridgeNetplay.Error.NOT_FOUND -> R.string.cartridge_netplay_error_not_found
            CartridgeNetplay.Error.DIFFERENT_GAME -> R.string.cartridge_netplay_error_game
            CartridgeNetplay.Error.FULL -> R.string.cartridge_netplay_error_full
            CartridgeNetplay.Error.DIFFERENT_VERSION -> R.string.cartridge_netplay_error_version
            CartridgeNetplay.Error.STATE_FAILED -> R.string.cartridge_netplay_error_state
            CartridgeNetplay.Error.ENTRY_REFUSED -> R.string.cartridge_cabo_link_error_entry // spec 0017
            CartridgeNetplay.Error.ROM_MISSING -> R.string.cartridge_cabo_link_error_rom // spec 0017, passo 4
            CartridgeNetplay.Error.CONNECTION_LOST, CartridgeNetplay.Error.NONE -> R.string.cartridge_netplay_error_lost
        }
}
