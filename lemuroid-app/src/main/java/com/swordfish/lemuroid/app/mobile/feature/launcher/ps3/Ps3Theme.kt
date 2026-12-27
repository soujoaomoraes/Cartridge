package com.swordfish.lemuroid.app.mobile.feature.launcher.ps3

import android.text.format.DateFormat
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.mobile.feature.launcher.ArtRef
import com.swordfish.lemuroid.app.mobile.feature.launcher.EmptyLibraryContent
import com.swordfish.lemuroid.app.mobile.feature.launcher.ConsoleFont
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherActions
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherArt
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherBlock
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
import com.swordfish.lemuroid.app.mobile.feature.launcher.ps5.Ps5Layout
import com.swordfish.lemuroid.app.mobile.feature.launcher.wrap
import com.swordfish.lemuroid.lib.library.db.entity.Game
import java.util.Date
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Tema C: estilo PS3 (a "cruz" do XMB). Consoles numa linha no alto e os jogos descendo numa coluna
 * logo abaixo do console escolhido, com a tela de título de cada um, sobre o wallpaper do console tingido com a Paleta do app (sem
 * wallpaper ainda, o degradê da paleta com a onda).
 * [Systems] é o foco nos consoles; [Games], o foco na coluna de jogos. Medidas do mockup (lado menor
 * = 540). Spec: docs/specs/0006-tema-c-ps3.md.
 */
object Ps3Theme : LauncherTheme {
    override val verticalGames: Boolean = true

    private const val MARGIN = 38
    private const val ANCHOR_X = 200
    private const val PORTRAIT_ANCHOR_X = 60
    private const val CATEGORY_STEP = 120
    private const val CATEGORY_TOP = 84
    private const val CATEGORY_SMALL = 46
    private const val CATEGORY_BIG = 64
    private const val LIST_TOP = Ps3Layout.LIST_TOP

    /** A coluna começa sob o ícone do console (coluna de 114, miniatura grande de 104). */
    private const val LIST_INDENT = 5
    private const val THUMB_SMALL = Ps3Layout.THUMB_SMALL
    private const val THUMB_BIG = Ps3Layout.THUMB_BIG
    private const val THUMB_ASPECT = 4f / 3f
    private const val ITEM_GAP = Ps3Layout.ITEM_GAP
    private const val BAR_HEIGHT = Ps3Layout.BAR_HEIGHT
    private const val WALLPAPER_FADE_MILLIS = 450

