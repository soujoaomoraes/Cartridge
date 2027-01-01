// Cartridge (GPLv3): a imagem do jogo escolhida na tela de edição (spec 0018).
package com.swordfish.lemuroid.app.mobile.feature.launcher

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * A imagem grande de cada jogo (a que fica em tela cheia com o jogo em foco), quando a pessoa escolhe
 * uma na tela de edição. Fica num arquivo do app (`tela_<id do jogo>.<uuid>.<ext>`, um por jogo), sem
 * mexer no banco do Lemuroid; sem ela, vale a do libretro ([LauncherArt.bigArt]).
 */
class GameScreenArt private constructor(
    private val appContext: Context,
) {
    private val mutableImages = MutableStateFlow<Map<Int, String>>(emptyMap())
    val images: StateFlow<Map<Int, String>> = mutableImages.asStateFlow()

    private var loaded = false
    private val lock = Mutex() // ler a pasta, gravar e apagar nunca se cruzam

    // Sem o armazenamento externo (raro), a pasta interna do app.
    private fun folder(): File = File(appContext.getExternalFilesDir(null) ?: appContext.filesDir, FOLDER).apply { mkdirs() }

    /** Lê a pasta uma vez por processo. */
    suspend fun load() = lock.withLock { loadLocked() }

    private suspend fun loadLocked() {
        if (loaded) return
        withContext(Dispatchers.IO) {
            val dir = folder()
            mutableImages.value = index(dir.list()?.toList().orEmpty(), dir.absolutePath)
            loaded = true
        }
    }

    /** Copia a imagem escolhida para a pasta do app e passa a usá-la no jogo [gameId]. */
    suspend fun import(
        gameId: Int,
        source: Uri,
    ) = lock.withLock {
        loadLocked()
        withContext(Dispatchers.IO) { importLocked(gameId, source) }
    }

    private fun importLocked(
        gameId: Int,
        source: Uri,
    ) {
        val extension =
            MimeTypeMap.getSingleton().getExtensionFromMimeType(appContext.contentResolver.getType(source)) ?: "png"
        val file = File(folder(), "$PREFIX$gameId.${System.currentTimeMillis()}-${UUID.randomUUID()}.$extension")
        try {
            appContext.contentResolver.openInputStream(source)?.use { input ->
                file.outputStream().use { input.copyTo(it) }
            } ?: error("Não consegui abrir a imagem")
        } catch (exception: Exception) {
            file.delete()
            throw exception
        }
        deleteFiles(gameId, keep = file.name)
        mutableImages.update { it + (gameId to Uri.fromFile(file).toString()) }
    }

    /** Volta à imagem original (a do libretro). */
    suspend fun reset(gameId: Int) =
        lock.withLock {
            loadLocked()
            withContext(Dispatchers.IO) { deleteFiles(gameId, keep = null) }
            mutableImages.update { it - gameId }
        }

    private fun deleteFiles(
        gameId: Int,
        keep: String?,
    ) {
        folder().listFiles()?.filter { gameIdOf(it.name) == gameId && it.name != keep }?.forEach { it.delete() }
    }

    companion object {
        private const val FOLDER = "imagens-do-jogo"
        private const val PREFIX = "tela_"

        @Volatile
        private var instance: GameScreenArt? = null

        fun get(context: Context): GameScreenArt =
            instance ?: synchronized(this) {
                instance ?: GameScreenArt(context.applicationContext).also { instance = it }
            }

        /** Jogo de cada arquivo da pasta (nomes fora do padrão são ignorados); com duas, vale a mais nova. */
        fun index(
            names: List<String>,
            folder: String,
        ): Map<Int, String> =
            names.sorted().mapNotNull { name ->
                gameIdOf(name)?.let { it to "file://$folder/$name" }
            }.toMap()

        private fun gameIdOf(name: String): Int? {
            if (!name.startsWith(PREFIX)) return null
            val parts = name.removePrefix(PREFIX).split('.')
            if (parts.size < 3) return null
            return parts[0].toIntOrNull()
        }
    }
}

/** As imagens escolhidas, por id do jogo, para os temas do launcher. */
val LocalGameScreenArt = compositionLocalOf<Map<Int, String>> { emptyMap() }

/** A imagem grande do jogo: a escolhida na edição › a `-tela` da pasta `_arte/jogos` › a tela de título do libretro › a capa. */
@Composable
fun gameBigArt(game: Game?): List<String> =
    LauncherArt.bigArt(game?.coverFrontUrl, game?.let { LocalGameScreenArt.current[it.id] }, gameFolderArt(game))
