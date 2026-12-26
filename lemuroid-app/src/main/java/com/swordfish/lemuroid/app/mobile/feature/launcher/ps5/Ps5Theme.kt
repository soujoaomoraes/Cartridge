package com.swordfish.lemuroid.app.mobile.feature.launcher.ps5

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.mobile.feature.launcher.ArtRef
import com.swordfish.lemuroid.app.mobile.feature.launcher.ConsoleFont
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherActions
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherArt
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherBlock
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherCovers
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherState
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherSystems
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherTheme
import com.swordfish.lemuroid.app.mobile.feature.launcher.artflix.ArtflixScale
import com.swordfish.lemuroid.app.mobile.feature.launcher.artflix.BlockIcon
import com.swordfish.lemuroid.app.mobile.feature.launcher.artflix.FallbackImage
import com.swordfish.lemuroid.app.mobile.feature.launcher.artflix.animatedSlotX
import com.swordfish.lemuroid.app.mobile.feature.launcher.artflix.blockColor
import com.swordfish.lemuroid.app.mobile.feature.launcher.artflix.swipeSteps
import com.swordfish.lemuroid.app.mobile.feature.launcher.consoleNameSize
import com.swordfish.lemuroid.app.mobile.feature.launcher.visibleTiles
import com.swordfish.lemuroid.app.mobile.feature.launcher.wrap
import com.swordfish.lemuroid.lib.library.db.entity.Game
import java.util.Date
import kotlin.math.roundToInt

/**
 * Tema B: estilo PS5. Uma tela com dois andares: ícones dos consoles em cima e capas embaixo.
 * [Systems] é o foco nos consoles (fundo = wallpaper do console); [Games] é o foco nos jogos
 * (fundo = tela do jogo). Medidas do mockup em 960×540 dp. Spec: docs/specs/0004-tema-b-ps5.md.
 */
object Ps5Theme : LauncherTheme {
    private const val MARGIN = 38
    private const val ICON_SMALL = 56
    private const val ICON_BIG = 92
    private const val ICON_GAP = 12
    private const val TOP_RIGHT_WIDTH = 190
    private const val COVER_SCALE = 0.8f
    private const val COVER_GAP = 14
    private const val COVER_GROW = 1.15f
    private const val CONSOLE_NAME_SIZE = 64f
    private const val INFO_WIDTH = 480
    private const val WALLPAPER_ASPECT = 1160f / 1080f
    private const val BAR_HEIGHT = 40
    private const val PORTRAIT_ICONS_TOP = 70
    private const val PORTRAIT_ART_TOP = 205
    private const val GAME_ART_ASPECT = 4f / 3f

    @Composable
    override fun Systems(
        state: LauncherState,
        actions: LauncherActions,
    ) {
        if (state.isEmpty || state.blocks.isEmpty()) {
            EmptyLibrary(state, actions)
            return
        }
        val block = state.selectedBlock ?: return
        Screen(state, actions, block, focusOnGames = false)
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
        Screen(state, actions, block, focusOnGames = true)
    }

