package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.library.db.entity.Game

/**
 * Lembra o favorito pedido até a lista do banco mostrar a mudança.
 * Sem isso, apertar X duas vezes antes de a lista atualizar marcaria o jogo duas vezes.
 */
class FavoriteToggles {
    private val pending = mutableMapOf<Int, Boolean>()

    /** Novo valor de favorito para o jogo, considerando o que ainda não chegou do banco. */
    fun next(game: Game): Boolean {
        val target = !(pending[game.id] ?: game.isFavorite)
        pending[game.id] = target
        return target
    }

    /** Esquece o pedido de um jogo quando o banco já mostra o valor pedido (ou o jogo sumiu). */
    fun sync(games: List<Game>) {
        val byId = games.associateBy { it.id }
        pending.entries.removeAll { (id, target) -> byId[id]?.isFavorite?.let { it == target } ?: true }
    }
}
