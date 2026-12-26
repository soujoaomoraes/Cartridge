package com.swordfish.lemuroid.app.mobile.feature.launcher

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.io.File

/**
 * Baixa as artes de um estilo do GitHub do autor do Art Book Next. Só baixa o que falta.
 * Para assim que é cancelado (troca de estilo), e um download só vira arquivo final se vier inteiro e for PNG.
 */
class ArtPackWork(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
        withContext(Dispatchers.IO) {
            val style = ArtStyle.parse(inputData.getString(KEY_STYLE))
            if (style == ArtStyle.NONE || isStopped) return@withContext Result.success()
            ArtPackFiles.keepOnly(applicationContext, style)
            val dir = ArtPackFiles.dir(applicationContext, style).apply { mkdirs() }
            ArtPackFiles.deleteTempFiles(dir)

            var failed = 0
            for ((name, url) in ArtPack.downloads(style)) {
                if (isStopped) return@withContext Result.failure()
                val target = File(dir, "$name.png")
                if (!target.exists() && !download(url, dir, target)) failed++
            }
            when {
                failed == 0 -> Result.success()
                runAttemptCount + 1 < MAX_ATTEMPTS -> Result.retry()
                else -> Result.failure()
            }
        }

    /** Grava num temporário único e só renomeia no fim, para não deixar imagem pela metade. */
    private fun download(
        url: String,
        dir: File,
        target: File,
    ): Boolean {
        val temp = runCatching { ArtPackFiles.newTempFile(dir) }.getOrElse { return false }
        val ok =
            runCatching {
                client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                    check(response.isSuccessful) { "HTTP ${response.code}" }
                    val body = checkNotNull(response.body) { "resposta vazia" }
                    body.byteStream().use { input ->
                        temp.outputStream().use { output -> ArtPack.copyImage(input, output) { isStopped } }
                    }
                } &&
                    temp.renameTo(target)
            }.onFailure { Timber.w(it, "Falha ao baixar $url") }.getOrDefault(false)
        if (!ok) temp.delete()
        return ok
    }

    companion object {
        private const val KEY_STYLE = "style"
        private const val MAX_ATTEMPTS = 3

        private val client by lazy { OkHttpClient() }

        /** Agenda o download do estilo; se já houver um do mesmo estilo na fila, mantém aquele. */
        fun enqueue(
            context: Context,
            style: ArtStyle,
        ) {
            val request =
                OneTimeWorkRequestBuilder<ArtPackWork>()
                    .setInputData(workDataOf(KEY_STYLE to style.key))
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build()
            WorkManager
                .getInstance(
                    context,
                ).enqueueUniqueWork(ArtPack.workName(style), ExistingWorkPolicy.KEEP, request)
        }

        /** Cancela os downloads dos outros estilos (todos, em [ArtStyle.NONE]). */
        fun cancelOthers(
            context: Context,
            style: ArtStyle,
        ) {
            val workManager = WorkManager.getInstance(context)
            ArtPack.otherWorkNames(style).forEach(workManager::cancelUniqueWork)
        }

        fun infos(
            context: Context,
            style: ArtStyle,
        ): Flow<List<WorkInfo>> =
            WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(ArtPack.workName(style))
    }
}