    @Composable
    private fun Screen(
        state: LauncherState,
        actions: LauncherActions,
        block: LauncherBlock,
        focusOnGames: Boolean,
    ) {
        val console = blockColor(block)
        val game = if (focusOnGames) block.games.getOrNull(state.selectedGame) ?: block.games.first() else null

        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
            val s = ArtflixScale.of(maxWidth.value, maxHeight.value)
            // Em pé: relógio e botões numa linha só deles, ícones logo abaixo e a imagem numa faixa no alto.
            val portrait = ArtflixScale.isPortrait(maxWidth.value, maxHeight.value)
            // A faixa da imagem começa abaixo dos ícones, que ficam abaixo do recorte da câmera.
            val cutoutTop = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
            val artTop = cutoutTop + s.dp(PORTRAIT_ART_TOP)
            if (game == null) {
                Wallpaper(state.wallpaperOf(block), console, portrait, artTop)
            } else {
                GameArt(game, console, portrait, artTop)
            }
            Shade(portrait)
            BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout)) {
                // Largura disponível em dp do mockup.
                val refWidth = s.ref(maxWidth.value)
                IconRow(state, actions, focusOnGames, refWidth, portrait, s)
                TopRight(state, actions, s)
                Info(block, game, actions, s)
                Covers(state, actions, block, focusOnGames, console, refWidth, s)
                Bar(state, block, focusOnGames, portrait, actions, s)
            }
        }
    }

    /**
     * Wallpaper do console: altura toda, encostado à direita, com a borda esquerda sumindo no preto.
     * Sem wallpaper, degradê da cor do console.
     */
    @Composable
    private fun Wallpaper(
        art: ArtRef?,
        console: Color,
        portrait: Boolean,
        top: Dp,
    ) {
        if (art == null) {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.radialGradient(listOf(lerp(console, Color.Black, 0.2f), Color.Black)),
                ),
            )
            return
        }
        // Formato do Epic Noir (1160×1080) até a imagem carregar; depois, o da própria imagem.
        var aspect by remember(art.cacheKey) { mutableFloatStateOf(WALLPAPER_ASPECT) }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (portrait) {
                PortraitBand(top, maxWidth / aspect) {
                    WallpaperImage(art) { aspect = it }
                }
                return@BoxWithConstraints
            }
            val width = minOf(maxWidth, maxHeight * aspect)
            Box(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(width)) {
                WallpaperImage(art) { aspect = it }
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.horizontalGradient(0f to Color.Black, 0.35f to Color.Transparent),
                    ),
                )
            }
        }
    }

    @Composable
    private fun WallpaperImage(
        art: ArtRef,
        onAspect: (Float) -> Unit,
    ) {
        AsyncImage(
            model =
                ImageRequest
                    .Builder(LocalContext.current)
                    .data(art.uri)
                    .memoryCacheKey(art.cacheKey)
                    .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            filterQuality = FilterQuality.Low,
            onSuccess = { result ->
                val size = result.painter.intrinsicSize
                if (size.width > 0 && size.height > 0) onAspect(size.width / size.height)
            },
            modifier = Modifier.fillMaxSize(),
        )
    }

    /** Em pé: a imagem numa faixa com a largura toda, sumindo no preto em cima e embaixo. */
    @Composable
    private fun PortraitBand(
        top: Dp,
        height: Dp,
        image: @Composable () -> Unit,
    ) {
        Box(Modifier.padding(top = top).fillMaxWidth().height(height)) {
            image()
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black,
                        0.18f to Color.Transparent,
                        0.7f to Color.Transparent,
                        1f to Color.Black,
                    ),
                ),
            )
        }
    }

    /** Tela de título do jogo (ou a capa) em tela cheia; em pé, numa faixa no alto. */
    @Composable
    private fun GameArt(
        game: Game,
        console: Color,
        portrait: Boolean,
        top: Dp,
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.linearGradient(listOf(if (portrait) Color.Black else console, Color.Black)),
            ),
        )
        if (portrait) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                PortraitBand(top, maxWidth / GAME_ART_ASPECT) {
                    FallbackImage(LauncherArt.bigArt(game.coverFrontUrl), Modifier.fillMaxSize())
                }
            }
        } else {
            FallbackImage(LauncherArt.bigArt(game.coverFrontUrl), Modifier.fillMaxSize())
        }
    }

    /** Sombra da esquerda, de baixo e do alto, para o texto ficar legível sobre qualquer imagem. */
    @Composable
    private fun Shade(portrait: Boolean) {
        // Em pé a imagem já some no preto nas bordas: basta escurecer embaixo, onde ficam o texto e as capas.
        if (portrait) {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f)),
                ),
            )
            return
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = 0.9f),
                    0.4f to Color.Black.copy(alpha = 0.62f),
                    0.72f to Color.Transparent,
                ),
            ),
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.5f),
                    0.25f to Color.Transparent,
                    0.5f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.85f),
                ),
            ),
        )
    }

    @Composable
    private fun IconRow(
        state: LauncherState,
        actions: LauncherActions,
        focusOnGames: Boolean,
        refWidth: Float,
        portrait: Boolean,
        s: ArtflixScale,
    ) {
        val size = state.blocks.size
        // Os ícones param antes do relógio e dos botões do canto (em pé, eles ficam numa linha acima).
        val corner = if (portrait) 0 else TOP_RIGHT_WIDTH
        val available = refWidth - (MARGIN - 4) - corner - (ICON_BIG - ICON_SMALL)
        val visible = Ps5Layout.fitting(available, ICON_SMALL.toFloat(), ICON_GAP.toFloat())
        val first = Ps5Layout.firstIcon(state.selected, size, visible)
        val last = minOf(size, first + visible) - 1
        val density = LocalDensity.current
        val top = if (portrait) PORTRAIT_ICONS_TOP else 20
        Box(Modifier.padding(start = s.dp(MARGIN - 4), top = s.dp(top)).height(s.dp(ICON_BIG + 30))) {
            for (index in first..last) {
                key(state.blocks[index].key) {
                    val selected = index == state.selected
                    val target =
                        Ps5Layout.iconX(
                            index,
                            first,
                            state.selected,
                            ICON_SMALL.toFloat(),
                            ICON_BIG.toFloat(),
                            ICON_GAP.toFloat(),
                        )
                    val targetPx = with(density) { s.dp(target).toPx() }
                    val stepPx = with(density) { s.dp(ICON_SMALL + ICON_GAP).toPx() }
                    val x = animatedSlotX(targetPx, stepPx)
                    SystemIcon(
                        block = state.blocks[index],
                        selected = selected,
                        focused = selected && !focusOnGames,
                        s = s,
                        modifier = Modifier.offset { IntOffset(x.roundToInt(), 0) },
                    ) {
                        when {
                            selected && !focusOnGames -> actions.onOpen()
                            focusOnGames -> {
                                actions.onBack()
                                actions.onSelectSystem(index)
                            }
                            else -> actions.onSelectSystem(index)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun SystemIcon(
        block: LauncherBlock,
        selected: Boolean,
        focused: Boolean,
        s: ArtflixScale,
        modifier: Modifier,
        onClick: () -> Unit,
    ) {
        val box = if (selected) ICON_BIG else ICON_SMALL
        val shape = RoundedCornerShape(s.dp(if (selected) 18 else 14))
        Column(modifier.width(s.dp(box)), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(s.dp(box))
                    .clip(shape)
                    .background(Color.White.copy(alpha = if (selected) 0.19f else 0.11f))
                    .then(if (focused) Modifier.border(s.dp(3), Color.White, shape) else Modifier)
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
            ) {
                BlockIcon(block, Modifier.size(s.dp(if (selected) 56 else 32)), Color.White)
            }
            if (focused) {
                Spacer(Modifier.height(s.dp(6)))
                Text(
                    blockTitle(block),
                    color = Color.White,
                    fontSize = s.sp(13),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(unbounded = true),
                )
            }
        }
    }

    @Composable
    private fun TopRight(
        state: LauncherState,
        actions: LauncherActions,
        s: ArtflixScale,
    ) {
        val context = LocalContext.current
        // O relógio é refeito a cada tick do launcher (4 s): basta para minutos.
        val time = remember(state.tick) { DateFormat.getTimeFormat(context).format(Date()) }
        Box(Modifier.fillMaxWidth().padding(top = s.dp(22), end = s.dp(26))) {
            Row(
                Modifier.align(Alignment.TopEnd),
                horizontalArrangement = Arrangement.spacedBy(s.dp(14)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(time, color = Color.White.copy(alpha = 0.85f), fontSize = s.sp(14))
                RoundButton(Icons.Filled.Settings, s, actions.onSettings)
                Box {
                    RoundButton(Icons.Filled.Menu, s, actions.onMenu)
                    actions.menuContent()
                }
            }
        }
    }

    @Composable
    private fun RoundButton(
        icon: ImageVector,
        s: ArtflixScale,
        onClick: () -> Unit,
    ) {
        Box(
            Modifier
                .size(s.dp(34))
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.13f))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(s.dp(18)))
        }
    }

    @Composable
    private fun Info(
        block: LauncherBlock,
        game: Game?,
        actions: LauncherActions,
        s: ArtflixScale,
    ) {
        // Ancorada logo acima das capas: um título de duas linhas cresce para cima, nunca por cima das capas.
        val bottom = BAR_HEIGHT + 12 + LauncherCovers.MAX_HEIGHT * COVER_SCALE * COVER_GROW + 16
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = s.dp(MARGIN), bottom = s.dp(bottom))
                    .widthIn(max = s.dp(INFO_WIDTH)),
            ) {
                Text(
                    (if (game == null) blockSubtitle(block) else blockTitle(block)).uppercase(),
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = s.sp(13),
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                )
                Spacer(Modifier.height(s.dp(6)))
                if (game == null) {
                    // Nome do console grande sobre o wallpaper, como no Epic Noir.
                    // Uma linha que encolhe para caber, sem crescer com a fonte do sistema (não sobe nos ícones).
                    val title = blockTitle(block).uppercase()
                    val size =
                        consoleNameSize(title, INFO_WIDTH.toFloat(), CONSOLE_NAME_SIZE) / LocalDensity.current.fontScale
                    Text(
                        title,
                        color = Color.White,
                        fontFamily = ConsoleFont,
                        fontSize = s.sp(size),
                        lineHeight = s.sp(size),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(
                        game.title,
                        color = Color.White,
                        fontSize = s.sp(34),
                        lineHeight = s.sp(38),
                        fontWeight = FontWeight.Light,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(s.dp(8)))
                val games = block.games
                Text(
                    if (game == null) {
                        stringResource(R.string.launcher_ps5_games_hint, blockCount(block))
                    } else {
                        stringResource(R.string.launcher_ps5_game_position, games.indexOf(game) + 1, games.size)
                    },
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = s.sp(14),
                )
                if (game != null) {
                    Spacer(Modifier.height(s.dp(14)))
                    Row(horizontalArrangement = Arrangement.spacedBy(s.dp(10))) {
                        Pill(stringResource(R.string.launcher_ps5_play), null, true, s) { actions.onPlay(game) }
                        Pill(
                            stringResource(
                                if (game.isFavorite) R.string.launcher_ps5_favorited else R.string.launcher_ps5_favorite,
                            ),
                            if (game.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            false,
                            s,
                        ) { actions.onFavorite(game) }
                    }
                }
            }
        }
    }

    @Composable
    private fun Pill(
        label: String,
        icon: ImageVector?,
        primary: Boolean,
        s: ArtflixScale,
        onClick: () -> Unit,
    ) {
        val ink = if (primary) Color(0xFF111111) else Color.White
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(if (primary) Color.White else Color.White.copy(alpha = 0.16f))
                .clickable(onClick = onClick)
                .padding(horizontal = s.dp(if (primary) 34 else 16), vertical = s.dp(10)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(s.dp(16)))
                Spacer(Modifier.width(s.dp(6)))
            }
            Text(label, color = ink, fontSize = s.sp(14), fontWeight = FontWeight.Bold)
        }
    }

    @Composable
    private fun Covers(
        state: LauncherState,
        actions: LauncherActions,
        block: LauncherBlock,
        focusOnGames: Boolean,
        console: Color,
        refWidth: Float,
        s: ArtflixScale,
    ) {
        val games = block.games
        if (games.isEmpty()) return
        val (w, h) = LauncherCovers.size(LauncherCovers.aspect(block))
        val width = w * COVER_SCALE
        val height = h * COVER_SCALE
        val selected = if (focusOnGames) state.selectedGame else 0
        val stepPx = with(LocalDensity.current) { s.dp(width + COVER_GAP).toPx() }
        val growPx = with(LocalDensity.current) { s.dp(width * (COVER_GROW - 1f)).toPx() }
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = s.dp(MARGIN), bottom = s.dp(BAR_HEIGHT + 12))
                    .fillMaxWidth()
                    .height(s.dp(height * 1.15f))
                    .alpha(if (focusOnGames) 1f else 0.55f)
                    .swipeSteps(stepPx) { delta ->
                        if (focusOnGames) actions.onSelectGame(wrap(state.selectedGame + delta, games.size))
                    },
            ) {
                // Só as capas que cabem: com mais jogos, a fileira rola mantendo a escolhida à vista.
                val fit = Ps5Layout.fitting(refWidth - MARGIN - width * (COVER_GROW - 1f), width, COVER_GAP.toFloat())
                val before = if (focusOnGames && fit > 1) 1 else 0
                val tiles = visibleTiles(selected, games.size, before = before, after = maxOf(0, fit - 1 - before))
                val selectedSlot = if (focusOnGames) tiles.indexOf(state.selectedGame) else -1
                tiles.forEachIndexed { slot, index ->
                    key(games[index].id) {
                        val isSelected = focusOnGames && index == state.selectedGame
                        val shift = if (selectedSlot in 0 until slot) growPx else 0f
                        val x = animatedSlotX(slot * stepPx + shift, stepPx)
                        Cover(
                            game = games[index],
                            fallback = console,
                            selected = isSelected,
                            width = width,
                            height = height,
                            s = s,
                            modifier =
                                Modifier
                                    .align(Alignment.BottomStart)
                                    .zIndex(if (isSelected) 1f else 0f)
                                    .offset { IntOffset(x.roundToInt(), 0) },
                        ) {
                            when {
                                isSelected -> actions.onPlay(games[index])
                                focusOnGames -> actions.onSelectGame(index)
                                else -> {
                                    actions.onOpen()
                                    actions.onSelectGame(index)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Cover(
        game: Game,
        fallback: Color,
        selected: Boolean,
        width: Float,
        height: Float,
        s: ArtflixScale,
        modifier: Modifier,
        onClick: () -> Unit,
    ) {
        val grow = if (selected) COVER_GROW else 1f
        val shape = RoundedCornerShape(s.dp(7))
        val cover = LauncherArt.cover(game.coverFrontUrl)
        Box(
            modifier
                .size(s.dp(width * grow), s.dp(height * grow))
                .clip(shape)
                .background(if (cover == null) fallback else Color.White.copy(alpha = 0.08f))
                .then(if (selected) Modifier.border(s.dp(3), Color.White, shape) else Modifier)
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
                    game.title,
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
    private fun Bar(
        state: LauncherState,
        block: LauncherBlock,
        focusOnGames: Boolean,
        portrait: Boolean,
        actions: LauncherActions,
        s: ArtflixScale,
    ) {
        val game = if (focusOnGames) block.games.getOrNull(state.selectedGame) else null
        // Em pé, as quatro dicas dos jogos ocupam a barra inteira: o nome do console já está no alto.
        val showTitle = !(portrait && game != null)
        val hints =
            if (game == null) {
                listOf(
                    Triple("A", stringResource(R.string.launcher_key_open), actions.onOpen),
                    Triple("Y", stringResource(R.string.launcher_key_surprise), actions.onSurprise),
                )
            } else {
                listOf(
                    Triple("A", stringResource(R.string.launcher_key_play)) { actions.onPlay(game) },
                    Triple("B", stringResource(R.string.launcher_key_back), actions.onBack),
                    Triple("X", stringResource(R.string.launcher_key_favorite)) { actions.onFavorite(game) },
                    Triple("Y", stringResource(R.string.launcher_key_surprise), actions.onSurprise),
                )
            }
        Box(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(s.dp(BAR_HEIGHT))
                    .padding(horizontal = s.dp(26)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (showTitle) blockTitle(block).uppercase() else "",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = s.sp(12),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(s.dp(16))) {
                    hints.forEach { (badge, label, onClick) -> Hint(badge, label, s, onClick) }
                }
            }
        }
    }

    @Composable
    private fun Hint(
        badge: String,
        label: String,
        s: ArtflixScale,
        onClick: () -> Unit,
    ) {
        Row(Modifier.clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(s.dp(20)).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                Text(
                    badge,
                    color = Color(0xFF111111),
                    fontWeight = FontWeight.Black,
                    style =
                        TextStyle(
                            fontSize = s.sp(12),
                            lineHeight = s.sp(12),
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                )
            }
            Spacer(Modifier.width(s.dp(5)))
            Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = s.sp(12), fontWeight = FontWeight.SemiBold)
        }
    }

    @Composable
    private fun EmptyLibrary(
        state: LauncherState,
        actions: LauncherActions,
    ) {
        Column(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(listOf(Color(0xFF2B2F45), Color(0xFF07080C))),
            ),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!state.loaded) return@Column
            Text(
                stringResource(R.string.launcher_empty_title),
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Light,
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = actions.onPickFolder,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF111111)),
            ) {
                Text(stringResource(R.string.launcher_empty_action), fontWeight = FontWeight.Bold)
            }
        }
    }

    @Composable
    private fun blockTitle(block: LauncherBlock): String =
        when (block) {
            is LauncherBlock.Favorites -> stringResource(R.string.launcher_favorites)
            is LauncherBlock.System -> block.title
        }

    @Composable
    private fun blockSubtitle(block: LauncherBlock): String =
        when (block) {
            is LauncherBlock.Favorites -> stringResource(R.string.launcher_favorites_subtitle)
            is LauncherBlock.System -> {
                val info = LauncherSystems.info(block.meta)
                listOfNotNull(info?.manufacturer, info?.year?.toString()).joinToString(" · ")
            }
        }

    @Composable
    private fun blockCount(block: LauncherBlock): String {
        val n = block.games.size
        return when (block) {
            is LauncherBlock.Favorites -> pluralStringResource(R.plurals.launcher_favorites_count, n, n)
            is LauncherBlock.System -> pluralStringResource(R.plurals.launcher_games_count, n, n)
        }
    }
}
