package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.library.MetaSystemID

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
 * Artes dos consoles do tema Art Book Next (Anthony Caccese e colaboradores, CC BY-NC-SA 2.0).
 * Não ficam no repositório nem no APK: o app baixa do GitHub do autor quando o usuário escolhe um estilo.
 * Spec: docs/specs/0003-artes-art-book-next.md.
 */
object ArtPack {
    const val BASE_URL = "https://raw.githubusercontent.com/anthonycaccese/art-book-next-es-de/main/_inc/systems/"
    const val FAVORITES = "auto-favorites"
    const val CUSTOM_FOLDER = "_arte"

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
        )

    /** Nome do arquivo (sem extensão) da arte de um bloco do launcher. */
    fun name(block: LauncherBlock): String? =
        when (block) {
            is LauncherBlock.Favorites -> FAVORITES
            is LauncherBlock.System -> names[block.meta]
        }

    /** Pares (nome, URL) a baixar para um estilo. */
    fun downloads(style: ArtStyle): List<Pair<String, String>> {
        val folder = style.folder ?: return emptyList()
        return (names.values + FAVORITES).map { name ->
            val from = if (name in missing[style].orEmpty()) ArtStyle.PIXEL.folder else folder
            name to "$BASE_URL$from/$name.png"
        }
    }

    /** Arte de cada nome: a da pasta própria tem prioridade sobre a baixada. */
    fun merge(
        downloaded: Map<String, String>,
        custom: Map<String, String>,
    ): Map<String, String> = downloaded + custom

    /** Nome de um arquivo da pasta própria (ex.: "SNES.png" → "snes"), ou nulo se não for imagem. */
    fun nameOfFile(fileName: String): String? {
        val dot = fileName.lastIndexOf('.')
        if (dot <= 0) return null
        if (fileName.substring(dot + 1).lowercase() !in extensions) return null
        return fileName.substring(0, dot).lowercase()
    }
}
