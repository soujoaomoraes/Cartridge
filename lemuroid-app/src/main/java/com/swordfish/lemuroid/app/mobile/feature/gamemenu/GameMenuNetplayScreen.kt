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

package com.swordfish.lemuroid.app.mobile.feature.gamemenu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.shared.game.NetplayTexts
import com.swordfish.lemuroid.app.shared.game.netplay.CartridgeNetplay
import com.swordfish.lemuroid.app.shared.game.netplay.NetplayDiscovery
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsMenuLink
import com.swordfish.lemuroid.lib.library.db.entity.Game

/**
 * Cartridge (v2, spec 0015): ☰ › Jogar com amigos. Sem partida: criar uma, entrar numa achada na
 * rede ou digitar o endereço. Numa partida: quem está jogando e sair.
 */
@Composable
fun GameMenuNetplayScreen(
    game: Game,
    onDone: () -> Unit,
) {
    val status by CartridgeNetplay.status.collectAsState()
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        if (status.active) {
            ActiveMatch(status, onDone)
        } else {
            NewMatch(game, status, onDone)
        }
    }
}

@Composable
private fun ActiveMatch(
    status: CartridgeNetplay.Status,
    onDone: () -> Unit,
) {
    val text =
        when {
            status.host ->
                stringResource(
                    R.string.cartridge_netplay_hosting,
                    status.players,
                    CartridgeNetplay.MAX_PLAYERS,
                    remember { NetplayDiscovery.localAddress() } ?: "?",
                )
            status.phase == CartridgeNetplay.Phase.RUNNING ->
                stringResource(R.string.cartridge_netplay_playing, status.player + 1, status.players)
            else -> stringResource(R.string.cartridge_netplay_connecting)
        }
    Note(text)
    LemuroidSettingsMenuLink(
        title = { Text(stringResource(R.string.cartridge_netplay_leave)) },
        icon = { Icon(Icons.Default.Close, contentDescription = null) },
        onClick = {
            CartridgeNetplay.leave()
            onDone()
        },
    )
}

@Composable
private fun NewMatch(
    game: Game,
    status: CartridgeNetplay.Status,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val gameId = CartridgeNetplay.gameId(game)
    val found by remember(gameId) { NetplayDiscovery.discover(context.applicationContext, gameId) }
        .collectAsState(initial = emptyList())

    if (status.phase == CartridgeNetplay.Phase.FAILED) {
        Note(stringResource(NetplayTexts.error(status.error)), MaterialTheme.colorScheme.error)
    }

    LemuroidSettingsMenuLink(
        title = { Text(stringResource(R.string.cartridge_netplay_create)) },
        subtitle = { Text(stringResource(R.string.cartridge_netplay_create_summary)) },
        icon = { Icon(Icons.Default.Add, contentDescription = null) },
        onClick = {
            CartridgeNetplay.host(context, game)
            onDone()
        },
    )

    found.forEach { match ->
        LemuroidSettingsMenuLink(
            title = { Text(stringResource(R.string.cartridge_netplay_join_name, match.name)) },
            subtitle = { Text(match.address) },
            icon = { Icon(Icons.Default.PlayArrow, contentDescription = null) },
            onClick = {
                CartridgeNetplay.join(game, match.address, match.port)
                onDone()
            },
        )
    }
    if (found.isEmpty()) {
        Note(stringResource(R.string.cartridge_netplay_searching))
    }

    var address by rememberSaveable { mutableStateOf("") }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            modifier = Modifier.weight(1f),
            value = address,
            onValueChange = { address = it.filter { char -> char.isDigit() || char == '.' } },
            label = { Text(stringResource(R.string.cartridge_netplay_address_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        Button(
            enabled = address.count { it == '.' } == 3,
            onClick = {
                CartridgeNetplay.join(game, address)
                onDone()
            },
        ) {
            Text(stringResource(R.string.cartridge_netplay_address_join))
        }
    }

    Note(stringResource(R.string.cartridge_netplay_tip))
}

@Composable
private fun Note(
    text: String,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Text(
        text = text,
        color = color,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    )
}
