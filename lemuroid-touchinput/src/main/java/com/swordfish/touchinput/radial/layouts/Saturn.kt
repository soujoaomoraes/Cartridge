// Cartridge (spec 0010): controle de toque do Sega Saturn. GPLv3, como o resto do fork.
package com.swordfish.touchinput.radial.layouts

import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.swordfish.touchinput.radial.controls.LemuroidControlButton
import com.swordfish.touchinput.radial.controls.LemuroidControlCross
import com.swordfish.touchinput.radial.controls.LemuroidControlFaceButtons
import com.swordfish.touchinput.radial.layouts.shared.ComposeTouchLayouts
import com.swordfish.touchinput.radial.layouts.shared.SecondaryButtonMenu
import com.swordfish.touchinput.radial.layouts.shared.SecondaryButtonMenuPlaceholder
import com.swordfish.touchinput.radial.layouts.shared.SecondaryButtonStart
import com.swordfish.touchinput.radial.settings.TouchControllerSettingsManager
import com.swordfish.touchinput.radial.ui.LemuroidCentralButton
import com.swordfish.touchinput.radial.utils.buildCentral6ButtonsAnchors
import gg.padkit.PadKitScope
import gg.padkit.ids.Id
import kotlinx.collections.immutable.persistentMapOf

/**
 * Tecla do Android (RetroPad) que cada botão do Saturn envia. Os núcleos traduzem o RetroPad
 * de jeitos diferentes; os mapas abaixo vêm do código-fonte de cada um.
 */
data class SaturnKeys(
    val a: Int,
    val b: Int,
    val c: Int,
    val x: Int,
    val y: Int,
    val z: Int,
    val l: Int,
    val r: Int,
) {
    companion object {
        /** Yabause e Beetle Saturn: R1 é o C e L1 é o Z. */
        val STANDARD =
            SaturnKeys(
                a = KeyEvent.KEYCODE_BUTTON_B,
                b = KeyEvent.KEYCODE_BUTTON_A,
                c = KeyEvent.KEYCODE_BUTTON_R1,
                x = KeyEvent.KEYCODE_BUTTON_Y,
                y = KeyEvent.KEYCODE_BUTTON_X,
                z = KeyEvent.KEYCODE_BUTTON_L1,
                l = KeyEvent.KEYCODE_BUTTON_L2,
                r = KeyEvent.KEYCODE_BUTTON_R2,
            )

        /** YabaSanshiro: igual, mas com C e Z trocados (L1 é o C, R1 é o Z). */
        val YABASANSHIRO =
            STANDARD.copy(
                c = KeyEvent.KEYCODE_BUTTON_L1,
                z = KeyEvent.KEYCODE_BUTTON_R1,
            )
    }
}

@Composable
fun PadKitScope.SaturnLeft(
    modifier: Modifier = Modifier,
    settings: TouchControllerSettingsManager.Settings,
    keys: SaturnKeys = SaturnKeys.STANDARD,
) {
    BaseLayoutLeft(
        settings = settings,
        modifier = modifier,
        primaryDial = { LemuroidControlCross(id = Id.DiscreteDirection(ComposeTouchLayouts.MOTION_SOURCE_DPAD)) },
        secondaryDials = {
            LemuroidControlButton(
                modifier = Modifier.radialPosition(120f),
                id = Id.Key(keys.l),
                label = "L",
            )
            SecondaryButtonStart(position = 1)
            SecondaryButtonMenuPlaceholder(settings)
        },
    )
}

@Composable
fun PadKitScope.SaturnRight(
    modifier: Modifier = Modifier,
    settings: TouchControllerSettingsManager.Settings,
    keys: SaturnKeys = SaturnKeys.STANDARD,
) {
    // Mesma disposição do Mega Drive de 6 botões: X Y em cima, A B embaixo, C e Z na borda.
    val centralAnchors =
        remember(settings.rotation, keys) {
            buildCentral6ButtonsAnchors(settings.rotation, keys.y, keys.x, keys.b, keys.a)
        }

    BaseLayoutRight(
        settings = settings,
        modifier = modifier,
        primaryDial = {
            LemuroidControlFaceButtons(
                primaryAnchors = centralAnchors,
                background = { },
                applyPadding = false,
                trackPointers = false,
                idsForegrounds =
                    persistentMapOf<Id.Key, @Composable (State<Boolean>) -> Unit>(
                        Id.Key(keys.y) to { LemuroidCentralButton(pressedState = it, label = "Y") },
                        Id.Key(keys.x) to { LemuroidCentralButton(pressedState = it, label = "X") },
                        Id.Key(keys.b) to { LemuroidCentralButton(pressedState = it, label = "B") },
                        Id.Key(keys.a) to { LemuroidCentralButton(pressedState = it, label = "A") },
                    ),
            )
        },
        secondaryDials = {
            LemuroidControlButton(modifier = Modifier.radialPosition(60f), id = Id.Key(keys.c), label = "C")
            LemuroidControlButton(modifier = Modifier.radialPosition(90f), id = Id.Key(keys.z), label = "Z")
            LemuroidControlButton(modifier = Modifier.radialPosition(120f), id = Id.Key(keys.r), label = "R")
            SecondaryButtonMenu(settings)
        },
    )
}
