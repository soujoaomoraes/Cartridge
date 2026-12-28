# Cartridge

App de emulação para Android com cara de launcher de videogame: carrossel de consoles, capas grandes e navegação pelo controle na TV. Projeto pessoal em desenvolvimento.

## Créditos e inspiração

O Cartridge é um fork do **[Lemuroid](https://github.com/Swordfish90/Lemuroid)**, criado por **Filippo Scognamiglio ([Swordfish90](https://github.com/Swordfish90))**. Toda a base vem de lá: a emulação ([LibretroDroid](https://github.com/Swordfish90/LibretroDroid)), os controles na tela ([RadialGamePad](https://github.com/Swordfish90/RadialGamePad)), a biblioteca de jogos e a integração com o Android. Muito obrigado por construir tudo isso e compartilhar como software livre.

Se você procura um emulador estável para o dia a dia, use o Lemuroid oficial ([F-Droid](https://f-droid.org/packages/com.swordfish.lemuroid/) ou [Google Play](https://play.google.com/store/apps/details?id=com.swordfish.lemuroid)).

## O que muda em relação ao Lemuroid

- Nome e identificador próprios (`com.soujoaomoraes.cartridge`), para instalar lado a lado com o Lemuroid.
- Tela inicial estilo EmulationStation com três temas (Artflix, estilo PS5 e estilo PS3), deitada ou em pé, paletas de cor, bloco ★ Favoritos e controle completo pelo gamepad. Artes e wallpapers dos consoles para baixar (Art Book Next e Epic Noir) e fundo próprio por console. Como funciona: [`docs/arquitetura/launcher.md`](docs/arquitetura/launcher.md).
- Consoles a mais, com núcleos compilados pelo próprio projeto: **PICO-8** (pelo FAKE-08), **TIC-80** e **Sega Saturn** (Yabause sem BIOS; YabaSanshiro, mais rápido, com a BIOS do seu console). Como funciona: [`docs/arquitetura/nucleos.md`](docs/arquitetura/nucleos.md).
- BIOS: crie uma pasta `bios` dentro da sua pasta de jogos e coloque lá as BIOS dos seus consoles. O app não traz BIOS nem jogos.
- Consoles, pastas e BIOS: veja a tabela abaixo.

## Consoles e pastas

Escolha uma pasta de jogos no app e crie dentro dela **uma pasta para cada console, com o nome da tabela** (ex.: `Jogos/psx/`, `Jogos/gba/`). O nome da pasta pode ter mais coisas (`psx - europa` funciona), mas precisa conter o nome da tabela.

- **Pasta obrigatória** (✔): arquivos como `.cue`, `.chd`, `.cso`, `.gcz`, `.rvz`, `.m3u` e `.zip` só são reconhecidos dentro de uma pasta com esse nome, porque a extensão sozinha não diz de qual console eles são. Alguns `.iso` e `.pbp` o app reconhece pelo conteúdo, mas use a pasta sempre.
- **Pasta opcional**: o app reconhece pela extensão; a pasta só ajuda a organizar.
- **BIOS**: coloque numa pasta `bios` dentro da pasta de jogos (ex.: `Jogos/bios/`; na verdade o app acha em qualquer lugar dentro da pasta de jogos). Ele reconhece a BIOS pelo conteúdo, então o nome do arquivo não importa; os nomes abaixo são só para você achar a certa. Uma BIOS de outra versão não é reconhecida, mesmo com o nome certo. A exceção é o `neogeo.zip` (Neo Geo), reconhecido pelo nome: ele não aparece mais como jogo. O app não traz BIOS nem jogos: use os do seu próprio console.

| Console | Pasta | Obrigatória | Arquivos | BIOS | Núcleo |
|---|---|---|---|---|---|
| Atari 2600 | `atari2600` | | `.a26` | não | Stella |
| Atari 7800 | `atari7800` | | `.a78` (ou `.bin` na pasta) | não | ProSystem |
| Atari Lynx | `lynx` | | `.lnx` | **sim**: `lynxboot.img` | Handy |
| NES | `nes` | | `.nes` | não | FCEUmm |
| Super Nintendo | `snes` | | `.smc` `.sfc` | não | Snes9x |
| Nintendo 64 | `n64` | | `.n64` `.z64` | não | Mupen64Plus-Next |
| GameCube | `gcn` | ✔ | `.iso` `.gcm` `.gcz` `.rvz` `.m3u` | não | Dolphin |
| Game Boy | `gb` | | `.gb` | não | Gambatte |
| Game Boy Color | `gbc` | | `.gbc` | não | Gambatte |
| Game Boy Advance | `gba` | | `.gba` | não | mGBA |
| Nintendo DS | `nds` | | `.nds` | opcional: `bios7.bin`, `bios9.bin`, `nds_firmware.bin` | DeSmuME ou melonDS |
| Nintendo 3DS | `3ds` | | `.3ds` | não | Citra ou Azahar |
| Master System | `sms` | | `.sms` | não | Genesis Plus GX |
| Mega Drive | `md` | | `.md` `.gen` `.smd` | não | Genesis Plus GX |
| Sega CD | `scd` | ✔ | `.cue` `.iso` `.chd` | **sim**: `bios_CD_U.bin`, `bios_CD_E.bin` ou `bios_CD_J.bin` (a da região do jogo, veja abaixo) | Genesis Plus GX |
| Game Gear | `gg` | | `.gg` | não | Genesis Plus GX |
| Sega Saturn | `saturn` | ✔ | `.cue` `.chd` `.iso` `.m3u` | só no YabaSanshiro: `sega_101.bin` ou `mpr-17933.bin` | Yabause (sem BIOS) ou YabaSanshiro (mais rápido) |
| PlayStation | `psx` | ✔ | `.cue` `.chd` `.iso` `.pbp` `.m3u` | opcional: `scph5501.bin`, `scph1001.bin`, `scph7001.bin` ou `scph101.bin` | PCSX ReARMed |
| PlayStation 2 | `ps2` | ✔ | `.iso` `.chd` `.cso` `.cue` `.m3u` | **sim**: `scph39001.bin`, `SCPH30004R.bin`, `ps2-0200j-20040614.bin` ou `ps2-0230a/e/j-20080220.bin` | ARMSX2 |
| PSP | `psp` | ✔ | `.iso` `.cso` `.pbp` | não | PPSSPP |
| Arcade (FBNeo) | `fbneo` | ✔ | `.zip` | jogos de Neo Geo: `neogeo.zip` (na pasta `bios` ou junto dos jogos) | FinalBurn Neo |
| Arcade (MAME 2003-Plus) | `mame2003plus` | ✔ | `.zip` | alguns jogos pedem o zip da placa na mesma pasta | MAME 2003-Plus |
| PC Engine | `pce` | | `.pce` (ou `.bin` na pasta) | não | Beetle PCE Fast |
| Neo Geo Pocket | `ngp` | | `.ngp` | não | Beetle NeoPop |
| Neo Geo Pocket Color | `ngc` | | `.ngc` | não | Beetle NeoPop |
| WonderSwan | `ws` | | `.ws` | não | Beetle Cygne |
| WonderSwan Color | `wsc` | | `.wsc` | não | Beetle Cygne |
| DOS | `dos` | | `.dosz` | não | DOSBox Pure |
| PICO-8 | `pico8` | | `.p8` `.p8.png` | não | FAKE-08 |
| TIC-80 | `tic80` | | `.tic` | não | TIC-80 |

**Arcade:** o nome do `.zip` precisa ser o nome oficial do jogo no FBNeo ou no MAME 2003-Plus (ex.: `sf2.zip`), sem renomear. Um zip feito para outro emulador ou outra versão do MAME pode não abrir.

**Sega CD:** o app escolhe a BIOS pela região no nome do jogo, `(USA)`, `(Europe)` ou `(Japan)`. Se o nome não tiver a região, ele pede as três BIOS; então ponha a região no nome do arquivo ou tenha as três.

**Jogos em vários discos** (PS1, PS2, Saturn, GameCube): crie um arquivo `.m3u` com o nome de cada disco, um por linha, e abra o `.m3u`.

**Desempenho:** PS2, GameCube, 3DS e Saturn exigem um aparelho forte (veja a seção abaixo).

## Desempenho: depende do seu aparelho

Consoles mais pesados (PS2, GameCube, Wii, Saturn, 3DS) exigem um celular ou TV box forte. Eles são testados no emulador do Android e só entram no app se funcionarem lá, mas **podem ficar lentos ou nem abrir em aparelhos de entrada**. O projeto é software livre: se no seu aparelho algo não roda bem, você pode trocar o núcleo nas Configurações, ou pegar o código e ajustar como quiser (núcleos, opções, controles). Correções e sugestões são bem-vindas.

Detalhes em [`docs/specs/`](docs/specs/). Para compilar, veja [`docs/referencias/ambiente-de-desenvolvimento.md`](docs/referencias/ambiente-de-desenvolvimento.md).

## Licença

GNU GPLv3, a mesma do Lemuroid (veja [`COPYING`](COPYING)).

---

## README original do Lemuroid

### Lemuroid

[<img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png"
     alt="Get it on F-Droid"
     height="80">](https://f-droid.org/packages/com.swordfish.lemuroid/)
[<img src="https://play.google.com/intl/en_us/badges/images/generic/en-play-badge.png"
     alt="Get it on Google Play"
     height="80">](https://play.google.com/store/apps/details?id=com.swordfish.lemuroid)

## Description

Lemuroid is an open-source emulation project for Android based on Libretro. Its main goal is ease of use, good Android integration and a great user experience.

It originated from a rib of [Retrograde](https://github.com/retrograde/retrograde-android), but graduated to a standalone project integrating [LibretroDroid](https://github.com/Swordfish90/LibretroDroid).

|Screen 1|Screen 2|Screen 3|
|---|---|---|
|![Screen1](https://github.com/Swordfish90/Lemuroid/blob/master/fastlane/metadata/android/en-US/images/phoneScreenshots/1.jpg)|![Screen2](https://github.com/Swordfish90/Lemuroid/blob/master/fastlane/metadata/android/en-US/images/phoneScreenshots/2.jpg)|![Screen3](https://github.com/Swordfish90/Lemuroid/blob/master/fastlane/metadata/android/en-US/images/phoneScreenshots/3.jpg)|

### Supported Systems:
- Atari 2600 (A26) ([stella](https://docs.libretro.com/library/stella/))
- Atari 7800 (A78) ([prosystem](https://docs.libretro.com/library/prosystem/))
- Atari Lynx (Lynx) ([handy](https://docs.libretro.com/library/handy/))
- Nintendo (NES) ([fceumm](https://docs.libretro.com/library/fceumm/))
- Super Nintendo (SNES) ([snes9x](https://docs.libretro.com/library/snes9x/))
- Game Boy (GB) ([gambatte](https://docs.libretro.com/library/gambatte/))
- Game Boy Color (GBC) ([gambatte](https://docs.libretro.com/library/gambatte/))
- Game Boy Advance (GBA) ([mgba](https://docs.libretro.com/library/mgba/))
- Sega Genesis (aka Megadrive) ([genesis_plus_gx](https://docs.libretro.com/library/genesis_plus_gx/))
- Sega CD (aka Mega CD) ([genesis_plus_gx](https://docs.libretro.com/library/genesis_plus_gx/))
- Sega Master System (SMS) ([genesis_plus_gx](https://docs.libretro.com/library/genesis_plus_gx/))
- Sega Game Gear (GG) ([genesis_plus_gx](https://docs.libretro.com/library/genesis_plus_gx/))
- Nintendo GameCube (GC) ([dolphin](https://docs.libretro.com/library/dolphin/))
- Nintendo 64 (N64) ([mupen64plus](https://docs.libretro.com/library/mupen64plus/))
- PlayStation 2 (PS2) ([ARMSX2](https://docs.libretro.com/library/armsx2/))
- PlayStation (PSX) ([PCSX-ReARMed](https://docs.libretro.com/library/pcsx_rearmed/))
- PlayStation Portable (PSP) ([ppsspp](https://docs.libretro.com/library/ppsspp/))
- FinalBurn Neo (Arcade) ([fbneo](https://github.com/libretro/FBNeo/))
- Nintendo DS (NDS) ([desmume](https://docs.libretro.com/library/desmume/)/[MelonDS](https://docs.libretro.com/library/melonds/))
- NEC PC Engine (PCE) ([beetle_pce_fast](https://docs.libretro.com/library/beetle_pce_fast/))
- Neo Geo Pocket (NGP) ([mednafen_ngp](https://docs.libretro.com/library/beetle_neopop/))
- Neo Geo Pocket Color (NGC) ([mednafen_ngp](https://docs.libretro.com/library/beetle_neopop/))
- WonderSwan (WS) ([beetle_cygne](https://docs.libretro.com/library/beetle_cygne/))
- WonderSwan Color (WSC) ([beetle_cygne](https://docs.libretro.com/library/beetle_cygne/))
- Nintendo 3DS (3DS) ([Azahar](https://docs.libretro.com/library/azahar/), [Citra](https://docs.libretro.com/library/citra/))

### Features:
- Android TV support
- Automatically save and restore game states.
- ROMs scanning and indexing
- Optimized touch controls
- Quick save/load
- Support for Zipped ROMs
- Display simulation (LCD/CRT)
- Gamepad support
- Local multiplayer
- Tilt input
- Customizable touch controls (size and position)
- Cloud save sync
- HD mode

### Languages:
You can help translate Lemuroid in your native language by going here: https://crowdin.com/project/lemuroid
