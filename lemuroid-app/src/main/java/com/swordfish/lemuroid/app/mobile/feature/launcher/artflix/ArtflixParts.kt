package com.swordfish.lemuroid.app.mobile.feature.launcher.artflix

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.mobile.feature.launcher.ArtRef
import com.swordfish.lemuroid.app.mobile.feature.launcher.HintMark
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherActions
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherBlock
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherHint
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherHints
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherState
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherSwipe
import com.swordfish.lemuroid.app.mobile.feature.launcher.label
import com.swordfish.lemuroid.app.mobile.feature.launcher.onClick
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherPalette
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherSystems
import kotlin.math.abs

/*
 * Peças do tema A (Artflix) usadas pelo ArtflixTheme: escala das medidas, cores do tema a partir da
 * Paleta, o quadro com a arte grande e a fileira, os blocos de console e as dicas de botão.
 * Spec: docs/specs/0002-launcher-tema-a.md.
 */

/**
 * Medidas do mockup (lado menor da tela = 540 dp), escaladas pelo lado menor real:
 * a altura em paisagem, a largura em pé. Assim os itens têm o mesmo tamanho nas duas posições.
 */
internal class ArtflixScale(
    val factor: Float,
) {
    fun dp(value: Number): Dp = (value.toFloat() * factor).dp

    fun sp(value: Number): TextUnit = (value.toFloat() * factor).sp

    /** Converte dp reais para dp do mockup. */
    fun ref(value: Float): Float = value / factor

    companion object {
        fun of(
            width: Float,
            height: Float,
        ): ArtflixScale = ArtflixScale(minOf(width, height) / REFERENCE_HEIGHT)

        fun isPortrait(
            width: Float,
            height: Float,
        ): Boolean = height > width

        const val REFERENCE_HEIGHT = 540f
        const val ART_BOTTOM_GAP = 215
        const val MARGIN = 46
        const val TILE_GAP = 18
    }
}

internal data class ArtflixColors(
    val background: Color,
    val panel: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val track: Color,
)

internal fun LauncherPalette.colorsFor(console: Color): ArtflixColors =
    ArtflixColors(
        background = background?.let { Color(it) } ?: lerp(console, Color.Black, 0.35f),
        panel = panel?.let { Color(it) } ?: console,
        ink = Color(ink),
        muted = Color(muted),
        accent = Color(accent),
        track = Color(track),
    )

internal fun blockColor(block: LauncherBlock?): Color =
    Color(
        when (block) {
            is LauncherBlock.Favorites -> LauncherSystems.FAVORITES_COLOR
            is LauncherBlock.System -> LauncherSystems.info(block.meta)?.color ?: LauncherSystems.UNKNOWN_COLOR
            null -> LauncherSystems.UNKNOWN_COLOR
        },
    )

internal data class ArtflixHint(
    val hint: LauncherHint,
    val game: Game?,
    val label: String,
    val onClick: () -> Unit,
)

/** Dicas do rodapé (spec 0011). A de Configurações fica no "⚙ AJUSTES", que ganha o selo do botão. */
@Composable
internal fun artflixHints(
    state: LauncherState,
    actions: LauncherActions,
    game: Game?,
): List<ArtflixHint> =
    LauncherHints
        .of(onGame = game != null, gamepad = state.gamepad)
        .filter { it.action != LauncherHint.Action.SETTINGS }
        .map { ArtflixHint(it, game, it.label(game), it.onClick(actions, game)) }

private val PanelShape =
    GenericShape { size, _ ->
        moveTo(0f, 0f)
        lineTo(size.width, 0f)
        lineTo(size.width * 0.74f, size.height)
        lineTo(0f, size.height)
        close()
    }

