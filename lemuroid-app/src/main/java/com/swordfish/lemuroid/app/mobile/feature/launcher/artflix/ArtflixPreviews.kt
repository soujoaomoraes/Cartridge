package com.swordfish.lemuroid.app.mobile.feature.launcher.artflix

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherActions
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherBlock
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherPalette
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherState
import com.swordfish.lemuroid.lib.library.MetaSystemID
import com.swordfish.lemuroid.lib.library.db.entity.Game

// Estado falso, sem capas (null) para não depender de rede.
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

private val zelda = fakeGame(4, "snes", "Legend of Zelda, The - A Link to the Past")

private val fakeBlocks =
    listOf(
        LauncherBlock.Favorites(listOf(fakeGame(1, "snes", "Chrono Trigger"))),
        LauncherBlock.System(MetaSystemID.GBA, "Game Boy Advance", listOf(fakeGame(2, "gba", "Golden Sun"))),
        LauncherBlock.System(MetaSystemID.GENESIS, "Mega Drive", listOf(fakeGame(3, "md", "Sonic the Hedgehog"))),
        LauncherBlock.System(
            MetaSystemID.SNES,
            "Super Nintendo",
            listOf(fakeGame(1, "snes", "Chrono Trigger"), zelda, fakeGame(5, "snes", "Super Metroid")),
        ),
    )

private val noActions = LauncherActions({}, {}, {}, {}, {})

private fun fakeState(palette: LauncherPalette) =
    LauncherState(blocks = fakeBlocks, selected = 3, palette = palette, loaded = true)

@Composable
private fun SystemsPreview(palette: LauncherPalette) = ArtflixTheme.Systems(fakeState(palette), noActions)

@Preview(name = "Claro", widthDp = 960, heightDp = 540)
@Composable
private fun PreviewClaro() = SystemsPreview(LauncherPalette.CLARO)

@Preview(name = "Escuro", widthDp = 960, heightDp = 540)
@Composable
private fun PreviewEscuro() = SystemsPreview(LauncherPalette.ESCURO)

@Preview(name = "Noite", widthDp = 960, heightDp = 540)
@Composable
private fun PreviewNoite() = SystemsPreview(LauncherPalette.NOITE)

@Preview(name = "Cor do console", widthDp = 960, heightDp = 540)
@Composable
private fun PreviewConsole() = SystemsPreview(LauncherPalette.CONSOLE)

@Preview(name = "Retro", widthDp = 960, heightDp = 540)
@Composable
private fun PreviewRetro() = SystemsPreview(LauncherPalette.RETRO)

@Preview(name = "Nome longo", widthDp = 960, heightDp = 540)
@Composable
private fun PreviewLongName() =
    ArtflixTheme.Games(
        fakeState(LauncherPalette.CLARO).copy(openBlockKey = "SNES", selectedGame = 1),
        noActions,
    )

@Preview(name = "Biblioteca vazia", widthDp = 960, heightDp = 540)
@Composable
private fun PreviewEmpty() = ArtflixTheme.Systems(LauncherState(loaded = true), noActions)

@Preview(name = "Em pé", widthDp = 411, heightDp = 891)
@Composable
private fun PreviewPortrait() = SystemsPreview(LauncherPalette.CONSOLE)
