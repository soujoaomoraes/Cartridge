package com.swordfish.lemuroid.app.mobile.feature.java

import android.app.ActivityManager
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Cartridge (spec 0014, passo 6): "Reiniciar" e troca de tamanho de tela dos Jogos Java. O motor guarda
 * estado global, então o jogo só reabre num processo :game novo. Esta tela invisível roda no processo
 * do app: espera o :game antigo fechar e abre o jogo de novo pela JavaGameActivity. O aviso do tamanho
 * automático ([EXTRA_MESSAGE]) sai daqui: o Toast do processo :game sumiria com ele.
 */
class JavaRestartActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            finish()
            return
        }
        val extras = intent.extras
        val message = extras?.getString(EXTRA_MESSAGE)
        extras?.remove(EXTRA_MESSAGE)
        if (message != null) Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show()
        lifecycleScope.launch {
            val manager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
            val gameProcess = "$packageName:game"
            var steps = 0
            while (steps < MAX_WAIT_STEPS && manager.runningAppProcesses.orEmpty().any { it.processName == gameProcess }) {
                delay(WAIT_STEP_MS)
                steps++
            }
            if (extras != null) startActivity(Intent(this@JavaRestartActivity, JavaGameActivity::class.java).putExtras(extras))
            finish()
        }
    }

    companion object {
        /** Texto de um aviso para mostrar enquanto o jogo reabre. */
        const val EXTRA_MESSAGE = "cartridge-restart-message"

        private const val WAIT_STEP_MS = 100L
        private const val MAX_WAIT_STEPS = 50
    }
}
