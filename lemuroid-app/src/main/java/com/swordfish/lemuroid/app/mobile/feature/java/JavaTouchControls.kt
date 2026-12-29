package com.swordfish.lemuroid.app.mobile.feature.java

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.soujoaomoraes.cartridge.j2me.ScreenKeys
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.shared.game.viewmodel.GameViewModelTouchControls.Companion.MENU_LOADING_ANIMATION_MILLIS
import com.swordfish.touchinput.radial.ui.LemuroidButtonPressFeedback
import com.swordfish.touchinput.controller.R as TouchR
import com.swordfish.touchinput.radial.LemuroidPadTheme
import com.swordfish.touchinput.radial.LocalLemuroidPadTheme
import com.swordfish.touchinput.radial.layouts.J2MELeft
import com.swordfish.touchinput.radial.layouts.J2MERight
import com.swordfish.touchinput.radial.settings.TouchControllerSettingsManager
import gg.padkit.PadKit
import gg.padkit.config.HapticFeedbackType
import javax.microedition.shell.MicroActivity

/**
 * Cartridge (spec 0014): põe o controle de toque do Cartridge (A + "123") por cima da tela de jogo do
 * motor (MicroActivity, do módulo Apache cartridge-j2me), sem o motor depender do código GPL do app.
 * Registrado pela JavaGameActivity no processo :game.
 */
object JavaTouchControls : Application.ActivityLifecycleCallbacks {
    private const val TAG_KEY = 0x0C47_0014
    // Deitado, cada lado não passa disso: a área de toque da PadKit é o retângulo inteiro.
    private const val MAX_SIDE_WIDTH_DP = 230
    private const val SIDE_HEIGHT_RATIO = 1.3f

    fun register(application: Application) {
        application.unregisterActivityLifecycleCallbacks(this)
        application.registerActivityLifecycleCallbacks(this)
    }

