// Cartridge (spec 0012): controles de toque do Nintendo Wii. GPLv3, como o resto do fork.
package com.swordfish.touchinput.radial.layouts

import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import com.swordfish.touchinput.radial.controls.LemuroidControlButton
import com.swordfish.touchinput.radial.controls.LemuroidControlCross
import com.swordfish.touchinput.radial.controls.LemuroidControlFaceButtons
import com.swordfish.touchinput.radial.layouts.shared.ComposeTouchLayouts
import com.swordfish.touchinput.radial.layouts.shared.SecondaryAnalogLeft
import com.swordfish.touchinput.radial.layouts.shared.SecondaryAnalogRight
import com.swordfish.touchinput.radial.layouts.shared.SecondaryButtonMenu
import com.swordfish.touchinput.radial.layouts.shared.SecondaryButtonMenuPlaceholder
import com.swordfish.touchinput.radial.settings.TouchControllerSettingsManager
import com.swordfish.touchinput.radial.ui.LemuroidButtonForeground
import gg.padkit.PadKitScope
import gg.padkit.ids.Id
import gg.padkit.layouts.radial.secondarydials.LayoutRadialSecondaryDialsScope
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

/**
 * Tecla do Android (RetroPad) de cada botão do Wii, por tipo de controle. Tirado do Dolphin libretro
 * (`Source/Core/DolphinLibretro/Input.cpp`, mesma época do núcleo do APK). "Home" é o R3 (apertar o
 * analógico direito também chama o Home); "Shake" balança o Wiimote e "ShakeN", o Nunchuk.
 */
object WiiKeys {
    val NUNCHUK =
        mapOf(
            "A" to KeyEvent.KEYCODE_BUTTON_A,
            "B" to KeyEvent.KEYCODE_BUTTON_B,
            "C" to KeyEvent.KEYCODE_BUTTON_X,
            "Z" to KeyEvent.KEYCODE_BUTTON_Y,
            "1" to KeyEvent.KEYCODE_BUTTON_START,
            "2" to KeyEvent.KEYCODE_BUTTON_SELECT,
            "−" to KeyEvent.KEYCODE_BUTTON_L1,
            "+" to KeyEvent.KEYCODE_BUTTON_R1,
            "Home" to KeyEvent.KEYCODE_BUTTON_THUMBR,
            "Shake" to KeyEvent.KEYCODE_BUTTON_R2,
            "ShakeN" to KeyEvent.KEYCODE_BUTTON_L2,
        )

    val SIDEWAYS =
        mapOf(
            "1" to KeyEvent.KEYCODE_BUTTON_B,
            "2" to KeyEvent.KEYCODE_BUTTON_A,
            "A" to KeyEvent.KEYCODE_BUTTON_X,
            "B" to KeyEvent.KEYCODE_BUTTON_Y,
            "−" to KeyEvent.KEYCODE_BUTTON_SELECT,
            "+" to KeyEvent.KEYCODE_BUTTON_START,
            "Home" to KeyEvent.KEYCODE_BUTTON_THUMBR,
            "Shake" to KeyEvent.KEYCODE_BUTTON_R2,
        )

    val CLASSIC =
        mapOf(
            "a" to KeyEvent.KEYCODE_BUTTON_A,
            "b" to KeyEvent.KEYCODE_BUTTON_B,
            "x" to KeyEvent.KEYCODE_BUTTON_X,
            "y" to KeyEvent.KEYCODE_BUTTON_Y,
            "L" to KeyEvent.KEYCODE_BUTTON_L1,
            "R" to KeyEvent.KEYCODE_BUTTON_R1,
            "ZL" to KeyEvent.KEYCODE_BUTTON_L2,
            "ZR" to KeyEvent.KEYCODE_BUTTON_R2,
            "−" to KeyEvent.KEYCODE_BUTTON_SELECT,
            "+" to KeyEvent.KEYCODE_BUTTON_START,
            "Home" to KeyEvent.KEYCODE_BUTTON_THUMBR,
        )
}

/** Rótulo curto na tela para cada nome do mapa. */
private fun shortLabel(name: String) =
    when (name) {
        "Home" -> "⌂"
        "Shake" -> "≋"
        "ShakeN" -> "≋N"
        else -> name
    }

context(PadKitScope, LayoutRadialSecondaryDialsScope)
@Composable
private fun WiiButton(
    keys: Map<String, Int>,
    name: String,
    angle: Float,
) {
    LemuroidControlButton(
        modifier = Modifier.radialPosition(angle),
        id = Id.Key(keys.getValue(name)),
        label = shortLabel(name),
    )
}

/**
 * Quatro botões no círculo principal, na ordem da PadKit: direita, baixo, esquerda, cima.
 */
