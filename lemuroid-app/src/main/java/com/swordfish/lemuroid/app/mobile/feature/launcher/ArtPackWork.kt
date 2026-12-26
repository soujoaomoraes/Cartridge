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

/** Baixa as artes de um estilo do GitHub do autor do Art Book Next. Só baixa o que falta. */
class ArtPackWork(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
        withContext(Dispatchers.IO) {
            val style = ArtStyle.parse(inputData.getString(KEY_STYLE))
            ArtPackFiles.keepOnly(applicationContext, style)
            val dir = ArtPackFiles.dir(applicationContext, style).apply { mkdirs() }
            val client = OkHttpClient()
            val failed =
                ArtPack.downloads(style).count { (name, url) ->
                    val target = File(dir, "$name.png")
                    !target.exists() && !download(client, url, target)
                }
            when {
                failed == 0 -> Result.success()
                runAttemptCount < MAX_ATTEMPTS -> Result.retry()
                else -> Result.failure()
            }
        }

    /** Grava num arquivo temporário e só renomeia no fim, para não deixar imagem pela metade. */
    private fun download(
        client: OkHttpClient,
        url: String,
        target: File,
    ): Boolean =
        runCatching {
            val temp = File(target.parentFile, "${target.name}.tmp")
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                check(response.isSuccessful) { "HTTP ${response.code}" }
                val body = checkNotNull(response.body) { "resposta vazia" }
                body.byteStream().use { input -> temp.outputStream().use { input.copyTo(it) } }
            }
            check(temp.renameTo(target)) { "não renomeou $temp" }
        }.onFailure { Timber.w(it, "Falha ao baixar $url") }.isSuccess

    companion object {
        private const val UNIQUE_WORK_ID = "ArtPackWork"
        private const val KEY_STYLE = "style"
        private const val MAX_ATTEMPTS = 3

        fun enqueue(
            context: Context,
            style: ArtStyle,
        ) {
            val request =
                OneTimeWorkRequestBuilder<ArtPackWork>()
                    .setInputData(workDataOf(KEY_STYLE to style.key))
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build()
            WorkManager.getInstance(context).enqueueUniqueWork(UNIQUE_WORK_ID, ExistingWorkPolicy.REPLACE, request)
        }

        fun infos(context: Context): Flow<List<WorkInfo>> =
            WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(UNIQUE_WORK_ID)
    }
}
