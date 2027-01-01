package com.swordfish.lemuroid.app.mobile.feature.launcher

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.shared.library.PendingOperationsMonitor
import com.swordfish.lemuroid.common.preferences.SharedPreferencesProvider
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import kotlin.random.Random

data class LauncherState(
    val blocks: List<LauncherBlock> = emptyList(),
    val selected: Int = 0,
    val openBlockKey: String? = null,
    val selectedGame: Int = 0,
    val tick: Int = 0,
    val palette: LauncherPalette = LauncherPalette.CONSOLE,
    val loaded: Boolean = false,
    /** Arte estilizada de cada console, por nome do [ArtPack] (arquivo baixado ou da pasta `_arte`). */
    val systemArt: Map<String, ArtRef> = emptyMap(),
    val theme: LauncherThemeChoice = LauncherThemeChoice.ARTFLIX,
    /** Se a preferência de tema já foi lida (antes disso a tela não desenha nada, para não piscar o tema errado). */
    val themeLoaded: Boolean = false,
    /** Wallpapers baixados (temas PS5 e PS3), por nome do [ArtPack] (mais o padrão). */
    val wallpapers: Map<String, ArtRef> = emptyMap(),
    /** Fundos escolhidos pela pessoa no app (Configurações › Fundo dos consoles), por nome do [ArtPack]. */
    val chosenWallpapers: Map<String, ArtRef> = emptyMap(),
    /** Indexação da pasta de jogos em andamento (a tela vazia mostra "Procurando jogos…"). */
    val scanning: Boolean = false,
    /** Fundos que vêm no APK, por nome do [ArtPack]: hoje só a arte dos Favoritos ([FavoritesArt]). */
    val bundledWallpapers: Map<String, ArtRef> = emptyMap(),
    /** Há controle conectado: o rodapé mostra os botões do controle em vez dos botões de toque. */
    val gamepad: Boolean = false,
) {
    val isEmpty: Boolean get() = loaded && blocks.isEmpty()

    val openBlock: LauncherBlock? get() = openBlockKey?.let { key -> blocks.firstOrNull { it.key == key } }

    val selectedBlock: LauncherBlock? get() = blocks.getOrNull(selected)

    fun artOf(block: LauncherBlock?): ArtRef? = block?.let(ArtPack::name)?.let(systemArt::get)

    /**
     * Fundo do bloco nos temas: o escolhido no app › o da pasta `_arte` (em [systemArt]) › o do APK › o baixado ›
     * o padrão. Quem desenha chama [ArtRef.forScreen] para a versão em pé.
     */
    fun wallpaperOf(block: LauncherBlock?): ArtRef? =
        Wallpapers.pick(block?.let(ArtPack::name), wallpapers, systemArt, chosenWallpapers, bundledWallpapers)

    fun hasChosenWallpaper(block: LauncherBlock?): Boolean = block?.let(ArtPack::name) in chosenWallpapers
}

