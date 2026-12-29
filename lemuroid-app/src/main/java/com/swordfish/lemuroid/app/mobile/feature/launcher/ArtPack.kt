package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.library.MetaSystemID
import java.io.InputStream
import java.io.OutputStream

/** Estilo das artes estilizadas dos consoles; [folder] é a pasta no repositório do Art Book Next. */
enum class ArtStyle(
    val key: String,
    val folder: String?,
) {
    NONE("none", null),
    PIXEL("pixel", "artwork"),
    OUTLINE("outline", "artwork-outline"),
    NOIR("noir", "artwork-noir"),
    ;

    companion object {
        fun parse(key: String?): ArtStyle = entries.firstOrNull { it.key == key } ?: NONE
    }
}

/**
 * Uma arte pronta para mostrar: [uri] (arquivo baixado ou da pasta `_arte`) e [version]
 * (data de modificação), para a imagem trocada com o mesmo nome não ficar presa no cache.
 * [portraitUri] é a versão para a tela em pé, quando existe (a arte dos Favoritos, spec 0011).
 */
data class ArtRef(
    val uri: String,
    val version: Long,
    val portraitUri: String? = null,
) {
    val cacheKey: String get() = "$uri#$version"

    /** A versão para a tela em pé ou deitada (a mesma arte, se não houver versão em pé). */
    fun forScreen(portrait: Boolean): ArtRef =
        if (portrait && portraitUri != null) ArtRef(portraitUri, version) else this
}

/**
 * Artes dos consoles do tema Art Book Next (Anthony Caccese e colaboradores, CC BY-NC-SA 2.0).
 * Não ficam no repositório nem no APK: o app baixa do GitHub do autor quando o usuário escolhe um estilo.
 * Spec: docs/specs/0003-artes-art-book-next.md.
 */
object ArtPack {
    const val BASE_URL = "https://raw.githubusercontent.com/anthonycaccese/art-book-next-es-de/main/_inc/systems/"
    const val FAVORITES = "auto-favorites"
    const val CUSTOM_FOLDER = "_arte"

    /** Maior arquivo aceito: as artes têm de 20 KB a 900 KB. */
    const val MAX_BYTES: Long = 8L * 1024 * 1024

    private const val BUFFER_SIZE = 16 * 1024

    /** Assinatura (primeiros bytes) de um PNG. */
    val PNG = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)

    /** Assinatura de um JPEG (os wallpapers do tema PS5). */
    val JPEG = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())

    private const val HEADER_SIZE = 8

    private val extensions = setOf("png", "jpg", "jpeg", "webp")

    /** Arquivos que faltam em algum estilo; nesse caso baixa a versão Pixel. */
    private val missing = mapOf(ArtStyle.NOIR to setOf("dos"))

    private val names: Map<MetaSystemID, String> =
        mapOf(
            MetaSystemID.NES to "nes",
            MetaSystemID.SNES to "snes",
            MetaSystemID.GENESIS to "genesis",
            MetaSystemID.GB to "gb",
            MetaSystemID.GBC to "gbc",
            MetaSystemID.GBA to "gba",
            MetaSystemID.N64 to "n64",
            MetaSystemID.GCN to "gc",
            MetaSystemID.SMS to "mastersystem",
            MetaSystemID.PSP to "psp",
            MetaSystemID.NDS to "nds",
            MetaSystemID.GG to "gamegear",
            MetaSystemID.ATARI2600 to "atari2600",
            MetaSystemID.PSX to "psx",
            MetaSystemID.PS2 to "ps2",
            MetaSystemID.ARCADE to "arcade",
            MetaSystemID.ATARI7800 to "atari7800",
            MetaSystemID.LYNX to "atarilynx",
            MetaSystemID.PC_ENGINE to "pcengine",
            MetaSystemID.NGP to "ngpc",
            MetaSystemID.WS to "wonderswancolor",
            MetaSystemID.DOS to "dos",
            MetaSystemID.NINTENDO_3DS to "n3ds",
            MetaSystemID.TIC80 to "tic80",
            MetaSystemID.PICO8 to "pico8",
            MetaSystemID.SATURN to "saturn",
            MetaSystemID.WII to "wii",
            MetaSystemID.DC to "dreamcast",
            MetaSystemID.J2ME to "j2me",
        )

    /** Nome do arquivo (sem extensão) da arte de um bloco do launcher. */
    fun name(block: LauncherBlock): String? =
        when (block) {
            is LauncherBlock.Favorites -> FAVORITES
            is LauncherBlock.System -> names[block.meta]
        }

    /** Nomes de todos os consoles conhecidos, mais o de Favoritos. */
    fun allNames(): List<String> = names.values + FAVORITES

    /** Pares (nome, URL) a baixar para um estilo. */
    fun downloads(style: ArtStyle): List<Pair<String, String>> {
        val folder = style.folder ?: return emptyList()
        return allNames().map { name ->
            val from = if (name in missing[style].orEmpty()) ArtStyle.PIXEL.folder else folder
            name to "$BASE_URL$from/$name.png"
        }
    }

    /** Arte de cada nome: a da pasta própria tem prioridade sobre a baixada. */
    fun <T> merge(
        downloaded: Map<String, T>,
        custom: Map<String, T>,
    ): Map<String, T> = downloaded + custom

    /** Nome de um arquivo da pasta própria (ex.: "SNES.png" → "snes"), ou nulo se não for imagem. */
    fun nameOfFile(fileName: String): String? {
        val dot = fileName.lastIndexOf('.')
        if (dot <= 0) return null
        if (fileName.substring(dot + 1).lowercase() !in extensions) return null
        return fileName.substring(0, dot).lowercase()
    }

    /** Nome do trabalho no WorkManager para um estilo (um por estilo, para não baixar o mesmo duas vezes). */
    fun workName(style: ArtStyle): String = "ArtPackWork-${style.key}"

    /** Trabalhos dos outros estilos, que devem ser cancelados quando o estilo muda. */
    fun otherWorkNames(style: ArtStyle): List<String> =
        ArtStyle.entries.filter { it != ArtStyle.NONE && it != style }.map(::workName)

    /**
     * Copia uma imagem baixada, recusando o que não começar por uma das [signatures] (PNG, por padrão),
     * passar de [maxBytes] ou for cancelado no meio ([isStopped]). Devolve se a cópia está completa e válida.
     */
    fun copyImage(
        input: InputStream,
        output: OutputStream,
        maxBytes: Long = MAX_BYTES,
        signatures: List<ByteArray> = listOf(PNG),
        isStopped: () -> Boolean,
    ): Boolean {
        val header = ByteArray(HEADER_SIZE)
        var filled = 0
        while (filled < header.size) {
            if (isStopped()) return false
            val read = input.read(header, filled, header.size - filled)
            if (read < 0) return false
            filled += read
        }
        if (signatures.none { sig -> header.copyOf(sig.size).contentEquals(sig) }) return false
        output.write(header)
        if (header.size > maxBytes) return false

        val buffer = ByteArray(BUFFER_SIZE)
        var total = header.size.toLong()
        while (true) {
            if (isStopped()) return false
            val read = input.read(buffer)
            if (read < 0) return true
            total += read
            if (total > maxBytes) return false
            output.write(buffer, 0, read)
        }
    }
}
