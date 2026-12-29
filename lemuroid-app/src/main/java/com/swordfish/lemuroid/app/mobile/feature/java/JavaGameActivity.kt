package com.swordfish.lemuroid.app.mobile.feature.java

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.soujoaomoraes.cartridge.j2me.JavaGameInstaller
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.playsoftware.j2meloader.config.Config
import java.io.File
import java.security.MessageDigest
import javax.microedition.util.ContextHolder

/**
 * Cartridge (spec 0014): porta de entrada dos Jogos Java. Roda no processo :game, converte o .jar na
 * primeira vez (files/java/converted/<chave>) e entrega o jogo à tela do motor do J2ME Loader
 * (MicroActivity), que fecha o processo ao sair do jogo.
 */
class JavaGameActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(
            TextView(this).apply {
                setText(R.string.cartridge_java_preparing)
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.BLACK)
                gravity = Gravity.CENTER
                textSize = 18f
            },
        )
        if (savedInstanceState != null) return

        val fileUri = intent.getStringExtra(EXTRA_FILE_URI)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: ""
        if (fileUri == null) {
            finish()
            return
        }
        ContextHolder.setAppContext(this)
        lifecycleScope.launch {
            val appDir =
                withContext(Dispatchers.IO) {
                    runCatching { prepare(Uri.parse(fileUri), gameKey(fileUri)) }
                        .onFailure { Log.e(TAG, "Não consegui preparar $fileUri", it) }
                        .getOrNull()
                }
            if (appDir == null) {
                (contentView() as? TextView)?.setText(R.string.cartridge_java_error)
                return@launch
            }
            Config.startApp(this@JavaGameActivity, title, appDir.path, false)
            finish()
        }
    }

    private fun contentView() = findViewById<android.view.ViewGroup>(android.R.id.content)?.getChildAt(0)

    private fun prepare(
        uri: Uri,
        key: String,
    ): File {
        val source = File(cacheDir, "java-source-$key.jar")
        try {
            contentResolver.openInputStream(uri).use { input ->
                requireNotNull(input) { "Não consegui abrir $uri" }
                source.outputStream().use { input.copyTo(it) }
            }
            return JavaGameInstaller.install(source, key)
        } finally {
            source.delete()
        }
    }

    companion object {
        private const val TAG = "JavaGameActivity"
        const val EXTRA_FILE_URI = "cartridge.java.FILE_URI"
        const val EXTRA_TITLE = "cartridge.java.TITLE"

        /** Chave estável do jogo a partir do endereço do arquivo: nome da pasta dos dados dele. */
        fun gameKey(fileUri: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(fileUri.toByteArray())
            return "j" + digest.take(10).joinToString("") { "%02x".format(it) }
        }

        fun launch(
            activity: Activity,
            game: Game,
        ) {
            activity.startActivity(
                Intent(activity, JavaGameActivity::class.java)
                    .putExtra(EXTRA_FILE_URI, game.fileUri)
                    .putExtra(EXTRA_TITLE, game.title),
            )
        }
    }
}
