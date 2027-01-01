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

    /** O que aparece como imagem do jogo agora: a escolhida › a guardada ([saved], observada pela tela) › a do libretro. */
    fun screenImage(saved: Map<Int, String>): List<String> {
        val kept = if (screenImageReset) null else saved[game.id]
        return LauncherArt.bigArt(gameWithArtwork.coverFrontUrl, pickedScreenImage ?: kept)
    }

    fun hasCustomScreenImage(saved: Map<Int, String>): Boolean =
        pickedScreenImage != null || (!screenImageReset && saved.containsKey(game.id))

    /** As imagens guardadas; a tela as observa para se atualizar quando a pasta termina de ser lida. */
    val savedScreenImages = screenArt?.images

    init {
        viewModelScope.launch { screenArt?.load() }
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

    fun pickImage(uri: String) {
        pickedImage = uri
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
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                // Cartridge (spec 0018): a imagem do jogo primeiro; se ela falhar, nada fica salvo pela metade.
                if (screenImage != null) screenArt?.import(game.id, screenImage) else if (resetScreen) screenArt?.reset(game.id)
                library.updateGamePresentation(game, updatedGame, image)
                mutableState.update { it.copy(shouldDismiss = true) }
            } catch (exception: Exception) {
                Timber.e(exception, "Could not save game")
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }

    class Factory(
        private val savedState: SavedStateHandle,
        private val game: Game,
        private val library: LemuroidLibrary,
        private val provider: LibretroDBMetadataProvider,
        private val screenArt: GameScreenArt? = null, // Cartridge (spec 0018)
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            EditGameViewModel(savedState, game, library, provider, screenArt) as T
    }
}
