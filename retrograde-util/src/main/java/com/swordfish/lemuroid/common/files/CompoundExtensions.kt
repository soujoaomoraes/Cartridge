package com.swordfish.lemuroid.common.files

/**
 * Cartridge (GPLv3, spec 0007): extensões com mais de um ponto que valem como uma só, como o cartucho
 * `.p8.png` do PICO-8. Assim um `.png` comum continua sendo só imagem e o nome do jogo fica sem o `.p8`.
 */
object CompoundExtensions {
    private val compound = listOf("p8.png")

    fun extension(fileName: String): String =
        compound.firstOrNull { fileName.lowercase().endsWith(".$it") } ?: FileUtils.extractExtension(fileName)

    fun discard(fileName: String): String =
        compound.firstOrNull { fileName.lowercase().endsWith(".$it") }
            ?.let { fileName.dropLast(it.length + 1) }
            ?: FileUtils.discardExtension(fileName)
}
