# Spec 0010: Sega Saturn

**Status:** pronta (falta o teste com BIOS e no celular, na fase final). **Criada:** 2026-12-27. **Atualizada:** 2026-12-27.

## O que é
Acrescentar o Sega Saturn como console no Cartridge. O pedido do João veio em 2026-12-26 ("adicionar outros núcleos, como o do WII e do Sega Saturn"). Em 2026-12-27 ele escolheu "pode seguir com o saturn primeiro". A pesquisa está em `docs/referencias/pesquisa-saturn-wii.md`.

## Casos de uso
- Como jogador, coloco meus jogos de Saturn (`.cue`/`.bin`, `.chd`, `.ccd`, `.m3u`) numa pasta `saturn` e eles aparecem no launcher com a arte e o wallpaper do console.
- Como jogador, coloco a BIOS do meu Saturn na pasta de jogos e o app a reconhece sozinho.
- Como jogador sem BIOS, ainda consigo jogar, pelo núcleo que emula a BIOS.
- Como jogador, uso controles de toque com os botões do Saturn: A, B, C, X, Y, Z, L, R e Start.

## Fora do escopo
- Trazer BIOS ou jogos no app: nunca.
- Capas e nomes de jogos, porque a base de dados do app não tem o Saturn. Os jogos aparecem pelo nome do arquivo.
- Cartuchos de expansão (KOF95, Ultraman) e o arcade ST-V.
- Prometer velocidade no celular antes do teste final, que é no aparelho do João.

## Como vai funcionar
- **Núcleos:**
  - São compilados pelo `nucleos.yml` a partir do código, com commit e NDK fixos, para arm64-v8a e x86_64.
  - Os candidatos são Beetle Saturn (`mednafen_saturn`), YabaSanshiro e Yabause, todos GPL-2.0-or-later.
  - Os que passarem no teste do emulador vão para uma Release `nucleos-*` e para o `cartridge-cores/cores.txt`, com SHA-256, como o TIC-80.
- **Escolha do núcleo:** vários núcleos no mesmo console usam a escolha de núcleo que o Lemuroid já tem (lista de `SystemCoreConfig`). **Decidido:** Yabause como padrão (abre sem BIOS, lento) e YabaSanshiro como alternativa (dynarec arm64; exige BIOS), até o YabaSanshiro ser testado com BIOS. Beetle fica de fora por ora (pesado). Detalhes em `docs/arquitetura/nucleos.md`.
- **Sistema:**
  - `SystemID.SATURN("saturn")`, `MetaSystemID.SATURN`, abreviação "Saturn".
  - Nenhuma extensão exclusiva (todas existem em PS1, Sega CD etc.): `cue`, `chd`, `m3u` e `iso` só contam dentro de uma pasta com "saturn" no caminho (`scanByPathAndSupportedExtensions`), como no PS1.
  - `bin` fica de fora: é a trilha do `.cue` e viraria jogo repetido. `ccd` e `mds` também: pela pasta do Android o app não copia o `.img`/`.mdf` junto.
  - `.m3u`: o Yabause troca de disco; o YabaSanshiro abre o disco 1 (`YabaSanshiroGameFileProcessor`).
  - `supportedOnlyArchitectures = arm64-v8a, x86_64`.
- **BIOS:** hashes do `sega_101.bin` (JP) e do `mpr-17933.bin` (US/EU) em `bios/CartridgeBios.kt`, somados à lista do `BiosManager`. A pessoa coloca a sua BIOS na pasta de jogos. O YabaSanshiro declara a BIOS como obrigatória, então o app avisa antes de abrir.
- **Controle:** layouts de toque `SATURN` (Yabause) e `SATURN_YABASANSHIRO` (C e Z trocados), a partir do `Genesis6`, mais L e R. `libretroId = 1` para o núcleo ligar o controle. Os botões seguem o mapeamento RetroPad de cada núcleo, conferido no código-fonte.
- **Launcher:**
  - `LauncherSystems`: Sega · 1994, com uma cor.
  - `ArtPack`: `saturn`, que existe no Art Book Next e no Epic Noir.
  - Ícone vetorial próprio.