@Composable
private fun PadKitScope.WiiFaceButtons(
    keys: Map<String, Int>,
    names: List<String>,
) {
    val ids = names.map { Id.Key(keys.getValue(it)) }
    LemuroidControlFaceButtons(
        ids = persistentListOf(ids[0], ids[1], ids[2], ids[3]),
        idsForegrounds =
            persistentMapOf<Id.Key, @Composable (State<Boolean>) -> Unit>(
                ids[0] to { LemuroidButtonForeground(pressed = it, label = names[0]) },
                ids[1] to { LemuroidButtonForeground(pressed = it, label = names[1]) },
                ids[2] to { LemuroidButtonForeground(pressed = it, label = names[2]) },
                ids[3] to { LemuroidButtonForeground(pressed = it, label = names[3]) },
            ),
    )
}

// Wiimote + Nunchuk: esquerda = Nunchuk (analógico, C, Z) e direcional; direita = A, B, 1, 2 e ponteiro.

@Composable
fun PadKitScope.WiiNunchukLeft(
    modifier: Modifier = Modifier,
    settings: TouchControllerSettingsManager.Settings,
) {
    val keys = WiiKeys.NUNCHUK
    BaseLayoutLeft(
        settings = settings,
        modifier = modifier,
        primaryDial = { LemuroidControlCross(id = Id.DiscreteDirection(ComposeTouchLayouts.MOTION_SOURCE_DPAD)) },
        secondaryDials = {
            WiiButton(keys, "Z", 120f)
            WiiButton(keys, "C", 90f)
            WiiButton(keys, "−", 60f)
            WiiButton(keys, "ShakeN", 30f)
            SecondaryButtonMenuPlaceholder(settings)
            SecondaryAnalogLeft()
        },
    )
}

@Composable
fun PadKitScope.WiiNunchukRight(
    modifier: Modifier = Modifier,
    settings: TouchControllerSettingsManager.Settings,
) {
    val keys = WiiKeys.NUNCHUK
    BaseLayoutRight(
        settings = settings,
        modifier = modifier,
        primaryDial = { WiiFaceButtons(keys, listOf("A", "B", "1", "2")) },
        secondaryDials = {
            WiiButton(keys, "+", 120f)
            WiiButton(keys, "Home", 90f)
            WiiButton(keys, "Shake", 60f)
            SecondaryAnalogRight()
            SecondaryButtonMenu(settings)
        },
    )
}

// Wiimote deitado: direcional à esquerda; 2 e 1 (os principais) e A, B à direita.

@Composable
fun PadKitScope.WiiSidewaysLeft(
    modifier: Modifier = Modifier,
    settings: TouchControllerSettingsManager.Settings,
) {
    val keys = WiiKeys.SIDEWAYS
    BaseLayoutLeft(
        settings = settings,
        modifier = modifier,
        primaryDial = { LemuroidControlCross(id = Id.DiscreteDirection(ComposeTouchLayouts.MOTION_SOURCE_DPAD)) },
        secondaryDials = {
            WiiButton(keys, "Home", 90f)
            WiiButton(keys, "−", 60f)
            SecondaryButtonMenuPlaceholder(settings)
        },
    )
}

@Composable
fun PadKitScope.WiiSidewaysRight(
    modifier: Modifier = Modifier,
    settings: TouchControllerSettingsManager.Settings,
) {
    val keys = WiiKeys.SIDEWAYS
    BaseLayoutRight(
        settings = settings,
        modifier = modifier,
        primaryDial = { WiiFaceButtons(keys, listOf("2", "1", "B", "A")) },
        secondaryDials = {
            WiiButton(keys, "+", 120f)
            WiiButton(keys, "Shake", 90f)
            SecondaryButtonMenu(settings)
        },
    )
}

// Classic Controller: como um controle de dois analógicos (a, b, x, y na posição da Nintendo).

@Composable
fun PadKitScope.WiiClassicLeft(
    modifier: Modifier = Modifier,
    settings: TouchControllerSettingsManager.Settings,
) {
    val keys = WiiKeys.CLASSIC
    BaseLayoutLeft(
        settings = settings,
        modifier = modifier,
        primaryDial = { LemuroidControlCross(id = Id.DiscreteDirection(ComposeTouchLayouts.MOTION_SOURCE_DPAD)) },
        secondaryDials = {
            WiiButton(keys, "L", 120f)
            WiiButton(keys, "ZL", 90f)
            WiiButton(keys, "−", 60f)
            SecondaryButtonMenuPlaceholder(settings)
            SecondaryAnalogLeft()
        },
    )
}

@Composable
fun PadKitScope.WiiClassicRight(
    modifier: Modifier = Modifier,
    settings: TouchControllerSettingsManager.Settings,
) {
    val keys = WiiKeys.CLASSIC
    BaseLayoutRight(
        settings = settings,
        modifier = modifier,
        primaryDial = { WiiFaceButtons(keys, listOf("a", "b", "y", "x")) },
        secondaryDials = {
            WiiButton(keys, "+", 120f)
            WiiButton(keys, "ZR", 90f)
            WiiButton(keys, "R", 60f)
            SecondaryAnalogRight()
            SecondaryButtonMenu(settings)
        },
    )
}
