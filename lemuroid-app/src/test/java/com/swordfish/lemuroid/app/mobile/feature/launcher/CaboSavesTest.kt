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
        val entry = CaboSaves.entry(state, sram)
        assertEquals(CaboSaves.KIND_STATE, entry.kind)
        assertArrayEquals(state, entry.data)
    }

    @Test
    fun withoutAStateTheGuestBringsItsSave() {
        val entry = CaboSaves.entry(null, sram)
        assertEquals(CaboSaves.KIND_SAVE, entry.kind)
        assertArrayEquals(sram, entry.data)
        assertEquals(CaboSaves.KIND_SAVE, CaboSaves.entry(ByteArray(0), sram).kind)
    }

    @Test
    fun withNothingTheGuestBringsABlankSave() {
        // Sem jogo nenhum, o GBA começa em branco: nunca com o jogo de quem usou a vaga antes.
        for (entry in listOf(CaboSaves.entry(null, null), CaboSaves.entry(ByteArray(0), ByteArray(0)))) {
            assertEquals(CaboSaves.KIND_SAVE, entry.kind)
            assertTrue(entry.data.isNotEmpty() && entry.data.all { it == 0xFF.toByte() })
        }
    }

    @Test
    fun theAutoStateFollowsTheRulesOfTheNormalGame() {
        // Como o jogo normal: só com a versão de estados do mGBA e sem um save mais novo que ele.
        assertArrayEquals(state, CaboSaves.usableState(state, stateVersion = 2, expectedVersion = 2, newerSave = false))
        assertNull(CaboSaves.usableState(state, stateVersion = 1, expectedVersion = 2, newerSave = false))
        assertNull(CaboSaves.usableState(state, stateVersion = 2, expectedVersion = 2, newerSave = true))
        assertNull(CaboSaves.usableState(null, stateVersion = 2, expectedVersion = 2, newerSave = false))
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
        // A de antes fica guardada como "anterior" (se esta partida estragar o jogo, a boa não se perde).
        CaboSaves.backup(dir, "Pokemon - Emerald Version.gba", null, byteArrayOf(7))
        assertFalse(File(dir, "Pokemon - Emerald Version.gba.state").exists())
        assertArrayEquals(byteArrayOf(7), File(dir, "Pokemon - Emerald Version.gba.srm").readBytes())
        assertArrayEquals(state, File(dir, "Pokemon - Emerald Version.gba.state.anterior").readBytes())
        assertArrayEquals(sram, File(dir, "Pokemon - Emerald Version.gba.srm.anterior").readBytes())
        assertTrue(dir.listFiles()!!.none { it.name.endsWith(".tmp") })
    }
}