- **Créditos:** núcleos e licenças em `assets/licenses` e no `cartridge_credits`.
- **Teste no emulador:** com jogos *homebrew* livres de Saturn. Sem BIOS, pelo Yabause; com BIOS, só se o João fornecer a dele.

## Passos
- [x] Compilar os três candidatos no CI (arm64 e x86_64).
- [x] Testar cada núcleo no emulador com um homebrew; registrar o que abre, a velocidade e se precisa de BIOS.
- [x] Escolher os núcleos e o padrão; Release `nucleos-2026-12-27` e `cores.txt`.
- [x] Sistema, extensões, BIOS e layout de controle, com testes antes do código (`SaturnTest`).
- [x] Launcher: nome, ano, cor, arte, wallpaper e ícone.
- [x] Créditos e licenças.
- [x] Teste no emulador.
- [x] Revisão independente (dois achados importantes e quatro menores, corrigidos ou registrados).
- [x] PR e merge (PR #19).
- [x] YabaSanshiro com a BIOS do João (no emulador).
- [ ] Na fase final: velocidade no celular dele.

## Histórico
- 2026-12-27: o CI passou a compilar os três candidatos (commits: beetle `863e876`, yabasanshiro `848ad36`, yabause `80f30eb`).
- 2026-12-27: teste no emulador. YabaSanshiro sem BIOS fecha o app ("missing the bios, ABORTING"), daí o `requiredBIOS`. Yabause abre os homebrew sem BIOS. Com o controle do Mega Drive os botões não funcionavam (porta sem controle no Yabause): resolvido com `libretroId = 1`. O cache do SAF confundiu três jogos com o mesmo `game.bin` (achado herdado, em `docs/arquitetura/nucleos.md`).
- 2026-12-27: implementado com testes (13 no `SaturnTest`, 136 no total). Release `nucleos-2026-12-27` só com os núcleos. No emulador os 10 botões de toque acendem o botão certo e o app avisa da falta de BIOS no YabaSanshiro.
- 2026-12-27: revisão independente. Corrigido: `.m3u` no YabaSanshiro (abre o disco 1), `ccd`/`mds` removidos (não abririam pela pasta do Android), `hasMultiDiskSupport`, padrão trocado para o Yabause até o YabaSanshiro abrir um jogo com BIOS, avisos das bibliotecas de terceiros (`saturn-THIRD-PARTY.txt`) e código-fonte anexado à Release. Registrado: busca por pasta usa o nome do arquivo (herdado) e só duas versões de BIOS. 18 testes no `SaturnTest`.
- 2026-12-27: com a BIOS do João (do MEGA dele; MD5 e CRC iguais aos oficiais; guardada em `bios-teste/`, ignorada pelo git), o YabaSanshiro abre a corrida 3D (vídeo GLES3 funciona no emulador) e os 10 botões de toque acendem o botão certo, com C e Z trocados. A BIOS numa pasta `ROMs/bios/` é importada ao reescanear; o aviso de BIOS faltando passou a sugerir essa pasta. O padrão continua o Yabause (abre sem BIOS); rever depois do teste de velocidade no celular.
- 2026-12-27: o João notou que nos outros consoles os botões ficam dentro de um círculo e pediu o mesmo no Saturn (só no Saturn; Mega Drive e fliperama continuam iguais). Agora os 6 botões ficam no círculo como no controle de verdade: X Y Z em cima, A B C embaixo, fileiras levemente curvadas (`SaturnPad.anchors` em `Saturn.kt`, tamanho 0,28). L à esquerda e R fora do círculo à direita. `SaturnPadTest` (6 testes: ordem, todos dentro do círculo, sem sobreposição, fileiras, tamanho, mapa do YabaSanshiro); 147 testes no total. Conferido no emulador em pé e deitado.
