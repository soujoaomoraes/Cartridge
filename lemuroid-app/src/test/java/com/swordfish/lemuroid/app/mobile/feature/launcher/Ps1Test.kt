package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.GameSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** PlayStation (PCSX ReARMed): recompilador ligado por padrão, como no RetroArch (2026-12-28). */
class Ps1Test {
    private val pcsx
        get() =
            GameSystem.findById("psx").systemCoreConfigs.single { it.coreID == CoreID.PCSX_REARMED }

    @Test
    fun recompilerIsOnByDefault() {
        val settings = pcsx.defaultSettings.associate { it.key to it.value }
        assertEquals("enabled", settings["pcsx_rearmed_drc"])
    }

    @Test
    fun recompilerCanStillBeTurnedOffInTheGameMenu() {
        assertTrue(pcsx.exposedAdvancedSettings.any { it.key == "pcsx_rearmed_drc" })
    }
}
