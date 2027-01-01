package com.swordfish.lemuroid.app.shared.game.netplay

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.shared.game.BaseGameActivity

/**
 * Cartridge (spec 0017): no ☰ › Cabo link o jogo fecha e reabre num processo novo. Enquanto o processo
 * antigo fecha, a tela de baixo (a inicial) apareceria; esta capa escura com "Conectando…" a cobre
 * desde o primeiro quadro (o resultado chega antes do onResume) até o jogo reaberto ficar por cima.
 */
object CaboRelaunchCover {
    private const val TAG = "cartridge-cabo-cover"

    /** Cobre a tela se o jogo que acabou de fechar vai reabrir no modo cabo. */
    fun showIfRelaunching(
        activity: Activity,
        data: Intent?,
    ) {
        val restart = data?.getBooleanExtra(BaseGameActivity.PLAY_GAME_RESULT_RESTART, false) == true // Cartridge (spec 0019)
        if (data?.getSerializableExtra(BaseGameActivity.PLAY_GAME_RESULT_CABO_LINK) == null && !restart) return
        val content = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        if (content.findViewWithTag<View>(TAG) != null) return
        val full = ViewGroup.LayoutParams.MATCH_PARENT
        val text = if (restart) R.string.cartridge_netplay_restarting else R.string.cartridge_cabo_link_connecting
        content.addView(build(activity, text), ViewGroup.LayoutParams(full, full))
    }

    /** Tira a capa depois de [delayMillis] (o jogo reaberto leva um instante para aparecer). */
    fun hide(
        activity: Activity,
        delayMillis: Long,
    ) {
        val content = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        content.postDelayed({ content.findViewWithTag<View>(TAG)?.let { content.removeView(it) } }, delayMillis)
    }

    private fun build(
        activity: Activity,
        text: Int,
    ): View {
        val column =
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                addView(ProgressBar(activity))
                addView(
                    TextView(activity).apply {
                        setText(text)
                        setTextColor(Color.WHITE)
                        val pad = (16 * resources.displayMetrics.density).toInt()
                        setPadding(0, pad, 0, 0)
                    },
                )
            }
        return FrameLayout(activity).apply {
            tag = TAG
            setBackgroundColor(Color.BLACK)
            isClickable = true // não deixa tocar na tela inicial por baixo
            val wrap = FrameLayout.LayoutParams.WRAP_CONTENT
            addView(column, FrameLayout.LayoutParams(wrap, wrap, Gravity.CENTER))
        }
    }
}
