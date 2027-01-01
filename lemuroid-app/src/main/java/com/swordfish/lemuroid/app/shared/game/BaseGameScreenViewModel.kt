package com.swordfish.lemuroid.app.shared.game

import android.content.Context
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.unit.Density
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.swordfish.lemuroid.app.mobile.feature.game.GameService
import com.swordfish.lemuroid.app.mobile.feature.settings.SettingsManager
import com.swordfish.lemuroid.app.shared.game.viewmodel.GameViewModelInput
import com.swordfish.lemuroid.app.shared.game.viewmodel.GameViewModelSaves
import com.swordfish.lemuroid.app.shared.game.viewmodel.GameViewModelSideEffects
import com.swordfish.lemuroid.app.shared.game.viewmodel.GameViewModelTilt
import com.swordfish.lemuroid.app.shared.game.viewmodel.GameViewModelTouchControls
import com.swordfish.lemuroid.app.shared.input.InputDeviceManager
import com.swordfish.lemuroid.app.shared.rumble.RumbleManager
import com.swordfish.lemuroid.app.shared.settings.ControllerConfigsManager
import com.swordfish.lemuroid.app.shared.settings.HapticFeedbackMode
import com.swordfish.lemuroid.common.preferences.SharedPreferencesProvider
import com.swordfish.lemuroid.lib.controller.ControllerConfig
import com.swordfish.lemuroid.lib.core.CoreVariablesManager
import com.swordfish.lemuroid.lib.game.GameLoader
import com.swordfish.lemuroid.lib.game.GameLoaderError
import com.swordfish.lemuroid.lib.game.GameLoaderException
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.SystemCoreConfig
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.shared.game.netplay.CaboLink
import com.swordfish.lemuroid.app.shared.game.netplay.CaboRoms
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.app.shared.game.netplay.CaboSaves
import com.swordfish.lemuroid.app.shared.game.netplay.CaboSession
import com.swordfish.lemuroid.app.shared.game.netplay.CartridgeNetplay
import com.swordfish.lemuroid.app.shared.game.netplay.NetplayScreen
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.saves.SavesManager
import com.swordfish.lemuroid.lib.saves.StatesManager
import com.swordfish.lemuroid.lib.saves.StatesPreviewManager
import com.swordfish.libretrodroid.LibretroDroid
import com.swordfish.libretrodroid.RetroException
import com.swordfish.libretrodroid.Variable
import com.swordfish.libretrodroid.session.LibretroDroidSession
import com.swordfish.libretrodroid.session.SessionState
import com.swordfish.touchinput.radial.sensors.TiltConfiguration
import com.swordfish.touchinput.radial.settings.TouchControllerSettingsManager
import gg.padkit.inputevents.InputEvent
import gg.padkit.inputstate.InputState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

