// Cartridge: BIOS de consoles que o Cartridge acrescentou ao Lemuroid. GPLv3.
// O app nunca traz BIOS: só reconhece o arquivo que a pessoa coloca na pasta dos jogos.
package com.swordfish.lemuroid.lib.bios

import com.swordfish.lemuroid.lib.library.SystemID

object CartridgeBios {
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
        )
}
