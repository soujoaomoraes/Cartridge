package com.swordfish.lemuroid.app.mobile.feature.launcher

import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.io.File

/** Download de uma imagem para as artes e os wallpapers do launcher. */
object ArtDownloader {
    private val client by lazy { OkHttpClient() }

    /**
     * Grava num temporário único e só renomeia para [target] no fim, se a imagem vier inteira
     * e começar por uma das [signatures]. Devolve se deu certo.
     */
    fun download(
        url: String,
        dir: File,
        target: File,
        signatures: List<ByteArray>,
        isStopped: () -> Boolean,
    ): Boolean {
        val temp = runCatching { ArtPackFiles.newTempFile(dir) }.getOrElse { return false }
        val ok =
            runCatching {
                client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                    check(response.isSuccessful) { "HTTP ${response.code}" }
                    val body = checkNotNull(response.body) { "resposta vazia" }
                    body.byteStream().use { input ->
                        temp.outputStream().use { output ->
                            ArtPack.copyImage(input, output, signatures = signatures, isStopped = isStopped)
                        }
                    }
                } &&
                    temp.renameTo(target)
            }.onFailure { Timber.w(it, "Falha ao baixar $url") }.getOrDefault(false)
        if (!ok) temp.delete()
        return ok
    }
}
