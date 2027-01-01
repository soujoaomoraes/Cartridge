package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.app.shared.game.netplay.CaboSaves
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Cabo link com o jogo de cada um (spec 0017, passo 2). */
class CaboSavesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val state = byteArrayOf(1, 2, 3)
    private val sram = byteArrayOf(9, 9)

    @Test
    fun guestBringsItsStateWhenThereIsOne() {
        val entry = CaboSaves.entry(state, sram)!!
        assertEquals(CaboSaves.KIND_STATE, entry.kind)
        assertArrayEquals(state, entry.data)
    }

    @Test
    fun withoutAStateTheGuestBringsItsSave() {
        val entry = CaboSaves.entry(null, sram)!!
        assertEquals(CaboSaves.KIND_SAVE, entry.kind)
        assertArrayEquals(sram, entry.data)
        assertEquals(CaboSaves.KIND_SAVE, CaboSaves.entry(ByteArray(0), sram)!!.kind)
    }

    @Test
    fun withNothingTheGuestBringsNothing() {
        assertNull(CaboSaves.entry(null, null))
        assertNull(CaboSaves.entry(ByteArray(0), ByteArray(0)))
    }

    @Test
    fun ownGbaIsTheFirstForTheHostAndTheGivenOneForTheGuest() {
        assertEquals(1, CaboSaves.ownGba(host = true, joinedAs = null))
        assertEquals(2, CaboSaves.ownGba(host = false, joinedAs = 2))
        // Convidado recusado (ou que nunca entrou): não grava nada, o jogo normal fica como estava.
        assertNull(CaboSaves.ownGba(host = false, joinedAs = null))
    }

    @Test
    fun backupKeepsStateAndSaveAndDropsTheOldOnes() {
        val dir = File(folder.root, "cabo-antes")
        CaboSaves.backup(dir, "Pokemon - Emerald Version.gba", state, sram)
        assertArrayEquals(state, File(dir, "Pokemon - Emerald Version.gba.state").readBytes())
        assertArrayEquals(sram, File(dir, "Pokemon - Emerald Version.gba.srm").readBytes())

        // A cópia seguinte é a do jogo como estava antes desta partida: sem estado, não sobra o antigo.
        CaboSaves.backup(dir, "Pokemon - Emerald Version.gba", null, byteArrayOf(7))
        assertFalse(File(dir, "Pokemon - Emerald Version.gba.state").exists())
        assertArrayEquals(byteArrayOf(7), File(dir, "Pokemon - Emerald Version.gba.srm").readBytes())
        assertTrue(dir.listFiles()!!.none { it.name.endsWith(".tmp") })
    }
}
