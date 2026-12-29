// Cartridge (spec 0014): controle de toque dos Jogos Java (celulares antigos). GPLv3, como o resto do fork.
package com.swordfish.touchinput.radial.layouts

import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import com.swordfish.lemuroid.common.graphics.GraphicsUtils.rotatePoint
import com.swordfish.touchinput.radial.LocalLemuroidPadTheme
import com.swordfish.touchinput.radial.controls.LemuroidControlButton
import com.swordfish.touchinput.radial.controls.LemuroidControlCross
import com.swordfish.touchinput.radial.controls.LemuroidControlFaceButtons
import com.swordfish.touchinput.radial.layouts.shared.ComposeTouchLayouts
import com.swordfish.touchinput.radial.layouts.shared.SecondaryButtonMenu
import com.swordfish.touchinput.radial.settings.TouchControllerSettingsManager
import com.swordfish.touchinput.radial.ui.LemuroidButtonForeground
import com.swordfish.touchinput.radial.ui.LemuroidControlBackground
import gg.padkit.PadKitScope
import gg.padkit.anchors.Anchor
import gg.padkit.controls.ControlButton
import gg.padkit.ids.Id
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.collections.immutable.toPersistentMap
import kotlin.math.PI
import kotlin.math.sin

/**
 * Teclas do celular. Cada botão envia a tecla Android equivalente, que o motor dos Jogos Java
 * traduz para a tecla do celular (KEYCODE_5 vira o 5, SOFT_LEFT a tecla de função esquerda etc.).
 * Botão "123" troca o lado direito pelo teclado numérico inteiro (modo B). Botão "2468" (aceso quando
 * ligado) faz o direcional mandar 2, 4, 6 e 8, para os jogos que não usam as setas.
 */
object J2MEPad {
    const val KEY_TOGGLE_NUMPAD = KeyEvent.KEYCODE_NUM
    const val KEY_C = KeyEvent.KEYCODE_DEL
    const val KEY_TOGGLE_DIGITS = KeyEvent.KEYCODE_NUM_LOCK

    /**
     * Modo A: # em cima, * à esquerda, 5 à direita (OK/acelerar), 0 embaixo. Mesmo espaço dos 4 botões
     * do PS1 e da Nintendo: na borda do círculo, com o tamanho que a PadKit calcula para 4 botões.
     */
    val SIMPLE_KEYS =
        listOf(
            KeyEvent.KEYCODE_POUND to Offset(0f, -1f),
            KeyEvent.KEYCODE_STAR to Offset(-1f, 0f),
            KeyEvent.KEYCODE_5 to Offset(1f, 0f),
            KeyEvent.KEYCODE_0 to Offset(0f, 1f),
        )

    /** Modo B: teclado do celular, 3 colunas e 4 fileiras, dentro do círculo. */
    val NUMPAD_KEYS =
        listOf(
            KeyEvent.KEYCODE_1, KeyEvent.KEYCODE_2, KeyEvent.KEYCODE_3,
            KeyEvent.KEYCODE_4, KeyEvent.KEYCODE_5, KeyEvent.KEYCODE_6,
            KeyEvent.KEYCODE_7, KeyEvent.KEYCODE_8, KeyEvent.KEYCODE_9,
            KeyEvent.KEYCODE_STAR, KeyEvent.KEYCODE_0, KeyEvent.KEYCODE_POUND,
        ).mapIndexed { index, key ->
            key to Offset(-0.56f + 0.56f * (index % 3), -0.69f + 0.46f * (index / 3))
        }

    val SIMPLE_SIZE: Float = sin(PI / 4).let { it / (1 + it) }.toFloat()
    private const val NUMPAD_SIZE = 0.26f

    fun label(key: Int): String =
        when (key) {
            KeyEvent.KEYCODE_STAR -> "*"
            KeyEvent.KEYCODE_POUND -> "#"
            else -> (key - KeyEvent.KEYCODE_0).toString()
        }

    fun anchors(
        rotation: Float,
        numpad: Boolean,
    ): PersistentList<Anchor<Id.Key>> {
        val angle = rotation * TouchControllerSettingsManager.MAX_ROTATION.toDouble()
        val keys = if (numpad) NUMPAD_KEYS else SIMPLE_KEYS
        val size = if (numpad) NUMPAD_SIZE else SIMPLE_SIZE
        return keys.map { (key, position) ->
            Anchor(rotatePoint(position, angle), persistentSetOf(Id.Key(key)), size)
        }.toPersistentList()
    }
}

@Composable
fun PadKitScope.J2MELeft(
    modifier: Modifier = Modifier,
    settings: TouchControllerSettingsManager.Settings,
    digits: Boolean = false,
) {
    BaseLayoutLeft(
        settings = settings,
        modifier = modifier,
        primaryDial = { LemuroidControlCross(id = Id.DiscreteDirection(ComposeTouchLayouts.MOTION_SOURCE_DPAD)) },
        secondaryDials = {
            LemuroidControlButton(
                modifier = Modifier.radialPosition(120f),
                id = Id.Key(KeyEvent.KEYCODE_SOFT_LEFT),
                label = "Soft◀",
            )
            LemuroidControlButton(
                modifier = Modifier.radialPosition(60f),
                id = Id.Key(J2MEPad.KEY_TOGGLE_NUMPAD),
                label = "123",
            )
            // No lugar espelhado do ☰; fica aceso enquanto o direcional manda 2, 4, 6 e 8.
            val theme = LocalLemuroidPadTheme.current
            ControlButton(
                modifier =
                    Modifier
                        .radialPosition(-120f - 2f * settings.rotation * TouchControllerSettingsManager.MAX_ROTATION)
                        .padding(theme.padding),
                id = Id.Key(J2MEPad.KEY_TOGGLE_DIGITS),
                foreground = { pressed ->
                    val lit = remember(pressed, digits) { derivedStateOf { pressed.value || digits } }
                    LemuroidButtonForeground(pressed = lit, label = "2468")
                },
                background = { LemuroidControlBackground() },
            )
        },
    )
}

@Composable
fun PadKitScope.J2MERight(
    modifier: Modifier = Modifier,
    settings: TouchControllerSettingsManager.Settings,
    numpad: Boolean,
) {
    val anchors = remember(settings.rotation, numpad) { J2MEPad.anchors(settings.rotation, numpad) }
    val keys = if (numpad) J2MEPad.NUMPAD_KEYS else J2MEPad.SIMPLE_KEYS
    val foregrounds =
        remember(numpad) {
            keys.associate { (key, _) ->
                Id.Key(key) to @Composable { pressed: State<Boolean> ->
                    LemuroidButtonForeground(pressed = pressed, label = J2MEPad.label(key))
                }
            }.toPersistentMap()
        }

    BaseLayoutRight(
        settings = settings,
        modifier = modifier,
        primaryDial = {
            LemuroidControlFaceButtons(
                primaryAnchors = anchors,
                trackPointers = false,
                idsForegrounds = foregrounds,
            )
        },
        secondaryDials = {
            LemuroidControlButton(modifier = Modifier.radialPosition(120f), id = Id.Key(J2MEPad.KEY_C), label = "C")
            LemuroidControlButton(
                modifier = Modifier.radialPosition(60f),
                id = Id.Key(KeyEvent.KEYCODE_SOFT_RIGHT),
                label = "Soft▶",
            )
            SecondaryButtonMenu(settings)
        },
    )
}
