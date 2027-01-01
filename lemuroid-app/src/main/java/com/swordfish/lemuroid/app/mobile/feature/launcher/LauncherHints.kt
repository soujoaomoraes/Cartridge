package com.swordfish.lemuroid.app.mobile.feature.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.mobile.feature.launcher.artflix.ArtflixScale
import com.swordfish.lemuroid.lib.library.db.entity.Game

/** Uma dica do rodapé: com controle, o [badge] diz o botão; sem controle, é um botão de toque com ícone. */
data class LauncherHint(
    val action: Action,
    val badge: String?,
) {
    enum class Action { OPEN, PLAY, BACK, FAVORITE, SURPRISE, SETTINGS, EDIT }
}

/**
 * Quais dicas mostrar (spec 0011): com controle conectado, os botões do controle, inclusive o que abre
 * as Configurações; sem controle, só os botões de toque (Jogar, Favoritar, Surpresa). Abrir um console e
 * voltar já são o toque no bloco e o voltar do Android. [ownPlayButtons]: o tema já tem Jogar e
 * Favoritar na tela (PS5), então o rodapé não repete.
 */
object LauncherHints {
    /** Botão do controle que abre as Configurações (Menu também abre; Select, fora dos jogos). */
    const val SETTINGS_BUTTON = "START"

    /** Botão do controle que abre "Editar jogo" num jogo (spec 0018); fora dos jogos, Select abre as Configurações. */
    const val EDIT_BUTTON = "SELECT"

    fun of(
        onGame: Boolean,
        gamepad: Boolean,
        ownPlayButtons: Boolean = false,
    ): List<LauncherHint> {
        if (gamepad) {
            val pad =
                if (onGame) {
                    listOf(
                        LauncherHint.Action.PLAY to "A",
                        LauncherHint.Action.BACK to "B",
                        LauncherHint.Action.FAVORITE to "X",
                        LauncherHint.Action.SURPRISE to "Y",
                        LauncherHint.Action.EDIT to EDIT_BUTTON,
                    )
                } else {
                    listOf(
                        LauncherHint.Action.OPEN to "A",
                        LauncherHint.Action.SURPRISE to "Y",
                        LauncherHint.Action.SETTINGS to SETTINGS_BUTTON,
                    )
                }
            return pad.map { (action, badge) -> LauncherHint(action, badge) }
        }
        val touch =
            when {
                !onGame || ownPlayButtons -> listOf(LauncherHint.Action.SURPRISE)
                else ->
                    listOf(
                        LauncherHint.Action.PLAY,
                        LauncherHint.Action.FAVORITE,
                        LauncherHint.Action.EDIT,
                        LauncherHint.Action.SURPRISE,
                    )
            }
        return touch.map { LauncherHint(it, null) }
    }
}

@Composable
fun LauncherHint.label(game: Game?): String =
    stringResource(
        when (action) {
            LauncherHint.Action.OPEN -> R.string.launcher_key_open
            LauncherHint.Action.PLAY -> R.string.launcher_key_play
            LauncherHint.Action.BACK -> R.string.launcher_key_back
            LauncherHint.Action.FAVORITE ->
                if (badge == null && game?.isFavorite == true) R.string.launcher_key_favorited else R.string.launcher_key_favorite
            LauncherHint.Action.SURPRISE -> R.string.launcher_key_surprise
            LauncherHint.Action.SETTINGS -> R.string.launcher_key_settings
            LauncherHint.Action.EDIT -> R.string.launcher_key_edit
        },
    )

/** Ícone do botão de toque (sem controle). */
fun LauncherHint.icon(game: Game?): ImageVector? =
    when (action) {
        LauncherHint.Action.PLAY -> Icons.Filled.PlayArrow
        LauncherHint.Action.FAVORITE -> if (game?.isFavorite == true) Icons.Filled.Star else Icons.Outlined.StarOutline
        LauncherHint.Action.SURPRISE -> Icons.Filled.Shuffle
        LauncherHint.Action.EDIT -> Icons.Filled.Edit
        else -> null
    }

fun LauncherHint.onClick(
    actions: LauncherActions,
    game: Game?,
): () -> Unit =
    when (action) {
        LauncherHint.Action.OPEN -> actions.onOpen
        LauncherHint.Action.PLAY -> { { game?.let(actions.onPlay) } }
        LauncherHint.Action.BACK -> actions.onBack
        LauncherHint.Action.FAVORITE -> { { game?.let(actions.onFavorite) } }
        LauncherHint.Action.SURPRISE -> actions.onSurprise
        LauncherHint.Action.SETTINGS -> actions.onSettings
        LauncherHint.Action.EDIT -> { { game?.let(actions.onEdit) } }
    }

/** Marca da dica: o botão do controle num selo ([badge]; "START" fica num selo largo) ou o ícone do toque. */
@Composable
internal fun HintMark(
    hint: LauncherHint,
    game: Game?,
    ink: Color,
    badgeText: Color,
    s: ArtflixScale,
) {
    val badge = hint.badge
    if (badge == null) {
        hint.icon(game)?.let { Icon(it, contentDescription = null, tint = ink, modifier = Modifier.size(s.dp(18))) }
        return
    }
    val wide = badge.length > 1
    Box(
        Modifier
            .height(s.dp(20))
            .defaultMinSize(minWidth = s.dp(20))
            .background(ink, RoundedCornerShape(percent = 50))
            .padding(horizontal = if (wide) s.dp(6) else 0.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            badge,
            color = badgeText,
            fontWeight = FontWeight.Black,
            style =
                TextStyle(
                    fontSize = s.sp(if (wide) 10 else 12),
                    lineHeight = s.sp(12),
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
        )
    }
}
