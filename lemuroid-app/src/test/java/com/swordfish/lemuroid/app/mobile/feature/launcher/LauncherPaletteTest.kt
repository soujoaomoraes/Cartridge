package com.swordfish.lemuroid.app.mobile.feature.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherPaletteTest {
    // Cópia de pref_key_launcher_palette_values (keys.xml): o XML não é lido em teste JVM.
    private val xmlValues = listOf("claro", "escuro", "noite", "console", "retro")

    @Test
    fun parsesKnownKey() = assertEquals(LauncherPalette.NOITE, LauncherPalette.parse("noite"))

    @Test
    fun nullIsConsole() = assertEquals(LauncherPalette.CONSOLE, LauncherPalette.parse(null))

    @Test
    fun unknownIsConsole() = assertEquals(LauncherPalette.CONSOLE, LauncherPalette.parse("xyz"))

    @Test
    fun keysMatchPreferenceValues() = assertEquals(xmlValues, LauncherPalette.entries.map { it.key })
}
