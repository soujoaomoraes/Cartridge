package com.swordfish.lemuroid.app.mobile.feature.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ChosenWallpapersTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun savedImageIsListedByConsoleName() {
        val dir = File(tmp.root, "escolhidos")
        ChosenWallpapers.save(dir, "snes", "imagem".byteInputStream())
        val listed = ChosenWallpapers.load(dir)
        assertEquals(setOf("snes"), listed.keys)
        assertEquals("imagem", File(java.net.URI(listed.getValue("snes").uri)).readText())
    }

    @Test
    fun savingAgainReplacesAndChangesTheVersion() {
        val dir = tmp.root
        ChosenWallpapers.save(dir, "snes", "um".byteInputStream())
        // Envelhece o primeiro antes de ler: duas gravações no mesmo milissegundo teriam a mesma data.
        File(dir, "snes.jpg").setLastModified(1_000)
        val first = ChosenWallpapers.load(dir).getValue("snes")
        ChosenWallpapers.save(dir, "snes", "dois".byteInputStream())
        val second = ChosenWallpapers.load(dir).getValue("snes")
        assertEquals("dois", File(java.net.URI(second.uri)).readText())
        assertTrue(first.cacheKey != second.cacheKey || first.version != second.version)
    }

    @Test
    fun removeGoesBackToDefault() {
        val dir = tmp.root
        ChosenWallpapers.save(dir, "snes", "x".byteInputStream())
        ChosenWallpapers.remove(dir, "snes")
        assertEquals(emptyMap<String, ArtRef>(), ChosenWallpapers.load(dir))
    }

    @Test
    fun leftoverTempFilesAreIgnoredAndMissingFolderIsEmpty() {
        assertEquals(emptyMap<String, ArtRef>(), ChosenWallpapers.load(File(tmp.root, "nao-existe")))
        File(tmp.root, "dl-123.tmp").writeText("lixo")
        assertEquals(emptyMap<String, ArtRef>(), ChosenWallpapers.load(tmp.root))
    }

    @Test
    fun savingCleansTempFilesLeftByAnInterruptedCopy() {
        val leftover = File(tmp.root, "dl-velho.tmp").apply { writeText("pela metade") }
        ChosenWallpapers.save(tmp.root, "snes", "x".byteInputStream())
        assertTrue(!leftover.exists())
    }

    @Test
    fun namesThatCouldEscapeTheFolderAreRefused() {
        val result = runCatching { ChosenWallpapers.save(tmp.root, "../fora", "x".byteInputStream()) }
        assertTrue(result.isFailure)
    }
}
