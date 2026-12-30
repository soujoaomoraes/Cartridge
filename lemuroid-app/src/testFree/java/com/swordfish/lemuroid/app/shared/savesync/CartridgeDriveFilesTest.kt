package com.swordfish.lemuroid.app.shared.savesync

import com.swordfish.lemuroid.ext.feature.savesync.CartridgeSaveSyncManager.Companion.Direction
import com.swordfish.lemuroid.ext.feature.savesync.CartridgeSaveSyncManager.Companion.direction
import com.swordfish.lemuroid.ext.feature.savesync.CartridgeSaveSyncManager.Companion.escape
import com.swordfish.lemuroid.ext.feature.savesync.CartridgeSaveSyncManager.Companion.folderChain
import com.swordfish.lemuroid.ext.feature.savesync.CartridgeSaveSyncManager.Companion.isFileOfGame
import com.swordfish.lemuroid.ext.feature.savesync.CartridgeSaveSyncManager.Companion.isTemporaryFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Quais arquivos vão e voltam do Google Drive antes de abrir um jogo (spec 0015). */
class CartridgeDriveFilesTest {
    @Test
    fun saveOfTheGameIsIncluded() {
        assertTrue(isFileOfGame("Mega Man X.srm", "Mega Man X"))
    }

    @Test
    fun statesInsideTheCoreFolderAreIncluded() {
        assertTrue(isFileOfGame("snes9x/Mega Man X.smc.state", "Mega Man X"))
        assertTrue(isFileOfGame("snes9x/Mega Man X.smc.slot2", "Mega Man X"))
    }

    @Test
    fun aGameWithALongerNameIsNotIncluded() {
        assertFalse(isFileOfGame("Mega Man X2.srm", "Mega Man X"))
        assertFalse(isFileOfGame("snes9x/Mega Man X2.smc.state", "Mega Man X"))
    }

    @Test
    fun aFolderWithTheGameNameDoesNotCount() {
        assertFalse(isFileOfGame("Mega Man X./outro.srm", "Mega Man X"))
    }

    @Test
    fun afterTheFirstSyncTheNewestWins() {
        assertEquals(Direction.UPLOAD, direction(remoteModified = 100, localModified = 200, firstSync = false))
        assertEquals(Direction.DOWNLOAD, direction(remoteModified = 200, localModified = 100, firstSync = false))
        assertEquals(Direction.NONE, direction(remoteModified = 100, localModified = 100, firstSync = false))
    }

    @Test
    fun onTheFirstSyncTheDriveWinsEvenIfThePhoneIsNewer() {
        // Celular reinstalado: jogou antes de conectar o Drive; o progresso de verdade está no Drive.
        assertEquals(Direction.DOWNLOAD, direction(remoteModified = 100, localModified = 200, firstSync = true))
        assertEquals(Direction.DOWNLOAD, direction(remoteModified = 200, localModified = 100, firstSync = true))
    }

    @Test
    fun theDriveFoldersMirrorThePhoneFolders() {
        assertEquals(listOf("saves"), folderChain("saves", "Sonic.srm"))
        assertEquals(listOf("states", "mgba"), folderChain("states", "mgba/Pokemon.state"))
        assertEquals(listOf("saves", "PSP", "SAVEDATA"), folderChain("saves", "PSP/SAVEDATA/x.bin"))
    }

    @Test
    fun namesWithQuotesDoNotBreakTheDriveSearch() {
        assertEquals("Sonic\\'s", escape("Sonic's"))
        assertEquals("a\\\\b", escape("a\\b"))
    }

    @Test
    fun filesBeingWrittenDoNotGoToTheDrive() {
        assertTrue(isTemporaryFile("Sonic.srm.new"))
        assertTrue(isTemporaryFile("Sonic.state.bak"))
        assertTrue(isTemporaryFile("Sonic.srm.baixando"))
        assertFalse(isTemporaryFile("Sonic.srm"))
        assertFalse(isTemporaryFile("Sonic.state.metadata"))
    }
}
