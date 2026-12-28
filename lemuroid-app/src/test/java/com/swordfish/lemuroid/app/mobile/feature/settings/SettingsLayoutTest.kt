package com.swordfish.lemuroid.app.mobile.feature.settings

import com.swordfish.lemuroid.app.mobile.feature.settings.general.SettingsItem
import com.swordfish.lemuroid.app.mobile.feature.settings.general.SettingsLayout
import com.swordfish.lemuroid.app.mobile.feature.settings.general.SettingsSection
import com.swordfish.lemuroid.app.mobile.feature.settings.help.ConsoleFolders
import com.swordfish.lemuroid.lib.library.SystemID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Configurações reorganizadas (spec 0013). */
class SettingsLayoutTest {
    private fun itemsOf(section: SettingsSection) = SettingsLayout.sections.single { it.first == section }.second

    @Test
    fun sectionsFollowTheApprovedOrder() {
        assertEquals(
            listOf(
                SettingsSection.GAMES,
                SettingsSection.APPEARANCE,
                SettingsSection.SCREEN,
                SettingsSection.CONTROLS,
                SettingsSection.ADVANCED,
                SettingsSection.HELP,
            ),
            SettingsLayout.sections.map { it.first },
        )
    }

    @Test
    fun helpIsLastWithGuideThenAbout() {
        assertEquals(SettingsSection.HELP, SettingsLayout.sections.last().first)
        assertEquals(listOf(SettingsItem.GUIDE, SettingsItem.ABOUT), itemsOf(SettingsSection.HELP))
    }

    @Test
    fun itemsLiveInTheirApprovedGroups() {
        assertEquals(
            listOf(SettingsItem.FOLDER, SettingsItem.RESCAN, SettingsItem.BIOS),
            itemsOf(SettingsSection.GAMES),
        )
        assertEquals(
            listOf(SettingsItem.THEME, SettingsItem.PALETTE, SettingsItem.ART, SettingsItem.WALLPAPERS),
            itemsOf(SettingsSection.APPEARANCE),
        )
        assertEquals(
            listOf(
                SettingsItem.AUTOSAVE,
                SettingsItem.IMMERSIVE,
                SettingsItem.HD_MODE,
                SettingsItem.HD_QUALITY,
                SettingsItem.FILTER,
            ),
            itemsOf(SettingsSection.SCREEN),
        )
        assertEquals(
            listOf(SettingsItem.TOUCH_FEEDBACK, SettingsItem.GAMEPADS),
            itemsOf(SettingsSection.CONTROLS),
        )
        assertEquals(
            listOf(SettingsItem.SAVE_SYNC, SettingsItem.CORES, SettingsItem.ADVANCED),
            itemsOf(SettingsSection.ADVANCED),
        )
    }

    @Test
    fun everyItemAppearsExactlyOnce() {
        val all = SettingsLayout.sections.flatMap { it.second }
        assertEquals(SettingsItem.entries.toSet(), all.toSet())
        assertEquals(all.size, all.toSet().size)
    }

    @Test
    fun guideListsOneFolderPerConsole() {
        val folders = ConsoleFolders.all().map { it.folder }
        assertEquals(SystemID.entries.map { it.dbname }.toSet(), folders.toSet())
        assertEquals(folders.size, folders.toSet().size)
        assertTrue(ConsoleFolders.all().all { it.titleResId != 0 })
    }
}

class HtmlParagraphsTest {
    @Test
    fun splitsOnLineBreaksAndDropsEmptyLines() {
        val html = "<br/><br/><b>Créditos</b><br/>\n  Linha com <a href=\"x\">link</a>.<br/>\n  Última."
        assertEquals(
            listOf("<b>Créditos</b>", "Linha com <a href=\"x\">link</a>.", "Última."),
            com.swordfish.lemuroid.app.mobile.feature.settings.help.HtmlParagraphs.split(html),
        )
    }
}
