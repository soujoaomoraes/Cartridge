package com.swordfish.lemuroid.app.mobile.feature.java

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import com.soujoaomoraes.cartridge.j2me.ScreenSize
import com.swordfish.lemuroid.R
import ru.playsoftware.j2meloader.config.Config
import ru.playsoftware.j2meloader.config.ProfileModel
import ru.playsoftware.j2meloader.config.ProfilesManager
import java.io.File
import javax.microedition.shell.MicroActivity

/**
 * Cartridge (spec 0014, passo 6): o menu ☰ dos Jogos Java, no lugar do menu do motor. Continuar,
 * reiniciar, tamanho da tela (por jogo; reabre o jogo), girar a tela (por jogo), ver os controles e
 * sair. O jogo fica pausado enquanto o menu está aberto. Roda no processo :game.
 */
object JavaGameMenu {
    private val DIALOG_THEME = androidx.appcompat.R.style.Theme_AppCompat_Dialog_Alert

    /** O que a JavaGameActivity recebeu do launcher, para o "Reiniciar" abrir o mesmo jogo. */
    @Volatile
    var launchExtras: Bundle? = null

    private const val SIZE_CHECKED = "cartridge-tamanho-conferido"

    fun isSizeChecked(configDir: File) = File(configDir, SIZE_CHECKED).isFile

    // Botão "2468" do controle: guardado por jogo, na pasta de configuração dele.
    private const val DPAD_DIGITS = "cartridge-direcional-2468"

    fun isDpadDigits(configDir: File) = File(configDir, DPAD_DIGITS).isFile

    fun setDpadDigits(
        configDir: File,
        on: Boolean,
    ) {
        val file = File(configDir, DPAD_DIGITS)
        if (on) {
            configDir.mkdirs()
            file.writeText("1")
        } else {
            file.delete()
        }
    }

    fun isDpadDigits(activity: MicroActivity): Boolean = configDir(activity)?.let { isDpadDigits(it) } ?: false

    fun setDpadDigits(
        activity: MicroActivity,
        on: Boolean,
    ) {
        configDir(activity)?.let { setDpadDigits(it, on) }
    }

    fun markSizeChecked(configDir: File) {
        configDir.mkdirs()
        File(configDir, SIZE_CHECKED).writeText("1")
    }

    /** O jogo diz o tamanho no manifesto e a configuração está nele: o manifesto vence, nada a observar. */
    fun usesManifestSize(
        manifestSize: IntArray?,
        width: Int,
        height: Int,
    ) = manifestSize != null && manifestSize[0] == width && manifestSize[1] == height

    /**
     * O que fazer com o resultado do motor. Sem sugestão, o tamanho fica como está e o jogo é marcado
     * como conferido. Com sugestão, salva primeiro e só depois marca; se não der para aplicar (sem como
     * reabrir o jogo ou sem a configuração) ou salvar falhar, não marca: tenta de novo na próxima
     * abertura. Devolve se o jogo deve reabrir.
     */
    fun applySuggestion(
        suggestion: IntArray?,
        canApply: Boolean,
        save: (IntArray) -> Boolean,
        mark: () -> Unit,
    ): Boolean {
        if (suggestion == null) {
            mark()
            return false
        }
        if (!canApply || !save(suggestion)) return false
        mark()
        return true
    }

