package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.library.db.entity.Game
import java.text.Normalizer

/** Um jogo achado pela pesquisa: em qual console ele está e em que posição. */
data class SearchHit(
    val blockKey: String,
    val gameIndex: Int,
    val game: Game,
    val systemTitle: String,
)

/**
 * Pesquisa dentro do tema (spec 0011, decisão 3). Procura nos jogos que o launcher já tem na memória,
 * então responde a cada letra, sem ir ao banco.
 */
object LauncherSearch {
    const val LIMIT = 40

    private val marks = Regex("\\p{Mn}+")

    /** Jogos cujo nome contém [query], sem diferença de maiúsculas nem acentos; os que começam com ela vêm antes. */
    fun results(
        blocks: List<LauncherBlock>,
        query: String,
    ): List<SearchHit> {
        val wanted = normalize(query)
        if (wanted.isEmpty()) return emptyList()
        // Só os consoles: o bloco ★ Favoritos repetiria os mesmos jogos.
        val hits =
            blocks.filterIsInstance<LauncherBlock.System>().flatMap { block ->
                block.games.mapIndexedNotNull { index, game ->
                    val name = normalize(game.title)
                    if (wanted in name) Triple(name.startsWith(wanted), name, SearchHit(block.key, index, game, block.title)) else null
                }
            }
        return hits
            .sortedWith(compareByDescending<Triple<Boolean, String, SearchHit>> { it.first }.thenBy { it.second })
            .take(LIMIT)
            .map { it.third }
    }

    internal fun normalize(text: String): String =
        Normalizer.normalize(text.trim().lowercase(), Normalizer.Form.NFD).replace(marks, "")
}

/** Abre o console do jogo achado, com ele selecionado. Se o console sumiu da biblioteca, nada muda. */
fun LauncherState.jumpTo(hit: SearchHit): LauncherState {
    val index = blocks.indexOfFirst { it.key == hit.blockKey }
    if (index < 0) return this
    val games = blocks[index].games
    val gameIndex = games.indexOfFirst { it.id == hit.game.id }.takeIf { it >= 0 } ?: hit.gameIndex.coerceIn(0, games.lastIndex.coerceAtLeast(0))
    return copy(selected = index, openBlockKey = hit.blockKey, selectedGame = gameIndex)
}