    /** Véu sobre o wallpaper (no mínimo [Ps3Colors.veilAlpha]): mais forte na lista e no rodapé. */
    private const val VEIL_MIDDLE = 0.72f
    private const val VEIL_BOTTOM = 0.85f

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
        val colors = animatedPs3Colors(ps3Colors(state.palette, blockColor(block)))
        val wallpaper = state.wallpaperOf(block)
        // Como no PS5: foco nos jogos mostra a tela de título do jogo escolhido (spec 0011).
        val game = if (focusOnGames) block.games.getOrNull(state.selectedGame) else null
        CompositionLocalProvider(LocalPs3Colors provides colors) {
            BoxWithConstraints(Modifier.fillMaxSize().background(Brush.linearGradient(colors.gradient))) {
                val s = ArtflixScale.of(maxWidth.value, maxHeight.value)
                val portrait = ArtflixScale.isPortrait(maxWidth.value, maxHeight.value)
                // O wallpaper fica sempre por baixo: aparece enquanto a imagem do jogo carrega ou se ela faltar.
                val backdrop = wallpaper?.forScreen(portrait)
                if (game != null) {
                    if (backdrop != null) Backdrop(backdrop, colors)
                    GameBackdrop(game, colors)
                } else if (backdrop != null) {
                    Backdrop(backdrop, colors)
                } else {
                    Wave(Modifier.padding(top = s.dp(LIST_TOP - 40)).fillMaxWidth().height(s.dp(180)))
                }
                BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout)) {
                    val anchor = if (portrait) PORTRAIT_ANCHOR_X else ANCHOR_X
                    Categories(state, actions, focusOnGames, anchor, s.ref(maxWidth.value), s)
                    TopRight(state, actions, s)
                    GameList(state, actions, block, focusOnGames, anchor, s.ref(maxHeight.value), portrait, s)
                    ConsoleName(block, portrait, s.ref(maxWidth.value), s)
                    Bar(state, block, focusOnGames, actions, s)
                }
            }
        }
    }

    /**
     * Wallpaper do console na tela toda, com troca suave entre consoles, coberto por um véu nas cores
     * da paleta (escuro em "Cor do console", claro em Claro e Retrô) para o texto continuar legível.
     */
    @Composable
    private fun Backdrop(
        art: ArtRef,
        colors: Ps3Colors,
    ) {
        Crossfade(targetState = art, animationSpec = tween(WALLPAPER_FADE_MILLIS), label = "ps3Wallpaper") { current ->
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalContext.current)
                        .data(current.uri)
                        .memoryCacheKey(current.cacheKey)
                        .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                // Centro, não à direita como no PS5: à direita aparece o título do jogo impresso no
                // wallpaper, atrás do relógio, e a arte vira um pedaço ampliado (visto no emulador).
                modifier = Modifier.fillMaxSize(),
            )
        }
        Veil(colors)
    }

    /** Tela de título do jogo escolhido (ou a capa, se ela não existir), com o mesmo véu do wallpaper. */
    @Composable
    private fun GameBackdrop(
        game: Game,
        colors: Ps3Colors,
    ) {
        Crossfade(targetState = game, animationSpec = tween(WALLPAPER_FADE_MILLIS), label = "ps3Game") { current ->
            FallbackImage(LauncherArt.bigArt(current.coverFrontUrl), Modifier.fillMaxSize())
        }
        Veil(colors)
    }

    @Composable
    private fun Veil(colors: Ps3Colors) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to colors.gradient[0].copy(alpha = colors.veilAlpha),
                    0.5f to colors.gradient[0].copy(alpha = maxOf(colors.veilAlpha, VEIL_MIDDLE)),
                    1f to colors.gradient[2].copy(alpha = maxOf(colors.veilAlpha, VEIL_BOTTOM)),
                ),
            ),
        )
    }

    /** As duas ondas do XMB, desenhadas a cada quadro sem recompor a tela. */
    @Composable
    private fun Wave(modifier: Modifier) {
        val transition = rememberInfiniteTransition(label = "wave")
        val phase by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
            label = "phase",
        )
        val colors = LocalPs3Colors.current
        Canvas(modifier) {
            fun line(
                amplitude: Float,
                frequency: Float,
                offset: Float,
                color: Color,
                width: Float,
            ) {
                val path = Path()
                val mid = size.height / 2
                var x = 0f
                while (x <= size.width) {
                    val y = mid + sin(x / size.width * PI.toFloat() * frequency + phase + offset) * amplitude
                    if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                    x += 12f
                }
                drawPath(path, color, style = Stroke(width = width))
            }
            line(size.height * 0.22f, 3f, 0f, colors.ink.copy(alpha = 0.35f), 2.dp.toPx())
            line(size.height * 0.16f, 4f, 1.4f, colors.waveAccent.copy(alpha = 0.45f), 1.5.dp.toPx())
        }
    }

    @Composable
    private fun Categories(
        state: LauncherState,
        actions: LauncherActions,
        focusOnGames: Boolean,
        anchor: Int,
        refWidth: Float,
        s: ArtflixScale,
    ) {
        val size = state.blocks.size
        val density = LocalDensity.current
        val stepPx = with(density) { s.dp(CATEGORY_STEP).toPx() }
        // O console escolhido fica parado na âncora; os outros andam. Só desenha os que aparecem.
        val after = ((refWidth - anchor) / CATEGORY_STEP).toInt() + 1
        Box(
            Modifier
                .padding(top = s.dp(CATEGORY_TOP))
                .fillMaxWidth()
                .height(s.dp(CATEGORY_BIG + 30))
                .swipeSteps(stepPx) { delta ->
                    if (focusOnGames) actions.onClose()
                    actions.onSelectSystem(wrap(state.selected + delta, size))
                },
        ) {
            for (index in maxOf(0, state.selected - 2)..minOf(size - 1, state.selected + after)) {
                key(state.blocks[index].key) {
                    val selected = index == state.selected
                    val targetPx = with(density) { s.dp(anchor + (index - state.selected) * CATEGORY_STEP).toPx() }
                    val x = animatedSlotX(targetPx, stepPx * 3)
                    Category(
                        block = state.blocks[index],
                        selected = selected,
                        focused = selected && !focusOnGames,
                        s = s,
                        modifier = Modifier.offset { IntOffset(x.roundToInt(), 0) },
                    ) {
                        when {
                            selected && !focusOnGames -> actions.onOpen()
                            selected -> actions.onClose()
                            else -> {
                                if (focusOnGames) actions.onClose()
                                actions.onSelectSystem(index)
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Category(
        block: LauncherBlock,
        selected: Boolean,
        focused: Boolean,
        s: ArtflixScale,
        modifier: Modifier,
        onClick: () -> Unit,
    ) {
        val icon = if (selected) CATEGORY_BIG else CATEGORY_SMALL
        Column(
            modifier.width(s.dp(CATEGORY_STEP - 6)).clickable(onClick = onClick),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.height(s.dp(CATEGORY_BIG)), contentAlignment = Alignment.Center) {
                if (focused) {
                    // Brilho branco suave atrás do console com o foco.
                    Box(
                        Modifier.requiredSize(s.dp(CATEGORY_BIG + 36)).background(
                            Brush.radialGradient(
                                listOf(LocalPs3Colors.current.ink.copy(alpha = 0.25f), Color.Transparent),
                            ),
                        ),
                    )
                }
                BlockIcon(
                    block,
                    Modifier.size(s.dp(icon)).alpha(if (selected) 1f else 0.7f),
                    LocalPs3Colors.current.ink,
                )
            }
            if (selected) {
                Spacer(Modifier.height(s.dp(6)))
                Text(
                    blockTitle(block),
                    color = LocalPs3Colors.current.ink,
                    fontSize = s.sp(13),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(unbounded = true),
                )
            }
        }
    }

    @Composable
    private fun GameList(
        state: LauncherState,
        actions: LauncherActions,
        block: LauncherBlock,
        focusOnGames: Boolean,
        anchor: Int,
        refHeight: Float,
        portrait: Boolean,
        s: ArtflixScale,
    ) {
        val games = block.games
        if (games.isEmpty()) return
        val selected = if (focusOnGames) state.selectedGame else -1
        // Quantos jogos cabem entre a linha dos consoles e o nome grande do console.
        val available = Ps3Layout.listSpace(refHeight, portrait)
        val visible = Ps5Layout.fitting(available, THUMB_SMALL.toFloat(), ITEM_GAP.toFloat())
        val first = Ps5Layout.firstIcon(maxOf(selected, 0), games.size, visible)
        val last = minOf(games.size, first + visible) - 1
        val density = LocalDensity.current
        val stepPx = with(density) { s.dp(THUMB_SMALL + ITEM_GAP).toPx() }
        Box(
            Modifier
                .padding(start = s.dp(anchor + LIST_INDENT), top = s.dp(LIST_TOP), end = s.dp(MARGIN))
                .fillMaxWidth()
                .height(s.dp(available + THUMB_BIG - THUMB_SMALL))
                .verticalSwipeSteps(stepPx) { delta ->
                    val target = state.selectedGame + delta
                    when {
                        !focusOnGames -> if (delta > 0) actions.onOpen()
                        // Puxar para baixo no primeiro jogo fecha a lista (nunca sai do launcher).
                        target < 0 -> actions.onClose()
                        else -> actions.onSelectGame(minOf(target, games.size - 1))
                    }
                },
        ) {
            for (index in first..last) {
                key(games[index].id) {
                    val isSelected = index == selected
                    // A seleção usa a posição de "item grande" do mesmo cálculo dos ícones do PS5.
                    val y =
                        Ps5Layout.iconX(
                            index,
                            first,
                            // Sem jogo escolhido (foco nos consoles), nenhum item cresce.
                            if (selected >= 0) selected else games.size,
                            THUMB_SMALL.toFloat(),
                            THUMB_BIG.toFloat(),
                            ITEM_GAP.toFloat(),
                        )
                    val yPx = animatedSlotX(with(density) { s.dp(y).toPx() }, stepPx)
                    Item(
                        game = games[index],
                        position = index,
                        total = games.size,
                        console = blockColor(block),
                        selected = isSelected,
                        dimmed = !focusOnGames,
                        s = s,
                        modifier = Modifier.offset { IntOffset(0, yPx.roundToInt()) },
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

    @Composable
    private fun Item(
        game: Game,
        position: Int,
        total: Int,
        console: Color,
        selected: Boolean,
        dimmed: Boolean,
        s: ArtflixScale,
        modifier: Modifier,
        onClick: () -> Unit,
    ) {
        val height = if (selected) THUMB_BIG else THUMB_SMALL
        val shape = RoundedCornerShape(s.dp(3))
        Row(
            modifier
                .alpha(
                    if (selected) {
                        1f
                    } else if (dimmed) {
                        0.5f
                    } else {
                        0.65f
                    },
                ).clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(s.dp(height * THUMB_ASPECT), s.dp(height))
                    .then(if (selected) Modifier.shadow(s.dp(12), shape, ambientColor = Color.White) else Modifier)
                    .clip(shape)
                    .background(console),
            ) {
                FallbackImage(listOfNotNull(LauncherArt.cover(game.coverFrontUrl)), Modifier.fillMaxSize())
            }
            Spacer(Modifier.width(s.dp(16)))
            Column {
                Text(
                    game.title,
                    color = LocalPs3Colors.current.ink,
                    fontSize = s.sp(if (selected) 19 else 15),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (selected) {
                    Spacer(Modifier.height(s.dp(4)))
                    val positionText = stringResource(R.string.launcher_ps5_game_position, position + 1, total)
                    val favorite =
                        if (game.isFavorite) {
                            " · ★ " +
                                stringResource(
                                    R.string.launcher_ps5_favorited,
                                )
                        } else {
                            ""
                        }
                    Text(
                        positionText + favorite,
                        color = LocalPs3Colors.current.ink.copy(alpha = 0.7f),
                        fontSize = s.sp(12),
                    )
                }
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
        val time = remember(state.tick) { DateFormat.getTimeFormat(context).format(Date()) }
        Box(Modifier.fillMaxWidth().padding(top = s.dp(22), end = s.dp(26))) {
            Row(
                Modifier.align(Alignment.TopEnd),
                horizontalArrangement = Arrangement.spacedBy(s.dp(14)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(time, color = LocalPs3Colors.current.ink.copy(alpha = 0.85f), fontSize = s.sp(14))
                RoundButton(Icons.Filled.Search, s, actions.onSearch)
                RoundButton(Icons.Filled.Settings, s, actions.onSettings)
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
                .background(LocalPs3Colors.current.ink.copy(alpha = 0.13f))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = LocalPs3Colors.current.ink, modifier = Modifier.size(s.dp(18)))
        }
    }

    @Composable
    private fun Bar(
        state: LauncherState,
        block: LauncherBlock,
        focusOnGames: Boolean,
        actions: LauncherActions,
        s: ArtflixScale,
    ) {
        val game = if (focusOnGames) block.games.getOrNull(state.selectedGame) else null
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
                    if (game == null) blockCount(block).uppercase() else "",
                    color = LocalPs3Colors.current.ink.copy(alpha = 0.8f),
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
            Box(
                Modifier.size(s.dp(20)).background(LocalPs3Colors.current.ink, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    badge,
                    color = LocalPs3Colors.current.badgeText,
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
            Text(
                label,
                color = LocalPs3Colors.current.ink.copy(alpha = 0.85f),
                fontSize = s.sp(12),
                fontWeight = FontWeight.SemiBold,
            )
        }
    }

    @Composable
    private fun EmptyLibrary(
        state: LauncherState,
        actions: LauncherActions,
    ) {
        val colors = ps3Colors(state.palette, Color(LauncherSystems.UNKNOWN_COLOR))
        Column(
            Modifier.fillMaxSize().background(Brush.linearGradient(colors.gradient)),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EmptyLibraryContent(
                state,
                actions,
                ink = colors.ink,
                buttonColors = ButtonDefaults.buttonColors(containerColor = colors.ink, contentColor = colors.badgeText),
                titleSize = 26.sp,
                titleWeight = FontWeight.Normal,
            )
        }
    }

    /** Nome grande do console embaixo, como no Epic Noir: fabricante e ano, e o nome em Bebas Neue. */
    @Composable
    private fun ConsoleName(
        block: LauncherBlock,
        portrait: Boolean,
        refWidth: Float,
        s: ArtflixScale,
    ) {
        val colors = LocalPs3Colors.current
        val title = blockTitle(block).uppercase()
        val max = if (portrait) Ps3Layout.NAME_SIZE_PORTRAIT else Ps3Layout.NAME_SIZE_LANDSCAPE
        // O nome é um título decorativo: não cresce com a fonte maior do sistema (passaria da reserva).
        val size = consoleNameSize(title, refWidth - 2 * MARGIN, max.toFloat()) / LocalDensity.current.fontScale
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = s.dp(MARGIN - 12), end = s.dp(MARGIN), bottom = s.dp(BAR_HEIGHT + 4)),
            ) {
                Text(
                    blockSubtitle(block).uppercase(),
                    color = colors.ink.copy(alpha = 0.75f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = s.sp(11),
                    letterSpacing = 2.sp,
                    maxLines = 1,
                )
                Text(
                    title,
                    color = colors.ink,
                    fontFamily = ConsoleFont,
                    fontSize = s.sp(size),
                    lineHeight = s.sp(size),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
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
    private fun blockTitle(block: LauncherBlock): String =
        when (block) {
            is LauncherBlock.Favorites -> stringResource(R.string.launcher_favorites)
            is LauncherBlock.System -> block.title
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

/** Arrastar para cima ou para baixo na coluna move a seleção um passo por vez. */
@Composable
private fun Modifier.verticalSwipeSteps(
    step: Float,
    onStep: (Int) -> Unit,
): Modifier {
    val currentOnStep by rememberUpdatedState(onStep)
    return pointerInput(step) {
        var acc = 0f
        detectVerticalDragGestures(onDragEnd = { acc = 0f }) { _, dy ->
            acc += dy
            // Soma os passos e avisa uma vez só: duas chamadas no mesmo evento usariam o estado velho.
            var steps = 0
            while (abs(acc) > step / 2) {
                steps += if (acc < 0) 1 else -1
                acc += if (acc < 0) step else -step
            }
            if (steps != 0) currentOnStep(steps)
        }
    }
}
