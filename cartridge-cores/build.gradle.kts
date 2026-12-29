// Cartridge (GPLv3): núcleos extras empacotados no APK (spec 0007), sem pôr os .so no git.
// A tarefa downloadCartridgeCores lê cores.txt, baixa cada núcleo, confere o SHA-256 e entrega a pasta
// de jniLibs ao Android. O CoreUpdaterImpl e o GameLoader do Lemuroid já procuram núcleos no nativeLibraryDir.

import java.io.File
import java.net.URI
import java.security.MessageDigest
import java.util.zip.ZipInputStream

plugins {
    id("com.android.library")
    id("kotlin-android")
}

android {
    kotlinOptions {
        jvmTarget = "17"
    }
    namespace = "com.soujoaomoraes.cartridge.cores"
}

abstract class DownloadCartridgeCores : DefaultTask() {
    @get:InputFile
    abstract val list: RegularFileProperty

    @get:Internal
    abstract val cache: DirectoryProperty

    @get:OutputDirectory
    abstract val output: DirectoryProperty

    @TaskAction
    fun download() {
        val out = output.get().asFile
        out.deleteRecursively()
        val cacheDir = cache.get().asFile.apply { mkdirs() }
        list
            .get()
            .asFile
            .readLines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .forEach { line ->
                val parts = line.split(Regex("\\s+"))
                check(parts.size == 4) { "cores.txt: linha inválida: $line" }
                val (abi, name, sha, url) = parts
                check(name.startsWith("lib") && name.endsWith(".so")) { "cores.txt: $name precisa ser lib*.so" }
                val cached = File(cacheDir, "$sha.so")
                if (!cached.isFile || sha256(cached.readBytes()) != sha) {
                    check(url != "-") {
                        "O núcleo $abi/$name ($sha) não está em $cacheDir. Ele vem do workflow " +
                            "\"Núcleos (Cartridge)\": baixe o artefato com gh run download e copie como $sha.so."
                    }
                    val bytes = fetch(url)
                    val actual = sha256(bytes)
                    check(actual == sha) {
                        "O núcleo $abi/$name de $url mudou (SHA-256 $actual, esperado $sha). " +
                            "Confira a nova versão e atualize cartridge-cores/cores.txt."
                    }
                    // Grava num temporário e renomeia: um download interrompido não deixa .so truncado no cache.
                    val partial = File(cacheDir, "$sha.so.part")
                    partial.writeBytes(bytes)
                    cached.delete()
                    check(partial.renameTo(cached)) {
                        "Não consegui gravar $cached"
                    }
                }
                cached.copyTo(File(out, "$abi/$name"), overwrite = true)
            }
    }

    // Pacotes (APK/zip) já baixados nesta execução: várias linhas podem tirar arquivos do mesmo pacote.
    private val archives = mutableMapOf<String, ByteArray>()

    private fun fetch(url: String): ByteArray {
        // "<pacote>#<caminho>": tira um arquivo de dentro de um APK ou zip (ex.: as bibliotecas do J2ME Loader, spec 0014).
        if ("#" in url) {
            val (archiveUrl, entry) = url.split("#", limit = 2)
            val archive = archives.getOrPut(archiveUrl) { download(archiveUrl) }
            ZipInputStream(archive.inputStream()).use { zip ->
                generateSequence { zip.nextEntry }
                    .firstOrNull { it.name == entry }
                    ?: error("$archiveUrl não tem $entry")
                return zip.readBytes()
            }
        }
        val raw = download(url)
        if (!url.endsWith(".zip")) return raw
        ZipInputStream(raw.inputStream()).use { zip ->
            val libs =
                generateSequence { zip.nextEntry }
                    .filter { !it.isDirectory && it.name.endsWith(".so") }
                    .map { zip.readBytes() }
                    .toList()
            check(libs.size == 1) { "$url deveria ter um único .so; tem ${libs.size}" }
            return libs.single()
        }
    }

    private fun download(url: String): ByteArray {
        val connection =
            URI(url).toURL().openConnection().apply {
                connectTimeout = 30_000
                readTimeout = 120_000
            }
        return connection.getInputStream().use { it.readBytes() }
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}

val downloadCartridgeCores by tasks.registering(DownloadCartridgeCores::class) {
    description = "Baixa os núcleos de cores.txt e confere o SHA-256."
    list.set(layout.projectDirectory.file("cores.txt"))
    cache.set(File(gradle.gradleUserHomeDir, "caches/cartridge-cores"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.jniLibs?.addGeneratedSourceDirectory(downloadCartridgeCores, DownloadCartridgeCores::output)
    }
}

dependencies {
    implementation(kotlin(deps.libs.kotlin.stdlib))
}
