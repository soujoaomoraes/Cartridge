package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.app.mobile.feature.java.JavaGameActivity
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.MetaSystemID
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.metadata.libretrodb.LibretroDBMetadataProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Jogos Java pelo motor do J2ME Loader (spec 0014). */
class JogosJavaTest {
    private val java get() = GameSystem.findById("j2me")

    @Test
    fun systemIsJavaWithoutLibretroCore() {
        assertEquals(SystemID.J2ME, java.id)
        assertEquals(CoreID.J2ME, java.systemCoreConfigs.single().coreID)
        assertEquals(MetaSystemID.J2ME, MetaSystemID.fromSystemID(SystemID.J2ME))
        assertFalse(java.fastForwardSupport)
    }

    @Test
    fun coreFileIsALibraryAlreadyInTheApk() {
        // A rotina de núcleos acha este arquivo no APK (cartridge-cores) e nunca tenta baixar um núcleo.
        assertEquals("libmicro3d.so", CoreID.J2ME.libretroFileName)
        val cores = File("../cartridge-cores/cores.txt").readLines()
        assertTrue(cores.any { it.startsWith("arm64-v8a libmicro3d.so ") })
        assertTrue(cores.any { it.startsWith("x86_64 libmicro3d.so ") })
    }

    @Test
    fun jarOnlyCountsInsideTheJavaFolder() {
        assertNull(GameSystem.findByUniqueFileExtension("jar"))
        assertEquals(listOf("jar"), java.supportedExtensions)
        assertTrue(java.scanOptions.scanByPathAndSupportedExtensions)
        assertFalse(java.scanOptions.scanByUniqueExtension)
        assertEquals(listOf("java"), LibretroDBMetadataProvider.FOLDER_ALIASES["j2me"])
    }

    @Test
    fun launcherKnowsTheSystem() {
        assertEquals("j2me", ArtPack.name(LauncherBlock.System(MetaSystemID.J2ME, "Jogos Java", emptyList())))
        val info = LauncherSystems.info(MetaSystemID.J2ME)!!
        assertEquals("Celulares", info.manufacturer)
        assertEquals(2002, info.year)
    }

    @Test
    fun gameKeyIsStableAndSafeForFolderNames() {
        val uri = "content://com.android.externalstorage.documents/tree/primary%3Ajogos/document/primary%3Ajogos%2Fjava%2FBounce.jar"
        val key = JavaGameActivity.gameKey(uri)
        assertEquals(key, JavaGameActivity.gameKey(uri))
        assertTrue(key, key.matches(Regex("[A-Za-z0-9_-]{1,64}")))
        assertNotEquals(key, JavaGameActivity.gameKey(uri.replace("Bounce", "Bounce2")))
    }
}
