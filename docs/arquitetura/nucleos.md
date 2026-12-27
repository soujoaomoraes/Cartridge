# Núcleos extras do Cartridge (TIC-80, PICO-8 e Saturn)

Como os núcleos que não vêm do Lemuroid entram no app. Specs: `docs/specs/0007-nucleos-tic80-pico8.md` e `docs/specs/0010-saturn.md`.

## Caminho de um núcleo
1. **Compilação na nuvem:** o workflow `.github/workflows/nucleos.yml` ("Núcleos (Cartridge)") baixa o código-fonte em commits fixos (`FAKE08_COMMIT`, `TIC80_COMMIT`) e compila com o NDK fixo (`NDK_VERSION`, 30.0.16248370; a mesma entrada gera os mesmos bytes, conferido em dois runs) para `arm64-v8a` (celulares) e `x86_64` (emulador `Cartridge_Leve`). Os `.so` saem como **artefato** do workflow (90 dias), com `SHA256SUMS`, as licenças e, no TIC-80, os avisos das bibliotecas de `vendor/` (`tic80-THIRD-PARTY.txt`).
2. **Release pública só de núcleos:** os `.so` usados pelo app ficam nas Releases `nucleos-2026-12-26` (TIC-80, PICO-8) e `nucleos-2026-12-27` (Saturn) do GitHub (sem APK; OK do João em 2026-12-26), com licenças e `SHA256SUMS`. O `publish.yml` do Lemuroid ignora tags `nucleos-*`, para não gerar APK. Roda sozinho quando o arquivo do workflow muda, ou à mão (aba Actions). Custo zero (repositório público).
3. **Lista fixada:** `cartridge-cores/cores.txt` tem uma linha por arquivo: ABI, nome no APK (`lib*_libretro_android.so`), SHA-256 do `.so` e a URL (ou `-` quando ainda não há endereço público).
4. **Compilação do app:** o módulo `cartridge-cores` (Android library, só `.so` e licenças) tem a tarefa `downloadCartridgeCores`. Ela pega cada `.so` do cache `~/.gradle/caches/cartridge-cores/<sha256>.so` ou da URL (timeout de 30 s/120 s, gravação em `.part` e renomeação), confere o hash e entrega a pasta aos `jniLibs` pela API de variantes (`addGeneratedSourceDirectory`). Hash diferente = compilação falha com mensagem clara. Nenhum `.so` vai para o git.
5. **No aparelho:** o `GameLoader` e o `CoreUpdaterImpl` do Lemuroid já procuram o núcleo no `nativeLibraryDir` antes de tentar baixar; nada mudou neles.

### Atualizar um núcleo
Mude o commit no workflow, rode, confira, publique uma Release `nucleos-<data>` nova com os arquivos (`gh release create ... --latest=false`) e troque URLs e hashes em `cores.txt`. Para testar antes de publicar, ponha o `.so` direto no cache:
```bash
gh run download <id do run> -R soujoaomoraes/Cartridge   # pastas fake08/, tic80-arm64-v8a/, tic80-x86_64/
# para cada .so: cp arquivo.so ~/.gradle/caches/cartridge-cores/$(sha256sum arquivo.so | cut -d' ' -f1).so
```
Com o arquivo no cache, a linha pode usar `-` no lugar da URL até a Release existir.

## Sistemas
| Console | `SystemID` / `CoreID` | Arquivos | Controle | Fabricante · ano (launcher) | Arte / wallpaper |
|---|---|---|---|---|---|
| TIC-80 | `TIC80` / `TIC80` (`libtic80_libretro_android.so`) | `.tic` | SNES (4 botões) | Nesbox · 2017 | `tic80` / padrão (Epic Noir não tem) |
| PICO-8 | `PICO8` / `FAKE08` (`libfake08_libretro_android.so`) | `.p8`, `.p8.png` | NES (2 botões) | Console de fantasia · 2015 | `pico8` / `pico8` |
| Sega Saturn | `SATURN` / `YABAUSE` (padrão) e `YABASANSHIRO` | `.cue`, `.chd`, `.m3u`, `.iso`, só numa pasta com "saturn" no caminho | `SATURN` (A B C X Y Z L R Start) | Sega · 1994 | `saturn` / `saturn` |

- `.p8.png` é uma extensão só (`retrograde-util/.../files/CompoundExtensions.kt`, usado pelo `StorageFile`): o jogo se chama `celeste`, não `celeste.p8`, e um `.png` comum (até em `ROMs/pico8/` ou `ROMs/_arte/pico8.png`) nunca vira jogo.
- Os dois só existem em `arm64-v8a` e `x86_64` (`supportedOnlyArchitectures`): em aparelhos de 32 bits o app avisa que a arquitetura não é suportada.
- Ícones próprios (`game_system_tic80.xml`, `game_system_pico8.xml`), sem logos oficiais. Nada da Lexaloffle no app; créditos e licenças em Sobre e em `assets/licenses/`.
- Por que não o núcleo do buildbot do libretro: o TIC-80 de lá (1.2.50-dev) exige o "frame time callback", que o LibretroDroid não oferece, e não abre jogos; o buildbot também só tem URL `latest`, que muda.