class BaseGameScreenViewModel(
    private val appContext: Context,
    game: Game,
    private val settingsManager: SettingsManager,
    inputDeviceManager: InputDeviceManager,
    controllerConfigsManager: ControllerConfigsManager,
    private val system: GameSystem,
    private val systemCoreConfig: SystemCoreConfig,
    sharedPreferences: SharedPreferencesProvider,
    savesManager: SavesManager,
    statesManager: StatesManager,
    statesPreviewManager: StatesPreviewManager,
    private val coreVariablesManager: CoreVariablesManager,
    private val rumbleManager: RumbleManager,
    gameLoader: GameLoader,
    requestLoadSave: Boolean,
    private val caboLinkRequest: CaboLink.Request? = null, // Cartridge (spec 0016)
    retrogradeDb: RetrogradeDatabase? = null, // Cartridge (spec 0017, passo 4): achar a ROM do amigo
) : ViewModel() {
    private val sideEffects = GameViewModelSideEffects(viewModelScope)
    internal val tilt = GameViewModelTilt(appContext, settingsManager)
    internal val inputs =
        GameViewModelInput(
            appContext,
            system,
            systemCoreConfig,
            inputDeviceManager,
            controllerConfigsManager,
            tilt,
            sideEffects,
            viewModelScope,
        )
    internal val touchControls =
        GameViewModelTouchControls(
            settingsManager,
            TouchControllerSettingsManager(sharedPreferences),
            inputs,
            tilt,
            sideEffects,
            viewModelScope,
        )
    private val saves =
        GameViewModelSaves(
            appContext,
            system,
            game,
            systemCoreConfig,
            settingsManager,
            savesManager,
            statesManager,
            statesPreviewManager,
            sideEffects,
        )

    data class GameState(
        val session: SessionState = SessionState.Closed,
        val busy: Boolean = false,
        val exiting: Boolean = false,
        val connecting: Boolean = false, // Cartridge (spec 0017): "Conectando…" no cabo link
        val exitingToCabo: Boolean = false, // Cartridge (spec 0017): fechando para reabrir no modo cabo
        val netplayScreen: NetplayScreen = NetplayScreen.NONE, // Cartridge (spec 0019): convidado fora do cabo
    ) {
        val displayLoading: Boolean
            get() = session != SessionState.Ready || busy || connecting || exitingToCabo || netplayScreen == NetplayScreen.CONNECTING
        // Cartridge (spec 0017): no "Conectando…" a tela fica escura; o jogo só aparece com o estado de cada um.
        val displayOverlay: Boolean
            get() = session != SessionState.Ready || connecting || exitingToCabo || netplayScreen != NetplayScreen.NONE
        val displayConnecting: Boolean get() = connecting || exitingToCabo

        /** Cartridge (spec 0017): o "Conectando…" do jogo reaberto pode ser cancelado (a tela escura cobre o ☰). */
        val canCancelConnecting: Boolean get() = connecting && !exitingToCabo
    }

    // Cartridge (spec 0017): o jogo de cada um no cabo link.
    private val caboSession =
        caboLinkRequest?.let {
            CaboSession(appContext, game, savesManager, statesManager, retrogradeDb?.let { CaboRoms(appContext, it) }, viewModelScope)
        }

    // Cartridge (spec 0017): no modo cabo, "Conectando…" desde o primeiro quadro (o jogo abre do
    // começo e só depois recebe o estado de cada um).
    private val mutableState = MutableStateFlow(GameState(connecting = caboLinkRequest != null))
    val state = mutableState.asStateFlow()

    // Cartridge (spec 0019): antes do init, que já começa a seguir a partida (lidos ali na hora).
    private val netplayGame = game // para o Reconectar

    // De onde partiu o Reconectar (LOST ou LEFT); se falhar, volta para lá.
    @Volatile
    private var reconnectOrigin = NetplayScreen.NONE

    init {
        viewModelScope.launch {
            try {
                startGame(gameLoader, game, requestLoadSave)
            } catch (e: Exception) {
                reportStartupError(e)
            }
        }
        // Cartridge: jogar com amigos (v2, spec 0015).
        viewModelScope.launch {
            CartridgeNetplay.events.collect {
                if (it is CartridgeNetplay.Event.Joined || it is CartridgeNetplay.Event.Failed || it is CartridgeNetplay.Event.Created) {
                    mutableState.update { state -> state.copy(connecting = false) } // Cartridge (spec 0017)
                }
                if (it is CartridgeNetplay.Event.Joined && !fitsCableMatch(it.player)) return@collect
                // Cartridge (spec 0019): fora do cabo, "A conexão caiu" vira a tela com Reconectar.
                if (caboLinkRequest == null &&
                    it == CartridgeNetplay.Event.Failed(CartridgeNetplay.Error.CONNECTION_LOST) &&
                    !NetplayScreen.warnsConnectionLost(CartridgeNetplay.protectsSaves)
                ) {
                    return@collect
                }
                sideEffects.showToast(netplayMessage(it))
                if (it is CartridgeNetplay.Event.Joined) showOwnGba(it.player) // Cartridge (spec 0016)
            }
        }
        viewModelScope.launch {
            LibretroDroidSession.state.first { it == SessionState.Ready }
            startCaboLink(game) ?: CartridgeNetplay.startFromDebugProperty(appContext, game)
        }
        // Cartridge (spec 0019): a tela do convidado (Entrando na partida, A conexão caiu, Desconectado).
        if (caboLinkRequest == null) viewModelScope.launch { followNetplayScreen() }
    }

    private suspend fun followNetplayScreen() {
        var previous = CartridgeNetplay.status.value
        CartridgeNetplay.status.collect { current ->
            val now = state.value
            val screen =
                NetplayScreen.next(
                    now.netplayScreen,
                    previous,
                    current,
                    now.exiting,
                    CartridgeNetplay.protectsSaves,
                    reconnectOrigin,
                )
            previous = current
            if (now.netplayScreen == NetplayScreen.CONNECTING && screen != NetplayScreen.CONNECTING) {
                reconnectOrigin = NetplayScreen.NONE
            }
            if (screen == now.netplayScreen) return@collect
            mutableState.update { it.copy(netplayScreen = screen) }
            if (screen.pausesGame) LibretroDroidSession.stop() else if (now.netplayScreen.pausesGame) LibretroDroidSession.start()
        }
    }

    /** Cartridge (spec 0019): desiste de entrar na partida. */
    fun cancelNetplayConnecting() {
        if (state.value.netplayScreen == NetplayScreen.CONNECTING) CartridgeNetplay.leave()
    }

    /** Cartridge (spec 0019): entra de novo na última partida. */
    fun reconnectNetplay() {
        val from = state.value.netplayScreen
        if (!from.pausesGame || reconnectOrigin != NetplayScreen.NONE) return
        reconnectOrigin = from
        if (!CartridgeNetplay.rejoin(netplayGame)) {
            reconnectOrigin = NetplayScreen.NONE
            sideEffects.showToast(appContext.getString(NetplayTexts.error(CartridgeNetplay.Error.NOT_FOUND)))
        }
        // A tela "Entrando na partida…" e a volta do jogo vêm do estado da partida (followNetplayScreen):
        // assim um FAILED antigo lido no meio do caminho não faz a tela piscar.
    }

    /** Cartridge (spec 0019): "Reiniciar jogo" fecha este e reabre o jogo da pessoa, do próprio save. */
    @Volatile
    var restartRequested = false
        private set

    fun restartOwnGame() {
        if (restartRequested) return
        restartRequested = true
        if (!requestFinish()) restartRequested = false
    }

    // Cartridge (spec 0016): o jogo reabriu no modo cabo pelo ☰ › Cabo link; cria ou entra na partida.
    // Cartridge (spec 0017): cada um entra com o próprio jogo (CaboSession); "Conectando…" até o dono
    // aceitar (ou criar a partida, no caso do dono).
    private suspend fun startCaboLink(game: Game): Unit? {
        val request = caboLinkRequest ?: return null
        // Cartridge (spec 0017, passo 4): sem o título, para jogos diferentes (Fire Red × Leaf Green).
        val gameId = CaboLink.gameId(game.systemId, request.players)
        mutableState.update { it.copy(connecting = true) }
        val started =
            runCatching { caboSession?.start(request, gameId) }
                .onFailure { Timber.e(it, "cabo: não deu para começar") }
                .getOrNull() ?: CaboSession.Start.ReadFailed
        if (started != CaboSession.Start.Started) {
            mutableState.update { it.copy(connecting = false) }
            sideEffects.showToast(caboStartMessage(started))
            return Unit
        }
        // Sem resposta do dono em 30 s (jogo dele parado no menu, rede ruim): desiste e avisa.
        viewModelScope.launch {
            delay(CABO_CONNECT_TIMEOUT_MILLIS)
            if (state.value.canCancelConnecting) {
                cancelCaboConnecting()
                sideEffects.showToast(appContext.getString(NetplayTexts.error(CartridgeNetplay.Error.NOT_FOUND)))
            }
        }
        return Unit
    }

    // Cartridge (spec 0017): no cabo link, cada um grava só o próprio GBA no jogo normal. Quem não
    // chegou a entrar numa partida não grava nada (o jogo normal fica como estava).
    private suspend fun writeCaboGame() {
        val session = caboSession ?: return
        val host = caboLinkRequest is CaboLink.Request.Host
        val gba = CaboSaves.ownGba(host, shownGba) ?: return
        runCatching { session.writeOwnGba(gba, host) }.onFailure { Timber.e(it, "cabo: gravar o GBA falhou") }
    }

    // Cartridge (spec 0016): o convidado passa a ver e ouvir o GBA que o dono lhe deu. A escolha fica
    // guardada para as opções do núcleo não voltarem ao GBA 1 quando o menu as atualiza.
    @Volatile // Cartridge (spec 0017): lido na gravação, em outra linha
    private var shownGba: Int? = null

    // Cartridge (spec 0016): o motor aceita até 4 celulares; quem passa do número de GBAs da partida
    // de cabo sai sozinho e é avisado.
    private fun fitsCableMatch(player: Int): Boolean {
        val request = caboLinkRequest ?: return true
        if (CaboLink.fits(request.players, player)) return true
        CartridgeNetplay.leave()
        sideEffects.showToast(appContext.getString(R.string.cartridge_cabo_link_full, request.players))
        return false
    }

    private fun showOwnGba(player: Int) {
        if (systemCoreConfig.coreID != CoreID.MGBA_SPLITSCREEN) return
        if (caboLinkRequest?.let { CaboLink.fits(it.players, player) } == false) return
        shownGba = player
        viewModelScope.launch { updateCoreVariables() }
        // Cartridge: ao sair do cabo, o controle do celular continua movendo este GBA (não o GBA 1).
        runCatching { LibretroDroid.setLocalPort(player - 1) }
    }

    /** Cartridge (spec 0017): o jogo vai fechar e reabrir no modo cabo; cobre a tela desde já. */
    fun showCaboConnecting() {
        mutableState.update { it.copy(exitingToCabo = true) }
    }

    /** Cartridge (spec 0017): desiste de entrar no cabo; o jogo segue sozinho. */
    fun cancelCaboConnecting() {
        if (!state.value.canCancelConnecting) return
        CartridgeNetplay.leave()
        mutableState.update { it.copy(connecting = false) }
    }

    // Cartridge: avisos do jogo com amigos.
    private fun netplayMessage(event: CartridgeNetplay.Event): String =
        when (event) {
            CartridgeNetplay.Event.Created ->
                appContext.getString(
                    if (caboLinkRequest != null) R.string.cartridge_cabo_link_created else R.string.cartridge_netplay_created,
                )
            CartridgeNetplay.Event.Desync -> appContext.getString(R.string.cartridge_netplay_desync)
            is CartridgeNetplay.Event.Joined -> appContext.getString(R.string.cartridge_netplay_joined, event.player)
            is CartridgeNetplay.Event.PlayersChanged ->
                appContext.getString(
                    if (event.joined) R.string.cartridge_netplay_player_joined else R.string.cartridge_netplay_player_left,
                    event.players,
                )
            is CartridgeNetplay.Event.Failed -> appContext.getString(NetplayTexts.error(event.error))
        }

    // Cartridge: na partida de um amigo nada é salvo; durante a partida, nada de carregar ou reiniciar.
    private fun netplayAllowsSaving(): Boolean {
        if (!CartridgeNetplay.protectsSaves) return true
        sideEffects.showToast(appContext.getString(R.string.cartridge_netplay_saves_protected))
        return false
    }

    private fun netplayAllowsStateChange(): Boolean {
        if (!CartridgeNetplay.blocksStateChanges) return true
        sideEffects.showToast(appContext.getString(R.string.cartridge_netplay_blocked))
        return false
    }

    // Cartridge (spec 0017, passo 4): por que não deu para entrar no cabo.
    private fun caboStartMessage(start: CaboSession.Start): String =
        when (start) {
            is CaboSession.Start.YouLackFriendsGame ->
                appContext.getString(R.string.cartridge_cabo_link_you_lack, start.title, start.code)
            CaboSession.Start.FriendLacksYourGame -> appContext.getString(R.string.cartridge_cabo_link_friend_lacks)
            CaboSession.Start.NoAnswer -> appContext.getString(R.string.cartridge_cabo_link_no_answer)
            else -> appContext.getString(R.string.cartridge_cabo_link_read_failed)
        }

    override fun onCleared() {
        caboSession?.close() // Cartridge (spec 0017, passo 4)
        CartridgeNetplay.leave() // Cartridge
        super.onCleared()
    }

    private suspend fun startGame(
        gameLoader: GameLoader,
        game: Game,
        requestLoadSave: Boolean,
    ) {
        val gameLoaderEvents =
            gameLoader.load(
                appContext,
                game,
                requestLoadSave && settingsManager.autoSave(),
                systemCoreConfig,
            )

        val data =
            gameLoaderEvents
                .filterIsInstance<GameLoader.LoadingState.Ready>()
                .first()
                .gameData

        val config = GameSessionConfig.build(appContext, data, systemCoreConfig, settingsManager)

        LibretroDroidSession.create(config, data.saveRAMData, data.initialState)

        observeSessionState()
    }

    private suspend fun observeSessionState() {
        LibretroDroidSession.state
            .collect { sessionState ->
                mutableState.update { it.copy(session = sessionState) }
                if (sessionState is SessionState.Failed) {
                    val errorCode = (sessionState.error as? RetroException)?.errorCode
                        ?: LibretroDroidSession.ERROR_GENERIC

                    sideEffects.requestFailureFinish(
                        GameMessages.gameErrorMessage(
                            appContext,
                            GameMessages.sessionError(errorCode),
                        ),
                    )
                }
            }
    }

    private fun reportStartupError(exception: Exception) {
        Timber.e(exception, "Could not start game")
        val error =
            when (exception) {
                is GameLoaderException -> exception.error
                is RetroException -> GameMessages.sessionError(exception.errorCode)
                else -> GameLoaderError.Generic
            }
        sideEffects.requestFailureFinish(GameMessages.gameErrorMessage(appContext, error))
    }

    private fun withLoading(block: suspend () -> Unit) {
        val currentState = state.value
        if (currentState.session != SessionState.Ready || currentState.busy) return
        viewModelScope.launch {
            mutableState.update { it.copy(busy = true) }
            runCatching { block() }
            mutableState.update { it.copy(busy = false) }
        }
    }

    fun getSideEffects(): Flow<GameViewModelSideEffects.UiEffect> = sideEffects.getUiEffects()

    fun getTiltConfiguration(): Flow<TiltConfiguration> = tilt.getTiltConfiguration()

    fun getSimulatedTiltEvents(): Flow<InputState> = tilt.getSimulatedTiltEvents()

    fun getTouchControlsSettings(
        density: Density,
        insets: WindowInsets,
    ): Flow<TouchControllerSettingsManager.Settings?> = touchControls.getTouchControlsSettings(density, insets)

    fun getTouchHapticFeedbackMode(): Flow<HapticFeedbackMode> = touchControls.getTouchHapticFeedbackMode()

    val hasTouchScreen: Boolean get() = system.hasTouchScreen

    fun showEditControls(show: Boolean) {
        touchControls.showEditControls(show)
    }

    fun isEditControlShown(): Flow<Boolean> = touchControls.isEditControlsShown()

    fun updateTouchControllerSettings(touchControllerSettings: TouchControllerSettingsManager.Settings) {
        touchControls.updateTouchControllerSettings(touchControllerSettings)
    }

    fun resetTouchControls() {
        touchControls.resetTouchControls()
    }

    fun onScreenOrientationChanged(orientation: TouchControllerSettingsManager.Orientation) {
        touchControls.updateScreenOrientation(orientation)
    }

    fun isTouchControllerVisible(): Flow<Boolean> = touchControls.isTouchControllerVisible()

    fun getTouchControllerConfig(): Flow<ControllerConfig> = touchControls.getTouchControllerConfig()

    fun changeTiltConfiguration(tiltConfig: TiltConfiguration) {
        tilt.changeTiltConfiguration(tiltConfig)
    }

    fun isMenuPressed(): Flow<Boolean> = touchControls.isMenuPressed()

    fun saveSlot(index: Int) {
        if (!netplayAllowsSaving()) return // Cartridge
        withLoading {
            saves.saveSlot(index)
        }
    }

    fun loadSlot(index: Int) {
        if (!netplayAllowsStateChange()) return // Cartridge
        withLoading {
            saves.loadSlot(index)
        }
    }

    fun saveQuickSave() {
        if (!netplayAllowsSaving()) return // Cartridge
        withLoading {
            saves.saveQuickSave()
        }
    }

    fun loadQuickSave() {
        if (!netplayAllowsStateChange()) return // Cartridge
        withLoading {
            saves.loadQuickSave()
        }
    }

    fun reset() {
        if (!netplayAllowsStateChange()) return // Cartridge
        withLoading {
            LibretroDroidSession.reset()
        }
    }

    fun toggleFastForward() {
        if (state.value.session != SessionState.Ready) return
        LibretroDroidSession.apply {
            frameSpeed = if (frameSpeed == 1) 2 else 1
        }
    }

    // Cartridge (spec 0016): diz se o fim começou (o ☰ › Cabo link só reabre o jogo nesse caso).
    fun requestFinish(): Boolean {
        val currentState = state.value
        if (currentState.session != SessionState.Ready) {
            sideEffects.requestSuccessfulFinish()
            return true
        }
        if (currentState.busy) return false
        mutableState.update { it.copy(busy = true, exiting = true) }
        CartridgeNetplay.leave() // Cartridge: avisa os amigos já
        val protectsSaves = CartridgeNetplay.protectsSaves
        GameService.schedule {
            if (caboSession != null) {
                writeCaboGame() // Cartridge (spec 0017): o próprio GBA, não a partida
            } else if (!protectsSaves) { // Cartridge: na partida de um amigo, não salva
                runCatching {
                    saves.writeSaveSnapshot(saves.captureSaveSnapshot())
                }
            }
            sideEffects.requestSuccessfulFinish()
        }
        return true
    }

    fun requestBackgroundSave() {
        val currentState = state.value
        if (currentState.session != SessionState.Ready || currentState.busy) return
        if (caboSession == null && CartridgeNetplay.protectsSaves) return // Cartridge: na partida de um amigo, não salva
        GameService.schedule {
            if (caboSession != null) writeCaboGame() else saves.writeSaveSnapshot(saves.captureSaveSnapshot()) // Cartridge (spec 0017)
            // Cartridge (spec 0015): pede ao app (processo principal) para enviar ao Google Drive.
            appContext.sendBroadcast(
                android.content.Intent(CARTRIDGE_DRIVE_SYNC).setPackage(appContext.packageName),
            )
        }
    }

    private companion object {
        // O mesmo de CartridgeDrive.ACTION_SYNC (lemuroid-app-ext-free), recebido pelo CartridgeDriveReceiver.
        const val CARTRIDGE_DRIVE_SYNC = "com.soujoaomoraes.cartridge.DRIVE_SYNC"
        const val CABO_CONNECT_TIMEOUT_MILLIS = 30_000L // Cartridge (spec 0017)
    }

    fun handleVirtualInputEvent(events: List<InputEvent>) {
        touchControls.handleVirtualInputEvent(events)
    }

    internal suspend fun updateCoreVariables() {
        try {
            val options = coreVariablesManager.getOptionsForCore(system.id, systemCoreConfig)
            // Cartridge (spec 0016): no modo cabo, o convidado continua no próprio GBA.
            val shown = shownGba?.let { CaboLink.shownGbaVariables(it) }.orEmpty()
            val variables =
                (options.associateBy { it.key } + shown.associateBy { it.key }).values
                    .map { Variable(it.key, it.value) }
                    .toTypedArray()
            LibretroDroidSession.updateVariables(*variables)
        } catch (e: Exception) {
            Timber.e(e, "Could not update core variables")
        }
    }

    internal suspend fun processRumbleEvents() {
        rumbleManager.collectAndProcessRumbleEvents(
            systemCoreConfig,
            LibretroDroidSession.rumbleEvents,
        )
    }

    fun sendKeyEvent(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean = inputs.sendKeyEvent(keyCode, event)

    fun sendMotionEvent(event: MotionEvent): Boolean = inputs.sendMotionEvent(event)
}
