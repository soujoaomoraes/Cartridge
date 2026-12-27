package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.library.MetaSystemID
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlin.random.Random

/** Um bloco do carrossel: ★ Favoritos ou um console. */
sealed interface LauncherBlock {
    val key: String
    val games: List<Game>

    data class Favorites(
        override val games: List<Game>,
    ) : LauncherBlock {
        override val key: String get() = FAVORITES_KEY
    }

    data class System(
        val meta: MetaSystemID,
        val title: String,
        override val games: List<Game>,
    ) : LauncherBlock {
        override val key: String get() = meta.name
    }

    companion object {
        const val FAVORITES_KEY = "fav"
    }
}

private val gameOrder = compareBy<Game, String>(String.CASE_INSENSITIVE_ORDER) { it.title }.thenByDescending { it.id }

internal fun metaOf(game: Game): MetaSystemID? =
    SystemID.entries.firstOrNull { it.dbname == game.systemId }?.let(MetaSystemID::fromSystemID)

/** Favoritos primeiro (se houver), depois os consoles com jogos em ordem alfabética do nome exibido. */
fun buildBlocks(
    games: List<Game>,
    titleOf: (MetaSystemID) -> String,
): List<LauncherBlock> {
    val known = games.mapNotNull { game -> metaOf(game)?.let { it to game } }
    val favorites = known.map { it.second }.filter { it.isFavorite }.sortedWith(gameOrder)
    val systems =
        known
            .groupBy({ it.first }, { it.second })
            .map { (meta, list) -> LauncherBlock.System(meta, titleOf(meta), list.sortedWith(gameOrder)) }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    return if (favorites.isEmpty()) systems else listOf(LauncherBlock.Favorites(favorites)) + systems
}

/** Mantém a seleção no mesmo bloco (pela chave); se ele sumiu, limita o índice anterior. */
fun reselect(
    previousKey: String?,
    previousIndex: Int,
    blocks: List<LauncherBlock>,
): Int {
    if (blocks.isEmpty()) return 0
    val same = blocks.indexOfFirst { it.key == previousKey }
    return if (same >= 0) same else previousIndex.coerceIn(0, blocks.size - 1)
}

fun wrap(
    index: Int,
    size: Int,
): Int = if (size <= 0) 0 else ((index % size) + size) % size

/** Índices dos blocos a desenhar, na ordem da tela, sem repetir. */
fun visibleTiles(
    selected: Int,
    size: Int,
    before: Int = 1,
    after: Int = 4,
): List<Int> {
    if (size <= 0) return emptyList()
    if (size <= before + after + 1) return (0 until size).toList()
    return (selected - before..selected + after).map { wrap(it, size) }
}

/**
 * Pares (posição na fileira, índice) a desenhar. Com muitos itens, dá a volta como [visibleTiles]. Com poucos,
 * não repete: a fileira anda para a esquerda só o necessário para o escolhido ficar na posição [before]
 * (antes, com até 7 jogos, o 4º escolhido ficava fora da tela em pé; spec 0011, passo 6).
 */
fun tileSlots(
    selected: Int,
    size: Int,
    before: Int = 1,
    after: Int = 4,
): List<Pair<Int, Int>> {
    if (size <= 0) return emptyList()
    if (size > before + after + 1) return visibleTiles(selected, size, before, after).mapIndexed { slot, i -> slot to i }
    val shift = maxOf(0, selected - before)
    return (0 until size).map { (it - shift) to it }
}

/** Jogo em destaque na arte grande: alterna entre os que têm capa; sem capas, o primeiro. */
fun featuredGame(
    block: LauncherBlock,
    tick: Int,
): Game? {
    val withCover = block.games.filter { !it.coverFrontUrl.isNullOrBlank() }
    if (withCover.isEmpty()) return block.games.firstOrNull()
    return withCover[wrap(tick, withCover.size)]
}

fun surprise(
    games: List<Game>,
    random: Random,
): Game? = if (games.isEmpty()) null else games[random.nextInt(games.size)]
