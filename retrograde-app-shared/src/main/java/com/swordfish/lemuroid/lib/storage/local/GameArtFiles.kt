// Cartridge (GPLv3): a arte que fica junto do jogo, `capa` e `tela` (spec 0018).
package com.swordfish.lemuroid.lib.storage.local

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.Locale
import java.util.zip.ZipFile

object GameArtFiles {
    enum class Kind { COVER, SCREEN }

    private val COVER_NAMES = setOf("capa", "cover")
    private val SCREEN_NAMES = setOf("tela", "screen")
    private val EXTENSIONS = setOf("png", "jpg", "jpeg", "webp")

    /** Se o arquivo [path] (nome ou caminho dentro do zip) é a capa ou a imagem do jogo. */
    fun kindOf(path: String): Kind? {
        val name = path.substringAfterLast('/').lowercase(Locale.ROOT)
        val base = name.substringBeforeLast('.', "")
        val extension = name.substringAfterLast('.', "")
        if (extension !in EXTENSIONS) return null
        return when (base) {
            in COVER_NAMES -> Kind.COVER
            in SCREEN_NAMES -> Kind.SCREEN
            else -> null
        }
    }

    /**
     * O tamanho que sobra para o jogo num zip de [size] bytes com essas entradas: as imagens de arte não
     * contam (a ROM de um jogo pequeno deixaria de ser "90% do zip" e o jogo sumiria da lista).
     */
    fun sizeWithoutArt(
        size: Long,
        entries: List<Pair<String, Long>>,
    ): Long {
        val art = entries.filter { kindOf(it.first) != null }.sumOf { it.second.coerceAtLeast(0) }
        return (size - art).coerceAtLeast(1)
    }

    /**
     * Abre o zip lendo só o índice do fim do arquivo (rápido, sem descompactar tudo). Pelo Android, usa o
     * caminho `/proc/self/fd` do arquivo aberto (o mesmo que os núcleos usam).
     */
    fun <T> withZip(
        context: Context,
        uri: Uri,
        block: (ZipFile) -> T,
    ): T? {
        if (uri.scheme == "file") return uri.path?.let { path -> ZipFile(File(path)).use(block) }
        val descriptor = context.contentResolver.openFileDescriptor(uri, "r") ?: return null
        return descriptor.use { ZipFile(File("/proc/self/fd/${it.fd}")).use(block) }
    }
}
