package com.swordfish.lemuroid.app.mobile.feature.launcher

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.swordfish.lemuroid.lib.R
import com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper
import timber.log.Timber
import java.io.File

/** Onde ficam as artes dos consoles: baixadas (`filesDir/artbook/<estilo>`) e a pasta própria `_arte`. */
object ArtPackFiles {
    private fun root(context: Context) = File(context.filesDir, "artbook")

    fun dir(
        context: Context,
        style: ArtStyle,
    ) = File(root(context), style.key)

    /** Artes já baixadas do estilo, por nome. */
    fun downloaded(
        context: Context,
        style: ArtStyle,
    ): Map<String, String> {
        if (style == ArtStyle.NONE) return emptyMap()
        val files = dir(context, style).listFiles { file -> file.extension == "png" } ?: return emptyMap()
        return files.associate { it.nameWithoutExtension to Uri.fromFile(it).toString() }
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

    /** Imagens da pasta `_arte` dentro da pasta de jogos escolhida, por nome. */
    fun custom(context: Context): Map<String, String> =
        runCatching {
            val key = context.getString(R.string.pref_key_extenral_folder)
            val folder =
                SharedPreferencesHelper.getLegacySharedPreferences(context).getString(key, null)
                    ?: return emptyMap()
            val tree = DocumentFile.fromTreeUri(context, Uri.parse(folder)) ?: return emptyMap()
            val art = tree.findFile(ArtPack.CUSTOM_FOLDER)?.takeIf { it.isDirectory } ?: return emptyMap()
            art
                .listFiles()
                .mapNotNull { file -> file.name?.let(ArtPack::nameOfFile)?.let { it to file.uri.toString() } }
                .toMap()
        }.getOrElse {
            Timber.w(it, "Pasta _arte indisponível")
            emptyMap()
        }
}
