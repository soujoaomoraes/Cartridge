package com.swordfish.lemuroid.app.mobile.feature.java

import android.view.KeyEvent
import com.swordfish.touchinput.radial.layouts.J2MEPad
import gg.padkit.inputevents.InputEvent

/**
 * Cartridge (spec 0014): traduz os eventos do controle de toque (PadKit) em teclas Android, que o
 * motor dos Jogos Java converte em teclas do celular. Guarda o que está apertado para soltar tudo
 * quando o jogo perde o foco ou o lado direito troca de modo.
 */
class JavaKeyInput(
    private val send: (keyCode: Int, pressed: Boolean) -> Unit,
    private val onToggleNumpad: () -> Unit,
    // Apertar e soltar o ☰: quem chama decide quando abrir (segurando, como nos outros consoles).
    private val onMenu: (pressed: Boolean) -> Unit,
    private val onToggleDigits: () -> Unit = {},
) {
    private val pressedKeys = linkedSetOf<Int>()
    private var directionKeys = emptySet<Int>()

    fun handle(events: List<InputEvent>) {
        events.forEach { event ->
            when (event) {
                is InputEvent.Button -> button(event.id, event.pressed)
                is InputEvent.DiscreteDirection -> direction(event.direction.x, event.direction.y)
                is InputEvent.ContinuousDirection -> direction(event.direction.x, event.direction.y)
            }
        }
    }

    private fun button(
        id: Int,
        pressed: Boolean,
    ) {
        when (id) {
            J2MEPad.KEY_TOGGLE_NUMPAD ->
                if (pressed) {
                    releaseButtons()
                    onToggleNumpad()
                }
            J2MEPad.KEY_TOGGLE_DIGITS ->
                if (pressed) {
                    // Solta a seta apertada antes da troca, senão ela ficaria presa no jogo.
                    direction(0f, 0f)
                    onToggleDigits()
                }
            KeyEvent.KEYCODE_BUTTON_MODE -> onMenu(pressed)
            else -> {
                val changed = if (pressed) pressedKeys.add(id) else pressedKeys.remove(id)
                if (changed) send(id, pressed)
            }
        }
    }

    /** Direcional da PadKit: y positivo é para cima. Diagonais apertam as duas setas. */
    fun direction(
        x: Float,
        y: Float,
    ) {
        val next = directionKeys(x, y)
        (directionKeys - next).forEach { send(it, false) }
        (next - directionKeys).forEach { send(it, true) }
        directionKeys = next
    }

    fun releaseAll() {
        releaseButtons()
        onMenu(false)
        direction(0f, 0f)
    }

    private fun releaseButtons() {
        pressedKeys.toList().forEach { send(it, false) }
        pressedKeys.clear()
    }

    companion object {
        private const val THRESHOLD = 0.5f

        fun directionKeys(
            x: Float,
            y: Float,
        ): Set<Int> =
            buildSet {
                if (y > THRESHOLD) add(KeyEvent.KEYCODE_DPAD_UP)
                if (y < -THRESHOLD) add(KeyEvent.KEYCODE_DPAD_DOWN)
                if (x < -THRESHOLD) add(KeyEvent.KEYCODE_DPAD_LEFT)
                if (x > THRESHOLD) add(KeyEvent.KEYCODE_DPAD_RIGHT)
            }
    }
}
