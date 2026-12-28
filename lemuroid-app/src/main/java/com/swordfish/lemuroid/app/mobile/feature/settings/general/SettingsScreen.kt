package com.swordfish.lemuroid.app.mobile.feature.settings.general

import android.net.Uri
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.documentfile.provider.DocumentFile
import androidx.navigation.NavController
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.mobile.feature.launcher.WallpaperSettingsActivity
import com.swordfish.lemuroid.app.mobile.feature.main.MainRoute
import com.swordfish.lemuroid.app.mobile.feature.main.navigateToRoute
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.LemuroidScaffold
import com.swordfish.lemuroid.app.shared.library.LibraryIndexScheduler
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsGroup
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsList
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsMenuLink
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsPage
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsSlider
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsSwitch
import com.swordfish.lemuroid.app.utils.android.settings.booleanPreferenceState
import com.swordfish.lemuroid.app.utils.android.settings.indexPreferenceState
import com.swordfish.lemuroid.app.utils.android.settings.intPreferenceState
import com.swordfish.lemuroid.app.utils.android.stringListResource

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    commonActions: @Composable RowScope.() -> Unit,
    viewModel: SettingsViewModel,
    navController: NavController,
) {
    LemuroidScaffold(
        modifier = modifier,
        navController = navController,
        title = { Text(stringResource(R.string.title_settings)) },
        actions = commonActions,
        content = { padding ->
            SettingsScreenContent(Modifier.padding(padding), viewModel, navController)
        },
    )
}

@Composable
private fun SettingsScreenContent(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel,
    navController: NavController,
) {
    val state =
        viewModel.uiState
            .collectAsState(SettingsViewModel.State())
            .value

    val scanInProgress =
        viewModel.directoryScanInProgress
            .collectAsState(false)
            .value

    val indexingInProgress =
        viewModel.indexingInProgress
            .collectAsState(false)
            .value

    // Cartridge (spec 0013): grupos e ordem em SettingsLayout; cada item é o mesmo do Lemuroid.
    val hdMode = booleanPreferenceState(R.string.pref_key_hd_mode, false)
    val context = LocalContext.current
    val item =
        SettingsItemContext(
            state = state,
            hdMode = hdMode.value,
            hdModeState = hdMode,
            indexingInProgress = indexingInProgress,
            scanInProgress = scanInProgress,
            onChangeFolder = { viewModel.changeLocalStorageFolder() },
            navController = navController,
            context = context,
        )

    LemuroidSettingsPage(modifier = modifier) {
        SettingsLayout.sections.forEach { (section, items) ->
            val visible = items.filter { it != SettingsItem.SAVE_SYNC || state.isSaveSyncSupported }
            LemuroidSettingsGroup(title = { Text(text = stringResource(id = section.titleResId)) }) {
                visible.forEach { SettingsItemView(it, item) }
            }
        }
    }
}

private class SettingsItemContext(
    val state: SettingsViewModel.State,
    val hdMode: Boolean,
    val hdModeState: com.alorma.compose.settings.storage.base.SettingValueState<Boolean>,
    val indexingInProgress: Boolean,
    val scanInProgress: Boolean,
    val onChangeFolder: () -> Unit,
    val navController: NavController,
    val context: android.content.Context,
)

