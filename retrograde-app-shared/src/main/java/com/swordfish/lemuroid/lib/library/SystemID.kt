package com.swordfish.lemuroid.lib.library

enum class SystemID(
    val dbname: String,
) {
    NES("nes"),
    SNES("snes"),
    GENESIS("md"),
    GB("gb"),
    GBC("gbc"),
    GBA("gba"),
    N64("n64"),
    GCN("gcn"),
    SMS("sms"),
    PSP("psp"),
    NDS("nds"),
    GG("gg"),
    ATARI2600("atari2600"),
    PSX("psx"),
    PS2("ps2"),
    FBNEO("fbneo"),
    MAME2003PLUS("mame2003plus"),
    PC_ENGINE("pce"),
    LYNX("lynx"),
    ATARI7800("atari7800"),
    SEGACD("scd"),
    NGP("ngp"),
    NGC("ngc"),
    WS("ws"),
    WSC("wsc"),
    DOS("dos"),
    NINTENDO_3DS("3ds"),

    // Cartridge (spec 0007)
    TIC80("tic80"),
    PICO8("pico8"),

    // Cartridge (spec 0010).
    SATURN("saturn"),

    // Cartridge (spec 0012).
    WII("wii"),

    // Cartridge (spec 0013).
    DREAMCAST("dc"),

    // Cartridge (spec 0014): Jogos Java (J2ME), pelo motor do J2ME Loader, sem núcleo libretro.
    J2ME("j2me"),
}
