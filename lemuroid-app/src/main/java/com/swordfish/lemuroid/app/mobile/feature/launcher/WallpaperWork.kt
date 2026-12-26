package com.swordfish.lemuroid.app.mobile.feature.launcher

import android.content.Context
import android.net.Uri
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
import java.io.File

/** Onde ficam os wallpapers baixados do tema PS5: `filesDir/wallpapers/<nome>.jpg`. */
object WallpaperFiles {
    fun dir(context: Context) = File(context.filesDir, "wallpapers")

    fun downloaded(context: Context): Map<String, ArtRef> {
        val files = dir(context).listFiles { file -> file.extension == "jpg" } ?: return emptyMap()
        return files.associate { it.nameWithoutExtension to ArtRef(Uri.fromFile(it).toString(), it.lastModified()) }
    }

    fun isIncomplete(context: Context): Boolean =
        Wallpapers.downloads().any { (name, _) -> !File(dir(context), "$name.jpg").exists() }
}

/**
 * Baixa os wallpapers do Epic Noir que faltam. Mesmas proteções do [ArtPackWork]: temporário único,
 * para ao ser cancelado, e só aceita JPEG inteiro de até 8 MB.
 */
class WallpaperWork(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
        withContext(Dispatchers.IO) {
            val dir = WallpaperFiles.dir(applicationContext).apply { mkdirs() }
            ArtPackFiles.deleteTempFiles(dir)
            var failed = 0
            for ((index, item) in Wallpapers.downloads().withIndex()) {
                val (name, url) = item
                if (isStopped) return@withContext Result.failure()
                val target = File(dir, "$name.jpg")
                if (!target.exists() && !ArtDownloader.download(url, dir, target, listOf(ArtPack.JPEG)) { isStopped }) {
                    failed++
                }
                // Cada progresso gera um WorkInfo novo: o launcher relê e mostra os que já chegaram.
                setProgress(workDataOf(KEY_DONE to index + 1))
            }
            when {
                failed == 0 -> Result.success()
                runAttemptCount + 1 < MAX_ATTEMPTS -> Result.retry()
                else -> Result.failure()
            }
        }

    companion object {
        private const val MAX_ATTEMPTS = 3
        private const val KEY_DONE = "done"

        /** Agenda o download; se já houver um na fila, mantém aquele. */
        fun enqueue(context: Context) {
            val request =
                OneTimeWorkRequestBuilder<WallpaperWork>()
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build()
            WorkManager.getInstance(context).enqueueUniqueWork(Wallpapers.WORK_NAME, ExistingWorkPolicy.KEEP, request)
        }

        /** Para o download (tema trocado para outro que não usa wallpaper); os arquivos baixados ficam. */
        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(Wallpapers.WORK_NAME)
        }

        fun infos(context: Context): Flow<List<WorkInfo>> =
            WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(Wallpapers.WORK_NAME)
    }
}
