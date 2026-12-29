// Cartridge: o cartridge-m3g.zip (3D da Nokia) é uma BIOS dos Jogos Java, não um jogo. GPLv3.
package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.soujoaomoraes.cartridge.j2me.M3gModule
import com.swordfish.lemuroid.lib.bios.CartridgeBios
import com.swordfish.lemuroid.lib.library.SystemID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class M3gBiosTest {
    @Test
    fun zipDo3dEReconhecidoPeloNome() {
        assertTrue(CartridgeBios.isBiosFileName("cartridge-m3g.zip"))
        assertTrue(CartridgeBios.isBiosFileName("Cartridge-M3G.ZIP"))
        assertFalse(CartridgeBios.isBiosFileName("cartridge-m3g (1).zip"))
    }

    @Test
    fun vaiParaAPastaJavaDoSistema() {
        val bios = CartridgeBios.findByName(M3gModule.ZIP_NAME)!!
        assertEquals("java/cartridge-m3g.zip", bios.libretroFileName)
        assertEquals(CartridgeBios.M3G_FILE, bios.libretroFileName)
        assertEquals(SystemID.J2ME, bios.systemID)
    }
}
