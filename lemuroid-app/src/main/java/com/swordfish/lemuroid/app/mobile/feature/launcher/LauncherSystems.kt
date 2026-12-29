package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.library.MetaSystemID

data class LauncherSystemInfo(
    val manufacturer: String,
    val year: Int?,
    val color: Long,
)

/** Fabricante, ano e cor de cada console, usados pelo launcher. */
object LauncherSystems {
    const val FAVORITES_COLOR: Long = 0xFFD4A017
    const val UNKNOWN_COLOR: Long = 0xFF5A5F6B

    private val table: Map<MetaSystemID, LauncherSystemInfo> =
        mapOf(
            MetaSystemID.NES to LauncherSystemInfo("Nintendo", 1983, 0xFFA8262B),
            MetaSystemID.SNES to LauncherSystemInfo("Nintendo", 1990, 0xFF4B3F8A),
            MetaSystemID.GENESIS to LauncherSystemInfo("Sega", 1988, 0xFF1340B8),
            MetaSystemID.GB to LauncherSystemInfo("Nintendo", 1989, 0xFF5E7A2E),
            MetaSystemID.GBC to LauncherSystemInfo("Nintendo", 1998, 0xFF7B2FBF),
            MetaSystemID.GBA to LauncherSystemInfo("Nintendo", 2001, 0xFF5A3FD0),
            MetaSystemID.N64 to LauncherSystemInfo("Nintendo", 1996, 0xFF1F7A3A),
            MetaSystemID.GCN to LauncherSystemInfo("Nintendo", 2001, 0xFF5B4BB7),
            MetaSystemID.SMS to LauncherSystemInfo("Sega", 1985, 0xFFC0392B),
            MetaSystemID.PSP to LauncherSystemInfo("Sony", 2004, 0xFF2D2D35),
            MetaSystemID.NDS to LauncherSystemInfo("Nintendo", 2004, 0xFF6F7682),
            MetaSystemID.GG to LauncherSystemInfo("Sega", 1990, 0xFF2B2B2B),
            MetaSystemID.ATARI2600 to LauncherSystemInfo("Atari", 1977, 0xFF8B5A2B),
            MetaSystemID.PSX to LauncherSystemInfo("Sony", 1994, 0xFF3C4658),
            MetaSystemID.PS2 to LauncherSystemInfo("Sony", 2000, 0xFF1B2A6B),
            MetaSystemID.ARCADE to LauncherSystemInfo("Fliperama", null, 0xFFB8860B),
            MetaSystemID.ATARI7800 to LauncherSystemInfo("Atari", 1986, 0xFF6E4B2A),
            MetaSystemID.LYNX to LauncherSystemInfo("Atari", 1989, 0xFFD35400),
            MetaSystemID.PC_ENGINE to LauncherSystemInfo("NEC", 1987, 0xFFE67E22),
            MetaSystemID.NGP to LauncherSystemInfo("SNK", 1998, 0xFF2C3E50),
            MetaSystemID.WS to LauncherSystemInfo("Bandai", 1999, 0xFF16A085),
            MetaSystemID.DOS to LauncherSystemInfo("PC", 1981, 0xFF34495E),
            MetaSystemID.NINTENDO_3DS to LauncherSystemInfo("Nintendo", 2011, 0xFFB03A2E),
            MetaSystemID.TIC80 to LauncherSystemInfo("Nesbox", 2017, 0xFF1A1C2C),
            MetaSystemID.PICO8 to LauncherSystemInfo("Console de fantasia", 2015, 0xFF7E2553),
            MetaSystemID.SATURN to LauncherSystemInfo("Sega", 1994, 0xFF3B3F5C),
            MetaSystemID.WII to LauncherSystemInfo("Nintendo", 2006, 0xFF3A8FC4),
            MetaSystemID.DC to LauncherSystemInfo("Sega", 1998, 0xFFE0702A),
            MetaSystemID.J2ME to LauncherSystemInfo("Celulares", 2002, 0xFF1B5E8C),
        )

    fun info(id: MetaSystemID): LauncherSystemInfo? = table[id]
}
