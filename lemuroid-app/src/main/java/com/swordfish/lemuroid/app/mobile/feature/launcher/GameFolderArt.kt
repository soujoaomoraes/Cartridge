// Cartridge (GPLv3): capa e imagem do jogo que ficam junto do jogo (spec 0018).
package com.swordfish.lemuroid.app.mobile.feature.launcher

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.documentfile.provider.DocumentFile
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.net.URLDecoder
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipInputStream

/**
 * A arte que a pessoa deixa junto do jogo: `capa` (ou `cover`) e `tela` (ou `screen`), em png, jpg ou webp.
 * - na pasta do arquivo do jogo, quando ela tem um jogo só (uma pasta de console com vários jogos não
 *   empresta a mesma capa para todos);
 * - dentro do zip do jogo (copiada uma vez para o cache do app).
 * O app só lê: nada é gravado na pasta de jogos nem no zip. Sem arte junto do jogo, vale a do libretro.
 */
class GameFolderArt private constructor(
    private val appContext: Context,
) {
    enum class Kind { COVER, SCREEN }

    data class Art(
        val cover: String? = null,
        val screen: String? = null,
    ) {
        val isEmpty: Boolean get() = cover == null && screen == null

        /** Campo a campo: o que falta aqui vem de [other]. */
        fun orElse(other: Art?): Art = Art(cover ?: other?.cover, screen ?: other?.screen)
    }

    data class FolderFile(
        val name: String,
        val uri: String,
        val modified: Long,
    )

    private val mutableArt = MutableStateFlow<Map<Int, Art>>(emptyMap())
    val art: StateFlow<Map<Int, Art>> = mutableArt.asStateFlow()

    private val lock = Mutex()

    /** Lê a arte de todos os [games]: primeiro as pastas (rápido), depois os zips (lidos uma vez e guardados). */
    suspend fun load(games: List<Game>) =
        lock.withLock {
            withContext(Dispatchers.IO) {
                val fromFolders = runCatching { readFolders(games) }.onFailure { Timber.e(it) }.getOrDefault(emptyMap())
                mutableArt.value = fromFolders.filterValues { !it.isEmpty }
                val withZips =
                    games.associate { game ->
                        val folder = fromFolders[game.id]
                        val needsZip = isZip(game.fileUri) && (folder?.cover == null || folder.screen == null)
                        game.id to (folder ?: Art()).orElse(if (needsZip) readZip(game) else null)
                    }
                mutableArt.value = withZips.filterValues { !it.isEmpty }
            }
        }

    private fun readFolders(games: List<Game>): Map<Int, Art> {
        val byId = games.associateBy { it.id }
        val byFolder = singleGameFolders(games.associate { it.id to it.fileUri }, ::folderKey)
        return byFolder.mapNotNull { (_, gameId) ->
            val game = byId.getValue(gameId)
            runCatching { index(listFolder(game.fileUri)) }
                .onFailure { Timber.w(it, "Não consegui ler a pasta de ${game.fileName}") }
                .getOrNull()
                ?.let { gameId to it }
        }.toMap()
    }

    // A pasta de um jogo, como chave: a do documento (pasta escolhida pelo Android) ou a do arquivo.
    private fun folderKey(fileUri: String): String? {
        val uri = Uri.parse(fileUri)
        return when (uri.scheme) {
            "file" -> uri.path?.let { File(it).parent }
            "content" -> runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()?.let(::parentDocumentId)
            else -> null
        }
    }

    private fun listFolder(fileUri: String): List<FolderFile> {
        val uri = Uri.parse(fileUri)
        if (uri.scheme == "file") {
            val folder = uri.path?.let { File(it).parentFile } ?: return emptyList()
            return folder.listFiles().orEmpty()
                .filter { it.isFile && kindOf(it.name) != null }
                .map { FolderFile(it.name, Uri.fromFile(it).toString(), it.lastModified()) }
        }
        val parentId = parentDocumentId(DocumentsContract.getDocumentId(uri)) ?: return emptyList()
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(uri, parentId)
        val columns =
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
            )
        val files = mutableListOf<FolderFile>()
        appContext.contentResolver.query(children, columns, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                if (cursor.getString(3) == DocumentsContract.Document.MIME_TYPE_DIR) continue
                val name = cursor.getString(1) ?: continue
                if (kindOf(name) == null) continue
                val child = DocumentsContract.buildDocumentUriUsingTree(uri, cursor.getString(0))
                files += FolderFile(name, child.toString(), cursor.getLong(2))
            }
        }
        return files
    }

    // A arte de dentro do zip, copiada para o cache; lida de novo só quando o zip muda (tamanho ou data).
    private fun readZip(game: Game): Art? =
        runCatching {
            val uri = Uri.parse(game.fileUri)
            val (size, modified) = sizeAndDate(uri) ?: return null
            val key = UUID.nameUUIDFromBytes("${game.fileUri}|$size|$modified".toByteArray()).toString()
            val folder = File(File(appContext.cacheDir, ZIP_ART_FOLDER), key)
            val done = File(folder, DONE_MARK)
            if (!done.exists()) {
                folder.deleteRecursively()
                folder.mkdirs()
                extractArt(uri, folder)
                done.createNewFile()
            }
            index(
                folder.listFiles().orEmpty().filter { it.name != DONE_MARK }.map {
                    FolderFile(it.name, Uri.fromFile(it).toString(), it.lastModified())
                },
            )
        }.onFailure { Timber.w(it, "Não consegui ler a arte de dentro de ${game.fileName}") }.getOrNull()

    private fun sizeAndDate(uri: Uri): Pair<Long, Long>? {
        if (uri.scheme == "file") return uri.path?.let { File(it) }?.let { it.length() to it.lastModified() }
        val document = DocumentFile.fromSingleUri(appContext, uri) ?: return null
        return document.length() to document.lastModified()
    }

    private fun extractArt(
        uri: Uri,
        folder: File,
    ) {
        val input = appContext.contentResolver.openInputStream(uri) ?: return
        ZipInputStream(input.buffered()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                val name = entry.name.substringAfterLast('/')
                if (entry.isDirectory || kindOf(name) == null) continue
                if (entry.size > MAX_IMAGE_BYTES) continue
                val target = File(folder, name)
                target.outputStream().use { out -> copyLimited(zip, out) }
            }
        }
    }

    // Imagem acima do limite (tamanho desconhecido no zip) é descartada.
    private fun copyLimited(
        input: java.io.InputStream,
        out: java.io.OutputStream,
    ) {
        val buffer = ByteArray(BUFFER)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > MAX_IMAGE_BYTES) error("Imagem grande demais")
            out.write(buffer, 0, read)
        }
    }

    companion object {
        private const val ZIP_ART_FOLDER = "arte-dos-zips"
        private const val DONE_MARK = ".lido"
        private const val MAX_IMAGE_BYTES = 10L * 1024 * 1024
        private const val BUFFER = 64 * 1024

        private val COVER_NAMES = setOf("capa", "cover")
        private val SCREEN_NAMES = setOf("tela", "screen")
        private val EXTENSIONS = setOf("png", "jpg", "jpeg", "webp")

        @Volatile
        private var instance: GameFolderArt? = null

        fun get(context: Context): GameFolderArt =
            instance ?: synchronized(this) {
                instance ?: GameFolderArt(context.applicationContext).also { instance = it }
            }

        /** Se o arquivo [path] (nome ou caminho dentro do zip) é uma capa ou uma imagem do jogo. */
        fun kindOf(path: String): Kind? {
            val name = path.substringAfterLast('/').lowercase(Locale.ROOT)
            val base = name.substringBeforeLast('.', "")
            val extension = name.substringAfterLast('.', "")
            if (extension !in EXTENSIONS) return null
            return when (base) {
                in COVER_NAMES -> Kind.COVER
                in SCREEN_NAMES -> Kind.SCREEN
                else -> null
            }
        }

        /** A capa e a imagem de uma pasta; com dois arquivos para a mesma imagem, vale o mais novo. */
        fun index(files: List<FolderFile>): Art {
            var art = Art()
            for (file in files.sortedBy { it.modified }) {
                art =
                    when (kindOf(file.name)) {
                        Kind.COVER -> art.copy(cover = file.uri)
                        Kind.SCREEN -> art.copy(screen = file.uri)
                        null -> art
                    }
            }
            return art
        }

        /** Pasta › jogo, só das pastas com um jogo só ([folderOf] dá a pasta de cada endereço). */
        fun singleGameFolders(
            games: Map<Int, String>,
            folderOf: (String) -> String?,
        ): Map<String, Int> =
            games.entries
                .mapNotNull { (id, uri) -> folderOf(uri)?.let { it to id } }
                .groupBy({ it.first }, { it.second })
                .filterValues { it.size == 1 }
                .mapValues { it.value.single() }

        /** A pasta de um documento do Android (`primary:Jogos/gba/x.gba` › `primary:Jogos/gba`). */
        fun parentDocumentId(documentId: String): String? =
            when {
                documentId.contains('/') -> documentId.substringBeforeLast('/')
                documentId.contains(':') -> documentId.substringBefore(':') + ":"
                else -> null
            }

        fun isZip(fileUri: String): Boolean =
            URLDecoder.decode(fileUri.replace("+", "%2B"), "UTF-8").lowercase(Locale.ROOT).endsWith(".zip")
    }
}

/** A arte junto de cada jogo, pelo id do jogo, para os temas do launcher. */
val LocalGameFolderArt = compositionLocalOf<Map<Int, GameFolderArt.Art>> { emptyMap() }

/** A arte junto do jogo [game], se houver. */
@Composable
fun gameFolderArt(game: Game?): GameFolderArt.Art? = game?.let { LocalGameFolderArt.current[it.id] }

/** A capa do jogo: a que está junto dele › a do libretro. */
@Composable
fun gameCover(game: Game?): String? = LauncherArt.coverUrl(game?.coverFrontUrl, gameFolderArt(game)?.cover)

/** A imagem grande do jogo: a `tela` junto dele › a tela de título do libretro › a capa. */
@Composable
fun gameBigArt(game: Game?): List<String> = LauncherArt.bigArt(game?.coverFrontUrl, gameFolderArt(game))