    /**
     * Na primeira vez que o jogo abre, o motor observa que parte da tela ele usa (spec 0014). Se o jogo
     * foi feito para uma tela menor (desenha a partir do canto), o tamanho muda e o jogo reabre uma única
     * vez. Se o tamanho veio do manifesto do jogo, ele vence e nada é observado. Escolher o tamanho pelo
     * ☰ também conta como conferido.
     */
    fun watchScreenSize(activity: MicroActivity) {
        val configDir = configDir(activity) ?: return
        if (isSizeChecked(configDir)) return
        val config = loadConfig(activity)
        if (config != null) {
            val manifestSize = ScreenSize.fromManifest(Config.readManifest(File(activity.appPath)))
            if (usesManifestSize(manifestSize, config.screenWidth, config.screenHeight)) {
                markSizeChecked(configDir)
                return
            }
        }
        activity.watchScreenUsage { suggestion ->
            if (activity.isFinishing || isSizeChecked(configDir)) return@watchScreenUsage
            // Relida agora: o "Girar a tela" pode ter mudado a configuração enquanto o motor olhava.
            val current = if (suggestion != null) loadConfig(activity) else null
            val restart =
                applySuggestion(
                    suggestion,
                    canApply = current != null && launchExtras != null,
                    save = { size ->
                        current != null &&
                            ProfilesManager.saveConfig(
                                current.apply {
                                    screenWidth = size[0]
                                    screenHeight = size[1]
                                },
                            )
                    },
                    mark = { markSizeChecked(configDir) },
                )
            if (restart && suggestion != null) {
                // O aviso sai da JavaRestartActivity (processo do app): este processo fecha já.
                restart(activity, activity.getString(R.string.cartridge_java_size_auto, ScreenSize.label(suggestion)))
            }
        }
    }

    /**
     * Espaço do controle de toque, medido de cada borda da tela (esquerda, cima, direita, baixo), a partir
     * dos retângulos (esquerda, cima, direita, baixo) das duas camadas. Em pé o controle fica embaixo;
     * deitado, dos lados. Se sobrar menos de um terço da janela para o jogo (tela dividida, janela
     * flutuante), não reserva nada e o controle fica por cima, como antes.
     */
    fun controlsArea(
        rootWidth: Int,
        rootHeight: Int,
        left: IntArray,
        right: IntArray,
    ): IntArray {
        val area =
            if (rootWidth > rootHeight) {
                intArrayOf(left[2], 0, rootWidth - right[0], 0)
            } else {
                intArrayOf(0, 0, 0, rootHeight - minOf(left[1], right[1]))
            }
        val freeWidth = rootWidth - area[0] - area[2]
        val freeHeight = rootHeight - area[1] - area[3]
        return if (freeWidth * 3 < rootWidth || freeHeight * 3 < rootHeight) IntArray(4) else area
    }

    fun orientationIndex(orientation: Int): Int =
        when (orientation) {
            MicroActivity.ORIENTATION_PORTRAIT -> 1
            MicroActivity.ORIENTATION_LANDSCAPE -> 2
            else -> 0
        }

    fun orientationAt(index: Int): Int =
        when (index) {
            1 -> MicroActivity.ORIENTATION_PORTRAIT
            2 -> MicroActivity.ORIENTATION_LANDSCAPE
            else -> MicroActivity.ORIENTATION_DEFAULT
        }

    fun sizeLabels(
        gameSize: IntArray?,
        gameSuffix: String,
    ): List<String> =
        ScreenSize.options(gameSize).map { size ->
            val label = ScreenSize.label(size)
            if (gameSize != null && size[0] == gameSize[0] && size[1] == gameSize[1]) "$label $gameSuffix" else label
        }

    fun show(activity: MicroActivity) {
        if (activity.isFinishing) return
        val config = loadConfig(activity)
        activity.pauseGame()
        val size = config?.let { "${it.screenWidth}x${it.screenHeight}" } ?: ScreenSize.label(ScreenSize.DEFAULT)
        val items =
            arrayOf(
                activity.getString(R.string.cartridge_java_menu_continue),
                activity.getString(R.string.game_menu_restart),
                activity.getString(R.string.cartridge_java_menu_screen_size, size),
                activity.getString(R.string.cartridge_java_menu_rotate),
                activity.getString(R.string.cartridge_java_menu_controls),
                activity.getString(R.string.game_menu_quit),
            )
        AlertDialog.Builder(activity, DIALOG_THEME)
            .setTitle(launchExtras?.getString(JavaGameActivity.EXTRA_TITLE) ?: activity.getString(R.string.game_menu_title))
            .setItems(items) { _, which ->
                when (which) {
                    1 -> restart(activity)
                    2 -> if (config != null) showScreenSize(activity, config) else activity.resumeGame()
                    3 -> if (config != null) showRotate(activity, config) else activity.resumeGame()
                    4 -> showControls(activity)
                    5 -> activity.exitGame()
                    else -> activity.resumeGame()
                }
            }
            .setOnCancelListener { activity.resumeGame() }
            .show()
            .listView
            // "Continuar" já vem marcado: o A do controle confirma sem andar antes. A janela sai do modo de
            // toque (nele a lista não mostra seleção) e marca depois de a lista ser montada.
            ?.let { list ->
                list.post {
                    list.requestFocusFromTouch()
                    list.setSelection(0)
                }
            }
    }