@Composable
private fun SettingsItemView(
    item: SettingsItem,
    c: SettingsItemContext,
) {
    when (item) {
        SettingsItem.FOLDER -> {
            val emptyDirectory = stringResource(R.string.none)
            val currentDirectoryName =
                remember(c.state.currentDirectory) {
                    runCatching {
                        DocumentFile.fromTreeUri(c.context, Uri.parse(c.state.currentDirectory))?.name
                    }.getOrNull() ?: emptyDirectory
                }
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.directory)) },
                subtitle = { Text(text = currentDirectoryName) },
                onClick = { c.onChangeFolder() },
                enabled = !c.indexingInProgress,
            )
        }
        SettingsItem.RESCAN ->
            if (c.scanInProgress) {
                LemuroidSettingsMenuLink(
                    title = { Text(text = stringResource(id = R.string.stop)) },
                    onClick = { LibraryIndexScheduler.cancelLibrarySync(c.context) },
                )
            } else {
                LemuroidSettingsMenuLink(
                    title = { Text(text = stringResource(id = R.string.rescan)) },
                    onClick = { LibraryIndexScheduler.scheduleLibrarySync(c.context) },
                    enabled = !c.indexingInProgress,
                )
            }
        SettingsItem.BIOS ->
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.settings_title_display_bios_info)) },
                subtitle = { Text(text = stringResource(id = R.string.settings_description_display_bios_info)) },
                enabled = !c.indexingInProgress,
                onClick = { c.navController.navigateToRoute(MainRoute.SETTINGS_BIOS) },
            )
        SettingsItem.THEME ->
            LemuroidSettingsList(
                state =
                    indexPreferenceState(
                        R.string.pref_key_launcher_theme,
                        "artflix",
                        stringListResource(R.array.pref_key_launcher_theme_values),
                    ),
                title = { Text(text = stringResource(id = R.string.settings_title_launcher_theme)) },
                items = stringListResource(R.array.pref_key_launcher_theme_display_names),
            )
        SettingsItem.PALETTE ->
            LemuroidSettingsList(
                state =
                    indexPreferenceState(
                        R.string.pref_key_launcher_palette,
                        "console",
                        stringListResource(R.array.pref_key_launcher_palette_values),
                    ),
                title = { Text(text = stringResource(id = R.string.settings_title_launcher_palette)) },
                items = stringListResource(R.array.pref_key_launcher_palette_display_names),
            )
        SettingsItem.ART ->
            LemuroidSettingsList(
                state =
                    indexPreferenceState(
                        R.string.pref_key_launcher_art,
                        "none",
                        stringListResource(R.array.pref_key_launcher_art_values),
                    ),
                title = { Text(text = stringResource(id = R.string.settings_title_launcher_art)) },
                items = stringListResource(R.array.pref_key_launcher_art_display_names),
            )
        SettingsItem.WALLPAPERS ->
            LemuroidSettingsMenuLink(
                title = { Text(stringResource(R.string.cartridge_settings_wallpapers)) },
                subtitle = { Text(stringResource(R.string.cartridge_settings_wallpapers_description)) },
                onClick = { WallpaperSettingsActivity.open(c.context) },
            )
        SettingsItem.AUTOSAVE ->
            LemuroidSettingsSwitch(
                state = booleanPreferenceState(R.string.pref_key_autosave, true),
                title = { Text(text = stringResource(id = R.string.settings_title_enable_autosave)) },
                subtitle = { Text(text = stringResource(id = R.string.settings_description_enable_autosave)) },
            )
        SettingsItem.IMMERSIVE ->
            LemuroidSettingsSwitch(
                state = booleanPreferenceState(R.string.pref_key_enable_immersive_mode, false),
                title = { Text(text = stringResource(id = R.string.settings_title_immersive_mode)) },
                subtitle = { Text(text = stringResource(id = R.string.settings_description_immersive_mode)) },
            )
        SettingsItem.HD_MODE ->
            LemuroidSettingsSwitch(
                state = c.hdModeState,
                title = { Text(text = stringResource(id = R.string.settings_title_hd_mode)) },
                subtitle = { Text(text = stringResource(id = R.string.settings_description_hd_mode)) },
            )
        SettingsItem.HD_QUALITY ->
            LemuroidSettingsSlider(
                enabled = c.hdMode,
                state =
                    intPreferenceState(
                        key = stringResource(id = R.string.pref_key_hd_mode_quality),
                        default = 2,
                    ),
                steps = 1,
                valueRange = 0f..2f,
                title = { Text(text = stringResource(R.string.settings_title_hd_quality)) },
                subtitle = { Text(text = stringResource(id = R.string.settings_description_hd_quality)) },
            )
        SettingsItem.FILTER ->
            LemuroidSettingsList(
                enabled = !c.hdMode,
                state =
                    indexPreferenceState(
                        R.string.pref_key_shader_filter,
                        "auto",
                        stringListResource(R.array.pref_key_shader_filter_values).toList(),
                    ),
                title = { Text(text = stringResource(id = R.string.display_filter)) },
                items = stringListResource(R.array.pref_key_shader_filter_display_names),
            )
        SettingsItem.TOUCH_FEEDBACK ->
            LemuroidSettingsList(
                state =
                    indexPreferenceState(
                        R.string.pref_key_haptic_feedback_mode,
                        "press",
                        stringListResource(R.array.pref_key_haptic_feedback_mode_values),
                    ),
                title = { Text(text = stringResource(id = R.string.settings_title_enable_touch_feedback)) },
                items = stringListResource(R.array.pref_key_haptic_feedback_mode_display_names),
            )
        SettingsItem.GAMEPADS ->
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.settings_title_gamepad_settings)) },
                subtitle = { Text(text = stringResource(id = R.string.settings_description_gamepad_settings)) },
                onClick = { c.navController.navigateToRoute(MainRoute.SETTINGS_INPUT_DEVICES) },
            )
        SettingsItem.SAVE_SYNC ->
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.settings_title_save_sync)) },
                subtitle = { Text(text = stringResource(id = R.string.settings_description_save_sync)) },
                onClick = { c.navController.navigateToRoute(MainRoute.SETTINGS_SAVE_SYNC) },
            )
        SettingsItem.CORES ->
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.settings_title_open_cores_selection)) },
                subtitle = { Text(text = stringResource(id = R.string.settings_description_open_cores_selection)) },
                onClick = { c.navController.navigateToRoute(MainRoute.SETTINGS_CORES_SELECTION) },
            )
        SettingsItem.ADVANCED ->
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.settings_title_advanced_settings)) },
                subtitle = { Text(text = stringResource(id = R.string.settings_description_advanced_settings)) },
                onClick = { c.navController.navigateToRoute(MainRoute.SETTINGS_ADVANCED) },
            )
        SettingsItem.GUIDE ->
            LemuroidSettingsMenuLink(
                title = { Text(stringResource(R.string.cartridge_settings_guide)) },
                subtitle = { Text(stringResource(R.string.cartridge_settings_guide_description)) },
                onClick = { c.navController.navigateToRoute(MainRoute.SETTINGS_GUIDE) },
            )
        SettingsItem.ABOUT ->
            LemuroidSettingsMenuLink(
                title = { Text(stringResource(R.string.cartridge_settings_about)) },
                subtitle = { Text(stringResource(R.string.cartridge_settings_about_description)) },
                onClick = { c.navController.navigateToRoute(MainRoute.SETTINGS_ABOUT) },
            )
    }
}
