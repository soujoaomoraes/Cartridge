// Cartridge: o neogeo.zip é a BIOS do Neo Geo, não um jogo. GPLv3.
package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.bios.CartridgeBios
import com.swordfish.lemuroid.lib.library.CoreID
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
    fun isBiosInAnyFolderAlsoForMame() {
        // Spec 0018: também na pasta do MAME 2003-Plus é BIOS (vai para a pasta de sistema, nunca vira jogo).
        assertTrue(CartridgeBios.isBiosFile("neogeo.zip", "/Jogos/mame2003plus/neogeo.zip"))
        assertTrue(CartridgeBios.isBiosFile("neogeo.zip", "/Jogos/fbneo/neogeo.zip"))
        assertTrue(CartridgeBios.isBiosFile("neogeo.zip", "/Jogos/bios/neogeo.zip"))
        assertTrue(CartridgeBios.isBiosFile("neogeo.zip", null))
    }

    @Test
    fun mameGetsTheBiosBesideTheGameCopy() {
        // O MAME 2003-Plus só procura a BIOS na pasta do jogo: o app a copia ao lado da cópia do jogo.
        assertEquals(listOf("neogeo.zip"), CartridgeBios.besideGame(CoreID.MAME2003PLUS))
        assertEquals(emptyList<String>(), CartridgeBios.besideGame(CoreID.FBNEO))
    }

    @Test
    fun copiesOnlyWhenMissingOrDifferent() {
        val dir = java.nio.file.Files.createTempDirectory("neogeo").toFile()
        try {
            val system = java.io.File(dir, "system").apply { mkdirs() }
            val games = java.io.File(dir, "mame").apply { mkdirs() }
            val game = java.io.File(games, "mslug.zip").apply { writeText("jogo") }
            // Sem a BIOS na pasta de sistema, nada a fazer.
            CartridgeBios.placeBesideGame(CoreID.MAME2003PLUS, system, game)
            assertFalse(java.io.File(games, "neogeo.zip").exists())

            java.io.File(system, "neogeo.zip").writeText("bios")
            CartridgeBios.placeBesideGame(CoreID.MAME2003PLUS, system, game)
            assertEquals("bios", java.io.File(games, "neogeo.zip").readText())

            java.io.File(system, "neogeo.zip").writeText("bios nova")
            CartridgeBios.placeBesideGame(CoreID.MAME2003PLUS, system, game)
            assertEquals("bios nova", java.io.File(games, "neogeo.zip").readText())

            // Outros núcleos não recebem cópia.
            val fbneo = java.io.File(dir, "fbneo").apply { mkdirs() }
            CartridgeBios.placeBesideGame(CoreID.FBNEO, system, java.io.File(fbneo, "mslug.zip"))
            assertFalse(java.io.File(fbneo, "neogeo.zip").exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun goesToTheSystemFolderWhereFbneoLooksForIt() {
        // O FBNeo procura em <system>/neogeo.zip (libretro.cpp) quando não acha ao lado do jogo.
        val bios = CartridgeBios.findByName("neogeo.zip")!!
        assertEquals("neogeo.zip", bios.libretroFileName)
        assertEquals(SystemID.FBNEO, bios.systemID)
    }
}
