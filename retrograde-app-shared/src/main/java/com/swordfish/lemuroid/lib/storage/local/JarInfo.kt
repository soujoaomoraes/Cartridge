package com.swordfish.lemuroid.lib.storage.local

import android.content.Context
import android.net.Uri
import com.swordfish.lemuroid.lib.storage.StorageFile
import timber.log.Timber
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Cartridge (spec 0014): nome e ícone dos Jogos Java, lidos do `META-INF/MANIFEST.MF` do `.jar`
 * durante a procura de jogos. O ícone vai para `files/cartridge-java-icones/` e vira a capa do jogo.
 */
object JarInfo {
    private const val MANIFEST = "META-INF/MANIFEST.MF"
    private const val MAX_MANIFEST_BYTES = 64 * 1024
    private const val MAX_ICON_BYTES = 512 * 1024
    private const val MAX_NAME_LENGTH = 80
    private const val ICONS_DIR = "cartridge-java-icones"

    data class Manifest(val name: String?, val iconPath: String?)

    /** Lê os atributos do manifesto (linhas que começam com espaço continuam a anterior). */
    fun parseManifest(text: String): Manifest {
        val attributes = mutableMapOf<String, String>()
        var lastKey: String? = null
        text.replace("\r\n", "\n").replace('\r', '\n').split('\n').forEach { line ->
            val key = lastKey
            if (line.startsWith(" ") && key != null) {
                attributes[key] = attributes[key] + line.substring(1)
                return@forEach
            }
            val colon = line.indexOf(':')
            lastKey =
                if (colon > 0) {
                    line.substring(0, colon).trim().lowercase().also {
                        attributes.putIfAbsent(it, line.substring(colon + 1).trimStart())
                    }
                } else {
                    null
                }
        }
        attributes.replaceAll { _, value -> value.trim() }
        // MIDlet-1: <nome>, <ícone>, <classe>
        val midlet1 = attributes["midlet-1"]?.split(',')?.map { it.trim() }
        val name =
            attributes["midlet-name"]?.takeIf { it.isNotBlank() }
                ?: midlet1?.getOrNull(0)?.takeIf { it.isNotBlank() }
        val icon =
            attributes["midlet-icon"]?.takeIf { it.isNotBlank() }
                ?: midlet1?.getOrNull(1)?.takeIf { it.isNotBlank() }
        return Manifest(name?.take(MAX_NAME_LENGTH), icon?.trimStart('/'))
    }

    /** Lê o manifesto e copia o ícone para [iconFile]. Devolve null se o arquivo não tem manifesto. */
    fun read(
        open: () -> InputStream?,
        iconFile: File,
    ): Manifest? {
        val manifest =
            open()?.use { input ->
                ZipInputStream(input).use { zip ->
                    findEntry(zip) { it.equals(MANIFEST, ignoreCase = true) } ?: return null
                    parseManifest(String(readAtMost(zip, MAX_MANIFEST_BYTES), Charsets.UTF_8))
                }
            } ?: return null

        val iconPath = manifest.iconPath ?: return manifest
        val copied =
            open()?.use { input ->
                ZipInputStream(input).use { zip ->
                    findEntry(zip) { it.trimStart('/') == iconPath } ?: return@use false
                    val bytes = readAtMost(zip, MAX_ICON_BYTES + 1)
                    if (bytes.isEmpty() || bytes.size > MAX_ICON_BYTES) return@use false
                    iconFile.parentFile?.mkdirs()
                    val tmp = File(iconFile.path + ".tmp")
                    tmp.writeBytes(bytes)
                    tmp.renameTo(iconFile)
                }
            } ?: false
        return if (copied) manifest else manifest.copy(iconPath = null)
    }

    /** Preenche o nome e a capa de um `.jar` encontrado na procura. Erros só deixam o nome do arquivo. */
    fun fill(
        context: Context,
        file: StorageFile,
    ): StorageFile {
        if (!file.name.endsWith(".jar", ignoreCase = true)) return file
        val iconFile = File(File(context.filesDir, ICONS_DIR), iconName(file.uri.toString()))
        val manifest =
            runCatching { read({ context.contentResolver.openInputStream(file.uri) }, iconFile) }
                .onFailure { Timber.w(it, "Cartridge: não li o manifesto de ${file.name}") }
                .getOrNull() ?: return file
        return file.copy(
            title = manifest.name,
            coverUrl = if (manifest.iconPath != null) Uri.fromFile(iconFile).toString() else null,
        )
    }

    fun iconName(fileUri: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(fileUri.toByteArray(Charsets.UTF_8))
        return digest.take(10).joinToString("") { "%02x".format(it) } + ".png"
    }

    private fun findEntry(
        zip: ZipInputStream,
        matches: (String) -> Boolean,
    ): String? {
        while (true) {
            val entry = zip.nextEntry ?: return null
            if (!entry.isDirectory && matches(entry.name)) return entry.name
        }
    }

    private fun readAtMost(
        input: InputStream,
        limit: Int,
    ): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (out.size() < limit) {
            val read = input.read(buffer, 0, minOf(buffer.size, limit - out.size()))
            if (read < 0) break
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }
}
