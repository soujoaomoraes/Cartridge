# Consoles candidatos para o Cartridge

**Criado:** 2026-12-27. Lista para escolher os próximos consoles. Licenças marcadas "a conferir" ainda não foram checadas no código-fonte; conferir antes de começar (o app é GPLv3 e não pode levar núcleo de licença "só uso não comercial").

## Decisão do João (2026-12-27)
- Quer **Wii**, **GameCube** e talvez **Dreamcast**, pensando também em outras pessoas usarem o app, não só ele.
- **Decidido (2026-12-27): só Wii, GameCube e Dreamcast.** Os consoles leves da tabela (Virtual Boy, MSX, Odyssey², 32X etc.) **não entram** por ora; ficam registrados abaixo só como referência.
- Regra: **se funcionar nos testes do emulador, entra**, mesmo que não rode bem no celular dele (Galaxy M15, aparelho de entrada). O README avisa que o desempenho depende do aparelho e que quem quiser pode pegar o código e ajustar (PR #22).

## O que o app já tem
NES, SNES, Mega Drive, Master System, Game Gear, Sega CD, Game Boy/Color/Advance, N64, **GameCube** (`dolphin`, só arm64; ainda sem teste com jogo), DS, 3DS, PSP, PS1, PS2, Atari 2600/7800, Lynx, PC Engine, Neo Geo Pocket, WonderSwan, fliperama (FBNeo e MAME 2003+, inclui Neo Geo), DOS, PICO-8, TIC-80 e Sega Saturn.

## Candidatos, na ordem que sugiro
| Console | Núcleo libretro | Licença | Peso | Observações |
|---|---|---|---|---|
| **Wii** | `dolphin` (o mesmo do GameCube) | GPL-2.0+ | Muito pesado | Falta: sistema, extensões (`wbfs`, `rvz`, `iso`...), controles (Wiimote). Tentar compilar x86_64 para testar no emulador. |
| **GameCube** (teste) | `dolphin` | GPL-2.0+ | Pesado | Já existe no app; o núcleo do LemuroidCores é só arm64. Para testar no emulador, compilar o x86_64 no `nucleos.yml` (mesmo trabalho do Wii). |
| **Dreamcast** | `flycast` | GPL-2.0 | Médio | Tem dynarec arm64; costuma rodar bem até em aparelho médio (provável que rode no M15). BIOS opcional (emulação HLE). Formatos `gdi`, `chd`, `cdi`. |
| ~~Virtual Boy~~ | `mednafen_vb` (Beetle VB) | GPL-2.0 | Leve | Tela vermelha/preta; nicho. |
| ~~MSX / MSX2~~ | `bluemsx` | a conferir | Leve | Popular no Brasil (Gradiente Expert, Hotbit). Pede arquivos de sistema do núcleo. |
| ~~Odyssey²~~ | `o2em` | a conferir | Leve | Popular no Brasil (Philips). Exige BIOS. |
| ~~Sega 32X~~ | `picodrive` | a conferir (a licença do PicoDrive restringe uso comercial; pode não servir num app GPL) | Leve | Completaria a linha Sega. |
| ~~ColecoVision / Intellivision / Vectrex~~ | `bluemsx`·`gearcoleco` / `freeintv` / `vecx` | a conferir | Leve | Clássicos; exigem BIOS (exceto Vectrex). |
| ~~Neo Geo CD~~ | `neocd` | a conferir | Leve | O Neo Geo de cartucho já roda pelo fliperama. |

Descartados por ora: Atari Jaguar (núcleo fraco), 3DO (licença dos núcleos a conferir, pesado), computadores (C64, Amiga) fogem do estilo console.

## Plano sugerido
1. **Wii + teste do GameCube juntos**: os dois dependem do Dolphin; compilar `dolphin` para arm64 e x86_64 no `nucleos.yml`, testar GameCube e Wii com homebrew livre no emulador.
2. **Dreamcast** (Flycast).
Os leves (riscados na tabela) ficaram de fora por decisão do João.

**Celular liberado (2026-12-27):** o João ligou a depuração USB no Galaxy M15 e liberou testar direto no aparelho. Como o Dolphin do app é arm64, GameCube e Wii podem ser testados no celular sem compilar o x86_64; o emulador continua sendo o primeiro teste do resto.