### Sega Saturn
- **Dois núcleos, escolhidos em Configurações › Alterar Núcleos:** Yabause é o padrão até o YabaSanshiro abrir um jogo com BIOS no teste (decisão da revisão de 2026-12-27). YabaSanshiro (tem dynarec para arm64, deve ser o rápido no celular) **exige a BIOS da pessoa** (`sega_101.bin` ou `mpr-17933.bin`, reconhecidas pelo CRC em `bios/CartridgeBios.kt`); sem ela o app avisa antes de abrir (sem o `requiredBIOS` o núcleo fechava o app). Yabause roda sem BIOS (emulação da BIOS), mas não tem dynarec: lento no celular.
- **Beetle Saturn ficou de fora** por ora (10 MB por ABI, pesado demais para celular); o `nucleos.yml` ainda o compila, para um teste futuro.
- **Controle:** `SaturnControllerConfigs` usa `libretroId = 1` (RETRO_DEVICE_JOYPAD). Sem isso o Yabause deixa a porta sem controle (o nome do descritor do Mega Drive não bate e o app não chama `set_controller_port_device`). Os núcleos traduzem o RetroPad de jeitos diferentes: o YabaSanshiro troca C e Z. Por isso há dois layouts de toque, `SATURN` e `SATURN_YABASANSHIRO` (`radial/layouts/Saturn.kt`, mapas em `SaturnKeys`, tirados do código-fonte dos núcleos). Os 6 botões (X Y Z / A B C) ficam dentro de um círculo, posições em `SaturnPad`.
- **Sem `.bin` na lista de extensões:** o `.bin` é a trilha do `.cue` e viraria um jogo repetido (como no PS1).
- **Sem `.ccd` e `.mds`:** o agrupador do Lemuroid (`StorageFilesMerger`) só junta arquivos de `.cue` e `.m3u`; pela pasta do Android (SAF) o app copiaria só o `.ccd`/`.mds`, sem o `.img`/`.mdf`, e o jogo não abriria.
- **`.m3u` (vários discos):** o Yabause lê a lista e troca de disco (`hasMultiDiskSupport`, o disco fica no estado salvo). O YabaSanshiro não lê `.m3u`: o `YabaSanshiroGameFileProcessor` abre o primeiro disco (em ordem de nome), sem troca de disco.
- **Onde a pessoa põe a BIOS:** numa pasta `bios` dentro da pasta de jogos (sugestão do João, 2026-12-27). O Lemuroid já procura BIOS em qualquer pasta, pelo CRC, e copia para `files/system/` ao reescanear; o aviso de BIOS faltando e a tela Configurações › BIOS agora indicam a pasta. Testado no emulador com `ROMs/bios/`.
- **BIOS aceitas:** só `sega_101.bin` (v1.01 JP) e `mpr-17933.bin` (v1.00 US/EU), as do System.dat do libretro. Outras versões não são reconhecidas.
- **Licenças:** os dois núcleos são GPL-2.0+; as bibliotecas dentro deles (libchdr, libFLAC, LZMA, zlib, Musashi, libretro-common e, no Yabause, Play! e Tsunami) estão em `assets/licenses/saturn-THIRD-PARTY.txt`. A Release `nucleos-2026-12-27` traz também o código-fonte dos dois commits.
- **Achado herdado do Lemuroid:** o cache de arquivos do SAF achata tudo em `cache/storage-framework-games/<sistema>/<arquivo>`. Dois jogos em pastas diferentes com o mesmo nome de `.bin` (ex.: `game.bin`) se sobrescrevem e abrem o mesmo jogo. Nomes de arquivo diferentes evitam.
- **Outro achado herdado:** a busca por pasta olha o caminho inteiro, com o nome do arquivo. Um `.cue` com "saturn" no nome dentro de `ROMs/psx` vira jogo de Saturn (o nome mais longo é testado primeiro). O contrário não acontece: um `.cue` em `ROMs/saturn` nunca vai para PS1, Sega CD ou PC Engine.

## Testes
`Tic80Test` e `Pico8Test` (extensões, sistema, núcleo, launcher, artes). No emulador (2026-12-26): os dois consoles aparecem, os cartuchos abrem, direcional e botões funcionam, o `time()` do PICO-8 anda em tempo real e "salvar estado" funciona.

`SaturnTest` (18 testes: extensões, núcleos, BIOS, `libretroId`, layouts e mapas de botões, launcher). No emulador (2026-12-27), com três demos homebrew do Jo Engine (MIT, compiladas pelo workflow `teste-saturn.yml`): o console aparece com ícone, "SEGA · 1994" e wallpaper; no Yabause a corrida 3D abre e o Start pelo toque começa a corrida; na demo do controle os 10 botões de toque acendem o botão certo do Saturn; com o YabaSanshiro sem BIOS o app mostra o aviso com os nomes dos arquivos. Falta testar o YabaSanshiro com BIOS (só com a BIOS do João) e a velocidade no celular (teste final).
