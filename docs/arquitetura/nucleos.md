# Núcleos extras do Cartridge (TIC-80 e PICO-8)

Como os núcleos que não vêm do Lemuroid entram no app. Spec: `docs/specs/0007-nucleos-tic80-pico8.md`.

## Caminho de um núcleo
1. **Compilação na nuvem:** o workflow `.github/workflows/nucleos.yml` ("Núcleos (Cartridge)") baixa o código-fonte em commits fixos (`FAKE08_COMMIT`, `TIC80_COMMIT`) e compila com o NDK fixo (`NDK_VERSION`, 30.0.16248370; a mesma entrada gera os mesmos bytes, conferido em dois runs) para `arm64-v8a` (celulares) e `x86_64` (emulador `Cartridge_Leve`). Os `.so` saem como **artefato** do workflow (90 dias), com `SHA256SUMS`, as licenças e, no TIC-80, os avisos das bibliotecas de `vendor/` (`tic80-THIRD-PARTY.txt`).
2. **Release pública só de núcleos:** os `.so` usados pelo app ficam na Release `nucleos-2026-12-26` do GitHub (sem APK; OK do João em 2026-12-26), com licenças e `SHA256SUMS`. O `publish.yml` do Lemuroid ignora tags `nucleos-*`, para não gerar APK. Roda sozinho quando o arquivo do workflow muda, ou à mão (aba Actions). Custo zero (repositório público).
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

- `.p8.png` é uma extensão só (`retrograde-util/.../files/CompoundExtensions.kt`, usado pelo `StorageFile`): o jogo se chama `celeste`, não `celeste.p8`, e um `.png` comum (até em `ROMs/pico8/` ou `ROMs/_arte/pico8.png`) nunca vira jogo.
- Os dois só existem em `arm64-v8a` e `x86_64` (`supportedOnlyArchitectures`): em aparelhos de 32 bits o app avisa que a arquitetura não é suportada.
- Ícones próprios (`game_system_tic80.xml`, `game_system_pico8.xml`), sem logos oficiais. Nada da Lexaloffle no app; créditos e licenças em Sobre e em `assets/licenses/`.
- Por que não o núcleo do buildbot do libretro: o TIC-80 de lá (1.2.50-dev) exige o "frame time callback", que o LibretroDroid não oferece, e não abre jogos; o buildbot também só tem URL `latest`, que muda.

## Testes
`Tic80Test` e `Pico8Test` (extensões, sistema, núcleo, launcher, artes). No emulador (2026-12-26): os dois consoles aparecem, os cartuchos abrem, direcional e botões funcionam, o `time()` do PICO-8 anda em tempo real e "salvar estado" funciona.
