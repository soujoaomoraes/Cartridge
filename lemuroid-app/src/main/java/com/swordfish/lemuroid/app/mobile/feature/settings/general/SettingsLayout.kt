// Cartridge (spec 0013): ordem dos grupos e dos itens das Configurações. GPLv3, como o resto do fork.
package com.swordfish.lemuroid.app.mobile.feature.settings.general

import androidx.annotation.StringRes
import com.swordfish.lemuroid.R

enum class SettingsSection(@StringRes val titleResId: Int) {
    GAMES(R.string.cartridge_settings_section_games),
    APPEARANCE(R.string.cartridge_settings_section_appearance),
    SCREEN(R.string.cartridge_settings_section_screen),
    CONTROLS(R.string.cartridge_settings_section_controls),
    ADVANCED(R.string.cartridge_settings_section_advanced),
    HELP(R.string.cartridge_settings_section_help),
}

/** Cada item na ordem em que aparece; as chaves de preferência continuam as do Lemuroid. */
enum class SettingsItem(val section: SettingsSection) {
    FOLDER(SettingsSection.GAMES),
    RESCAN(SettingsSection.GAMES),
    BIOS(SettingsSection.GAMES),
    THEME(SettingsSection.APPEARANCE),
    PALETTE(SettingsSection.APPEARANCE),
    ART(SettingsSection.APPEARANCE),
    WALLPAPERS(SettingsSection.APPEARANCE),
    AUTOSAVE(SettingsSection.SCREEN),
    IMMERSIVE(SettingsSection.SCREEN),
    HD_MODE(SettingsSection.SCREEN),
    HD_QUALITY(SettingsSection.SCREEN),
    FILTER(SettingsSection.SCREEN),
    TOUCH_FEEDBACK(SettingsSection.CONTROLS),
    GAMEPADS(SettingsSection.CONTROLS),
    SAVE_SYNC(SettingsSection.ADVANCED),
    CORES(SettingsSection.ADVANCED),
    ADVANCED(SettingsSection.ADVANCED),
    GUIDE(SettingsSection.HELP),
    ABOUT(SettingsSection.HELP),
}

object SettingsLayout {
    val sections: List<Pair<SettingsSection, List<SettingsItem>>> =
        SettingsSection.entries.map { section -> section to SettingsItem.entries.filter { it.section == section } }
}
