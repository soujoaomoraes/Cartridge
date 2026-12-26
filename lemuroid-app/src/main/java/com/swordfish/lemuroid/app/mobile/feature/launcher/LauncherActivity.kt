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
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.mobile.feature.launcher.artflix.ArtflixTheme
import com.swordfish.lemuroid.app.mobile.feature.launcher.ps3.Ps3Theme
import com.swordfish.lemuroid.app.mobile.feature.launcher.ps5.Ps5Theme
import com.swordfish.lemuroid.app.mobile.feature.main.MainActivity
import com.swordfish.lemuroid.app.mobile.feature.shortcuts.ShortcutsGenerator
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.LemuroidAlertDialog
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.LemuroidTheme
import com.swordfish.lemuroid.app.shared.GameInteractor
import com.swordfish.lemuroid.app.shared.game.BaseGameActivity
import com.swordfish.lemuroid.app.shared.game.GameLauncher
import com.swordfish.lemuroid.app.shared.library.PendingOperationsMonitor
import com.swordfish.lemuroid.app.shared.main.BusyActivity
import com.swordfish.lemuroid.app.shared.main.GameLaunchTaskHandler
import com.swordfish.lemuroid.common.coroutines.safeLaunch
import com.swordfish.lemuroid.common.preferences.SharedPreferencesProvider
import com.swordfish.lemuroid.lib.android.RetrogradeComponentActivity
import com.swordfish.lemuroid.lib.injection.PerActivity
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import dagger.Provides
import de.charlex.compose.material3.HtmlText
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Tela inicial do Cartridge: launcher deitado em carrossel. A biblioteca antiga abre pelo menu ☰. */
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

    private val viewModel: LauncherViewModel by viewModels {
        LauncherViewModel.Factory(retrogradeDb, sharedPreferences, applicationContext)
    }

    private val menuOpen = mutableStateOf(false)
    private val aboutOpen = mutableStateOf(false)

    /**
     * Console que recebe a imagem escolhida na galeria (menu › "Trocar fundo deste console"). Fica no
     * estado salvo: o Android pode encerrar o app enquanto a galeria está aberta.
     */
    private var wallpaperTarget: String? = null

    private val pickWallpaper =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { image ->
            val name = wallpaperTarget
            if (image != null && name != null) viewModel.chooseWallpaper(name, image)
        }

    /** Indexação, download de núcleos ou save sync em andamento: o GameInteractor não abre jogo. */
    @Volatile
    private var operationInProgress = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        wallpaperTarget = savedInstanceState?.getString(STATE_WALLPAPER_TARGET)
        useCutoutArea()
        hideSystemBars()

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = handleBack()
            },
        )

        lifecycleScope.launch {
            PendingOperationsMonitor(applicationContext).anyOperationInProgress().collect { operationInProgress = it }
        }

        setContent {
            LemuroidTheme {
                val state by viewModel.state.collectAsState()
                val actions = remember { buildActions() }
                if (!state.themeLoaded) return@LemuroidTheme
                val theme = themeOf(state.theme)
                if (state.openBlock != null) theme.Games(state, actions) else theme.Systems(state, actions)
                AboutDialog()
            }
        }
    }

    private fun themeOf(choice: LauncherThemeChoice): LauncherTheme =
        when (choice) {
            LauncherThemeChoice.ARTFLIX -> ArtflixTheme
            LauncherThemeChoice.PS5 -> Ps5Theme
            LauncherThemeChoice.PS3 -> Ps3Theme
        }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_WALLPAPER_TARGET, wallpaperTarget)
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
            onMenu = { menuOpen.value = true },
            onBack = ::handleBack,
            onClose = { viewModel.closeBlock() },
            onFavorite = ::toggleFavorite,
            onSurprise = { viewModel.surpriseGame()?.let(::play) },
            onPickFolder = { openLibrary(ROUTE_HOME) },
            onSettings = { openLibrary(ROUTE_SETTINGS) },
            menuContent = { LauncherMenu() },
        )

    @Composable
    private fun LauncherMenu() {
        DropdownMenu(expanded = menuOpen.value, onDismissRequest = { menuOpen.value = false }) {
            MenuItem(R.string.launcher_menu_library) { openLibrary(ROUTE_HOME) }
            MenuItem(R.string.launcher_menu_search) { openLibrary(ROUTE_SEARCH) }
            MenuItem(R.string.launcher_menu_settings) { openLibrary(ROUTE_SETTINGS) }
            WallpaperItems()
            MenuItem(R.string.launcher_menu_about) { aboutOpen.value = true }
        }
    }

    /** Só nos temas com wallpaper: trocar o fundo do console selecionado e voltar ao padrão. */
    @Composable
    private fun WallpaperItems() {
        val state by viewModel.state.collectAsState()
        if (!state.theme.usesWallpapers) return
        val block = state.selectedBlock
        val name = block?.let(ArtPack::name) ?: return
        MenuItem(R.string.launcher_menu_wallpaper) {
            wallpaperTarget = name
            pickWallpaper.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        if (state.hasChosenWallpaper(block)) {
            MenuItem(R.string.launcher_menu_wallpaper_reset) { viewModel.resetWallpaper(name) }
        }
    }

    @Composable
    private fun MenuItem(
        label: Int,
        onClick: () -> Unit,
    ) = DropdownMenuItem(
        text = { Text(stringResource(label)) },
        onClick = {
            menuOpen.value = false
            onClick()
        },
    )

    @Composable
    private fun AboutDialog() {
        if (!aboutOpen.value) return
        val message =
            remember {
                val systemFolders = SystemID.entries.joinToString(", ") { "<i>${it.dbname}</i>" }
                getString(R.string.lemuroid_help_content).replace("\$SYSTEMS", systemFolders) +
                    getString(R.string.cartridge_credits)
            }
        LemuroidAlertDialog(
            text = { HtmlText(text = message) },
            onDismissRequest = { aboutOpen.value = false },
            confirmButton = { },
        )
    }

    private fun play(game: Game) = gameInteractor.onGamePlay(game)

    private fun toggleFavorite(game: Game) = gameInteractor.onFavoriteToggle(game, viewModel.nextFavorite(game))

    private fun openLibrary(route: String) {
        startActivity(Intent(this, MainActivity::class.java).putExtra(EXTRA_ROUTE, route))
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
        if (event.action != KeyEvent.ACTION_DOWN || menuOpen.value || aboutOpen.value) {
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
            val verticalGames = themeOf(state.theme).verticalGames
            navigate(LauncherNavigation.move(nav, inGames, verticalGames, state.selectedGame), event.repeatCount)
            return true
        }
        when (event.keyCode) {
            KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                if (event.repeatCount > 0) return true
                when {
                    viewModel.state.value.isEmpty -> openLibrary(ROUTE_HOME)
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
            KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_MENU -> menuOpen.value = true
            KeyEvent.KEYCODE_BUTTON_SELECT -> if (event.repeatCount == 0) openLibrary(ROUTE_SETTINGS)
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
        private const val STATE_WALLPAPER_TARGET = "cartridge.wallpaperTarget"
        const val ROUTE_HOME = "HOME"
        const val ROUTE_SEARCH = "SEARCH"
        const val ROUTE_SETTINGS = "SETTINGS"
    }
}
