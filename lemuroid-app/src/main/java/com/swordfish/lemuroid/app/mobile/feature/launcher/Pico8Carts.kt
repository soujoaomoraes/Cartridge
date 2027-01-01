package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.library.db.entity.Game

/**
 * Cartridge: jogo de PICO-8 com vários cartuchos numa pasta (Poom, Solitomb...) aparece uma vez só.
 * O principal é o cartucho com o nome da pasta ou, sem ele, o `<pasta>_0`; os outros `<pasta>_*`
 * somem da biblioteca, mas ficam na pasta (o jogo carrega eles com `load`). Sem principal, nada some.
 */
object Pico8Carts {
    data class Cart(val id: Int, val fileName: String, val folder: String?)

    fun visible(games: List<Game>): List<Game> {
        val carts = games.filter { it.systemId == SystemID.PICO8.dbname }
        if (carts.size < 2) return games
        val cartList = carts.map { Cart(it.id, it.fileName, GameFolderArt.folderKey(it.fileUri)) }
        val hidden = hidden(cartList)
        if (hidden.isEmpty()) return games
        // O nome vindo do banco de jogos às vezes é o de outro cartucho da pasta: o principal leva o nome da pasta.
        val titles = mainTitles(cartList)
        return games
            .filterNot { it.id in hidden }
            .map { game -> titles[game.id]?.let { game.copy(title = it) } ?: game }
    }

    /** Nome da pasta para o cartucho principal de cada pasta com vários cartuchos. */
    fun mainTitles(carts: List<Cart>): Map<Int, String> =
        carts
            .filter { it.folder != null }
            .groupBy { it.folder!! }
            .values
            .filter { it.size > 1 }
            .mapNotNull { group -> mainOf(group)?.let { it.id to displayName(it.folder!!) } }
            .toMap()

    fun hidden(carts: List<Cart>): Set<Int> =
        carts
            .filter { it.folder != null }
            .groupBy { it.folder!! }
            .values
            .filter { it.size > 1 }
            .flatMap(::hiddenInFolder)
            .toSet()

    private fun hiddenInFolder(carts: List<Cart>): List<Int> {
        val folder = folderName(carts.first().folder!!)
        val main = mainOf(carts) ?: return emptyList()
        return carts.filter { it !== main && baseName(it.fileName).startsWith("${folder}_") }.map { it.id }
    }

    private fun mainOf(carts: List<Cart>): Cart? {
        val folder = folderName(carts.first().folder!!)
        return carts.firstOrNull { baseName(it.fileName) == folder }
            ?: carts.firstOrNull { baseName(it.fileName) == "${folder}_0" }
    }

    private fun displayName(folder: String): String = folder.substringAfterLast('/').substringAfterLast(':')

    private fun folderName(folder: String): String = displayName(folder).lowercase()

    private fun baseName(fileName: String): String = fileName.lowercase().removeSuffix(".png").removeSuffix(".p8")
}