    private fun showScreenSize(
        activity: MicroActivity,
        config: ProfileModel,
    ) {
        val gameSize = ScreenSize.fromManifest(Config.readManifest(File(activity.appPath)))
        val options = ScreenSize.options(gameSize)
        val labels = sizeLabels(gameSize, activity.getString(R.string.cartridge_java_size_game))
        val current = ScreenSize.indexOf(options, config.screenWidth, config.screenHeight)
        AlertDialog.Builder(activity, DIALOG_THEME)
            .setTitle(R.string.cartridge_java_size_title)
            .setSingleChoiceItems(labels.toTypedArray(), current) { dialog, which ->
                dialog.dismiss()
                if (which == current) {
                    activity.resumeGame()
                    return@setSingleChoiceItems
                }
                config.screenWidth = options[which][0]
                config.screenHeight = options[which][1]
                ProfilesManager.saveConfig(config)
                configDir(activity)?.let { markSizeChecked(it) }
                restart(activity)
            }
            .setOnCancelListener { activity.resumeGame() }
            .show()
    }

    private fun showRotate(
        activity: MicroActivity,
        config: ProfileModel,
    ) {
        val labels =
            arrayOf(
                activity.getString(R.string.cartridge_java_rotate_device),
                activity.getString(R.string.cartridge_java_rotate_portrait),
                activity.getString(R.string.cartridge_java_rotate_landscape),
            )
        AlertDialog.Builder(activity, DIALOG_THEME)
            .setTitle(R.string.cartridge_java_menu_rotate)
            .setSingleChoiceItems(labels, orientationIndex(config.orientation)) { dialog, which ->
                dialog.dismiss()
                config.orientation = orientationAt(which)
                ProfilesManager.saveConfig(config)
                activity.setScreenOrientation(config.orientation)
                activity.resumeGame()
            }
            .setOnCancelListener { activity.resumeGame() }
            .show()
    }

    private fun showControls(activity: MicroActivity) {
        AlertDialog.Builder(activity, DIALOG_THEME)
            .setTitle(R.string.cartridge_java_menu_controls)
            .setMessage(R.string.cartridge_java_controls_text)
            .setPositiveButton(android.R.string.ok, null)
            .setOnDismissListener { activity.resumeGame() }
            .show()
            // O foco vai para o OK (senão fica no texto e o A do controle não fecha a janela).
            .getButton(AlertDialog.BUTTON_POSITIVE)
            ?.let { ok -> ok.post { ok.requestFocusFromTouch() } }
    }

    /**
     * Fecha o processo do jogo e abre o mesmo jogo de novo (pela JavaRestartActivity, no processo do app).
     * O aviso [message], se houver, aparece por ela.
     */
    private fun restart(
        activity: MicroActivity,
        message: String? = null,
    ) {
        val extras = launchExtras
        if (extras != null) {
            val intent = Intent(activity, JavaRestartActivity::class.java).putExtras(extras)
            if (message != null) intent.putExtra(JavaRestartActivity.EXTRA_MESSAGE, message)
            activity.startActivity(intent)
        }
        activity.exitGame()
    }

    private fun configDir(activity: MicroActivity): File? {
        val appPath = activity.appPath ?: return null
        return File(Config.getConfigsDir(), File(appPath).name)
    }

    private fun loadConfig(activity: MicroActivity): ProfileModel? {
        return ProfilesManager.loadConfig(configDir(activity) ?: return null)
    }
}
