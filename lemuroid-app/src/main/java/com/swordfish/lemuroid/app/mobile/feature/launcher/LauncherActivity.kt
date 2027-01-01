package com.swordfish.lemuroid.app.mobile.feature.launcher

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.swordfish.lemuroid.app.mobile.feature.launcher.artflix.ArtflixTheme
import com.swordfish.lemuroid.app.mobile.feature.launcher.artflix.swipeSteps
import com.swordfish.lemuroid.app.mobile.feature.launcher.ps3.Ps3Theme
import com.swordfish.lemuroid.app.mobile.feature.launcher.ps5.Ps5Theme
import com.swordfish.lemuroid.app.mobile.feature.main.MainActivity
import com.swordfish.lemuroid.app.mobile.feature.shortcuts.ShortcutsGenerator
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.LemuroidTheme
import com.swordfish.lemuroid.app.shared.GameInteractor
import com.swordfish.lemuroid.app.shared.game.BaseGameActivity
import com.swordfish.lemuroid.app.shared.game.GameLauncher
import com.swordfish.lemuroid.app.shared.game.netplay.CaboRelaunchCover // Cartridge (spec 0017)
import com.swordfish.lemuroid.app.shared.library.PendingOperationsMonitor
import com.swordfish.lemuroid.app.shared.main.BusyActivity
import com.swordfish.lemuroid.app.shared.main.GameLaunchTaskHandler
import com.swordfish.lemuroid.app.shared.settings.StorageFrameworkPickerLauncher
import com.swordfish.lemuroid.app.shared.input.InputDeviceManager
import com.swordfish.lemuroid.common.coroutines.safeLaunch
import com.swordfish.lemuroid.common.preferences.SharedPreferencesProvider
import com.swordfish.lemuroid.lib.android.RetrogradeComponentActivity
import com.swordfish.lemuroid.lib.injection.PerActivity
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import dagger.Provides
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import javax.inject.Inject
import kotlin.math.abs

/** Quanto o dedo anda na tela toda para trocar um item: meio passo já conta. */
private val SWIPE_STEP = 72.dp

/**
 * Tela inicial do Cartridge: os temas são o frontend único (spec 0011). Da interface antiga do Lemuroid
 * só as Configurações abrem (pela ⚙), sem a barra de abas.
 */
