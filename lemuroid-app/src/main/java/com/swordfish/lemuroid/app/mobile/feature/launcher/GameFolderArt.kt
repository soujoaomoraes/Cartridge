// Cartridge (GPLv3): a pasta `_arte/jogos` com a capa e a imagem de cada jogo (spec 0018).
package com.swordfish.lemuroid.app.mobile.feature.launcher

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import coil.imageLoader
import com.swordfish.lemuroid.lib.R
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber

/**
 * A pasta `_arte/jogos` dentro da pasta de jogos: `<nome do arquivo do jogo>.png` é a capa e
 * `<nome>-tela.png` é a imagem do jogo (também jpg, jpeg e webp; maiúsculas não importam). O que se
 * escolhe na tela de edição é gravado aqui quando o app tem permissão de escrita na pasta.
 */
class GameFolderArt private constructor(
    private val appContext: Context,
) {
    /** Capa e imagem do jogo de um jogo, como endereços (content:) prontos para mostrar. */
    data class Art(
        val cover: String? = null,
        val screen: String? = null,
    )

    /** Um arquivo da pasta: nome, endereço e data de modificação. */
    data class FolderFile(
        val name: String,
        val uri: String,
        val modified: Long,
    )

    private val mutableArt = MutableStateFlow<Map<String, Art>>(emptyMap())

    /** As artes da pasta, pela chave do jogo ([keyOf]). */
    val art: StateFlow<Map<String, Art>> = mutableArt.asStateFlow()

    private val lock = Mutex()

    private fun tree(): Uri? {
        val key = appContext.getString(R.string.pref_key_extenral_folder)
        return SharedPreferencesHelper.getLegacySharedPreferences(appContext).getString(key, null)?.let(Uri::parse)
    }

    /** Se o app pode gravar na pasta de jogos (quem a escolheu numa versão antiga só deu leitura). */
    fun canWrite(): Boolean {
        val tree = tree() ?: return false
        return appContext.contentResolver.persistedUriPermissions.any { it.uri == tree && it.isWritePermission }
    }

    /** Lê a pasta de novo (ao abrir o launcher e depois de gravar). */
    suspend fun load() = lock.withLock { withContext(Dispatchers.IO) { loadLocked() } }

    private fun loadLocked() {
        mutableArt.value =
            runCatching { index(files()) }
                .onFailure { Timber.w(it, "Pasta _arte/jogos indisponível") }
                .getOrDefault(emptyMap())
    }

    private fun files(): List<FolderFile> {
        val tree = tree() ?: return emptyList()
        val folder = gamesFolderId(tree, create = false) ?: return emptyList()
        return ArtPackFiles.children(appContext.contentResolver, tree, folder)
            .filter { it.mime != Document.MIME_TYPE_DIR }
            .map { FolderFile(it.name, versioned(DocumentsContract.buildDocumentUriUsingTree(tree, it.id).toString(), it.modified), it.modified) }
    }

    /** O id da pasta `_arte/jogos`, criando `_arte` e `jogos` se [create] e elas faltarem. */
    private fun gamesFolderId(
        tree: Uri,
        create: Boolean,
    ): String? {
        val art = childFolder(tree, DocumentsContract.getTreeDocumentId(tree), ArtPack.CUSTOM_FOLDER, create) ?: return null
        return childFolder(tree, art, GAMES_FOLDER, create)
    }

    private fun childFolder(
        tree: Uri,
        parentId: String,
        name: String,
        create: Boolean,
    ): String? {
        val resolver = appContext.contentResolver
        ArtPackFiles.children(resolver, tree, parentId)
            .firstOrNull { it.mime == Document.MIME_TYPE_DIR && it.name.equals(name, ignoreCase = true) }
            ?.let { return it.id }
        if (!create) return null
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, parentId)
        val created = DocumentsContract.createDocument(resolver, parent, Document.MIME_TYPE_DIR, name) ?: return null
        return DocumentsContract.getDocumentId(created)
    }

    /** A extensão com que a imagem [source] seria gravada, ou nulo se a pasta não a lê (GIF, HEIC...). */
    fun extensionFor(source: Uri): String? = extensionOf(appContext.contentResolver.getType(source))

    /**
     * Grava a imagem escolhida ([source]) como capa (ou imagem do jogo, se [screen]) do jogo [game] na
     * pasta. Grava primeiro num arquivo à parte; só com ele completo apaga a versão antiga (qualquer
     * extensão) e dá o nome final. Lança erro se não der, e aí a versão antiga fica.
     */
    suspend fun write(
        game: Game,
        screen: Boolean,
        source: Uri,
    ) = lock.withLock {
        withContext(Dispatchers.IO) {
            val extension = extensionFor(source) ?: error("Formato de imagem que a pasta não lê")
            val tree = tree() ?: error("Sem pasta de jogos")
            val folder = gamesFolderId(tree, create = true) ?: error("Não consegui criar a pasta _arte/jogos")
            val resolver = appContext.contentResolver
            val parent = DocumentsContract.buildDocumentUriUsingTree(tree, folder)
            val finalName = fileName(game.fileName, screen, extension)
            // Tipo genérico: o provedor não acrescenta extensão, e o nome ".parcial" não é lido como imagem.
            val partial =
                DocumentsContract.createDocument(resolver, parent, PARTIAL_MIME, finalName + PARTIAL_SUFFIX)
                    ?: error("Não consegui criar o arquivo")
            try {
                resolver.openInputStream(source)?.use { input ->
                    resolver.openOutputStream(partial, "wt")?.use { input.copyTo(it) } ?: error("Não consegui gravar")
                } ?: error("Não consegui abrir a imagem")
            } catch (exception: Exception) {
                runCatching { DocumentsContract.deleteDocument(resolver, partial) }
                throw exception
            }
            val old = deleteLocked(tree, folder, game, screen)
            val renamed = DocumentsContract.renameDocument(resolver, partial, finalName) ?: partial
            forget(old + renamed.toString())
            loadLocked()
        }
    }

    /** Apaga da pasta a capa (ou a imagem do jogo, se [screen]) do jogo [game]: "Voltar ao original". */
    suspend fun delete(
        game: Game,
        screen: Boolean,
    ) = lock.withLock {
        withContext(Dispatchers.IO) {
            val tree = tree() ?: return@withContext
            val folder = gamesFolderId(tree, create = false) ?: return@withContext
            forget(deleteLocked(tree, folder, game, screen))
            loadLocked()
        }
    }

    private fun deleteLocked(
        tree: Uri,
        folder: String,
        game: Game,
        screen: Boolean,
    ): List<String> {
        val resolver = appContext.contentResolver
        val key = keyOf(game.fileName)
        return ArtPackFiles.children(resolver, tree, folder)
            .filter { child -> child.mime != Document.MIME_TYPE_DIR && parse(child.name) == (key to screen) }
            .map { child ->
                val uri = DocumentsContract.buildDocumentUriUsingTree(tree, child.id)
                DocumentsContract.deleteDocument(resolver, uri)
                uri.toString()
            }
    }

    // O carregador de imagens guarda a imagem pelo endereço, que não muda ao trocar o arquivo.
    private fun forget(uris: List<String>) {
        val cache = appContext.imageLoader.memoryCache ?: return
        cache.keys.filter { key -> uris.any { key.key.startsWith(it) } }.forEach { cache.remove(it) }
    }

    companion object {
        const val GAMES_FOLDER = "jogos"
        private const val SCREEN_SUFFIX = "-tela"
        private const val PARTIAL_SUFFIX = ".parcial"
        private const val PARTIAL_MIME = "application/octet-stream"
        private val extensions = setOf("png", "jpg", "jpeg", "webp")
        private val mimeExtensions = mapOf("image/png" to "png", "image/jpeg" to "jpg", "image/jpg" to "jpg", "image/webp" to "webp")

        /** A extensão de um tipo de imagem que a pasta lê, ou nulo. */
        fun extensionOf(mime: String?): String? = mimeExtensions[mime?.lowercase()]

        /**
         * O endereço com a data do arquivo: o mesmo arquivo trocado (pelo PC ou pelo app) tem o mesmo
         * endereço, e o carregador de imagens mostraria a antiga. O provedor ignora o que vem depois do `#`.
         */
        fun versioned(
            uri: String,
            modified: Long,
        ): String = "$uri#v$modified"

        @Volatile
        private var instance: GameFolderArt? = null

        fun get(context: Context): GameFolderArt =
            instance ?: synchronized(this) {
                instance ?: GameFolderArt(context.applicationContext).also { instance = it }
            }

        /** A chave de um jogo: o nome do arquivo sem a extensão, em minúsculas. */
        fun keyOf(gameFileName: String): String = gameFileName.substringBeforeLast('.').lowercase()

        /** O nome do arquivo que o app grava para o jogo. */
        fun fileName(
            gameFileName: String,
            screen: Boolean,
            extension: String,
        ): String = gameFileName.substringBeforeLast('.') + (if (screen) SCREEN_SUFFIX else "") + ".$extension"

        /** (chave do jogo, se é a imagem do jogo) de um arquivo da pasta, ou nulo se não for imagem. */
        fun parse(name: String): Pair<String, Boolean>? {
            val dot = name.lastIndexOf('.')
            if (dot <= 0 || name.substring(dot + 1).lowercase() !in extensions) return null
            val base = name.substring(0, dot).lowercase()
            if (base.endsWith(SCREEN_SUFFIX) && base.length > SCREEN_SUFFIX.length) {
                return base.removeSuffix(SCREEN_SUFFIX) to true
            }
            return base to false
        }

        /** As artes de cada jogo; com dois arquivos para a mesma imagem, vale o mais novo. */
        fun index(files: List<FolderFile>): Map<String, Art> {
            val result = mutableMapOf<String, Art>()
            for (file in files.sortedBy { it.modified }) {
                val (key, screen) = parse(file.name) ?: continue
                val art = result[key] ?: Art()
                result[key] = if (screen) art.copy(screen = file.uri) else art.copy(cover = file.uri)
            }
            return result
        }
    }
}

/** As artes da pasta `_arte/jogos`, pela chave do jogo, para os temas do launcher. */
val LocalGameFolderArt = compositionLocalOf<Map<String, GameFolderArt.Art>> { emptyMap() }

/** As artes da pasta para o jogo [game], se houver. */
@Composable
fun gameFolderArt(game: Game?): GameFolderArt.Art? = game?.let { LocalGameFolderArt.current[GameFolderArt.keyOf(it.fileName)] }

/** A capa do jogo: a escolhida no app › a da pasta `_arte/jogos` › a do libretro. */
@Composable
fun gameCover(game: Game?): String? = LauncherArt.coverUrl(game?.coverFrontUrl, gameFolderArt(game)?.cover)
