package com.swordfish.lemuroid.app.mobile.feature.java

import android.view.KeyEvent
import com.swordfish.touchinput.radial.layouts.J2MEPad
import gg.padkit.inputevents.InputEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Controle A + "123" dos Jogos Java (spec 0014, passo 4). */
class JavaControlsTest {
    private val sent = mutableListOf<Pair<Int, Boolean>>()
    private var toggles = 0
    private val menus = mutableListOf<Boolean>()
    private var digitToggles = 0
    private val input =
        JavaKeyInput({ key, pressed -> sent += key to pressed }, { toggles++ }, { menus += it }, { digitToggles++ })

    private fun button(
        id: Int,
        pressed: Boolean,
    ) = input.handle(listOf(InputEvent.Button(id, pressed)))

    @Test
    fun buttonsSendTheirKeyOncePerChange() {
        button(KeyEvent.KEYCODE_5, true)
        button(KeyEvent.KEYCODE_5, true)
        button(KeyEvent.KEYCODE_5, false)
        assertEquals(listOf(KeyEvent.KEYCODE_5 to true, KeyEvent.KEYCODE_5 to false), sent)
    }

    @Test
    fun directionPressesAndReleasesArrows() {
        input.direction(0f, 1f)
        input.direction(1f, 1f)
        input.direction(0f, 0f)
        assertEquals(
            listOf(
                KeyEvent.KEYCODE_DPAD_UP to true,
                KeyEvent.KEYCODE_DPAD_RIGHT to true,
                KeyEvent.KEYCODE_DPAD_UP to false,
                KeyEvent.KEYCODE_DPAD_RIGHT to false,
            ),
            sent,
        )
    }

    @Test
    fun numpadToggleReleasesHeldKeysAndIsNotSentToTheGame() {
        button(KeyEvent.KEYCODE_0, true)
        button(J2MEPad.KEY_TOGGLE_NUMPAD, true)
        button(J2MEPad.KEY_TOGGLE_NUMPAD, false)
        assertEquals(1, toggles)
        assertEquals(listOf(KeyEvent.KEYCODE_0 to true, KeyEvent.KEYCODE_0 to false), sent)
        // A soltura do 0 que chega depois da troca não manda nada de novo.
        button(KeyEvent.KEYCODE_0, false)
        assertEquals(2, sent.size)
    }

    @Test
    fun digitsToggleReleasesTheDirectionAndIsNotSentToTheGame() {
        input.direction(0f, 1f)
        button(J2MEPad.KEY_TOGGLE_DIGITS, true)
        button(J2MEPad.KEY_TOGGLE_DIGITS, false)
        assertEquals(1, digitToggles)
        assertEquals(listOf(KeyEvent.KEYCODE_DPAD_UP to true, KeyEvent.KEYCODE_DPAD_UP to false), sent)
    }

    @Test
    fun menuButtonReportsPressAndReleaseForTheHold() {
        button(KeyEvent.KEYCODE_BUTTON_MODE, true)
        button(KeyEvent.KEYCODE_BUTTON_MODE, false)
        assertEquals(listOf(true, false), menus)
        assertTrue(sent.isEmpty())
    }

    @Test
    fun releaseAllLetsGoOfEverything() {
        button(KeyEvent.KEYCODE_STAR, true)
        input.direction(-1f, 0f)
        input.releaseAll()
        assertEquals(KeyEvent.KEYCODE_STAR to false, sent[2])
        assertEquals(KeyEvent.KEYCODE_DPAD_LEFT to false, sent[3])
    }

    @Test
    fun simpleKeysAreSpacedLikeTheOtherConsoles() {
        // Mesma conta da PadKit para 4 botões (PS1, Nintendo): na borda do círculo, tamanho sin(π/4)/(1+sin(π/4)).
        val size = kotlin.math.sin(Math.PI / 4).let { it / (1 + it) }.toFloat()
        assertEquals(size, J2MEPad.SIMPLE_SIZE, 0.001f)
        J2MEPad.SIMPLE_KEYS.forEach { (_, position) -> assertEquals(1f, position.getDistance(), 0.001f) }
    }

    @Test
    fun holdingTheMenuOpensItOnlyAfterTheDelay() {
        val scheduled = mutableListOf<Runnable>()
        var opened = 0
        val hold = JavaMenuHold(post = { scheduled += it }, remove = { scheduled -= it }, open = { opened++ })
        hold.pressed(true)
        hold.pressed(false)
        assertTrue(scheduled.isEmpty())
        assertEquals(0, opened)
        hold.pressed(true)
        scheduled.toList().forEach { it.run() }
        assertEquals(1, opened)
    }

    @Test
    fun numpadHasTheTwelvePhoneKeysInsideTheCircle() {
        assertEquals(12, J2MEPad.NUMPAD_KEYS.map { it.first }.toSet().size)
        assertEquals(listOf("#", "*", "5", "0"), J2MEPad.SIMPLE_KEYS.map { J2MEPad.label(it.first) })
        (J2MEPad.NUMPAD_KEYS + J2MEPad.SIMPLE_KEYS).forEach { (_, position) ->
            assertTrue(position.getDistance() <= 1f)
        }
    }
}