@OptIn(DelicateCoroutinesApi::class)
class LauncherActivity :
    RetrogradeComponentActivity(),
    BusyActivity {
    @Inject
    lateinit var retrogradeDb: RetrogradeDatabase

    @Inject
    lateinit var sharedPreferences: SharedPreferencesProvider

    @Inject
    lateinit var gameInteractor: GameInteractor

    @Inject
    lateinit var gameLaunchTaskHandler: GameLaunchTaskHandler

    @Inject
    lateinit var inputDeviceManager: InputDeviceManager

    private val viewModel: LauncherViewModel by viewModels {
        LauncherViewModel.Factory(retrogradeDb, sharedPreferences, applicationContext)
    }

    /** Pesquisa aberta por cima do tema (spec 0011). */
    private val searchOpen = mutableStateOf(false)

    /** Indexação, download de núcleos ou save sync em andamento: o GameInteractor não abre jogo. */
    @Volatile
    private var operationInProgress = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        useCutoutArea()
        hideSystemBars()

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = handleBack()
            },
        )

        // Dicas do controle só com controle conectado e ativado; a troca é automática (spec 0011).
        // "Ativado" respeita a escolha da pessoa e deixa de fora teclados em aparelho com tela de toque.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                inputDeviceManager.getEnabledInputsObservable().collect { viewModel.setGamepad(it.isNotEmpty()) }
            }
        }

        lifecycleScope.launch {
            PendingOperationsMonitor(applicationContext).anyOperationInProgress().collect { operationInProgress = it }
        }
        lifecycleScope.launch { GameScreenArt.get(applicationContext).load() } // Cartridge (spec 0018)
        // Cartridge (spec 0018): a pasta _arte/jogos é relida a cada volta ao launcher (troca feita pelo PC).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { GameFolderArt.get(applicationContext).load() }
        }

        setContent {
            LemuroidTheme {
                val state by viewModel.state.collectAsState()
                val actions = remember { buildActions() }
                if (!state.themeLoaded) return@LemuroidTheme
                val theme = themeOf(state.theme)
                // Com a pesquisa aberta, o tema por baixo não recebe foco (setas do controle ficam na pesquisa).
                // Arrastar para os lados em qualquer ponto da tela faz o mesmo que ◀ ▶ do controle (as fileiras
                // têm o seu próprio arrastar, que vale quando o dedo está em cima delas).
                val swipeStep = with(LocalDensity.current) { SWIPE_STEP.toPx() }
                val swipe = if (searchOpen.value || state.isEmpty) Modifier else Modifier.swipeSteps(swipeStep, ::swipe)
                Box(
                    (if (searchOpen.value) Modifier.focusProperties { onEnter = { cancelFocusChange() } }.focusGroup() else Modifier)
                        .fillMaxSize()
                        .then(swipe),
                ) {
                    // Cartridge (spec 0018): a imagem do jogo escolhida na tela de edição.
                    val screenArt by GameScreenArt.get(applicationContext).images.collectAsState()
                    val folderArt by GameFolderArt.get(applicationContext).art.collectAsState()
                    CompositionLocalProvider(LocalGameScreenArt provides screenArt, LocalGameFolderArt provides folderArt) {
                        if (state.openBlock != null) theme.Games(state, actions) else theme.Systems(state, actions)
                    }
                }
                if (searchOpen.value) {
                    // Cartridge (spec 0018): as capas da pasta _arte/jogos também na pesquisa.
                    val searchFolderArt by GameFolderArt.get(applicationContext).art.collectAsState()
                    CompositionLocalProvider(LocalGameFolderArt provides searchFolderArt) {
                        LauncherSearchOverlay(
                            state,
                            onPick = { hit ->
                                searchOpen.value = false
                                viewModel.jumpTo(hit)
                            },
                            onClose = { searchOpen.value = false },
                        )
                    }
                }
            }
        }
    }

    private fun themeOf(choice: LauncherThemeChoice): LauncherTheme =
        when (choice) {
            LauncherThemeChoice.ARTFLIX -> ArtflixTheme
            LauncherThemeChoice.PS5 -> Ps5Theme
            LauncherThemeChoice.PS3 -> Ps3Theme
        }

    override fun onResume() {
        super.onResume()
        viewModel.reloadArt()
    }

    private fun useCutoutArea() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        window.attributes =
            window.attributes.apply {
                layoutInDisplayCutoutMode =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    } else {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
            }
    }

    /**
     * Sem uma View com foco, o Android usa a primeira seta só para sair do modo de toque.
     * Dar foco à tela do Compose ao ganhar o foco da janela evita perder essa seta.
     */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        hideSystemBars()
        findViewById<ViewGroup>(android.R.id.content).getChildAt(0)?.requestFocusFromTouch()
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    private fun buildActions() =
        LauncherActions(
            onSelectSystem = viewModel::selectSystem,
            onOpen = viewModel::openSelected,
            onSelectGame = viewModel::selectGame,
            onPlay = ::play,
            onBack = ::handleBack,
            onClose = { viewModel.closeBlock() },
            onFavorite = ::toggleFavorite,
            onEdit = ::editGame,
            onSurprise = { viewModel.surpriseGame()?.let(::play) },
            onPickFolder = ::pickFolder,
            onSettings = ::openSettings,
            onSearch = { searchOpen.value = true },
        )

    private fun play(game: Game) = gameInteractor.onGamePlay(game)

    private fun toggleFavorite(game: Game) = gameInteractor.onFavoriteToggle(game, viewModel.nextFavorite(game))

    /** Seletor de pasta do Android direto: ao voltar, a indexação enche o tema (sem passar pela tela antiga). */
    private fun pickFolder() = StorageFrameworkPickerLauncher.pickFolder(this)

    private fun openSettings() {
        startActivity(Intent(this, MainActivity::class.java).putExtra(EXTRA_ROUTE, ROUTE_SETTINGS))
    }

    /** Spec 0018: a tela "Editar jogo" do Lemuroid, aberta por cima do tema (ao fechar, volta para cá). */
    private fun editGame(game: Game) {
        startActivity(
            Intent(this, MainActivity::class.java)
                .putExtra(EXTRA_ROUTE, ROUTE_EDIT_GAME)
                .putExtra(EXTRA_GAME, Json.encodeToString(Game.serializer(), game)),
        )
    }

    /** Uma seta, lida do estado de agora. */
    private fun navigate(
        nav: LauncherNav,
        repeatCount: Int,
    ) {
        val state = viewModel.state.value
        val verticalGames = themeOf(state.theme).verticalGames
        navigate(LauncherNavigation.move(nav, state.openBlock != null, verticalGames, state.selectedGame), repeatCount)
    }

    /** Arrasto na tela toda: cada passo vale um toque em ◀ ▶ (no PS3 com a coluna aberta, troca de console). */
    private fun swipe(steps: Int) {
        if (searchOpen.value) return
        repeat(abs(steps)) { navigate(LauncherSwipe.nav(steps), repeatCount = 0) }
    }

    private fun navigate(
        move: LauncherMove,
        repeatCount: Int,
    ) {
        when (move) {
            is LauncherMove.System -> viewModel.moveSystem(move.delta)
            is LauncherMove.Game -> viewModel.moveGame(move.delta)
            // Abrir, fechar e trocar de console só no primeiro toque: segurar a seta não sai pulando.
            LauncherMove.Open -> if (repeatCount == 0) viewModel.openSelected()
            LauncherMove.Close -> if (repeatCount == 0) viewModel.closeBlock()
            is LauncherMove.CloseAndSystem ->
                if (repeatCount == 0) {
                    viewModel.closeBlock()
                    viewModel.moveSystem(move.delta)
                }
            LauncherMove.None -> Unit
        }
    }

    private fun handleBack() {
        if (!viewModel.closeBlock()) finish()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // Com a pesquisa aberta, as teclas vão para o campo de texto e a lista.
        if (event.action != KeyEvent.ACTION_DOWN || searchOpen.value) {
            return super.dispatchKeyEvent(event)
        }
        val state = viewModel.state.value
        val inGames = state.openBlock != null
        val nav =
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_BUTTON_L1 -> LauncherNav.LEFT
                KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_BUTTON_R1 -> LauncherNav.RIGHT
                KeyEvent.KEYCODE_DPAD_UP -> LauncherNav.UP
                KeyEvent.KEYCODE_DPAD_DOWN -> LauncherNav.DOWN
                else -> null
            }
        if (nav != null) {
            navigate(nav, event.repeatCount)
            return true
        }
        when (event.keyCode) {
            KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                if (event.repeatCount > 0) return true
                when {
                    viewModel.state.value.isEmpty -> pickFolder()
                    inGames -> viewModel.selectedGame()?.let(::play)
                    else -> viewModel.openSelected()
                }
            }
            KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_ESCAPE -> if (event.repeatCount == 0) handleBack()
            KeyEvent.KEYCODE_BUTTON_Y -> if (event.repeatCount == 0) viewModel.surpriseGame()?.let(::play)
            KeyEvent.KEYCODE_BUTTON_X ->
                if (inGames &&
                    event.repeatCount == 0
                ) {
                    viewModel.selectedGame()?.let(::toggleFavorite)
                }
            // Spec 0018: num jogo, Select abre "Editar jogo"; Start e Menu continuam abrindo as Configurações.
            KeyEvent.KEYCODE_BUTTON_SELECT ->
                if (event.repeatCount == 0) {
                    val game = if (inGames) viewModel.selectedGame() else null
                    if (game != null) editGame(game) else openSettings()
                }
            KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_MENU ->
                if (event.repeatCount == 0) openSettings()
            else -> return super.dispatchKeyEvent(event)
        }
        return true
    }

    override fun activity(): Activity = this

    override fun isBusy(): Boolean = operationInProgress

    @Deprecated("Usado pelo GameLauncher, igual ao MainActivity")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?,
    ) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == BaseGameActivity.REQUEST_PLAY_GAME) {
            CaboRelaunchCover.showIfRelaunching(this, data) // Cartridge (spec 0017)
            GlobalScope.safeLaunch {
                gameLaunchTaskHandler.handleGameFinish(true, this@LauncherActivity, resultCode, data)
            }
        }
    }

    @dagger.Module
    abstract class Module {
        @dagger.Module
        companion object {
            @Provides
            @PerActivity
            @JvmStatic
            fun gameInteractor(
                activity: LauncherActivity,
                retrogradeDb: RetrogradeDatabase,
                shortcutsGenerator: ShortcutsGenerator,
                gameLauncher: GameLauncher,
            ) = GameInteractor(activity, retrogradeDb, false, shortcutsGenerator, gameLauncher)
        }
    }

    companion object {
        const val EXTRA_ROUTE = "cartridge.route"
        const val ROUTE_SETTINGS = "SETTINGS"
        const val ROUTE_EDIT_GAME = "EDIT_GAME"
        const val EXTRA_GAME = "cartridge.game"
    }
}
