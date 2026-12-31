package com.swordfish.lemuroid.lib.storage.local

import android.content.Context
import com.swordfish.lemuroid.lib.library.db.entity.DataFile
import com.swordfish.lemuroid.lib.library.db.entity.Game
import java.io.File

object GameCacheUtils {
    fun getDataFileForGame(
        folderName: String,
        context: Context,
        game: Game,
        dataFile: DataFile,
    ): File {
        val gamesCacheDir = getCacheDirForGame(folderName, game, context)
        return File(gamesCacheDir, dataFile.fileName)
    }

    fun getCacheFileForGame(
        folderName: String,
        context: Context,
        game: Game,
    ): File {
        val gamesCacheDir = getCacheDirForGame(folderName, game, context)
        return File(gamesCacheDir, game.fileName)
    }

    private fun getCacheDirForGame(
        folderName: String,
        game: Game,
        context: Context,
    ): File {
        val gamesCachePath = cachePath(folderName, game)
        val gamesCacheDir = File(context.cacheDir, gamesCachePath)
        gamesCacheDir.mkdirs()
        return gamesCacheDir
    }

    // Cartridge (spec 0013): no Dreamcast cada jogo tem a própria pasta. Muitos .gdi se chamam disc.gdi,
    // com faixas track01.bin...; numa pasta só, o segundo jogo abriria os arquivos do primeiro.
    // No PICO-8 os cartuchos irmãos e os .lua vão junto (Pico8Multicart); dois jogos com main.lua não podem se misturar.
    private val systemsWithCachePerGame = setOf("dc", "pico8")

    fun cachePath(
        folderName: String,
        game: Game,
    ): String =
        if (game.systemId in systemsWithCachePerGame) {
            buildPath(folderName, game.systemId, game.id.toString())
        } else {
            buildPath(folderName, game.systemId)
        }

    private fun buildPath(vararg chunks: String): String = chunks.joinToString(separator = File.separator)
}
