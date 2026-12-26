package com.swordfish.lemuroid.app.mobile.feature.launcher.artflix

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherActions
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherArt
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherBlock
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherCovers
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherState
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherSystems
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherTheme
import com.swordfish.lemuroid.app.mobile.feature.launcher.featuredGame
import com.swordfish.lemuroid.app.mobile.feature.launcher.metaOf
import com.swordfish.lemuroid.app.mobile.feature.launcher.visibleTiles
import com.swordfish.lemuroid.app.mobile.feature.launcher.wrap
import com.swordfish.lemuroid.lib.library.MetaSystemID
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlin.math.roundToInt

/** Tema A: carrossel inspirado no Artflix do ES-DE. */
object ArtflixTheme : LauncherTheme {
    private const val TILE_WIDTH = 190
    private const val TILE_HEIGHT = 132

    @Composable
    override fun Systems(
        state: LauncherState,
        actions: LauncherActions,
    ) {
        if (state.isEmpty || state.blocks.isEmpty()) {
            EmptyLibrary(state, actions)
            return
        }
        val block = state.selectedBlock
        val console = blockColor(block)
        val colors = state.palette.colorsFor(console)
        val featured = block?.let { featuredGame(it, state.tick) }
        val size = state.blocks.size

        ArtflixFrame(
            colors = colors,
            art = LauncherArt.bigArt(featured?.coverFrontUrl),
            artFallback = console,
            sideArt = state.artOf(block),
            icon = { modifier, tint -> BlockIcon(block, modifier, tint) },
            title = blockTitle(block),
            subtitle = blockSubtitle(block),
            progress = (state.selected + 1f) / size,
            count = blockCount(block),
            hints =
                listOf(
                    ArtflixHint("A", stringResource(R.string.launcher_key_open), actions.onOpen),
                    ArtflixHint("Y", stringResource(R.string.launcher_key_surprise), actions.onSurprise),
                ),
            onMenu = actions.onMenu,
            onSettings = actions.onSettings,
            menuContent = actions.menuContent,
        ) { s, artHeight ->
            val stepPx = with(LocalDensity.current) { s.dp(TILE_WIDTH + ArtflixScale.TILE_GAP).toPx() }
            Box(
                Modifier
                    .padding(top = artHeight - s.dp(10), start = s.dp(ArtflixScale.MARGIN))
                    .fillMaxWidth()
                    .height(s.dp(TILE_HEIGHT * 1.08f))
                    .swipeSteps(stepPx) { delta -> actions.onSelectSystem(wrap(state.selected + delta, size)) },
            ) {
                visibleTiles(state.selected, size).forEachIndexed { slotIndex, blockIndex ->
                    key(blockIndex) {
                        val x = animatedSlotX(slotIndex * stepPx, stepPx)
                        val tile = state.blocks[blockIndex]
                        val isSelected = blockIndex == state.selected
                        SystemTile(
                            block = tile,
                            // Fixa por bloco: só a arte grande alterna (menos imagens pela rede).
                            art = LauncherArt.tileArt(featuredGame(tile, 0)?.coverFrontUrl),
                            selected = isSelected,
                            accent = colors.accent,
                            s = s,
                            modifier =
                                Modifier
                                    .zIndex(if (isSelected) 1f else 0f)
                                    .offset { IntOffset(x.roundToInt(), 0) },
                        ) {
                            if (isSelected) actions.onOpen() else actions.onSelectSystem(blockIndex)
                        }
                    }
                }
            }
        }
    }

