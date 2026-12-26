package com.swordfish.lemuroid.app.mobile.feature.launcher.ps5

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherActions
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherBlock
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherState
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherThemeChoice
import com.swordfish.lemuroid.lib.library.MetaSystemID
import com.swordfish.lemuroid.lib.library.db.entity.Game

// Estado falso, sem capas nem wallpapers (null) para não depender de rede.
private fun fakeGame(
    id: Int,
    system: String,
    title: String,
) = Game(
    id = id,
    fileName = "$title.rom",
    fileUri = "file:///$id",
    title = title,
    systemId = system,
    developer = null,
    coverFrontUrl = null,
    lastIndexedAt = 0,
    isFavorite = id == 1,
)

private val fakeBlocks =
    listOf(
        LauncherBlock.Favorites(listOf(fakeGame(1, "snes", "Chrono Trigger"))),
        LauncherBlock.System(MetaSystemID.GBA, "Game Boy Advance", listOf(fakeGame(2, "gba", "Golden Sun"))),
        LauncherBlock.System(MetaSystemID.GENESIS, "Mega Drive", listOf(fakeGame(3, "md", "Sonic the Hedgehog"))),
        LauncherBlock.System(
            MetaSystemID.SNES,
            "Super Nintendo",
            listOf(
                fakeGame(1, "snes", "Chrono Trigger"),
                fakeGame(4, "snes", "Legend of Zelda, The - A Link to the Past"),
                fakeGame(5, "snes", "Super Metroid"),
            ),
        ),
    )

private val noActions = LauncherActions({}, {}, {}, {}, {})

private val fakeState =
    LauncherState(blocks = fakeBlocks, selected = 3, loaded = true, theme = LauncherThemeChoice.PS5)

@Preview(name = "PS5 · consoles", widthDp = 960, heightDp = 540)
@Composable
private fun PreviewSystems() = Ps5Theme.Systems(fakeState, noActions)

@Preview(name = "PS5 · jogos", widthDp = 960, heightDp = 540)
@Composable
private fun PreviewGames() =
    Ps5Theme.Games(fakeState.copy(openBlockKey = fakeBlocks[3].key, selectedGame = 1), noActions)

@Preview(name = "PS5 · biblioteca vazia", widthDp = 960, heightDp = 540)
@Composable
private fun PreviewEmpty() = Ps5Theme.Systems(LauncherState(loaded = true), noActions)

@Preview(name = "PS5 · em pé · consoles", widthDp = 411, heightDp = 891)
@Composable
private fun PreviewPortraitSystems() = Ps5Theme.Systems(fakeState, noActions)

@Preview(name = "PS5 · em pé · jogos", widthDp = 411, heightDp = 891)
@Composable
private fun PreviewPortraitGames() =
    Ps5Theme.Games(fakeState.copy(openBlockKey = fakeBlocks[3].key, selectedGame = 1), noActions)
