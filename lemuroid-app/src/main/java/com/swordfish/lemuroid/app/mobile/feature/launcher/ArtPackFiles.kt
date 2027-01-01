package com.swordfish.lemuroid.app.mobile.feature.launcher

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import com.swordfish.lemuroid.lib.R
import com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper
import timber.log.Timber
import java.io.File

/** Onde ficam as artes dos consoles: baixadas (`filesDir/artbook/<estilo>`) e a pasta própria `_arte`. */
object ArtPackFiles {
    private const val TEMP_SUFFIX = ".tmp"

    private fun root(context: Context) = File(context.filesDir, "artbook")

    fun dir(
        context: Context,
        style: ArtStyle,
    ) = File(root(context), style.key)

    /** Artes já baixadas do estilo, por nome. */
    fun downloaded(
        context: Context,
        style: ArtStyle,
    ): Map<String, ArtRef> {
        if (style == ArtStyle.NONE) return emptyMap()
        val files = dir(context, style).listFiles { file -> file.extension == "png" } ?: return emptyMap()
        return files.associate { it.nameWithoutExtension to ArtRef(Uri.fromFile(it).toString(), it.lastModified()) }
    }

    /** Se ainda falta baixar algum arquivo do estilo. */
    fun isIncomplete(
        context: Context,
        style: ArtStyle,
    ): Boolean = ArtPack.downloads(style).any { (name, _) -> !File(dir(context, style), "$name.png").exists() }

    /** Apaga os outros estilos (e tudo, em [ArtStyle.NONE]) para não ocupar espaço. */
    fun keepOnly(
        context: Context,
        style: ArtStyle,
    ) {
        root(context).listFiles()?.filter { it.name != style.key }?.forEach { it.deleteRecursively() }
    }

    /** Arquivo temporário único para um download (dois trabalhos nunca escrevem no mesmo). */
    fun newTempFile(dir: File): File = File.createTempFile("dl-", TEMP_SUFFIX, dir)

    /** Apaga temporários deixados por um download interrompido. */
    fun deleteTempFiles(dir: File) {
        dir.listFiles { file -> file.name.endsWith(TEMP_SUFFIX) }?.forEach { it.delete() }
    }

    /**
     * Imagens da pasta `_arte` dentro da pasta de jogos escolhida, por nome.
     * Usa duas consultas ao provedor (raiz e `_arte`) em vez de uma por arquivo.
     */
    fun custom(context: Context): Map<String, ArtRef> =
        runCatching {
            val key = context.getString(R.string.pref_key_extenral_folder)
            val folder =
                SharedPreferencesHelper.getLegacySharedPreferences(context).getString(key, null)
                    ?: return emptyMap()
            val tree = Uri.parse(folder)
            val resolver = context.contentResolver
            val art =
                children(resolver, tree, DocumentsContract.getTreeDocumentId(tree))
                    .firstOrNull { it.name == ArtPack.CUSTOM_FOLDER && it.mime == Document.MIME_TYPE_DIR }
                    ?: return emptyMap()
            children(resolver, tree, art.id)
                .mapNotNull { child ->
                    ArtPack.nameOfFile(child.name)?.let { name ->
                        name to
                            ArtRef(
                                DocumentsContract.buildDocumentUriUsingTree(tree, child.id).toString(),
                                child.modified,
                            )
                    }
                }.toMap()
        }.getOrElse {
            Timber.w(it, "Pasta _arte indisponível")
            emptyMap()
        }

    internal data class Child( // Cartridge (spec 0018): também lido pela GameFolderArt
        val id: String,
        val name: String,
        val mime: String?,
        val modified: Long,
    )

    internal fun children(
        resolver: ContentResolver,
        tree: Uri,
        parentId: String,
    ): List<Child> {
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId)
        val columns =
            arrayOf(
                Document.COLUMN_DOCUMENT_ID,
                Document.COLUMN_DISPLAY_NAME,
                Document.COLUMN_MIME_TYPE,
                Document.COLUMN_LAST_MODIFIED,
            )
        return resolver
            .query(uri, columns, null, null, null)
            ?.use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        val id = cursor.getString(0) ?: continue
                        val name = cursor.getString(1) ?: continue
                        add(Child(id, name, cursor.getString(2), if (cursor.isNull(3)) 0 else cursor.getLong(3)))
                    }
                }
            }.orEmpty()
    }
}