/** Estrutura comum às duas telas: arte grande, painel diagonal, fileira, barra e rodapé. */
@Composable
internal fun ArtflixFrame(
    colors: ArtflixColors,
    art: List<String>,
    artFallback: Color,
    sideArt: ArtRef? = null,
    icon: @Composable (Modifier, Color) -> Unit,
    title: String,
    subtitle: String,
    progress: Float,
    count: String,
    hints: List<ArtflixHint>,
    onSettings: () -> Unit,
    onSearch: () -> Unit,
    wallpaper: ArtRef? = null,
    gamepad: Boolean = false,
    row: @Composable BoxScope.(ArtflixScale, Dp) -> Unit,
) {
    // Fundo e painel vão até a borda (por baixo do recorte da câmera); o conteúdo respeita o recorte.
    BoxWithConstraints(Modifier.fillMaxSize().background(colors.background)) {
        // "Em pé" é decidido uma vez, pela tela inteira, e passado ao conteúdo.
        val portrait = ArtflixScale.isPortrait(maxWidth.value, maxHeight.value)
        if (!portrait) {
            val cutoutStart = WindowInsets.displayCutout.asPaddingValues().calculateLeftPadding(LayoutDirection.Ltr)
            val panelHeight =
                maxHeight - ArtflixScale.of(maxWidth.value, maxHeight.value).dp(ArtflixScale.ART_BOTTOM_GAP)
            Box(Modifier.width(cutoutStart).height(panelHeight).background(colors.panel))
        }
        ArtflixContent(
            portrait,
            colors,
            art,
            artFallback,
            sideArt,
            icon,
            title,
            subtitle,
            progress,
            count,
            hints,
            onSettings,
            onSearch,
            wallpaper,
            gamepad,
            row,
        )
    }
}