    // Depois do onCreate da MicroActivity (que chama setContentView), para a camada não ser apagada.
    override fun onActivityStarted(activity: Activity) {
        if (activity !is MicroActivity) return
        val content = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        if (content.getTag(TAG_KEY) != null) return

        val numpad = mutableStateOf(false)
        val digits = mutableStateOf(JavaGameMenu.isDpadDigits(activity))
        // O ☰ abre segurado, com a mesma animação e o mesmo tempo dos outros consoles.
        val menuPressed = mutableStateOf(false)
        val handler = Handler(Looper.getMainLooper())
        val menuHold =
            JavaMenuHold(
                post = { handler.postDelayed(it, MENU_LOADING_ANIMATION_MILLIS.toLong()) },
                remove = { handler.removeCallbacks(it) },
                open = {
                    menuPressed.value = false
                    activity.openOptionsMenu()
                },
            )
        activity.setDpadAsDigits(digits.value)
        val input =
            JavaKeyInput(
                send = { keyCode, pressed -> sendKey(activity, keyCode, pressed) },
                onToggleNumpad = { numpad.value = !numpad.value },
                onMenu = { pressed ->
                    menuPressed.value = pressed
                    menuHold.pressed(pressed)
                },
                onToggleDigits = {
                    digits.value = !digits.value
                    activity.setDpadAsDigits(digits.value)
                    JavaGameMenu.setDpadDigits(activity, digits.value)
                    val message = if (digits.value) R.string.cartridge_java_dpad_digits else R.string.cartridge_java_dpad_arrows
                    Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
                },
            )
        content.setTag(TAG_KEY, input)
        // O ☰ (toque, Select, Guide e o voltar do Android) abre o menu do Cartridge, não o do motor.
        activity.setCartridgeMenu { JavaGameMenu.show(activity) }
        JavaGameMenu.watchScreenSize(activity)
        // Uma camada por lado, do tamanho do controle, presa nos cantos de baixo: os toques fora dela
        // chegam ao jogo (jogos de toque, listas e formulários).
        // O contêiner de tela inteira não é clicável, então não segura toques.
        val container = FrameLayout(activity)
        // A animação lê o tema dos botões: sem ele, o jogo fecha com erro.
        addSide(container, Gravity.CENTER) {
            CompositionLocalProvider(LocalLemuroidPadTheme provides LemuroidPadTheme()) {
                LemuroidButtonPressFeedback(
                    pressed = menuPressed.value,
                    animationDurationMillis = MENU_LOADING_ANIMATION_MILLIS,
                    icon = TouchR.drawable.button_menu,
                )
            }
        }
        val left = addSide(container, Gravity.BOTTOM or Gravity.START) { Side(input, left = true, numpad = false, digits = digits.value) }
        val right = addSide(container, Gravity.BOTTOM or Gravity.END) { Side(input, left = false, numpad = numpad.value, digits = false) }
        // A tela do jogo fica fora do controle: em pé, acima dele; deitado, entre os dois lados.
        val updateArea = {
            if (left.width > 0 && right.width > 0) {
                val area = JavaGameMenu.controlsArea(container.width, container.height, left.bounds(), right.bounds())
                activity.setControlsArea(area[0], area[1], area[2], area[3])
            }
        }
        left.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updateArea() }
        right.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updateArea() }
        activity.addContentView(
            container,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
    }

    private fun View.bounds() = intArrayOf(left, top, right, bottom)

    private fun addSide(
        container: FrameLayout,
        gravity: Int,
        content: @Composable () -> Unit,
    ): View {
        val view =
            ComposeView(container.context).apply {
                // O foco fica com a tela do jogo, que recebe as teclas.
                isFocusable = false
                isFocusableInTouchMode = false
                descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                // O motor reconhece a camada: um toque nela não fecha o menu de comandos.
                tag = ScreenKeys.TOUCH_CONTROLS_TAG
                setContent(content)
            }
        container.addView(
            view,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                gravity,
            ),
        )
        return view
    }

    // Solta as teclas antes da pausa do motor (Android 10+); no onActivityPaused de novo, por garantia.
    override fun onActivityPrePaused(activity: Activity) = onActivityPaused(activity)

    override fun onActivityPaused(activity: Activity) {
        val content = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        (content.getTag(TAG_KEY) as? JavaKeyInput)?.releaseAll()
    }

    private fun sendKey(
        activity: Activity,
        keyCode: Int,
        pressed: Boolean,
    ) {
        val now = SystemClock.uptimeMillis()
        val action = if (pressed) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP
        activity.dispatchKeyEvent(KeyEvent(now, now, action, keyCode, 0))
    }

    @Composable
    private fun Side(
        input: JavaKeyInput,
        left: Boolean,
        numpad: Boolean,
        digits: Boolean,
    ) {
        val settings = TouchControllerSettingsManager.Settings()
        val configuration = LocalConfiguration.current
        // Cada lado: metade da largura (no máximo 230 dp), com altura para o anel de botões de cima.
        val width = minOf(configuration.screenWidthDp / 2, MAX_SIDE_WIDTH_DP).dp
        val height = minOf(width * SIDE_HEIGHT_RATIO, configuration.screenHeightDp.dp)
        PadKit(
            modifier =
                Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    .size(width, height),
            onInputEvents = { input.handle(it) },
            hapticFeedbackType = HapticFeedbackType.PRESS,
        ) {
            CompositionLocalProvider(LocalLemuroidPadTheme provides LemuroidPadTheme()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    val pad = Modifier.fillMaxWidth()
                    if (left) J2MELeft(pad, settings, digits) else J2MERight(pad, settings, numpad)
                }
            }
        }
    }

    override fun onActivityCreated(
        activity: Activity,
        savedInstanceState: Bundle?,
    ) = Unit

    override fun onActivityResumed(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(
        activity: Activity,
        outState: Bundle,
    ) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit
}
