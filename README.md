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
