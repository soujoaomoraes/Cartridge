# Cartridge

App de emulação para Android com cara de launcher de videogame: carrossel de consoles, capas grandes e navegação pelo controle na TV. Grátis, sem anúncios e software livre. Projeto pessoal, em desenvolvimento.

**Página do app:** https://soujoaomoraes.github.io/Cartridge/

| Em pé | Deitado | Jogando |
|---|---|---|
| <img src="site/img/print-em-pe.webp" alt="Tela inicial em pé, tema estilo PS5" width="200"> | <img src="site/img/print-deitado.webp" alt="Tela inicial deitada, tema estilo PS5" width="360"> | <img src="site/img/print-jogo.webp" alt="Jogo homebrew de PICO-8 rodando" width="360"> |

## Baixar e instalar

1. Baixe o `Cartridge-<versão>.apk` da [Release mais nova](https://github.com/soujoaomoraes/Cartridge/releases) (ou pelo botão da [página do app](https://soujoaomoraes.github.io/Cartridge/)).
2. Abra o arquivo no celular e permita instalar apps dessa fonte quando o Android pedir.
3. Abra o Cartridge e escolha a pasta onde estão os seus jogos (veja "Consoles e pastas" abaixo).

Precisa de Android 7.0 ou mais novo, de 64 bits. Os núcleos de emulação já vêm dentro do APK. O app não traz jogos nem BIOS: use os do seu próprio console. Para conferir o download, compare com o `SHA256SUMS` da Release.

## Créditos e inspiração

O Cartridge é um fork do **[Lemuroid](https://github.com/Swordfish90/Lemuroid)**, criado por **Filippo Scognamiglio ([Swordfish90](https://github.com/Swordfish90))**. Toda a base vem de lá: a emulação ([LibretroDroid](https://github.com/Swordfish90/LibretroDroid)), os controles na tela ([RadialGamePad](https://github.com/Swordfish90/RadialGamePad)), a biblioteca de jogos e a integração com o Android. Muito obrigado por construir tudo isso e compartilhar como software livre.

Os Jogos Java usam o motor do **[J2ME Loader](https://github.com/nikita36078/J2ME-Loader)**, de Nikita Shakarun, Yury Kharchenko (woesss) e colaboradores (Apache-2.0; módulo [`cartridge-j2me`](cartridge-j2me/README.md)). Obrigado também a eles.

Se você procura um emulador estável para o dia a dia, use o Lemuroid oficial ([F-Droid](https://f-droid.org/packages/com.swordfish.lemuroid/) ou [Google Play](https://play.google.com/store/apps/details?id=com.swordfish.lemuroid)).

## O que muda em relação ao Lemuroid

- Nome e identificador próprios (`com.soujoaomoraes.cartridge`), para instalar lado a lado com o Lemuroid.
- Tela inicial estilo EmulationStation com três temas (Artflix, estilo PS5 e estilo PS3), deitada ou em pé, paletas de cor, bloco ★ Favoritos e controle completo pelo gamepad. Artes e wallpapers dos consoles para baixar (Art Book Next e Epic Noir) e fundo próprio por console. Como funciona: [`docs/arquitetura/launcher.md`](docs/arquitetura/launcher.md).
- Consoles a mais, com núcleos compilados pelo próprio projeto: **PICO-8** (pelo FAKE-08), **TIC-80**, **Sega Saturn** (Yabause sem BIOS; YabaSanshiro, mais rápido, com a BIOS do seu console) e **Dreamcast** (Flycast, com ou sem BIOS). Como funciona: [`docs/arquitetura/nucleos.md`](docs/arquitetura/nucleos.md).
- **Jogos Java** dos celulares antigos (Nokia, Sony Ericsson, Motorola), com o motor do [J2ME Loader](https://github.com/nikita36078/J2ME-Loader): ficam no launcher como mais um console, com nome e ícone do próprio jogo, teclado de celular na tela e tamanho de tela ajustado sozinho. Como funciona: [`docs/arquitetura/jogos-java.md`](docs/arquitetura/jogos-java.md).
- **Jogar com amigos (beta):** até 4 pessoas na mesma rede Wi-Fi (ou no roteador de um dos celulares), cada uma no seu celular, com o mesmo jogo aberto: ☰ › **Jogar com amigos**. Quem cria a partida é o jogador 1; os outros acham a partida sozinhos na lista. Funciona nos consoles com mais de um controle (NES, Super Nintendo, Mega Drive, Master System, N64, PlayStation, Atari, PC Engine, Arcade, PICO-8, TIC-80). **Ainda em teste:** foi testado entre dois celulares no Mega Drive; em outros jogos pode dessincronizar (o app avisa). Se a conexão cair, o jogo pausa numa tela com **Reconectar**; quem sai vê "Desconectado" e pode reiniciar o próprio jogo. Na partida de um amigo, nada é salvo no seu celular. Como funciona: [`docs/arquitetura/jogar-com-amigos.md`](docs/arquitetura/jogar-com-amigos.md).
- **Cabo link do GBA (beta):** de 2 a 4 celulares na mesma rede jogando GBA como se estivessem ligados por cabo (Mario Kart Super Circuit, Mario Bros. Classic, Pokémon): no jogo de GBA, ☰ › **Cabo link (beta)**. Cada celular roda todos os GBAs e mostra o seu; pela rede passam só os botões. Cada um entra com o próprio jogo, de onde parou, e ao sair continua dele (com o Pokémon trocado, por exemplo). Dá para ligar jogos diferentes (Fire Red × Leaf Green): cada celular precisa ter o arquivo de todos os jogos da partida. Funciona melhor no Wi-Fi de 5 GHz. Como funciona: [`docs/arquitetura/cabo-link.md`](docs/arquitetura/cabo-link.md).
- **Capa e tela junto do jogo (beta):** ponha uma imagem `capa` (ou `cover`) e uma `tela` (ou `screen`), em `.png`, `.jpg` ou `.webp`, na pasta do jogo ou dentro do `.zip` dele; elas têm prioridade sobre as capas baixadas. A pasta precisa ter um jogo só (jogos com vários discos: use um `.m3u`). No PICO-8, a etiqueta do próprio cartucho `.p8.png` é a capa, e um jogo de vários cartuchos numa pasta aparece uma vez só. Como funciona: [`docs/arquitetura/launcher.md`](docs/arquitetura/launcher.md).
- **Saves no Google Drive:** Configurações › Salvamento em Nuvem › Configurar Google Drive. O app envia os saves sozinho ao sair do jogo e traz o mais novo antes de abrir, numa pasta **Cartridge** do seu Meu Drive (dá para levar os `.srm` para outro emulador). O app só vê os arquivos que ele criou. Como funciona: [`docs/arquitetura/saves-no-drive.md`](docs/arquitetura/saves-no-drive.md).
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
| GameCube | `gcn` | ✔ | `.iso` `.gcm` `.gcz` `.rvz` `.m3u` `.dol` | não | Dolphin |
| Wii | `wii` | ✔ (menos `.wbfs`) | `.wbfs` `.rvz` `.iso` `.gcz` `.wia` `.ciso` `.dol` `.m3u` | não | Dolphin |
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
| Dreamcast | `dc` | só para `.chd` e `.m3u` | `.gdi` `.cdi` `.chd` `.m3u` | opcional: `dc_boot.bin` e `dc_flash.bin` (sem elas, o Flycast usa uma BIOS própria) | Flycast |
| PlayStation | `psx` | ✔ | `.cue` `.chd` `.iso` `.pbp` `.m3u` | opcional: `scph5501.bin`, `scph1001.bin`, `scph7001.bin` ou `scph101.bin` | PCSX ReARMed |
| PlayStation 2 | `ps2` | ✔ | `.iso` `.chd` `.cso` `.cue` `.m3u` | **sim**: `scph39001.bin`, `SCPH30004R.bin`, `ps2-0200j-20040614.bin` ou `ps2-0230a/e/j-20080220.bin` | ARMSX2 |
| PSP | `psp` | ✔ | `.iso` `.cso` `.pbp` | não | PPSSPP |
| Arcade (FBNeo) | `fbneo` | ✔ | `.zip` | jogos de Neo Geo: `neogeo.zip` (na pasta `bios` ou junto dos jogos) | FinalBurn Neo |
| Arcade (MAME 2003-Plus) | `mame2003plus` | ✔ | `.zip` | jogos de Neo Geo: `neogeo.zip` (na pasta `bios`); outros jogos podem pedir o zip da placa na mesma pasta | MAME 2003-Plus |
| PC Engine | `pce` | | `.pce` (ou `.bin` na pasta) | não | Beetle PCE Fast |
| Neo Geo Pocket | `ngp` | | `.ngp` | não | Beetle NeoPop |
| Neo Geo Pocket Color | `ngc` | | `.ngc` | não | Beetle NeoPop |
| WonderSwan | `ws` | | `.ws` | não | Beetle Cygne |
| WonderSwan Color | `wsc` | | `.wsc` | não | Beetle Cygne |
| DOS | `dos` | | `.dosz` | não | DOSBox Pure |
| PICO-8 | `pico8` | | `.p8` `.p8.png` | não | FAKE-08 |
| TIC-80 | `tic80` | | `.tic` | não | TIC-80 |
| Jogos Java | `java` ou `j2me` | ✔ | `.jar` | só nos jogos 3D da Nokia: `cartridge-m3g.zip` (veja abaixo) | J2ME Loader |

**Arcade:** o nome do `.zip` precisa ser o nome oficial do jogo no FBNeo ou no MAME 2003-Plus (ex.: `sf2.zip`), sem renomear. Um zip feito para outro emulador ou outra versão do MAME pode não abrir.

**Sega CD:** o app escolhe a BIOS pela região no nome do jogo, `(USA)`, `(Europe)` ou `(Japan)`. Se o nome não tiver a região, ele pede as três BIOS; então ponha a região no nome do arquivo ou tenha as três.

**Wii:** o controle de toque padrão é o Wiimote com Nunchuk; o analógico direito mira o ponteiro. Para jogos 2D, troque para "Wiimote deitado", e para jogos que aceitam, "Classic Controller" (menu do jogo › Configurações › Controle 1; vale ao abrir o jogo de novo). "≋" balança o Wiimote e "≋N", o Nunchuk; jogos que dependem muito de movimento ficam difíceis no toque. Não misture jogos de GameCube na pasta `wii`.

**Jogos Java:** ponha os `.jar` na pasta `java` (o `.jad` sozinho não basta). Nome e ícone vêm do próprio jogo. Na primeira vez o jogo leva alguns segundos para ficar pronto; se ele foi feito para uma tela menor, o app ajusta o tamanho sozinho (para trocar: ☰ › Tamanho da tela). Controles: direcional, **5** (OK), **Soft◀** e **Soft▶** (as teclas de baixo da tela do celular), **C** (voltar), **123** para o teclado numérico e **2468** para os jogos que andam com 2, 4, 6 e 8 em vez das setas (aceso, o direcional manda esses números; o app lembra por jogo); no controle físico, A = 5 e B = C, e Select abre o menu. Não há "salvar estado": vale o progresso que o próprio jogo guarda. Internet, SMS e câmera dos jogos não funcionam.

**3D da Nokia (ex.: Asphalt 3):** o código dele tem licença EPL, que não combina com a GPL do Cartridge, então ele não vem no app. Baixe o `cartridge-m3g.zip` da [Release do repositório cartridge-m3g](https://github.com/soujoaomoraes/cartridge-m3g/releases) e ponha **sem abrir** na pasta `bios`, como uma BIOS; depois, em Configurações, toque em "Procurar jogos de novo". Sem ele, os jogos 2D e os 3D da Sony Ericsson rodam normalmente, e um jogo 3D da Nokia mostra um aviso explicando isso.

**Jogos em vários discos** (PS1, PS2, Saturn, Dreamcast, GameCube, Wii): crie um arquivo `.m3u` com o nome de cada disco, um por linha, e abra o `.m3u`.

**Desempenho:** PS2, GameCube, Wii, 3DS, Saturn e Dreamcast exigem um aparelho forte (veja a seção abaixo).

## Desempenho: depende do seu aparelho

Consoles mais pesados (PS2, GameCube, Wii, Saturn, Dreamcast, 3DS) exigem um celular ou TV box forte. Eles são testados no emulador do Android e só entram no app se funcionarem lá, mas **podem ficar lentos ou nem abrir em aparelhos de entrada**. O projeto é software livre: se no seu aparelho algo não roda bem, você pode trocar o núcleo nas Configurações, ou pegar o código e ajustar como quiser (núcleos, opções, controles). Correções e sugestões são bem-vindas.

Detalhes em [`docs/specs/`](docs/specs/). Para compilar, veja [`docs/referencias/ambiente-de-desenvolvimento.md`](docs/referencias/ambiente-de-desenvolvimento.md).

## Licença

GNU GPLv3, a mesma do Lemuroid (veja [`COPYING`](COPYING)). O motor dos Jogos Java ([`cartridge-j2me`](cartridge-j2me/README.md) e `cartridge-j2me-dexlib`) continua Apache-2.0, como o J2ME Loader. O 3D da Nokia (EPL-1.0) não faz parte do Cartridge: fica no repositório [cartridge-m3g](https://github.com/soujoaomoraes/cartridge-m3g).
