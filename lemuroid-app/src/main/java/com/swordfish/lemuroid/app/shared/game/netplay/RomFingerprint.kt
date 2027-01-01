// Cartridge (GPLv3): cabo link com jogos diferentes (spec 0017, passo 4).
package com.swordfish.lemuroid.app.shared.game.netplay

import java.util.zip.CRC32

/**
 * A identidade de uma ROM de GBA, igual em qualquer celular: o CRC32 do arquivo inteiro (o que faz
 * duas traduções do mesmo jogo serem ROMs diferentes), o código e o título do cabeçalho (para achar
 * candidatas lendo só o começo do arquivo e para o aviso ao jogador). Em texto: `crc:código:título`.
 */
object RomFingerprint {
    /** Bytes do começo da ROM que têm o título (0xA0, 12 letras) e o código (0xAC, 4 letras). */
    const val HEADER_SIZE = 0xB0

    private const val TITLE_AT = 0xA0
    private const val TITLE_SIZE = 12
    private const val CODE_AT = 0xAC
    private const val CODE_SIZE = 4

    data class Id(val crc: String, val code: String, val title: String) {
        val text: String get() = "$crc:$code:$title"
    }

    /** A identidade da ROM inteira, ou nulo se for pequena demais para ser de GBA. */
    fun of(rom: ByteArray): Id? {
        val (code, title) = header(rom) ?: return null
        val crc = CRC32().apply { update(rom) }.value
        return Id("%08x".format(crc), code, title)
    }

    /** Código e título do cabeçalho, lidos do começo da ROM ([HEADER_SIZE] bytes bastam). */
    fun header(start: ByteArray): Pair<String, String>? {
        if (start.size < HEADER_SIZE) return null
        return clean(start, CODE_AT, CODE_SIZE) to clean(start, TITLE_AT, TITLE_SIZE)
    }

    fun sameHeader(
        a: Id,
        b: Id,
    ): Boolean = a.code == b.code && a.title == b.title

    fun parse(text: String): Id? {
        val parts = text.split(':')
        if (parts.size != 3 || parts[0].length != 8) return null
        return Id(parts[0], parts[1], parts[2])
    }

    // Só letras visíveis; ":" e "|" separam os campos e as listas ([CaboMatchInfo]).
    private fun clean(
        data: ByteArray,
        at: Int,
        size: Int,
    ): String =
        (at until at + size)
            .map { data[it].toInt() and 0xFF }
            .takeWhile { it != 0 }
            .map { if (it in 0x20..0x7E && it != ':'.code && it != '|'.code) it.toChar() else ' ' }
            .joinToString("")
            .trim()
}

/**
 * O que o dono responde a quem pergunta antes de entrar no cabo (o texto do motor, `setMatchInfo`):
 * a ROM do jogo dele ([base]), as ROMs que ele já preparou para os GBAs ([ready], a dele inclusive) e
 * as que ele procurou e não tem ([missing]).
 */
data class CaboMatchInfo(
    val base: String,
    val ready: Set<String> = emptySet(),
    val missing: Set<String> = emptySet(),
) {
    enum class Answer { READY, MISSING, PENDING }

    fun text(): String = "base=$base\nready=${ready.joinToString("|")}\nmissing=${missing.joinToString("|")}"

    fun answerFor(romId: String): Answer =
        when (romId) {
            in ready -> Answer.READY
            in missing -> Answer.MISSING
            else -> Answer.PENDING
        }

    /** O dono procurou [romId] na biblioteca; a primeira resposta vale. */
    fun withAnswer(
        romId: String,
        found: Boolean,
    ): CaboMatchInfo {
        if (answerFor(romId) != Answer.PENDING) return this
        return if (found) copy(ready = ready + romId) else copy(missing = missing + romId)
    }

    companion object {
        fun parse(text: String): CaboMatchInfo? {
            val fields =
                text.lines().mapNotNull { line ->
                    val equals = line.indexOf('=')
                    if (equals < 0) null else line.substring(0, equals) to line.substring(equals + 1)
                }.toMap()
            val base = fields["base"]?.takeIf { it.isNotEmpty() } ?: return null
            fun list(name: String) = fields[name].orEmpty().split('|').filter { it.isNotEmpty() }.toSet()
            return CaboMatchInfo(base, list("ready"), list("missing"))
        }
    }
}