    @Composable
    override fun Games(
        state: LauncherState,
        actions: LauncherActions,
    ) {
        val block = state.openBlock
        if (block == null || block.games.isEmpty()) {
            Systems(state, actions)
            return
        }
        val game = block.games.getOrNull(state.selectedGame) ?: block.games.first()
        val meta = metaOf(game)
        val console = meta?.let { metaColor(it) } ?: blockColor(block)
        val colors = state.palette.colorsFor(console)
        val size = block.games.size

        ArtflixFrame(
            colors = colors,
            art = LauncherArt.bigArt(game.coverFrontUrl),
            artFallback = console,
            icon = { modifier, tint -> MetaIcon(meta, modifier, tint) },
            title = game.title,
            subtitle = meta?.let { metaLine(stringResource(it.titleResId), it) } ?: "",
            progress = (state.selectedGame + 1f) / size,
            count = blockCount(block),
            hints =
                listOf(
                    ArtflixHint("A", stringResource(R.string.launcher_key_play)) { actions.onPlay(game) },
                    ArtflixHint("X", stringResource(R.string.launcher_key_favorite)) { actions.onFavorite(game) },
                    ArtflixHint("Y", stringResource(R.string.launcher_key_surprise), actions.onSurprise),
                    ArtflixHint("B", stringResource(R.string.launcher_key_back), actions.onBack),
                ),
            onMenu = actions.onMenu,
            onSettings = actions.onSettings,
            menuContent = actions.menuContent,
        ) { s, artHeight ->
            val (coverWidth, coverHeight) = LauncherCovers.size(LauncherCovers.aspect(block))
            val stepPx = with(LocalDensity.current) { s.dp(coverWidth + ArtflixScale.TILE_GAP).toPx() }
            Box(
                Modifier
                    .padding(top = artHeight - s.dp(28), start = s.dp(ArtflixScale.MARGIN))
                    .fillMaxWidth()
                    .height(s.dp(LauncherCovers.MAX_HEIGHT * 1.08f))
                    .swipeSteps(stepPx) { delta -> actions.onSelectGame(wrap(state.selectedGame + delta, size)) },
            ) {
                visibleTiles(state.selectedGame, size, before = 1, after = 5).forEachIndexed { slotIndex, gameIndex ->
                    key(block.games[gameIndex].id) {
                        val x = animatedSlotX(slotIndex * stepPx, stepPx)
                        val isSelected = gameIndex == state.selectedGame
                        CoverTile(
                            game = block.games[gameIndex],
                            fallback = console,
                            selected = isSelected,
                            accent = colors.accent,
                            s = s,
                            width = coverWidth,
                            height = coverHeight,
                            modifier =
                                Modifier
                                    .align(Alignment.BottomStart)
                                    .zIndex(if (isSelected) 1f else 0f)
                                    .offset { IntOffset(x.roundToInt(), 0) },
                        ) {
                            if (isSelected) actions.onPlay(block.games[gameIndex]) else actions.onSelectGame(gameIndex)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun CoverTile(
        game: Game,
        fallback: Color,
        selected: Boolean,
        accent: Color,
        s: ArtflixScale,
        width: Float,
        height: Float,
        modifier: Modifier,
        onClick: () -> Unit,
    ) {
        val shape = RoundedCornerShape(s.dp(5))
        val cover = LauncherArt.cover(game.coverFrontUrl)
        Box(
            modifier
                .size(s.dp(width), s.dp(height))
                .scale(if (selected) 1.08f else 1f)
                .clip(shape)
                .background(if (cover == null) fallback else Color.Transparent)
                .then(if (selected) Modifier.border(s.dp(4), accent, shape) else Modifier)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (cover != null) {
                AsyncImage(
                    model = cover,
                    contentDescription = game.title,
                    contentScale = ContentScale.Fit,
                    filterQuality = FilterQuality.Low,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = game.title,
                    color = Color.White,
                    fontSize = s.sp(11),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(s.dp(8)),
                )
            }
        }
    }

    @Composable
    private fun EmptyLibrary(
        state: LauncherState,
        actions: LauncherActions,
    ) {
        val colors = state.palette.colorsFor(Color(LauncherSystems.UNKNOWN_COLOR))
        Column(
            Modifier.fillMaxSize().background(colors.background),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (state.loaded) {
                Text(
                    stringResource(R.string.launcher_empty_title),
                    color = colors.ink,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = actions.onPickFolder,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.background,
                        ),
                ) {
                    Text(stringResource(R.string.launcher_empty_action))
                }
            }
        }
    }

    @Composable
    private fun MetaIcon(
        meta: MetaSystemID?,
        modifier: Modifier,
        tint: Color,
    ) {
        if (meta == null) {
            Icon(Icons.Filled.Star, contentDescription = null, tint = tint, modifier = modifier)
        } else {
            Image(
                painter = painterResource(meta.imageResId),
                contentDescription = null,
                colorFilter = ColorFilter.tint(tint),
                modifier = modifier,
            )
        }
    }

    private fun metaColor(meta: MetaSystemID): Color =
        Color(
            LauncherSystems.info(meta)?.color ?: LauncherSystems.UNKNOWN_COLOR,
        )

    private fun metaLine(
        name: String,
        meta: MetaSystemID,
    ): String {
        val info = LauncherSystems.info(meta) ?: return name
        return listOfNotNull(name, info.year?.toString()).joinToString(" · ")
    }

    @Composable
    private fun blockTitle(block: LauncherBlock?): String =
        when (block) {
            is LauncherBlock.Favorites -> stringResource(R.string.launcher_favorites)
            is LauncherBlock.System -> block.title
            null -> ""
        }

    @Composable
    private fun blockSubtitle(block: LauncherBlock?): String =
        when (block) {
            is LauncherBlock.Favorites -> stringResource(R.string.launcher_favorites_subtitle)
            is LauncherBlock.System -> {
                val info = LauncherSystems.info(block.meta)
                listOfNotNull(info?.manufacturer, info?.year?.toString()).joinToString(" · ")
            }
            null -> ""
        }

    @Composable
    private fun blockCount(block: LauncherBlock?): String {
        val n = block?.games?.size ?: 0
        return when (block) {
            is LauncherBlock.Favorites -> pluralStringResource(R.plurals.launcher_favorites_count, n, n)
            else -> pluralStringResource(R.plurals.launcher_games_count, n, n)
        }
    }
}
