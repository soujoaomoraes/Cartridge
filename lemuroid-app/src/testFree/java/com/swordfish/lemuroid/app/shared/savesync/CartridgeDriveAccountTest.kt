package com.swordfish.lemuroid.app.shared.savesync

import com.swordfish.lemuroid.ext.feature.savesync.CartridgeDrive
import com.swordfish.lemuroid.ext.feature.savesync.CartridgeSaveSyncManager.Companion.backupRoot
import com.swordfish.lemuroid.ext.feature.savesync.CartridgeSaveSyncManager.Companion.isFirstSync
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Reconectar a mesma conta e onde ficam as cópias de segurança (spec 0015, acertos da v1.2.1). */
class CartridgeDriveAccountTest {
    @Test
    fun reconnectingTheSameAccountKeepsTheHistory() {
        assertFalse(CartridgeDrive.isNewAccount(previousEmail = "a@gmail.com", newEmail = "A@gmail.com"))
    }

    @Test
    fun anotherAccountStartsAgain() {
        assertTrue(CartridgeDrive.isNewAccount(previousEmail = "a@gmail.com", newEmail = "b@gmail.com"))
    }

    @Test
    fun unknownEmailStartsAgain() {
        assertTrue(CartridgeDrive.isNewAccount(previousEmail = null, newEmail = "a@gmail.com"))
        assertTrue(CartridgeDrive.isNewAccount(previousEmail = "a@gmail.com", newEmail = null))
    }

    @Test
    fun backupsGoToTheFolderThePersonCanOpen() {
        assertEquals(
            File("/sdcard/Android/data/app/files/cartridge-drive-copias"),
            backupRoot(File("/sdcard/Android/data/app/files"), File("/data/app/files")),
        )
    }

    @Test
    fun withoutSharedStorageBackupsStayInsideTheApp() {
        assertEquals(File("/data/app/files/cartridge-drive-copias"), backupRoot(null, File("/data/app/files")))
    }

    @Test
    fun neverSyncedIsTheFirstSync() {
        assertTrue(isFirstSync(lastSync = 0L, installedAt = 1_000L))
    }

    @Test
    fun syncedOnThisInstallIsNotTheFirst() {
        assertFalse(isFirstSync(lastSync = 2_000L, installedAt = 1_000L))
    }

    @Test
    fun settingsRestoredFromAnotherPhoneCountAsTheFirstSync() {
        // O backup do Android traz a data da última sincronização do celular antigo, de antes da instalação.
        assertTrue(isFirstSync(lastSync = 500L, installedAt = 1_000L))
    }
}
