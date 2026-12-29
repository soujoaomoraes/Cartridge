package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.storage.local.JarInfo
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Nome e ícone dos Jogos Java lidos do MANIFEST.MF (spec 0014). */
class JarInfoTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun jar(vararg entries: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            entries.forEach { (name, bytes) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    @Test
    fun readsNameAndIconFromManifest() {
        val manifest = JarInfo.parseManifest("Manifest-Version: 1.0\r\nMIDlet-Name: Bounce\r\nMIDlet-Icon: /icon.png\r\n")
        assertEquals("Bounce", manifest.name)
        assertEquals("icon.png", manifest.iconPath)
    }

    @Test
    fun usesMidlet1WhenNameAndIconAreMissing() {
        val manifest = JarInfo.parseManifest("midlet-1: Prince of Persia, /i.png, Main\n")
        assertEquals("Prince of Persia", manifest.name)
        assertEquals("i.png", manifest.iconPath)
    }

    @Test
    fun joinsContinuationLines() {
        val manifest = JarInfo.parseManifest("MIDlet-Name: Asphalt 3: Street \n Rules\nMIDlet-1: A, , Main\n")
        assertEquals("Asphalt 3: Street Rules", manifest.name)
        assertNull(manifest.iconPath)
    }

    @Test
    fun extractsTheIconEvenWhenItComesBeforeTheManifest() {
        val icon = byteArrayOf(1, 2, 3, 4)
        val bytes = jar("i.png" to icon, "META-INF/MANIFEST.MF" to "MIDlet-1: Jogo, /i.png, Main\n".toByteArray())
        val iconFile = folder.root.resolve("icones/x.png")
        val manifest = JarInfo.read({ ByteArrayInputStream(bytes) }, iconFile)!!
        assertEquals("Jogo", manifest.name)
        assertArrayEquals(icon, iconFile.readBytes())
    }

    @Test
    fun jarWithoutManifestKeepsTheFileName() {
        val bytes = jar("a.class" to byteArrayOf(0))
        assertNull(JarInfo.read({ ByteArrayInputStream(bytes) }, folder.root.resolve("x.png")))
    }

    @Test
    fun missingOrHugeIconIsIgnored() {
        val manifest = "MIDlet-Name: Jogo\nMIDlet-Icon: /i.png\n".toByteArray()
        val missing = jar("META-INF/MANIFEST.MF" to manifest)
        val iconFile = folder.root.resolve("x.png")
        assertNull(JarInfo.read({ ByteArrayInputStream(missing) }, iconFile)!!.iconPath)
        val huge = jar("META-INF/MANIFEST.MF" to manifest, "i.png" to ByteArray(600 * 1024))
        assertNull(JarInfo.read({ ByteArrayInputStream(huge) }, iconFile)!!.iconPath)
        assertFalse(iconFile.exists())
    }

    @Test
    fun iconNameIsStableAndSafe() {
        val name = JarInfo.iconName("content://x/bounce.jar")
        assertEquals(name, JarInfo.iconName("content://x/bounce.jar"))
        assertTrue(name.matches(Regex("[0-9a-f]{20}\\.png")))
    }
}
