// Cartridge (spec 0013): controle de toque do Dreamcast. GPLv3, como o resto do fork.
package com.swordfish.touchinput.radial.layouts

import android.view.KeyEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import com.swordfish.touchinput.radial.controls.LemuroidControlButton
import com.swordfish.touchinput.radial.controls.LemuroidControlCross
import com.swordfish.touchinput.radial.controls.LemuroidControlFaceButtons
import com.swordfish.touchinput.radial.layouts.shared.ComposeTouchLayouts
import com.swordfish.touchinput.radial.layouts.shared.SecondaryAnalogLeft
import com.swordfish.touchinput.radial.layouts.shared.SecondaryButtonMenu
import com.swordfish.touchinput.radial.layouts.shared.SecondaryButtonMenuPlaceholder
import com.swordfish.touchinput.radial.layouts.shared.SecondaryButtonStart
import com.swordfish.touchinput.radial.settings.TouchControllerSettingsManager
import com.swordfish.touchinput.radial.ui.LemuroidButtonForeground
import gg.padkit.PadKitScope
import gg.padkit.ids.Id
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

/**
 * Botões do Dreamcast no RetroPad do Flycast (`map_gamepad_button` em shell/libretro/libretro.cpp):
 * JOYPAD_B = A, JOYPAD_A = B, JOYPAD_Y = X, JOYPAD_X = Y. L2/R2 são os gatilhos: sem eixo analógico,
 * o Flycast usa o botão digital como gatilho apertado até o fim.
 */
object DreamcastKeys {
    const val A = KeyEvent.KEYCODE_BUTTON_B
    const val B = KeyEvent.KEYCODE_BUTTON_A
    const val X = KeyEvent.KEYCODE_BUTTON_Y
    const val Y = KeyEvent.KEYCODE_BUTTON_X
    const val L = KeyEvent.KEYCODE_BUTTON_L2
    const val R = KeyEvent.KEYCODE_BUTTON_R2

    val LABELS = mapOf(A to "A", B to "B", X to "X", Y to "Y")
}

@Composable
fun PadKitScope.DreamcastLeft(
    modifier: Modifier = Modifier,
    settings: TouchControllerSettingsManager.Settings,
) {
    BaseLayoutLeft(
        settings = settings,
        modifier = modifier,
        primaryDial = { LemuroidControlCross(id = Id.DiscreteDirection(ComposeTouchLayouts.MOTION_SOURCE_DPAD)) },
        secondaryDials = {
            SecondaryButtonMenuPlaceholder(settings)
            SecondaryAnalogLeft()
            LemuroidControlButton(
                modifier = Modifier.radialPosition(120f),
                id = Id.Key(DreamcastKeys.L),
                label = "L",
            )
            Box(modifier = Modifier.radialPosition(90f))
        },
    )
}

@Composable
fun PadKitScope.DreamcastRight(
    modifier: Modifier = Modifier,
    settings: TouchControllerSettingsManager.Settings,
) {
    BaseLayoutRight(
        settings = settings,
        modifier = modifier,
        primaryDial = {
            // Ordem dos círculos: direita, baixo, esquerda, cima (B, A, X, Y no controle de verdade).
            LemuroidControlFaceButtons(
                ids =
                    persistentListOf(
                        Id.Key(DreamcastKeys.B),
                        Id.Key(DreamcastKeys.A),
                        Id.Key(DreamcastKeys.X),
                        Id.Key(DreamcastKeys.Y),
                    ),
                idsForegrounds =
                    DreamcastKeys.LABELS.entries.associate { (key, label) ->
                        Id.Key(key) to @Composable { pressed: State<Boolean> ->
                            LemuroidButtonForeground(pressed = pressed, label = label)
                        }
                    }.let { persistentMapOf<Id.Key, @Composable (State<Boolean>) -> Unit>().putAll(it) },
            )
        },
        secondaryDials = {
            SecondaryButtonStart(position = 2)
            SecondaryButtonMenu(settings)
            LemuroidControlButton(
                modifier = Modifier.radialPosition(60f),
                id = Id.Key(DreamcastKeys.R),
                label = "R",
            )
            Box(modifier = Modifier.radialPosition(90f))
        },
    )
}
