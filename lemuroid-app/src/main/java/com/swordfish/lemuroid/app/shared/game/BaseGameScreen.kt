package com.swordfish.lemuroid.app.shared.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column // Cartridge
import androidx.compose.foundation.layout.padding // Cartridge
import androidx.compose.material3.Text // Cartridge
import androidx.compose.material3.TextButton // Cartridge
import androidx.compose.ui.res.stringResource // Cartridge
import androidx.compose.ui.unit.dp // Cartridge
import com.swordfish.lemuroid.R // Cartridge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.swordfish.lemuroid.common.longAnimationDuration

@Composable
fun BaseGameScreen(
    viewModel: BaseGameScreenViewModel,
    gameScreen: @Composable (BaseGameScreenViewModel) -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val fadeDuration = LocalContext.current.longAnimationDuration()

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color.Black),
    ) {
        gameScreen(viewModel)

        AnimatedVisibility(
            visible = state.displayOverlay,
            enter = fadeIn(tween(fadeDuration)),
            exit = fadeOut(tween(fadeDuration)),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { },
                        ),
                contentAlignment = Alignment.Center,
            ) { }
        }

        AnimatedVisibility(
            visible = state.displayLoading,
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(tween(fadeDuration)),
            exit = fadeOut(tween(fadeDuration)),
        ) {
            // Cartridge (spec 0017): no cabo link, "Conectando…" enquanto o jogo de cada um entra.
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = Color.White)
                if (state.displayConnecting) {
                    Text(
                        text = stringResource(R.string.cartridge_cabo_link_connecting),
                        color = Color.White,
                        modifier =
                            Modifier
                                .padding(top = 16.dp)
                                .background(Color.Black.copy(alpha = 0.6f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                if (state.canCancelConnecting) {
                    TextButton(onClick = { viewModel.cancelCaboConnecting() }) {
                        Text(text = stringResource(R.string.cancel), color = Color.White)
                    }
                }
            }
        }
    }
}
