// Cartridge (spec 0013): faixas listadas num .gdi do Dreamcast. GPLv3, como o resto do fork.
package com.swordfish.lemuroid.lib.library

/**
 * Um .gdi tem o número de faixas na 1ª linha e depois uma faixa por linha:
 * `<número> <setor> <tipo> <tamanho do setor> <arquivo> <deslocamento>`, com o arquivo entre aspas se tiver espaço.
 */
object GdiTracks {
    private val TRACK = Regex("""^\s*\d+\s+\d+\s+\d+\s+\d+\s+(?:"([^"]+)"|(\S+))\s+-?\d+\s*$""")

    fun parse(lines: List<String>): List<String> =
        lines.drop(1).mapNotNull { line ->
            TRACK.find(line)?.let { match -> match.groupValues[1].ifEmpty { match.groupValues[2] } }
        }
}
