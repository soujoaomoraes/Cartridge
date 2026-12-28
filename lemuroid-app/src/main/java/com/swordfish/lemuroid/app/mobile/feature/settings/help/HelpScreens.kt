// Cartridge (spec 0013): telas "Guia de uso" e "Sobre", com rolagem pelo dedo e pelo controle. GPLv3.
package com.swordfish.lemuroid.app.mobile.feature.settings.help

import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.swordfish.lemuroid.BuildConfig
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.LemuroidScaffold
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsPage
import de.charlex.compose.material3.HtmlText

object HtmlParagraphs {
    /** Quebra um texto HTML nas linhas (`<br/>`), sem as vazias: cada uma vira um bloco que recebe foco. */
    fun split(html: String): List<String> =
        html.split(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE)).map { it.trim() }.filter { it.isNotEmpty() }
}

@Composable
fun GuideScreen(navController: NavController) {
    val context = LocalContext.current
    val sections = stringArrayResource(R.array.cartridge_guide_sections)
    val folders =
        remember {
            ConsoleFolders.all()
                .map { context.getString(it.titleResId) to it.folder }
                .sortedBy { it.first.lowercase() }
        }
    LemuroidScaffold(
        navController = navController,
        title = { Text(stringResource(R.string.cartridge_settings_guide)) },
        content = { padding ->
            LemuroidSettingsPage(modifier = Modifier.padding(padding)) {
                sections.forEach { FocusableBlock { HtmlText(text = it) } }
                FocusableBlock {
                    Text(
                        text = stringResource(R.string.cartridge_guide_folders_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                // Lista compacta: uma coluna só, sem o espaço de 16 dp entre os blocos da página.
                Column {
                    folders.forEach { (name, folder) ->
                        FocusableBlock(vertical = 2.dp) {
                            Row(Modifier.fillMaxWidth()) {
                                Text(name, Modifier.weight(1f))
                                Text(folder, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }
        },
    )
}

@Composable
fun AboutScreen(navController: NavController) {
    val credits = HtmlParagraphs.split(stringResource(R.string.cartridge_credits))
    val header = stringResource(R.string.cartridge_about_version, BuildConfig.VERSION_NAME)
    LemuroidScaffold(
        navController = navController,
        title = { Text(stringResource(R.string.cartridge_settings_about)) },
        content = { padding ->
            LemuroidSettingsPage(modifier = Modifier.padding(padding)) {
                FocusableBlock { HtmlText(text = header) }
                credits.forEach { FocusableBlock { HtmlText(text = it) } }
            }
        },
    )
}

/** Bloco que recebe o foco do controle: ao descer com o direcional, a página rola até ele. */
@Composable
private fun FocusableBlock(
    vertical: Dp = 8.dp,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val outline = if (focused) MaterialTheme.colorScheme.primary else Color.Transparent
    Box(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .border(2.dp, outline, RoundedCornerShape(8.dp))
            .focusable(interactionSource = interaction)
            .padding(horizontal = 8.dp, vertical = vertical),
    ) {
        content()
    }
}
