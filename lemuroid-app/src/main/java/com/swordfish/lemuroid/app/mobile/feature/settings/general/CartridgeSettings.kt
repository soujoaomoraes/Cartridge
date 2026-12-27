package com.swordfish.lemuroid.app.mobile.feature.settings.general

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.mobile.feature.launcher.WallpaperSettingsActivity
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.LemuroidAlertDialog
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsGroup
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsMenuLink
import com.swordfish.lemuroid.lib.library.SystemID
import de.charlex.compose.material3.HtmlText

/** Itens do Cartridge que saíram do menu ☰ do launcher (spec 0011): fundo dos consoles e Sobre. */
@Composable
fun CartridgeSettings() {
    val context = LocalContext.current
    val aboutOpen = remember { mutableStateOf(false) }
    LemuroidSettingsGroup(title = { Text(stringResource(R.string.cartridge_settings_category)) }) {
        LemuroidSettingsMenuLink(
            title = { Text(stringResource(R.string.cartridge_settings_wallpapers)) },
            subtitle = { Text(stringResource(R.string.cartridge_settings_wallpapers_description)) },
            onClick = { WallpaperSettingsActivity.open(context) },
        )
        LemuroidSettingsMenuLink(
            title = { Text(stringResource(R.string.cartridge_settings_about)) },
            subtitle = { Text(stringResource(R.string.cartridge_settings_about_description)) },
            onClick = { aboutOpen.value = true },
        )
    }
    if (aboutOpen.value) {
        val message =
            remember {
                val systemFolders = SystemID.entries.joinToString(", ") { "<i>${it.dbname}</i>" }
                context.getString(R.string.lemuroid_help_content).replace("\$SYSTEMS", systemFolders) +
                    context.getString(R.string.cartridge_credits)
            }
        LemuroidAlertDialog(
            text = { HtmlText(text = message) },
            onDismissRequest = { aboutOpen.value = false },
            confirmButton = { },
        )
    }
}
