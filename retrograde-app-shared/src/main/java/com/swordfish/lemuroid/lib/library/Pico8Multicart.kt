package com.swordfish.lemuroid.lib.library

/**
 * Cartridge: jogos de PICO-8 com vários cartuchos.
 *
 * O fake-08 abre os outros cartuchos (`load("jogo_parte2")`) e os arquivos `.lua` (`#include main.lua`)
 * na mesma pasta do cartucho aberto. Como o app copia para o cache só o jogo e os arquivos extras dele,
 * os irmãos entram como arquivos extras: cartuchos com o mesmo começo de nome (até o primeiro `_` ou `-`)
 * e todos os `.lua` da pasta. O começo de nome evita que uma pasta com centenas de jogos soltos
 * faça cada jogo carregar todos os outros.
 */
object Pico8Multicart {
    private val CART_EXTENSIONS = listOf(".p8.png", ".p8")

    fun isCart(fileName: String): Boolean = CART_EXTENSIONS.any { fileName.endsWith(it, ignoreCase = true) }

    private fun isLua(fileName: String): Boolean = fileName.endsWith(".lua", ignoreCase = true)

    private fun nameStart(cartName: String): String {
        val lower = cartName.lowercase()
        val withoutExtension = CART_EXTENSIONS.firstOrNull { lower.endsWith(it) }?.let { lower.removeSuffix(it) } ?: lower
        return withoutExtension.split('_', '-').first()
    }

    /**
     * Arquivos que a busca consulta para achar o nome do jogo. O Lemuroid olha os arquivos extras antes
     * do principal (faixas .bin antes do .cue); num cartucho de PICO-8 os extras são os irmãos, e o
     * título viria de um deles. Então, no PICO-8, só o próprio cartucho.
     */
    fun <T> filesForMetadata(
        primary: T,
        dataFiles: List<T>,
        name: (T) -> String,
    ): List<T> =
        if (isCart(name(primary))) {
            listOf(primary)
        } else {
            dataFiles.sortedBy(name) + listOf(primary)
        }

    /** Arquivos da mesma pasta que precisam ir junto com [cartName], na ordem da pasta. */
    fun siblingsOf(
        cartName: String,
        folderFileNames: List<String>,
    ): List<String> {
        if (!isCart(cartName)) return emptyList()
        val start = nameStart(cartName)
        return folderFileNames.filter { name ->
            name != cartName && (isLua(name) || (isCart(name) && nameStart(name) == start))
        }
    }
}
