package com.swordfish.lemuroid.app.mobile.feature.launcher

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.R

/** O que a tela de biblioteca vazia mostra (spec 0011: sem a tela antiga, o tema avisa da indexação). */
enum class EmptyScreen { NOTHING, SEARCHING, PICK_FOLDER }

val LauncherState.emptyScreen: EmptyScreen
    get() =
        when {
            scanning -> EmptyScreen.SEARCHING
            loaded -> EmptyScreen.PICK_FOLDER
            else -> EmptyScreen.NOTHING
        }

/** Conteúdo da biblioteca vazia, igual nos três temas; cada tema passa as próprias cores. */
@Composable
fun EmptyLibraryContent(
    state: LauncherState,
    actions: LauncherActions,
    ink: Color,
    buttonColors: ButtonColors,
    titleSize: TextUnit,
    titleWeight: FontWeight,
) {
    val screen = state.emptyScreen
    if (screen == EmptyScreen.NOTHING) return
    val title = if (screen == EmptyScreen.SEARCHING) R.string.launcher_empty_searching else R.string.launcher_empty_title
    Text(stringResource(title), color = ink, fontSize = titleSize, fontWeight = titleWeight)
    if (screen == EmptyScreen.PICK_FOLDER) {
        Spacer(Modifier.height(16.dp))
        Button(onClick = actions.onPickFolder, colors = buttonColors) {
            Text(stringResource(R.string.launcher_empty_action), fontWeight = FontWeight.Bold)
        }
    }
    Spacer(Modifier.height(8.dp))
    TextButton(onClick = actions.onSettings) {
        Text(stringResource(R.string.cartridge_empty_settings), color = ink)
    }
}