/**
 * Estado do launcher, igual para os três temas (spec 0002 e 0011): junta os jogos do banco em blocos
 * (★ Favoritos e um por console), a Paleta escolhida, se a busca de jogos está rodando, as artes e os
 * wallpapers dos consoles (baixa os que faltam) e os favoritos marcados na tela.
 * Como funciona: docs/arquitetura/launcher.md.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LauncherViewModel(
    db: RetrogradeDatabase,
    prefs: SharedPreferencesProvider,
    private val appContext: Context,
) : ViewModel() {
    private val ui = MutableStateFlow(LauncherState(bundledWallpapers = FavoritesArt.wallpapers(appContext.packageName)))
    private val wallpaperWrites = Mutex()
    private val favorites = FavoriteToggles()
    private val artReloads = MutableStateFlow(0)
    val state: StateFlow<LauncherState> = ui

    init {
        val paletteKey = appContext.getString(R.string.pref_key_launcher_palette)
        val palettes: Flow<String> =
            flow { emitAll(prefs.getFlow().getString(paletteKey, LauncherPalette.CONSOLE.key).asFlow()) }

        viewModelScope.launch {
            combine(db.gameDao().selectAllFlow(), palettes) { games, palette ->
                Triple(
                    games,
                    // Cartridge: jogo de PICO-8 de vários cartuchos aparece uma vez só.
                    buildBlocks(Pico8Carts.visible(games)) { appContext.getString(it.titleResId) },
                    LauncherPalette.parse(palette),
                )
            }.flowOn(Dispatchers.IO)
                .collect { (games, blocks, palette) ->
                    favorites.sync(games)
                    ui.update { it.withBlocks(blocks, palette) }
                }
        }

        viewModelScope.launch {
            PendingOperationsMonitor(appContext)
                .isDirectoryScanInProgress()
                .collect { scanning -> ui.update { it.copy(scanning = scanning) } }
        }

        val artKey = appContext.getString(R.string.pref_key_launcher_art)
        val styles: Flow<ArtStyle> =
            flow { emitAll(prefs.getFlow().getString(artKey, ArtStyle.NONE.key).asFlow()) }
                .map(ArtStyle::parse)
                .distinctUntilChanged()

        viewModelScope.launch(Dispatchers.IO) {
            styles.collect { style ->
                ArtPackWork.cancelOthers(appContext, style)
                if (style != ArtStyle.NONE && ArtPackFiles.isIncomplete(appContext, style)) {
                    ArtPackWork.enqueue(appContext, style)
                } else {
                    ArtPackFiles.keepOnly(appContext, style)
                }
            }
        }

        viewModelScope.launch {
            val workChanges = styles.flatMapLatest { ArtPackWork.infos(appContext, it) }
            combine(styles, workChanges, artReloads) { style, _, _ -> style }
                .mapLatest { style ->
                    ArtPack.merge(ArtPackFiles.downloaded(appContext, style), ArtPackFiles.custom(appContext))
                }.flowOn(Dispatchers.IO)
                .collect { art -> ui.update { it.copy(systemArt = art) } }
        }

        val themeKey = appContext.getString(R.string.pref_key_launcher_theme)
        val themes: Flow<LauncherThemeChoice> =
            flow { emitAll(prefs.getFlow().getString(themeKey, LauncherThemeChoice.ARTFLIX.key).asFlow()) }
                .map(LauncherThemeChoice::parse)
                .distinctUntilChanged()

        viewModelScope.launch(Dispatchers.IO) {
            themes.collect { theme ->
                ui.update { it.copy(theme = theme, themeLoaded = true) }
                when {
                    !theme.usesWallpapers -> WallpaperWork.cancel(appContext)
                    WallpaperFiles.isIncomplete(appContext) -> WallpaperWork.enqueue(appContext)
                }
            }
        }

        viewModelScope.launch {
            combine(themes, WallpaperWork.infos(appContext), artReloads) { theme, _, _ -> theme }
                .mapLatest { theme ->
                    if (theme.usesWallpapers) WallpaperFiles.downloaded(appContext) else emptyMap()
                }.flowOn(Dispatchers.IO)
                .collect { walls -> ui.update { it.copy(wallpapers = walls) } }
        }

        viewModelScope.launch {
            artReloads
                .mapLatest { ChosenWallpapers.load(ChosenWallpapers.dir(appContext)) }
                .flowOn(Dispatchers.IO)
                .collect { chosen -> ui.update { it.copy(chosenWallpapers = chosen) } }
        }

        viewModelScope.launch {
            while (true) {
                delay(ART_INTERVAL_MS)
                ui.update { it.copy(tick = it.tick + 1) }
            }
        }
    }

    /** Relê as artes (ex.: ao voltar para o app, a pasta `_arte` pode ter mudado). */
    fun reloadArt() = artReloads.update { it + 1 }

    /** Resultado da pesquisa: abre o console do jogo, com ele selecionado. */
    fun jumpTo(hit: SearchHit) = ui.update { it.jumpTo(hit) }

    fun setGamepad(connected: Boolean) = ui.update { it.copy(gamepad = connected) }

    /** Guarda a imagem escolhida na galeria como fundo do console [name] e recarrega. */
    fun chooseWallpaper(
        name: String,
        image: android.net.Uri,
    ) = viewModelScope.launch(Dispatchers.IO) {
        // Uma cópia por vez: duas escolhas seguidas terminam na ordem em que foram feitas.
        wallpaperWrites.withLock {
            runCatching {
                val input = checkNotNull(appContext.contentResolver.openInputStream(image)) { "Imagem indisponível" }
                ChosenWallpapers.save(ChosenWallpapers.dir(appContext), name, input)
            }.onFailure { Timber.w(it, "Não foi possível trocar o fundo de %s", name) }
        }
        reloadArt()
    }

    /** Volta ao fundo padrão do console [name]. */
    fun resetWallpaper(name: String) =
        viewModelScope.launch(Dispatchers.IO) {
            wallpaperWrites.withLock { ChosenWallpapers.remove(ChosenWallpapers.dir(appContext), name) }
            reloadArt()
        }

    fun moveSystem(delta: Int) =
        ui.update { if (it.blocks.isEmpty()) it else it.copy(selected = wrap(it.selected + delta, it.blocks.size)) }

    fun selectSystem(index: Int) = ui.update { if (index !in it.blocks.indices) it else it.copy(selected = index) }

    fun openSelected() =
        ui.update { s -> s.selectedBlock?.let { s.copy(openBlockKey = it.key, selectedGame = 0) } ?: s }

    fun closeBlock(): Boolean {
        val wasOpen = ui.value.openBlock != null
        ui.update { it.copy(openBlockKey = null, selectedGame = 0) }
        return wasOpen
    }

    fun moveGame(delta: Int) =
        ui.update { s ->
            val size = s.openBlock?.games?.size ?: 0
            if (size == 0) s else s.copy(selectedGame = wrap(s.selectedGame + delta, size))
        }

    fun selectGame(index: Int) =
        ui.update { s ->
            if (index !in
                (s.openBlock?.games?.indices ?: IntRange.EMPTY)
            ) {
                s
            } else {
                s.copy(selectedGame = index)
            }
        }

    /** Valor de favorito a gravar ao apertar X, mesmo que a lista ainda não tenha atualizado. */
    fun nextFavorite(game: Game): Boolean = favorites.next(game)

    fun selectedGame(): Game? = ui.value.let { s -> s.openBlock?.games?.getOrNull(s.selectedGame) }

    /** Jogo sorteado do bloco aberto; sem bloco aberto, de toda a biblioteca. */
    fun surpriseGame(): Game? {
        val s = ui.value
        val pool = s.openBlock?.games ?: s.blocks.filterIsInstance<LauncherBlock.System>().flatMap { it.games }
        return surprise(pool, Random.Default)
    }

    class Factory(
        private val db: RetrogradeDatabase,
        private val prefs: SharedPreferencesProvider,
        private val appContext: Context,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = LauncherViewModel(db, prefs, appContext) as T
    }

    companion object {
        const val ART_INTERVAL_MS = 4000L
    }
}

/**
 * Aplica uma lista nova mantendo a seleção no mesmo bloco e no mesmo jogo,
 * e fechando o bloco aberto se ele sumiu.
 */
internal fun LauncherState.withBlocks(
    blocks: List<LauncherBlock>,
    palette: LauncherPalette,
): LauncherState {
    val openKey = openBlockKey?.takeIf { key -> blocks.any { it.key == key } }
    val openGames = openKey?.let { key -> blocks.first { it.key == key }.games }.orEmpty()
    val gameId = openBlock?.games?.getOrNull(selectedGame)?.id
    val sameGame = openGames.indexOfFirst { it.id == gameId }
    return copy(
        blocks = blocks,
        selected = reselect(selectedBlock?.key, selected, blocks),
        openBlockKey = openKey,
        selectedGame =
            when {
                openGames.isEmpty() -> 0
                sameGame >= 0 -> sameGame
                else -> selectedGame.coerceIn(0, openGames.size - 1)
            },
        palette = palette,
        loaded = true,
    )
}
