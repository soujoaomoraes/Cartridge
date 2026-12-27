// Cartridge (spec 0010): o YabaSanshiro não lê .m3u. GPLv3, como o resto do fork.
package com.swordfish.lemuroid.lib.game.fileprocessor

import com.swordfish.lemuroid.lib.game.GameLoaderError
import com.swordfish.lemuroid.lib.game.GameLoaderException
import com.swordfish.lemuroid.lib.library.db.entity.DataFile
import com.swordfish.lemuroid.lib.library.db.entity.Game

/** Troca a lista .m3u pelo primeiro disco (em ordem de nome); o jogo abre no disco 1, sem troca de disco. */
object YabaSanshiroGameFileProcessor : GameFileProcessor {
    private val discExtensions = listOf(".cue", ".chd", ".iso")

    override fun process(
        game: Game,
        dataFiles: List<DataFile>,
    ): Pair<Game, List<DataFile>> {
        if (!game.fileName.endsWith(".m3u", ignoreCase = true)) return game to dataFiles

        val firstDisc =
            dataFiles
                .filter { file -> discExtensions.any { file.fileName.endsWith(it, ignoreCase = true) } }
                .minByOrNull { it.fileName.lowercase() }
                ?: throw GameLoaderException(GameLoaderError.LoadGame)

        return game.copy(fileName = firstDisc.fileName, fileUri = firstDisc.fileUri) to (dataFiles - firstDisc)
    }
}
