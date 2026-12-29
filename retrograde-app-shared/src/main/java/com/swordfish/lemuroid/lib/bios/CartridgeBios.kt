// Cartridge: BIOS de consoles que o Cartridge acrescentou ao Lemuroid. GPLv3.
// O app nunca traz BIOS: só reconhece o arquivo que a pessoa coloca na pasta dos jogos.
package com.swordfish.lemuroid.lib.bios

import com.swordfish.lemuroid.lib.library.SystemID

object CartridgeBios {
    // 3D da Nokia dos Jogos Java (spec 0014), arquivo à parte (EPL-1.0): a tela de jogo Java o abre daqui.
    const val M3G_FILE = "java/cartridge-m3g.zip"

    // CRC32 e MD5 do System.dat do libretro (spec 0010).
    val ALL =
        listOf(
            Bios(
                "sega_101.bin",
                "85EC9CA47D8F6807718151CBCCA8B964",
                "Saturn v1.01 (JP)",
                SystemID.SATURN,
                "224B752C",
            ),
            Bios(
                "mpr-17933.bin",
                "3240872C70984B6CBFDA1586CAB68DBE",
                "Saturn v1.00 (US/EU)",
                SystemID.SATURN,
                "4AFCF0FA",
            ),
            // Dreamcast (spec 0013): opcional (o Flycast emula a BIOS); o núcleo procura em <system>/dc/.
            Bios(
                "dc/dc_boot.bin",
                "E10C53C2F8B90BAB96EAD2D368858623",
                "Dreamcast BIOS",
                SystemID.DREAMCAST,
                "89F2B1A1",
            ),
            Bios(
                "dc/dc_flash.bin",
                "0A93F7940C455905BEA6E392DFDE92A4",
                "Dreamcast flash",
                SystemID.DREAMCAST,
                "C611B498",
                // O flash de um console de verdade guarda data e idioma (o CRC muda): vale também pelo nome.
                externalName = "dc_flash.bin",
            ),
            // Neo Geo do FinalBurn Neo: o núcleo procura em <system>/neogeo.zip quando não acha ao lado
            // do jogo. Reconhecido pelo nome (o CRC do zip muda conforme quem o montou); sem MD5 fixo.
            Bios(
                "neogeo.zip",
                "",
                "Neo Geo (FinalBurn Neo)",
                SystemID.FBNEO,
                externalName = "neogeo.zip",
            ),
            // 3D da Nokia (github.com/soujoaomoraes/cartridge-m3g): reconhecido pelo nome; a versão é
            // conferida ao abrir um jogo 3D.
            Bios(
                M3G_FILE,
                "",
                "3D da Nokia (Jogos Java)",
                SystemID.J2ME,
                externalName = "cartridge-m3g.zip",
            ),
        )

    // BIOS reconhecidas só pelo nome: nunca entram na lista de jogos, mesmo dentro da pasta de um console.
    private val byName = ALL.filter { it.externalCRC32 == null }.mapNotNull { b -> b.externalName?.let { it.lowercase() to b } }.toMap()

    fun findByName(fileName: String): Bios? = byName[fileName.lowercase()]

    fun isBiosFileName(fileName: String): Boolean = findByName(fileName) != null

    // Na pasta do MAME 2003-Plus o arquivo continua como no Lemuroid: esse núcleo procura a BIOS ao lado
    // dos jogos, e abrir o neogeo.zip uma vez é o que o põe lá.
    fun isBiosFile(fileName: String, path: String?): Boolean =
        isBiosFileName(fileName) && path?.contains("mame2003", ignoreCase = true) != true
}
