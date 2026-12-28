// Cartridge: o neogeo.zip é a BIOS do Neo Geo, não um jogo. GPLv3.
package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.bios.CartridgeBios
import com.swordfish.lemuroid.lib.library.SystemID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeoGeoBiosTest {
    @Test
    fun neogeoZipIsRecognizedAsBiosByNameInAnyCase() {
        // O CRC do zip muda conforme quem o montou: o nome é o que identifica.
        assertTrue(CartridgeBios.isBiosFileName("neogeo.zip"))
        assertTrue(CartridgeBios.isBiosFileName("NeoGeo.ZIP"))
    }

    @Test
    fun arcadeGamesAreNotTakenForBios() {
        assertFalse(CartridgeBios.isBiosFileName("mslug.zip"))
        assertFalse(CartridgeBios.isBiosFileName("neogeo.7z"))
        // As BIOS do Saturn são reconhecidas pelo CRC, não pelo nome.
        assertFalse(CartridgeBios.isBiosFileName("sega_101.bin"))
    }

    @Test
    fun insideTheMameFolderItStaysAsBefore() {
        // O MAME 2003-Plus procura a BIOS ao lado dos jogos: lá o neogeo.zip continua como era no Lemuroid.
        assertFalse(CartridgeBios.isBiosFile("neogeo.zip", "/Jogos/mame2003plus/neogeo.zip"))
        assertTrue(CartridgeBios.isBiosFile("neogeo.zip", "/Jogos/fbneo/neogeo.zip"))
        assertTrue(CartridgeBios.isBiosFile("neogeo.zip", "/Jogos/bios/neogeo.zip"))
        assertTrue(CartridgeBios.isBiosFile("neogeo.zip", null))
    }

    @Test
    fun goesToTheSystemFolderWhereFbneoLooksForIt() {
        // O FBNeo procura em <system>/neogeo.zip (libretro.cpp) quando não acha ao lado do jogo.
        val bios = CartridgeBios.findByName("neogeo.zip")!!
        assertEquals("neogeo.zip", bios.libretroFileName)
        assertEquals(SystemID.FBNEO, bios.systemID)
    }
}
