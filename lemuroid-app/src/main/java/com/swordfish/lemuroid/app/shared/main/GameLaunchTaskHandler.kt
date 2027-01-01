package com.swordfish.lemuroid.app.shared.main

import android.app.Activity
import android.content.Context
import android.content.Intent
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.shared.game.BaseGameActivity
import com.swordfish.lemuroid.app.shared.game.netplay.CaboLink
import com.swordfish.lemuroid.app.shared.game.netplay.CaboRelaunchCover
import com.swordfish.lemuroid.app.shared.gamecrash.GameCrashActivity
import com.swordfish.lemuroid.app.shared.savesync.SaveSyncWork
import com.swordfish.lemuroid.app.shared.storage.cache.CacheCleanerWork
import com.swordfish.lemuroid.ext.feature.review.ReviewManager
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class GameLaunchTaskHandler(
    private val reviewManager: ReviewManager,
) {
    /**
     * Cartridge (spec 0016): ☰ › Cabo link fecha o jogo pedindo para reabri-lo no modo cabo. Quem
     * reabre é o [com.swordfish.lemuroid.app.shared.game.GameLauncher], que se registra aqui (ele
     * já depende deste objeto, então o caminho contrário criaria um ciclo).
     */
    @Volatile
    // Cartridge (spec 0019): request nulo = reabrir o jogo normal, do próprio save ("Reiniciar jogo").
    var caboLinkRelaunch: (suspend (activity: Activity, game: Game, leanback: Boolean, request: CaboLink.Request?) -> Boolean)? =
        null

    fun handleGameStart(context: Context) {
        cancelBackgroundWork(context)
    }

    // Cartridge (spec 0016): devolve true quando o jogo foi reaberto no modo cabo (quem chamou não deve
    // se fechar, para receber o resultado do jogo reaberto).
    suspend fun handleGameFinish(
        enableRatingFlow: Boolean,
        activity: Activity,
        resultCode: Int,
        data: Intent?,
    ): Boolean {
        if (resultCode == Activity.RESULT_OK && relaunchInCableMode(activity, data)) return true
        rescheduleBackgroundWork(activity.applicationContext)
        when (resultCode) {
            Activity.RESULT_OK -> handleSuccessfulGameFinish(activity, enableRatingFlow, data)
            BaseGameActivity.RESULT_ERROR ->
                handleUnsuccessfulGameFinish(
                    activity,
                    data?.getStringExtra(BaseGameActivity.PLAY_GAME_RESULT_ERROR)!!,
                    null,
                )
            Activity.RESULT_CANCELED, BaseGameActivity.RESULT_UNEXPECTED_ERROR ->
                handleUnsuccessfulGameFinish(
                    activity,
                    activity.getString(R.string.lemuroid_crash_disclamer),
                    data?.getStringExtra(BaseGameActivity.PLAY_GAME_RESULT_ERROR),
                )
        }
        return false
    }

    // Cartridge (spec 0016): reabre no modo cabo, sem pedir avaliação no meio.
    private suspend fun relaunchInCableMode(
        activity: Activity,
        data: Intent?,
    ): Boolean {
        val caboLink = data?.getSerializableExtra(BaseGameActivity.PLAY_GAME_RESULT_CABO_LINK) as? CaboLink.Request
        val game = data?.getSerializableExtra(BaseGameActivity.PLAY_GAME_RESULT_GAME) as? Game
        val restart = data?.getBooleanExtra(BaseGameActivity.PLAY_GAME_RESULT_RESTART, false) == true // Cartridge (spec 0019)
        if ((caboLink == null && !restart) || game == null) return false
        val leanback = data.getBooleanExtra(BaseGameActivity.PLAY_GAME_RESULT_LEANBACK, false)
        val relaunched = runCatching { caboLinkRelaunch?.invoke(activity, game, leanback, caboLink) == true }
        // Cartridge (spec 0017): a capa "Conectando…" sai quando o jogo reaberto já está por cima.
        withContext(Dispatchers.Main) {
            CaboRelaunchCover.hide(activity, if (relaunched.getOrDefault(false)) COVER_AFTER_RELAUNCH_MS else 0L)
        }
        return relaunched.getOrThrow()
    }

    private fun cancelBackgroundWork(context: Context) {
        SaveSyncWork.cancelAutoWork(context)
        SaveSyncWork.cancelManualWork(context)
        SaveSyncWork.cancelAfterGameWork(context) // Cartridge (spec 0015): não sincroniza com um jogo aberto
        CacheCleanerWork.cancelCleanCacheLRU(context)
    }

    private fun rescheduleBackgroundWork(context: Context) {
        // Let's slightly delay the sync. Maybe the user wants to play another game.
        SaveSyncWork.enqueueAutoWork(context, 5)
        SaveSyncWork.enqueueAfterGameWork(context) // Cartridge (spec 0015): envia o save já, não em 5 minutos
        CacheCleanerWork.enqueueCleanCacheLRU(context)
    }

    private fun handleUnsuccessfulGameFinish(
        activity: Activity,
        message: String,
        messageDetail: String?,
    ) {
        GameCrashActivity.launch(activity, message, messageDetail)
    }

    private suspend fun handleSuccessfulGameFinish(
        activity: Activity,
        enableRatingFlow: Boolean,
        data: Intent?,
    ) {
        val duration =
            data?.extras?.getLong(BaseGameActivity.PLAY_GAME_RESULT_SESSION_DURATION)
                ?: 0L
        if (enableRatingFlow) {
            displayReviewRequest(activity, duration)
        }
    }

    private suspend fun displayReviewRequest(
        activity: Activity,
        durationMillis: Long,
    ) {
        delay(500)
        reviewManager.launchReviewFlow(activity, durationMillis)
    }

    private companion object {
        // Cartridge (spec 0017): tempo para o jogo reaberto cobrir a tela antes de a capa sair.
        const val COVER_AFTER_RELAUNCH_MS = 1500L
    }
}
