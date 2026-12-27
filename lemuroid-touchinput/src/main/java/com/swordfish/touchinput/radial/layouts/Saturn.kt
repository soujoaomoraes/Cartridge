// Cartridge (spec 0010): controle de toque do Sega Saturn. GPLv3, como o resto do fork.
package com.swordfish.touchinput.radial.layouts

import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import com.swordfish.lemuroid.common.graphics.GraphicsUtils.rotatePoint
import com.swordfish.touchinput.radial.controls.LemuroidControlButton
import com.swordfish.touchinput.radial.controls.LemuroidControlCross
import com.swordfish.touchinput.radial.controls.LemuroidControlFaceButtons
import com.swordfish.touchinput.radial.layouts.shared.ComposeTouchLayouts
import com.swordfish.touchinput.radial.layouts.shared.SecondaryButtonMenu
import com.swordfish.touchinput.radial.layouts.shared.SecondaryButtonMenuPlaceholder
import com.swordfish.touchinput.radial.layouts.shared.SecondaryButtonStart
import com.swordfish.touchinput.radial.settings.TouchControllerSettingsManager
import com.swordfish.touchinput.radial.ui.LemuroidButtonForeground
import gg.padkit.PadKitScope
import gg.padkit.anchors.Anchor
import gg.padkit.ids.Id
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toPersistentList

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

/**
 * Os 6 botões do Saturn dentro de um círculo, como no controle de verdade: X Y Z em cima e
 * A B C embaixo, as fileiras levemente curvadas (o do meio um pouco mais alto).
 * Posições no espaço da PadKit (-1..1); com |posição| <= 1 o botão cabe inteiro no círculo.
 */
object SaturnPad {
    const val BUTTON_SIZE = 0.28f

    private val POSITIONS =
        listOf(
            Offset(-0.8f, -0.34f),
            Offset(0f, -0.46f),
            Offset(0.8f, -0.34f),
            Offset(-0.8f, 0.44f),
            Offset(0f, 0.32f),
            Offset(0.8f, 0.44f),
        )

    fun anchors(
        rotation: Float,
        keys: SaturnKeys,
    ): PersistentList<Anchor<Id.Key>> {
        val angle = rotation * TouchControllerSettingsManager.MAX_ROTATION.toDouble()
        val ids = listOf(keys.x, keys.y, keys.z, keys.a, keys.b, keys.c)
        return POSITIONS.zip(ids) { position, id ->
            Anchor(rotatePoint(position, angle), persistentSetOf(Id.Key(id)), BUTTON_SIZE)
        }.toPersistentList()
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
    val anchors = remember(settings.rotation, keys) { SaturnPad.anchors(settings.rotation, keys) }

    BaseLayoutRight(
        settings = settings,
        modifier = modifier,
        primaryDial = {
            LemuroidControlFaceButtons(
                primaryAnchors = anchors,
                trackPointers = false,
                idsForegrounds =
                    persistentMapOf<Id.Key, @Composable (State<Boolean>) -> Unit>(
                        Id.Key(keys.x) to { LemuroidButtonForeground(pressed = it, label = "X") },
                        Id.Key(keys.y) to { LemuroidButtonForeground(pressed = it, label = "Y") },
                        Id.Key(keys.z) to { LemuroidButtonForeground(pressed = it, label = "Z") },
                        Id.Key(keys.a) to { LemuroidButtonForeground(pressed = it, label = "A") },
                        Id.Key(keys.b) to { LemuroidButtonForeground(pressed = it, label = "B") },
                        Id.Key(keys.c) to { LemuroidButtonForeground(pressed = it, label = "C") },
                    ),
            )
        },
        secondaryDials = {
            LemuroidControlButton(modifier = Modifier.radialPosition(120f), id = Id.Key(keys.r), label = "R")
            SecondaryButtonMenu(settings)
        },
    )
}