@Composable
private fun ArtflixContent(
    portrait: Boolean,
    colors: ArtflixColors,
    artUrl: List<String>,
    artFallback: Color,
    sideArt: ArtRef?,
    icon: @Composable (Modifier, Color) -> Unit,
    title: String,
    subtitle: String,
    progress: Float,
    count: String,
    hints: List<ArtflixHint>,
    onSettings: () -> Unit,
    onSearch: () -> Unit,
    wallpaper: ArtRef?,
    gamepad: Boolean,
    row: @Composable BoxScope.(ArtflixScale, Dp) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout)) {
        val s = ArtflixScale.of(maxWidth.value, maxHeight.value)
        // Em pé: arte no alto, com a largura toda; painel sobre a parte de baixo da arte; fileira logo abaixo.
        val artHeight = maxHeight - s.dp(if (portrait) PORTRAIT_BOTTOM_GAP else ArtflixScale.ART_BOTTOM_GAP)
        val panelWidth = if (portrait) maxWidth * 0.86f else maxWidth * 0.5f
        val panelHeight = if (portrait) s.dp(PORTRAIT_PANEL_HEIGHT) else artHeight

        BigArt(
            candidates = artUrl,
            wallpaper = wallpaper?.forScreen(portrait),
            fallback = artFallback,
            background = colors.background,
            modifier =
                Modifier
                    .padding(start = if (portrait) 0.dp else maxWidth * 0.34f)
                    .fillMaxWidth()
                    .height(artHeight),
        )

        if (sideArt != null) {
            // Arte estilizada do console (Art Book Next ou pasta _arte): faixa alta, encostada à direita.
            val context = LocalContext.current
            val request =
                remember(sideArt) {
                    ImageRequest
                        .Builder(context)
                        .data(sideArt.uri)
                        .memoryCacheKey(sideArt.cacheKey)
                        .build()
                }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                alignment = Alignment.TopEnd,
                filterQuality = FilterQuality.Low,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = s.dp(ArtflixScale.MARGIN))
                        .height(
                            // Em pé: só acima do painel e com no máximo 35% da largura.
                            if (portrait) {
                                minOf(artHeight - panelHeight, maxWidth * 0.35f / SIDE_ART_ASPECT)
                            } else {
                                artHeight
                            },
                        ).aspectRatio(SIDE_ART_ASPECT),
            )
        }

        Box(
            Modifier
                .padding(top = artHeight - panelHeight)
                .width(panelWidth)
                .height(panelHeight)
                .clip(PanelShape)
                .background(colors.panel),
        ) {
            Column(
                Modifier
                    .padding(start = s.dp(ArtflixScale.MARGIN), top = s.dp(if (portrait) 22 else 62))
                    .width(panelWidth * 0.78f - s.dp(ArtflixScale.MARGIN)),
            ) {
                icon(Modifier.size(s.dp(if (portrait) 56 else 80)), colors.ink)
                Spacer(Modifier.height(s.dp(10)))
                Text(
                    text = title.uppercase(),
                    color = colors.ink,
                    fontSize = s.sp(32),
                    lineHeight = s.sp(34),
                    fontWeight = FontWeight.Black,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(s.dp(6)))
                Text(
                    text = subtitle,
                    color = colors.muted,
                    fontSize = s.sp(12),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        row(s, if (portrait) artHeight + s.dp(PORTRAIT_ROW_GAP) else artHeight)

        // Em pé o rodapé tem duas linhas (contagem e botões; dicas do controle), então a barra sobe.
        val barHeight = if (portrait) PORTRAIT_BAR_HEIGHT else 44
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .padding(
                    start = s.dp(ArtflixScale.MARGIN),
                    end = s.dp(ArtflixScale.MARGIN),
                    bottom = s.dp(barHeight + 4),
                ).fillMaxWidth()
                .height(s.dp(3))
                .background(colors.track),
        ) {
            Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(colors.accent))
        }

        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(s.dp(barHeight))
                .padding(horizontal = s.dp(ArtflixScale.MARGIN)),
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = count,
                    color = colors.ink,
                    fontSize = s.sp(12),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(s.dp(16)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconHint(
                        Icons.Filled.Search,
                        stringResource(R.string.launcher_key_search),
                        colors,
                        s,
                        onSearch,
                    )
                    IconHint(
                        Icons.Filled.Settings,
                        stringResource(R.string.launcher_key_settings),
                        colors,
                        s,
                        onSettings,
                        badge = if (gamepad) LauncherHints.SETTINGS_BUTTON else null,
                    )
                    if (!portrait) hints.forEach { HintItem(it, colors, s) }
                }
            }
            if (portrait) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(s.dp(16)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    hints.forEach { HintItem(it, colors, s) }
                }
            }
        }
    }
}

/** Em pé, espaço abaixo da arte grande: fileira, barra de progresso e rodapé de duas linhas. */
private const val PORTRAIT_BOTTOM_GAP = 300
private const val PORTRAIT_PANEL_HEIGHT = 210
private const val PORTRAIT_ROW_GAP = 40
private const val PORTRAIT_BAR_HEIGHT = 84

@Composable
private fun HintItem(
    hint: ArtflixHint,
    colors: ArtflixColors,
    s: ArtflixScale,
) {
    Row(Modifier.clickable(onClick = hint.onClick), verticalAlignment = Alignment.CenterVertically) {
        HintMark(hint.hint, hint.game, colors.ink, colors.background, s)
        Spacer(Modifier.width(s.dp(4)))
        Text(hint.label, color = colors.ink, fontSize = s.sp(12), fontWeight = FontWeight.Bold)
    }
}

/** Formato das artes do Art Book Next (454×1080). */
private const val SIDE_ART_ASPECT = 454f / 1080f

@Composable
private fun BigArt(
    candidates: List<String>,
    wallpaper: ArtRef?,
    fallback: Color,
    background: Color,
    modifier: Modifier,
) {
    Box(modifier.background(Brush.horizontalGradient(listOf(fallback, lerp(fallback, Color.Black, 0.4f))))) {
        if (wallpaper != null) {
            // Wallpaper do console, parado (spec 0011). A versão no cache troca quando a pessoa escolhe outro.
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalContext.current)
                        .data(wallpaper.uri)
                        .memoryCacheKey(wallpaper.cacheKey)
                        .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.Low,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            FallbackImage(candidates, Modifier.fillMaxSize())
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0.55f to Color.Transparent, 1f to background),
            ),
        )
    }
}

