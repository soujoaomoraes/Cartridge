package com.swordfish.lemuroid.app.mobile.feature.editgame

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import androidx.paging.map
import com.swordfish.lemuroid.app.mobile.feature.launcher.GameFolderArt
import com.swordfish.lemuroid.app.mobile.feature.launcher.GameScreenArt
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherArt
import com.swordfish.lemuroid.common.paging.buildFlowPaging
import com.swordfish.lemuroid.lib.library.LemuroidLibrary
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.metadata.libretrodb.LibretroDBMetadataProvider
import com.swordfish.lemuroid.metadata.libretrodb.db.entity.LibretroRom
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.Serializable
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class, SavedStateHandleSaveableApi::class)
class EditGameViewModel(
    savedState: SavedStateHandle,
    private val game: Game,
    private val library: LemuroidLibrary,
    private val provider: LibretroDBMetadataProvider,
    private val screenArt: GameScreenArt? = null, // Cartridge (spec 0018): a imagem do jogo
    private val folderArt: GameFolderArt? = null, // Cartridge (spec 0018): a pasta _arte/jogos
) : ViewModel() {
    data class UiState(
        val choosingGame: Boolean = false,
        val confirmingDiscard: Boolean = false,
        val busy: Boolean = false,
        val shouldDismiss: Boolean = false,
    ) : Serializable

    private val mutableState =
        savedState.getMutableStateFlow("state", UiState()).apply {
            value = value.copy(busy = false, shouldDismiss = false)
        }
    val state = mutableState.asStateFlow()
    val title by savedState.saveable(saver = TextFieldState.Saver) {
        TextFieldState(game.title)
    }
    val developer by savedState.saveable(saver = TextFieldState.Saver) {
        TextFieldState(game.developer.orEmpty())
    }

    var coverFrontUrl by savedState.saveable { mutableStateOf(game.coverFrontUrl) }

    var pickedImage by savedState.saveable { mutableStateOf<String?>(null) }

    val gameWithArtwork: Game
        get() = game.copy(coverFrontUrl = pickedImage ?: coverFrontUrl)

    // Cartridge (spec 0018): a imagem do jogo (a grande, em tela cheia no launcher), escolhida à parte.
    var pickedScreenImage by savedState.saveable { mutableStateOf<String?>(null) }
    var screenImageReset by savedState.saveable { mutableStateOf(false) }

    // Cartridge (spec 0018): "Voltar ao original" também tira a capa da pasta _arte/jogos ao salvar.
    var folderCoverReset by savedState.saveable { mutableStateOf(false) }

    /** As artes da pasta `_arte/jogos`; a tela as observa. */
    val folderImages = folderArt?.art

    /** Se o que se escolhe aqui vai para a pasta `_arte/jogos` (o app tem permissão de escrita nela). */
    val writesToFolder: Boolean by lazy { runCatching { folderArt?.canWrite() == true }.getOrDefault(false) }

    private fun folderOf(folder: Map<String, GameFolderArt.Art>): GameFolderArt.Art? {
        val art = folder[GameFolderArt.keyOf(game.fileName)] ?: return null
        if (!writesToFolder) return art // sem escrita, a arte da pasta não sai daqui (só pelo PC)
        return art.copy(
            cover = art.cover.takeUnless { folderCoverReset },
            screen = art.screen.takeUnless { screenImageReset },
        )
    }

    /** O jogo como aparece agora, com a capa da pasta quando não há outra escolhida no app. */
    fun coverPreview(folder: Map<String, GameFolderArt.Art>): Game =
        gameWithArtwork.copy(
            coverFrontUrl = pickedImage ?: LauncherArt.coverUrl(coverFrontUrl, folderOf(folder)?.cover),
        )

    /** O que aparece como imagem do jogo agora: a escolhida › a guardada › a `-tela` da pasta › a do libretro. */
    fun screenImage(
        saved: Map<Int, String>,
        folder: Map<String, GameFolderArt.Art> = emptyMap(),
    ): List<String> {
        val kept = if (screenImageReset) null else saved[game.id]
        return LauncherArt.bigArt(gameWithArtwork.coverFrontUrl, pickedScreenImage ?: kept, folderOf(folder))
    }

    fun hasCustomScreenImage(
        saved: Map<Int, String>,
        folder: Map<String, GameFolderArt.Art> = emptyMap(),
    ): Boolean =
        pickedScreenImage != null ||
            (!screenImageReset && (saved.containsKey(game.id) || (writesToFolder && folderOf(folder)?.screen != null)))

    /** As imagens guardadas; a tela as observa para se atualizar quando a pasta termina de ser lida. */
    val savedScreenImages = screenArt?.images

    init {
        viewModelScope.launch { screenArt?.load() }
        viewModelScope.launch { folderArt?.load() }
    }

    fun pickScreenImage(uri: String) {
        pickedScreenImage = uri
        screenImageReset = false
    }

    fun resetScreenImage() {
        pickedScreenImage = null
        screenImageReset = true
    }

    val hasUnsavedChanges: Boolean
        get() {
            return sequenceOf(
                title.text.toString() != game.title,
                developer.text.toString() != game.developer.orEmpty(),
                coverFrontUrl != game.coverFrontUrl,
                pickedImage != null,
                pickedScreenImage != null, // Cartridge (spec 0018)
                screenImageReset && screenArt?.images?.value?.containsKey(game.id) == true,
                screenImageReset && hasFolderArt(screen = true),
                folderCoverReset && hasFolderArt(screen = false),
            ).any { it }
        }

    val query by savedState.saveable(saver = TextFieldState.Saver) { TextFieldState() }

    val candidates =
        snapshotFlow { query.text.toString() }
            .debounce(250.milliseconds)
            .flatMapLatest { query ->
                buildFlowPaging(30, viewModelScope) {
                    provider.searchGames(game.systemId, query)
                }
            }.map { page -> page.map(::toGame) }

    private fun toGame(rom: LibretroRom): Game {
        val metadata = provider.convertToGameMetadata(rom)
        return game.copy(
            id = rom.id,
            title = metadata.name.orEmpty(),
            developer = metadata.developer,
            coverFrontUrl = metadata.thumbnail,
        )
    }

    private fun hasFolderArt(screen: Boolean): Boolean {
        if (!writesToFolder) return false
        val art = folderArt?.art?.value?.get(GameFolderArt.keyOf(game.fileName)) ?: return false
        return if (screen) art.screen != null else art.cover != null
    }

    fun pickImage(uri: String) {
        pickedImage = uri
        folderCoverReset = false // Cartridge (spec 0018)
    }

    fun showDatabase(show: Boolean) {
        mutableState.update { it.copy(choosingGame = show) }
    }

    fun requestDismiss() {
        if (state.value.busy || state.value.shouldDismiss) return
        if (hasUnsavedChanges) {
            mutableState.update { it.copy(confirmingDiscard = true) }
        } else {
            mutableState.update { it.copy(shouldDismiss = true) }
        }
    }

    fun keepEditing() {
        mutableState.update { it.copy(confirmingDiscard = false) }
    }

    fun discardChanges() {
        if (state.value.busy || state.value.shouldDismiss) return
        keepEditing()
        mutableState.update { it.copy(shouldDismiss = true) }
    }

    fun chooseGame(game: Game) {
        title.setTextAndPlaceCursorAtEnd(game.title)
        developer.setTextAndPlaceCursorAtEnd(game.developer.orEmpty())
        coverFrontUrl = game.coverFrontUrl
        pickedImage = null
        showDatabase(false)
    }

    fun restoreDefaults() {
        if (state.value.busy) return
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                chooseGame(library.resolveDefaultGame(game))
                resetScreenImage() // Cartridge (spec 0018)
                folderCoverReset = true // Cartridge (spec 0018): a capa da pasta também sai
            } catch (exception: Exception) {
                Timber.e(exception, "Could not restore game defaults")
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }

    fun save() {
        val current = state.value
        if (current.busy || current.shouldDismiss || title.text.isBlank()) return
        val updatedGame =
            game.copy(
                title = title.text.toString(),
                developer = developer.text.toString(),
                coverFrontUrl = coverFrontUrl,
            )
        val image = pickedImage?.toUri()
        val screenImage = pickedScreenImage?.toUri()
        val resetScreen = screenImageReset
        val resetFolderCover = folderCoverReset
        val folder = folderArt?.takeIf { writesToFolder }
        // Formato que a pasta não lê (GIF, HEIC...): essa imagem fica no app, como antes.
        val coverFolder = folder?.takeIf { image != null && it.extensionFor(image) != null }
        val screenFolder = folder?.takeIf { screenImage != null && it.extensionFor(screenImage) != null } ?: folder?.takeIf { screenImage == null }
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                // Cartridge (spec 0018): as imagens primeiro; se falharem, o banco não muda (a imagem do
                // jogo pode já ter mudado se só a capa falhar).
                saveScreenImage(screenFolder, screenImage, resetScreen)
                // Cartridge (spec 0018): com permissão, a capa escolhida vai para a pasta _arte/jogos, e a do
                // banco volta a ser a do libretro (uma capa guardada no app venceria a da pasta).
                var draft = updatedGame
                var appImage = image
                if (coverFolder != null && image != null) {
                    coverFolder.write(game, screen = false, source = image)
                    appImage = null
                    if (draft.coverFrontUrl?.startsWith("file:") == true) {
                        val original = runCatching { library.resolveDefaultGame(game).coverFrontUrl }.getOrNull()
                        draft = draft.copy(coverFrontUrl = original)
                    }
                } else if (folder != null && resetFolderCover) {
                    folder.delete(game, screen = false)
                }
                library.updateGamePresentation(game, draft, appImage)
                mutableState.update { it.copy(shouldDismiss = true) }
            } catch (exception: Exception) {
                Timber.e(exception, "Could not save game")
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }

    // Cartridge (spec 0018): a imagem do jogo vai para a pasta _arte/jogos se der; senão, fica no app.
    private suspend fun saveScreenImage(
        folder: GameFolderArt?,
        picked: android.net.Uri?,
        reset: Boolean,
    ) {
        when {
            picked != null && folder != null -> {
                folder.write(game, screen = true, source = picked)
                screenArt?.reset(game.id)
            }
            picked != null -> screenArt?.import(game.id, picked)
            reset -> {
                screenArt?.reset(game.id)
                folder?.delete(game, screen = true)
            }
        }
    }

    class Factory(
        private val savedState: SavedStateHandle,
        private val game: Game,
        private val library: LemuroidLibrary,
        private val provider: LibretroDBMetadataProvider,
        private val screenArt: GameScreenArt? = null, // Cartridge (spec 0018)
        private val folderArt: GameFolderArt? = null, // Cartridge (spec 0018)
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            EditGameViewModel(savedState, game, library, provider, screenArt, folderArt) as T
    }
}
