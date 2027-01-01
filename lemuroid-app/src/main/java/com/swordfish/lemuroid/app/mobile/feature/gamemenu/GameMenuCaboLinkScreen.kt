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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.shared.game.netplay.CaboLink
import com.swordfish.lemuroid.app.shared.game.netplay.CartridgeNetplay
import com.swordfish.lemuroid.app.shared.game.netplay.MatchSummary
import com.swordfish.lemuroid.app.shared.game.netplay.NetplayDiscovery
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsMenuLink
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.SystemCoreConfig
import com.swordfish.lemuroid.lib.library.db.entity.Game

/**
 * Cartridge (spec 0016): ☰ › Cabo link nos jogos de GBA. Criar uma partida com 2 a 4 GBAs, entrar
 * numa achada na rede ou digitar o endereço. A escolha volta para o jogo ([onChoice]), que fecha e
 * reabre no modo cabo; nulo só fecha o menu (por exemplo, depois de sair da partida).
 */
@Composable
fun GameMenuCaboLinkScreen(
    game: Game,
    coreConfig: SystemCoreConfig,
    onChoice: (CaboLink.Request?) -> Unit,
) {
    val status by CartridgeNetplay.status.collectAsState()
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        if (coreConfig.coreID == CoreID.MGBA_SPLITSCREEN && status.active) {
            ActiveCableMatch(status, CaboLink.playersOf(coreConfig) ?: CartridgeNetplay.MAX_PLAYERS, onChoice)
        } else {
            NewCableMatch(game, onChoice)
        }
    }
}

/** Cartridge (spec 0017): o texto do status da partida (cabo ou jogar com amigos), ou nulo fora dela. */
@Composable
fun matchStatusText(
    line: MatchSummary.Line?,
    cable: Boolean,
): String? =
    when (line) {
        null -> null
        MatchSummary.Line.Connecting -> stringResource(R.string.cartridge_cabo_link_connecting)
        is MatchSummary.Line.Waiting ->
            if (cable) {
                stringResource(R.string.cartridge_cabo_link_status_waiting, line.joined, line.total)
            } else {
                stringResource(R.string.cartridge_netplay_status_waiting, line.joined)
            }
        is MatchSummary.Line.Playing ->
            if (cable) {
                stringResource(R.string.cartridge_cabo_link_status_playing, line.me, line.joined, line.total)
            } else {
                stringResource(R.string.cartridge_netplay_status_playing, line.me, line.joined)
            }
    }

@Composable
private fun ActiveCableMatch(
    status: CartridgeNetplay.Status,
    players: Int,
    onChoice: (CaboLink.Request?) -> Unit,
) {
    // Cartridge (spec 0017): o endereço só enquanto falta gente; depois, o status da partida.
    val text =
        when {
            status.host && status.phase != CartridgeNetplay.Phase.RUNNING ->
                stringResource(
                    R.string.cartridge_netplay_hosting,
                    status.players,
                    players,
                    remember { NetplayDiscovery.localAddress() } ?: "?",
                )
            else -> matchStatusText(MatchSummary.of(status, players), cable = true).orEmpty()
        }
    Note(text)
    LemuroidSettingsMenuLink(
        title = { Text(stringResource(R.string.cartridge_netplay_leave)) },
        icon = { Icon(Icons.Default.Close, contentDescription = null) },
        onClick = {
            CartridgeNetplay.leave()
            onChoice(null)
        },
    )
}

@Composable
private fun NewCableMatch(
    game: Game,
    onChoice: (CaboLink.Request?) -> Unit,
) {
    val context = LocalContext.current
    val gameIds = remember(game.id) { CaboLink.gameIds(game.systemId) } // Cartridge (spec 0017, passo 4): qualquer jogo de GBA
    val found by remember(gameIds) { NetplayDiscovery.discover(context.applicationContext, gameIds) }
        .collectAsState(initial = emptyList())

    Note(stringResource(R.string.cartridge_cabo_link_warning), MaterialTheme.colorScheme.error)

    for (players in CaboLink.MIN_PLAYERS..CaboLink.MAX_PLAYERS) {
        LemuroidSettingsMenuLink(
            title = { Text(stringResource(R.string.cartridge_cabo_link_create, players)) },
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            onClick = { onChoice(CaboLink.Request.Host(players)) },
        )
    }

    found.forEach { match ->
        val players = CaboLink.playersFromGameId(match.gameId) ?: return@forEach
        LemuroidSettingsMenuLink(
            title = { Text(stringResource(R.string.cartridge_cabo_link_join, match.name, players)) },
            subtitle = { Text(match.address) },
            icon = { Icon(Icons.Default.PlayArrow, contentDescription = null) },
            onClick = { onChoice(CaboLink.Request.Join(players, match.address, match.port)) },
        )
    }
    if (found.isEmpty()) {
        Note(stringResource(R.string.cartridge_cabo_link_searching))
    }

    var address by rememberSaveable { mutableStateOf("") }
    OutlinedTextField(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        value = address,
        onValueChange = { address = it.filter { char -> char.isDigit() || char == '.' } },
        label = { Text(stringResource(R.string.cartridge_netplay_address_label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (players in CaboLink.MIN_PLAYERS..CaboLink.MAX_PLAYERS) {
            OutlinedButton(
                modifier = Modifier.weight(1f),
                enabled = CaboLink.isAddress(address),
                onClick = { onChoice(CaboLink.Request.Join(players, address.trim(), CartridgeNetplay.PORT)) },
            ) {
                Text(stringResource(R.string.cartridge_cabo_link_address_join, players))
            }
        }
    }

    Note(stringResource(R.string.cartridge_cabo_link_tip))
}

@Composable
private fun Note(
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Text(
        text = text,
        color = color,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    )
}
