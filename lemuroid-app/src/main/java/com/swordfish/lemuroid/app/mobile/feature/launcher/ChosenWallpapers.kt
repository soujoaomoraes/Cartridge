package com.swordfish.lemuroid.app.mobile.feature.launcher

import android.content.Context
import java.io.File
import java.io.InputStream

/**
 * Fundos escolhidos pela pessoa no próprio app (menu › "Trocar fundo deste console"), um por console:
 * `filesDir/wallpapers-escolhidos/<nome>.jpg`. Têm prioridade sobre a pasta `_arte` e o Epic Noir.
 * Spec: docs/specs/0008-trocar-fundo.md.
 */
object ChosenWallpapers {
    private const val TEMP_SUFFIX = ".tmp"
    private val validName = Regex("[a-z0-9_-]+")

    fun dir(context: Context) = File(context.filesDir, "wallpapers-escolhidos")

    /** Fundos escolhidos, por nome do [ArtPack]. */
    fun load(dir: File): Map<String, ArtRef> {
        val files = dir.listFiles { file -> file.extension == "jpg" } ?: return emptyMap()
        return files.associate { it.nameWithoutExtension to ArtRef(it.toURI().toString(), it.lastModified()) }
    }

    /** Copia a imagem para [name] (temporário e renomear: nunca fica um arquivo pela metade). */
    fun save(
        dir: File,
        name: String,
        input: InputStream,
    ) {
        require(validName.matches(name)) { "Nome de console inválido: $name" }
        dir.mkdirs()
        // Temporários de uma cópia interrompida (o app foi encerrado no meio) só ocupariam espaço.
        dir.listFiles { file -> file.name.endsWith(TEMP_SUFFIX) }?.forEach { it.delete() }
        val temp = File.createTempFile("dl-", TEMP_SUFFIX, dir)
        try {
            input.use { source -> temp.outputStream().use { source.copyTo(it) } }
            val target = File(dir, "$name.jpg")
            target.delete()
            check(temp.renameTo(target)) { "Não foi possível salvar o fundo de $name" }
        } finally {
            temp.delete()
        }
    }

    /** Volta ao fundo padrão daquele console. */
    fun remove(
        dir: File,
        name: String,
    ) {
        if (validName.matches(name)) File(dir, "$name.jpg").delete()
    }
}
