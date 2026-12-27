package com.swordfish.lemuroid.app.mobile.feature.launcher

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.LemuroidScaffold
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.LemuroidTheme
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsMenuLink
import com.swordfish.lemuroid.common.preferences.SharedPreferencesProvider
import com.swordfish.lemuroid.lib.android.RetrogradeComponentActivity
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import javax.inject.Inject

/**
 * Configurações › Fundo dos consoles (spec 0011): escolher na galeria o fundo de cada console, ou voltar
 * ao padrão. Antes ficava no menu ☰ do launcher, só para o console selecionado (spec 0008).
 */
class WallpaperSettingsActivity : RetrogradeComponentActivity() {
    @Inject
    lateinit var retrogradeDb: RetrogradeDatabase

    @Inject
    lateinit var sharedPreferences: SharedPreferencesProvider

    private val viewModel: LauncherViewModel by viewModels {
        LauncherViewModel.Factory(retrogradeDb, sharedPreferences, applicationContext)
    }

    /** Console que recebe a imagem da galeria. Fica no estado salvo: o Android pode encerrar o app nesse meio-tempo. */
    private var target: String? = null

    private val pickWallpaper =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { image ->
            val name = target
            if (image != null && name != null) viewModel.chooseWallpaper(name, image)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        target = savedInstanceState?.getString(STATE_TARGET)
        setContent {
            LemuroidTheme {
                val state by viewModel.state.collectAsState()
                LemuroidScaffold(
                    title = { Text(stringResource(R.string.cartridge_settings_wallpapers)) },
                    navigationIcon = {
                        IconButton(onClick = ::finish) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        }
                    },
                ) { padding ->
                    Column(Modifier.padding(padding).verticalScroll(rememberScrollState())) {
                        WallpaperTargets.of(state.blocks).forEach { WallpaperRow(state, it) }
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_TARGET, target)
    }

    @Composable
    private fun WallpaperRow(
        state: LauncherState,
        item: WallpaperTarget,
    ) {
        val chosen = state.hasChosenWallpaper(item.block)
        LemuroidSettingsMenuLink(
            icon = { Thumbnail(state.wallpaperOf(item.block)) },
            title = { Text(item.title) },
            subtitle = {
                val label = if (chosen) R.string.cartridge_wallpaper_chosen else R.string.cartridge_wallpaper_default
                Text(stringResource(label))
            },
            action =
                if (chosen) {
                    {
                        TextButton(onClick = { viewModel.resetWallpaper(item.name) }) {
                            Text(stringResource(R.string.cartridge_wallpaper_reset))
                        }
                    }
                } else {
                    null
                },
            onClick = {
                target = item.name
                pickWallpaper.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
        )
    }

    @Composable
    private fun Thumbnail(art: ArtRef?) {
        if (art == null) return
        AsyncImage(
            model =
                ImageRequest
                    .Builder(LocalContext.current)
                    .data(art.uri)
                    .memoryCacheKey(art.cacheKey)
                    .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.width(72.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(6.dp)),
        )
    }

    companion object {
        private const val STATE_TARGET = "cartridge.wallpaperTarget"

        fun open(context: Context) = context.startActivity(Intent(context, WallpaperSettingsActivity::class.java))
    }
}
