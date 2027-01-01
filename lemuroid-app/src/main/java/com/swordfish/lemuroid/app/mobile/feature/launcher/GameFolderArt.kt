// Cartridge (GPLv3): capa e imagem do jogo que ficam junto do jogo (spec 0018).
package com.swordfish.lemuroid.app.mobile.feature.launcher

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.documentfile.provider.DocumentFile
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.storage.local.GameArtFiles
import com.swordfish.lemuroid.lib.storage.local.GameArtFiles.Kind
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
import java.util.zip.ZipFile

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
    private var loadedFor: List<Pair<Int, String>>? = null

    /**
     * Lê a arte de todos os [games]: primeiro as pastas, depois os zips (só o índice; as imagens vão para o
     * cache uma vez). Só relê quando a lista de jogos muda: trocar uma imagem pelo PC vale na próxima
     * abertura do app (assim o cache de imagens também não mostra a antiga).
     */
    suspend fun load(games: List<Game>) =
        lock.withLock {
            val key = games.map { it.id to it.fileUri }
            if (key == loadedFor) return@withLock
            withContext(Dispatchers.IO) {
                val fromFolders = runCatching { readFolders(games) }.onFailure { Timber.e(it) }.getOrDefault(emptyMap())
                mutableArt.value = (mutableArt.value + fromFolders).filterValues { !it.isEmpty }
                val withZips =
                    games.associate { game ->
                        val folder = fromFolders[game.id]
                        val needsZip = isZip(game.fileUri) && (folder?.cover == null || folder.screen == null)
                        val own = ownCover(game.fileName, game.fileUri)?.takeIf { hasLabel(it) }?.let { Art(cover = it) }
                        game.id to (folder ?: Art()).orElse(if (needsZip) readZip(game) else null).orElse(own)
                    }
                mutableArt.value = withZips.filterValues { !it.isEmpty }
                loadedFor = key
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
            // O Android pode apagar arquivos soltos do cache: a marca guarda os nomes extraídos.
            val extracted = if (done.exists()) done.readLines().filter { it.isNotBlank() } else null
            if (extracted == null || extracted.any { !File(folder, it).exists() }) {
                folder.deleteRecursively()
                folder.mkdirs()
                val names = GameArtFiles.withZip(appContext, uri) { zip -> extractArt(zip, folder) }.orEmpty()
                done.writeText(names.joinToString("\n"))
            }
            index(
                folder.listFiles().orEmpty().filter { it.name != DONE_MARK }.map {
                    FolderFile(it.name, Uri.fromFile(it).toString(), it.lastModified())
                },
            )
        }.onFailure { Timber.w(it, "Não consegui ler a arte de dentro de ${game.fileName}") }.getOrNull()

    // Cartucho de PICO-8 sem etiqueta (convertido da versão web): não serve de capa.
    private fun hasLabel(cartUri: String): Boolean =
        runCatching {
            val bitmap =
                appContext.contentResolver.openInputStream(Uri.parse(cartUri))?.use { BitmapFactory.decodeStream(it) }
                    ?: return false
            if (bitmap.width < LABEL_X + LABEL_SIZE || bitmap.height < LABEL_Y + LABEL_SIZE) return false
            val pixels = IntArray(LABEL_SIZE * LABEL_SIZE)
            bitmap.getPixels(pixels, 0, LABEL_SIZE, LABEL_X, LABEL_Y, LABEL_SIZE, LABEL_SIZE)
            bitmap.recycle()
            !isBlankLabel(pixels)
        }.getOrDefault(false)

    private fun sizeAndDate(uri: Uri): Pair<Long, Long>? {
        if (uri.scheme == "file") return uri.path?.let { File(it) }?.let { it.length() to it.lastModified() }
        val document = DocumentFile.fromSingleUri(appContext, uri) ?: return null
        return document.length() to document.lastModified()
    }

    // Só as entradas de arte, pelo índice do zip (o resto não é lido). Imagem grande demais fica de fora.
    private fun extractArt(
        zip: ZipFile,
        folder: File,
    ): List<String> {
        val names = mutableListOf<String>()
        for (entry in zip.entries()) {
            val name = entry.name.substringAfterLast('/')
            if (entry.isDirectory || kindOf(name) == null || name in names) continue
            if (entry.size !in 0..MAX_IMAGE_BYTES) continue
            zip.getInputStream(entry).use { input -> File(folder, name).outputStream().use { input.copyTo(it) } }
            names += name
        }
        return names
    }

    companion object {
        /** A pasta do jogo: caminho (`file:`) ou id do documento da pasta (`content:`); null se não tiver. */
        fun folderKey(fileUri: String): String? {
            val uri = Uri.parse(fileUri)
            return when (uri.scheme) {
                "file" -> uri.path?.let { File(it).parent }
                "content" -> runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()?.let(::parentDocumentId)
                else -> null
            }
        }

        private const val ZIP_ART_FOLDER = "arte-dos-zips"
        private const val DONE_MARK = ".lido"
        private const val MAX_IMAGE_BYTES = 10L * 1024 * 1024

        @Volatile
        private var instance: GameFolderArt? = null

        fun get(context: Context): GameFolderArt =
            instance ?: synchronized(this) {
                instance ?: GameFolderArt(context.applicationContext).also { instance = it }
            }

        /** Se o arquivo [path] (nome ou caminho dentro do zip) é uma capa ou uma imagem do jogo. */
        fun kindOf(path: String): Kind? = GameArtFiles.kindOf(path)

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
                // Sem barra: jogo na raiz ou id sem caminho (ex.: Downloads, `msf:1234`), sem pasta própria.
                documentId.contains('/') -> documentId.substringBeforeLast('/')
                else -> null
            }

        // A etiqueta no cartucho de PICO-8 (160x205): 128x128 a partir de (16, 24).
        private const val LABEL_X = 16
        private const val LABEL_Y = 24
        private const val LABEL_SIZE = 128

        /** Etiqueta de uma cor só (os 2 bits baixos de cada cor guardam o jogo e não contam). */
        fun isBlankLabel(pixels: IntArray): Boolean = pixels.asSequence().map { it and 0xFCFCFC }.distinct().take(2).count() < 2

        /** O próprio arquivo do jogo como capa: o cartucho de PICO-8 (`.p8.png`) é a imagem da etiqueta. */
        fun ownCover(
            fileName: String,
            fileUri: String,
        ): String? = fileUri.takeIf { fileName.lowercase(Locale.ROOT).endsWith(".p8.png") }

        fun isZip(fileUri: String): Boolean {
            val decoded = runCatching { URLDecoder.decode(fileUri.replace("+", "%2B"), "UTF-8") }.getOrDefault(fileUri)
            return decoded.lowercase(Locale.ROOT).endsWith(".zip")
        }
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