/** Posição X animada de um item da fileira; salta sem animar quando dá a volta. */
@Composable
internal fun animatedSlotX(
    target: Float,
    step: Float,
): Float {
    var last by remember { mutableFloatStateOf(target) }
    val jump = abs(target - last) > step * 1.5f
    val x by animateFloatAsState(target, if (jump) snap() else tween(180), label = "slot")
    SideEffect { last = target }
    return x
}

/** Arrastar para os lados na fileira move a seleção um passo por vez. */
@Composable
internal fun Modifier.swipeSteps(
    step: Float,
    onStep: (Int) -> Unit,
): Modifier {
    val currentOnStep by rememberUpdatedState(onStep)
    return pointerInput(step) {
        var acc = 0f
        detectHorizontalDragGestures(onDragEnd = { acc = 0f }, onDragCancel = { acc = 0f }) { change, dx ->
            change.consume()
            // Soma os passos e avisa uma vez só: duas chamadas no mesmo evento usariam o estado velho.
            val r = LauncherSwipe.accumulate(acc, dx, step)
            acc = r.acc
            if (r.steps != 0) currentOnStep(r.steps)
        }
    }
}

/** Bloco da fileira de consoles: tela de jogo + cor do console + ícone. */
@Composable
internal fun SystemTile(
    block: LauncherBlock,
    art: List<String>,
    selected: Boolean,
    accent: Color,
    s: ArtflixScale,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val color = blockColor(block)
    val shape = RoundedCornerShape(s.dp(7))
    Box(
        modifier
            .size(s.dp(190), s.dp(132))
            .scale(if (selected) 1.08f else 1f)
            .clip(shape)
            .background(color)
            .then(if (selected) Modifier.border(s.dp(4), accent, shape) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (art.isNotEmpty()) {
            FallbackImage(art, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(color.copy(alpha = 0x99 / 255f)))
        }
        BlockIcon(block, Modifier.size(s.dp(78)), Color.White)
    }
}

@Composable
internal fun BlockIcon(
    block: LauncherBlock?,
    modifier: Modifier,
    tint: Color,
) {
    when (block) {
        is LauncherBlock.System ->
            Image(
                painter = painterResource(block.meta.imageResId),
                contentDescription = null,
                colorFilter = ColorFilter.tint(tint),
                modifier = modifier,
            )
        else -> Icon(Icons.Filled.Star, contentDescription = null, tint = tint, modifier = modifier)
    }
}

/** Tenta cada imagem em ordem; se todas falharem, não desenha nada (fica o fundo). */
@Composable
internal fun FallbackImage(
    candidates: List<String>,
    modifier: Modifier,
) {
    var index by remember(candidates) { mutableIntStateOf(0) }
    val model = candidates.getOrNull(index) ?: return
    AsyncImage(
        model = model,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        filterQuality = FilterQuality.None,
        modifier = modifier,
        onError = { index++ },
    )
}

@Composable
private fun IconHint(
    icon: ImageVector,
    label: String,
    colors: ArtflixColors,
    s: ArtflixScale,
    onClick: () -> Unit,
    badge: String? = null,
) {
    Row(Modifier.clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        if (badge != null) {
            HintMark(LauncherHint(LauncherHint.Action.SETTINGS, badge), null, colors.ink, colors.background, s)
            Spacer(Modifier.width(s.dp(4)))
        }
        Icon(icon, contentDescription = null, tint = colors.ink, modifier = Modifier.size(s.dp(18)))
        Spacer(Modifier.width(s.dp(4)))
        Text(label, color = colors.ink, fontSize = s.sp(12), fontWeight = FontWeight.Bold)
    }
}
