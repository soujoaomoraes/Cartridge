package com.swordfish.lemuroid.app.mobile.feature.launcher

import androidx.compose.runtime.Composable
import com.swordfish.lemuroid.lib.library.db.entity.Game

/** Um visual do launcher. O tema A é o Artflix; B (PS5) e C (PS3) virão como outras implementações. */
interface LauncherTheme {
    /** Jogos em coluna (▲ ▼ andam nos jogos) em vez de fileira. */
    val verticalGames: Boolean get() = false

    @Composable
    fun Systems(
        state: LauncherState,
        actions: LauncherActions,
    )

    @Composable
    fun Games(
        state: LauncherState,
        actions: LauncherActions,
    )
}

data class LauncherActions(
    val onSelectSystem: (Int) -> Unit,
    val onOpen: () -> Unit,
    val onSelectGame: (Int) -> Unit,
    val onPlay: (Game) -> Unit,
    val onBack: () -> Unit = {},
    /** Só fecha a lista de jogos aberta; nunca sai do launcher (para toques e arrastes). */
    val onClose: () -> Unit = {},
    val onFavorite: (Game) -> Unit = {},
    /** Abre "Editar jogo" (nome, capa; spec 0018). */
    val onEdit: (Game) -> Unit = {},
    val onSurprise: () -> Unit = {},
    val onPickFolder: () -> Unit = {},
    val onSettings: () -> Unit = {},
    /** Abre a pesquisa por cima do tema (🔍). */
    val onSearch: () -> Unit = {},
)
