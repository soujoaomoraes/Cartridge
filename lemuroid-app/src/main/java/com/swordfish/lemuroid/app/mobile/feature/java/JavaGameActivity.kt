package com.swordfish.lemuroid.app.mobile.feature.java

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.util.Log
import android.text.util.Linkify
import android.view.Gravity
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.soujoaomoraes.cartridge.j2me.JavaGameInstaller
import com.soujoaomoraes.cartridge.j2me.M3gModule
import com.swordfish.lemuroid.lib.bios.CartridgeBios
import dalvik.system.DexClassLoader
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.playsoftware.j2meloader.config.Config
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import javax.microedition.shell.MicroLoader
import javax.microedition.util.ContextHolder

/**
 * Cartridge (spec 0014): porta de entrada dos Jogos Java. Roda no processo :game, converte o .jar na
 * primeira vez (files/java/converted/<chave>) e entrega o jogo à tela do motor do J2ME Loader
 * (MicroActivity), que fecha o processo ao sair do jogo. Se sair daqui sem abrir o jogo (erro), fecha o
 * processo também: senão a trava do processo :game ficaria presa e nenhum jogo abriria.
 */
class JavaGameActivity : ComponentActivity() {
    private var gameStarted = false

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
        // Girar a tela não recria esta tela (configChanges no manifesto), então a preparação não é cortada.
        val fileUri = intent.getStringExtra(EXTRA_FILE_URI)
        val fileName = intent.getStringExtra(EXTRA_FILE_NAME)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: ""
        if (fileUri == null || fileName == null) {
            finish()
            return
        }
        ContextHolder.setAppContext(this)
        JavaGameMenu.launchExtras = intent.extras
        JavaTouchControls.register(application)
        lifecycleScope.launch {
            val prepared =
                withContext(Dispatchers.IO) {
                    runCatching { prepare(Uri.parse(fileUri), gameKey(fileName)) }
                        .onFailure { Log.e(TAG, "Não consegui preparar $fileUri", it) }
                        .getOrElse { Prepared.Failed(R.string.cartridge_java_error) }
                }
            val appDir =
                when (prepared) {
                    is Prepared.Ready -> prepared.appDir
                    is Prepared.Failed -> {
                        showMessage(prepared.message)
                        return@launch
                    }
                }
            if (!Config.startApp(this@JavaGameActivity, title, appDir.path, false)) {
                (contentView() as? TextView)?.setText(R.string.cartridge_java_error)
                return@launch
            }
            gameStarted = true
            finish()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing && !gameStarted) Process.killProcess(Process.myPid())
    }

    private fun contentView() = findViewById<android.view.ViewGroup>(android.R.id.content)?.getChildAt(0)

    private fun showMessage(message: Int) {
        (contentView() as? TextView)?.apply {
            setText(message)
            setPadding(MESSAGE_PADDING, MESSAGE_PADDING, MESSAGE_PADDING, MESSAGE_PADDING)
            Linkify.addLinks(this, M3gModule.LINK, null)
        }
    }

    private sealed interface Prepared {
        data class Ready(val appDir: File) : Prepared

        data class Failed(val message: Int) : Prepared
    }

    private fun prepare(
        uri: Uri,
        key: String,
    ): Prepared {
        val source = File(cacheDir, "java-source-$key.jar")
        try {
            contentResolver.openInputStream(uri).use { input ->
                requireNotNull(input) { "Não consegui abrir $uri" }
                source.outputStream().use { input.copyTo(it) }
            }
            val appDir = JavaGameInstaller.install(source, key)
            if (M3gModule.usesM3g(source)) loadM3g()?.let { return Prepared.Failed(it) }
            return Prepared.Ready(appDir)
        } finally {
            source.delete()
        }
    }

    /**
     * O 3D da Nokia (EPL-1.0) não vem no app: é o cartridge-m3g.zip que a pessoa põe na pasta bios
     * (spec 0014). Abre o zip e o entrega ao motor; devolve a mensagem de erro, ou null se deu certo.
     */
    private fun loadM3g(): Int? {
        val zip = File(File(filesDir, "system"), CartridgeBios.M3G_FILE)
        if (!zip.isFile) return R.string.cartridge_java_m3g_missing
        return try {
            // O ABI do processo, não o do aparelho (APK arm64 num x86_64 com tradução roda como arm64).
            val abis = M3gModule.abiOf(applicationInfo.nativeLibraryDir)?.let { arrayOf(it) } ?: Build.SUPPORTED_ABIS
            val installed = M3gModule.install(zip, File(filesDir, M3G_DIR), abis)
            val loader = DexClassLoader(installed.dex.path, codeCacheDir.path, installed.libDir.path, classLoader)
            MicroLoader.setM3gClassLoader(loader)
            null
        } catch (e: M3gModule.WrongVersionException) {
            Log.e(TAG, "cartridge-m3g.zip de outra versão", e)
            R.string.cartridge_java_m3g_version
        } catch (e: IOException) {
            // Zip sem o ABI do aparelho, disco cheio, zip estragado...
            Log.e(TAG, "Não consegui abrir o cartridge-m3g.zip", e)
            R.string.cartridge_java_m3g_error
        }
    }

    companion object {
        private const val TAG = "JavaGameActivity"
        private const val M3G_DIR = "java-m3g"
        private const val MESSAGE_PADDING = 48
        const val EXTRA_FILE_URI = "cartridge.java.FILE_URI"
        const val EXTRA_FILE_NAME = "cartridge.java.FILE_NAME"
        const val EXTRA_TITLE = "cartridge.java.TITLE"

        /**
         * Chave do jogo (nome da pasta dos saves e da configuração), pelo nome do arquivo: trocar ou
         * reescolher a pasta de jogos muda o endereço, mas os saves continuam os mesmos.
         */
        fun gameKey(fileName: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(fileName.lowercase().toByteArray())
            return "j" + digest.take(10).joinToString("") { "%02x".format(it) }
        }

        fun launch(
            activity: Activity,
            game: Game,
        ) {
            activity.startActivity(
                Intent(activity, JavaGameActivity::class.java)
                    .putExtra(EXTRA_FILE_URI, game.fileUri)
                    .putExtra(EXTRA_FILE_NAME, game.fileName)
                    .putExtra(EXTRA_TITLE, game.title),
            )
        }
    }
}
