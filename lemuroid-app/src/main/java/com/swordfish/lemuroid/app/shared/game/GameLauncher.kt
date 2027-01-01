package com.swordfish.lemuroid.app.shared.game

import android.app.Activity
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.mobile.feature.settings.SettingsManager
import com.swordfish.lemuroid.app.mobile.feature.java.JavaGameActivity
import com.swordfish.lemuroid.app.shared.game.netplay.CaboLink
import com.swordfish.lemuroid.app.shared.main.GameLaunchTaskHandler
import com.swordfish.lemuroid.common.displayToast
import com.swordfish.lemuroid.lib.core.CoresSelection
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.savesync.SaveSyncManager
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import java.util.concurrent.atomic.AtomicBoolean

class GameLauncher(
    private val coresSelection: CoresSelection,
    private val gameLaunchTaskHandler: GameLaunchTaskHandler,
    private val retrogradeDb: RetrogradeDatabase,
    private val saveSyncManager: SaveSyncManager,
    private val settingsManager: SettingsManager,
) {
    init {
        // Cartridge (spec 0016): reabre o jogo no modo cabo depois que o processo do jogo antigo
        // soltar a trava (ele ainda está fechando quando o resultado chega).
        gameLaunchTaskHandler.caboLinkRelaunch = { activity, game, leanback, request ->
            withContext(Dispatchers.IO) {
                withTimeoutOrNull(RELAUNCH_WAIT_MS) {
                    while (GameProcessLock.isHeldByAnotherProcess(activity.applicationContext)) delay(100)
                }
            }
            withContext(Dispatchers.Main) {
                // Cartridge (spec 0019): sem pedido de cabo, é o "Reiniciar jogo": abre do próprio save.
                !activity.isFinishing &&
                    launchGameAsync(activity, game, loadSave = request == null, leanback = leanback, caboLink = request)
            }
        }
    }

    @OptIn(DelicateCoroutinesApi::class)
    fun launchGameAsync(
        activity: Activity,
        game: Game,
        loadSave: Boolean,
        leanback: Boolean,
        onLaunch: () -> Unit = {},
        caboLink: CaboLink.Request? = null, // Cartridge (spec 0016)
    ): Boolean {
        if (GameProcessLock.isHeldByAnotherProcess(activity.applicationContext)) {
            activity.displayToast(R.string.game_process_another_game_running)
            return false
        }
        // Cartridge: abrir pode levar segundos (save do Google Drive); um segundo toque nesse tempo
        // abria o jogo de novo no mesmo processo e a segunda cópia caía ("A session is already active").
        if (!launching.compareAndSet(false, true)) {
            Timber.i("Cartridge: jogo já abrindo, toque ignorado")
            return false
        }

        GlobalScope.launch {
            try {
                val system = GameSystem.findById(game.systemId)
                // Cartridge (spec 0016): na versão de desenvolvimento, o GBA pode abrir no modo cabo (teste).
                val coreConfig =
                    caboLink?.let { CaboLink.coreConfig(it) } // Cartridge (spec 0016): ☰ › Cabo link
                        ?: CaboLink.debugCoreConfig(system)
                        ?: coresSelection.getCoreConfigForSystem(system)
                // Cartridge (spec 0014): o jogo Java não devolve resultado, então não há handleGameFinish para
                // reagendar as tarefas de fundo; não as cancela.
                if (system.id != SystemID.J2ME) gameLaunchTaskHandler.handleGameStart(activity.applicationContext)
                if (system.id != SystemID.J2ME) pullFromDrive(activity, game, coreConfig.coreID)
                withContext(Dispatchers.Main) {
                    // Cartridge (spec 0014): os Jogos Java abrem no motor do J2ME Loader, não no LibretroDroid.
                    if (system.id == SystemID.J2ME) {
                        JavaGameActivity.launch(activity, game)
                    } else {
                        BaseGameActivity.launchGame(activity, coreConfig, game, loadSave, leanback, caboLink)
                    }
                }
                delay(1000)
                // O toque seguinte só é barrado pela trava quando o processo do jogo já a tomou: até lá,
                // quem barra é o launching (liberado no finally).
                if (system.id != SystemID.J2ME) {
                    withContext(Dispatchers.IO) {
                        withTimeoutOrNull(RELAUNCH_WAIT_MS) {
                            while (!GameProcessLock.isHeldByAnotherProcess(activity.applicationContext)) delay(100)
                        }
                    }
                }
                retrogradeDb.gameDao().updateLastPlayedAt(game.id, System.currentTimeMillis())
                withContext(Dispatchers.Main) { onLaunch() }
            } finally {
                launching.set(false)
            }
        }

        return true
    }

    // Cartridge (spec 0015): antes de abrir, traz do Google Drive o save deste jogo se lá estiver mais
    // novo (jogou em outro celular). Espera até PULL_TIMEOUT_MS; sem internet, abre com o do celular.
    // A busca roda à parte: as chamadas do Drive bloqueiam e não param no tempo limite; se ela passar
    // do tempo, é cancelada e não troca mais nenhum arquivo (o jogo já abriu).
    private suspend fun pullFromDrive(
        activity: Activity,
        game: Game,
        core: com.swordfish.lemuroid.lib.library.CoreID,
    ) {
        if (!saveSyncManager.isConfigured() || !settingsManager.syncSaves()) return
        val includeStates = core.coreName in settingsManager.syncStatesCores()
        val stem = game.fileName.substringBeforeLast(".")
        val pull =
            kotlinx.coroutines.CoroutineScope(Dispatchers.IO).async {
                saveSyncManager.syncGame(stem, core, includeStates)
            }
        val changed = withTimeoutOrNull(PULL_TIMEOUT_MS) { pull.await() }
        if (changed == null) pull.cancel()
        Timber.i("Cartridge: Google Drive antes de abrir $stem: ${changed ?: "sem resposta a tempo"}")
        if (changed != null && changed > 0) {
            withContext(Dispatchers.Main) { activity.displayToast(R.string.cartridge_drive_synced_before_game) }
        }
    }

    companion object {
        private const val PULL_TIMEOUT_MS = 8_000L
        private const val RELAUNCH_WAIT_MS = 5_000L

        // Cartridge: um jogo abrindo por vez (ver launchGameAsync).
        private val launching = AtomicBoolean(false)
    }
}
