# Spec 0007: Núcleos TIC-80 e PICO-8

**Status:** concluída (TIC-80 e PICO-8 rodando no emulador; núcleos na Release `nucleos-2026-12-26`; teste no aparelho fica para a versão final). Como funciona: `docs/arquitetura/nucleos.md`. **Criada:** 2026-12-26. **Atualizada:** 2026-12-26.

## O que é
Acrescentar dois "consoles de fantasia" ao Cartridge: TIC-80 (cartuchos `.tic`) e PICO-8 (cartuchos `.p8` e `.p8.png`). É o objetivo original do fork (`docs/referencias/plano-inicial.md`). O Art Book Next já tem as artes `tic80` e `pico8`.

## Casos de uso
- Como João, quero pôr cartuchos `.tic`, `.p8` e `.p8.png` nas pastas `ROMs/tic80` e `ROMs/pico8` e jogar pelo launcher, com toque e com controle.
- O `.p8.png` aparece como jogo (não como imagem) e serve de capa.

## Fora do escopo
- Nada da Lexaloffle no app: nem o PICO-8 oficial, nem BIOS, nem cartuchos (os do BBS têm licenças próprias, muitas CC BY-NC-SA). Nome na tela: "PICO-8" só como nome do formato; sem logo.
- Wii e Saturn (spec própria, depois). GameCube já existe no Lemuroid (núcleo `dolphin`): só testar.

## Como vai funcionar
**Núcleos (pesquisa de 2026-12-26):**
- **TIC-80:** núcleo `tic80`, MIT. Pronto no buildbot do libretro para arm64-v8a e x86_64 (`https://buildbot.libretro.com/nightly/android/latest/<abi>/tic80_libretro_android.so.zip`, ~1,8 MB).
- **PICO-8:** núcleo `fake08` (MIT; dependências MIT/zlib/WTFPL; sem relação com a Lexaloffle). Não existe no buildbot Android; a release v0.0.2.20 (2023, `github.com/jtothebell/fake-08/releases`) traz só arm32/arm64. Para x86_64 (emulador) é preciso compilar com o NDK (`git clone --recursive`, `ndk-build -C platform/libretro/jni APP_ABI="arm64-v8a x86_64" APP_PLATFORM=android-21`, renomear para `libfake08_libretro_android.so`). Alternativa para testar rápido no emulador: `retro8` (GPLv3), pronto no buildbot nas duas ABIs (~250 KB).
- Problemas conhecidos do fake08 no Android: `.png` tratado como imagem pelo frontend; save state e "reiniciar jogo" precisam de teste; alguns cartuchos travam.

**Como o app carrega núcleos hoje** (`CoreUpdaterImpl`): primeiro procura o `.so` dentro do APK (`nativeLibraryDir`); se não achar, baixa de `Swordfish90/LemuroidCores` com SHA-256 obrigatório (lista gerada de `lemuroid-cores/`). Esses dois núcleos não estão lá.

**Decisão (minha, a confirmar no começo da implementação):** empacotar os dois `.so` no APK por um módulo novo do Cartridge (`cartridge-cores`, `src/main/jniLibs/{arm64-v8a,x86_64}/`), mas **sem pôr os `.so` no git** (regra do fork): a pasta `jniLibs` fica no `.gitignore` e uma tarefa do Gradle baixa os arquivos na compilação, conferindo um SHA-256 fixado num arquivo de texto versionado. Se o arquivo da origem mudar, a compilação falha com uma mensagem clara (atualiza-se o hash conscientemente). O `CoreUpdaterImpl`, o submódulo e a atualização do upstream não mudam. Custo: ~2–4 MB a mais no APK por ABI; zero custo em dinheiro.
- O `fake08` precisa de uma origem fixa: compilar uma vez e guardar fora do git não serve para outra máquina. Opções a decidir na implementação: (a) arm64 da release oficial do autor (URL fixa, com hash) e x86_64 só local para o emulador; (b) começar pelo `retro8` do buildbot e trocar depois.
- Código: `SystemID`/`GameSystem`/`CoreID`/`MetaSystemID` novos (extensões `tic`; `p8` e `p8.png`, com cuidado para não pegar qualquer `.png`), preset de controle de 2 botões + direcional, cores e nomes em `LauncherSystems`, nomes no `ArtPack` (`tic80`, `pico8`).

## Passos
- [x] Origem e hashes: os dois compilados pelo workflow `nucleos.yml` (TIC-80 `nesbox` @ 3f80fb3, fake08 @ 814991a), hashes em `cartridge-cores/cores.txt`.
- [x] Módulo `cartridge-cores` com conferência do SHA-256 na compilação; `.so` fora do git (cache do Gradle).
- [x] Sistemas novos no Lemuroid (mudanças pequenas) com testes de `.tic`, `.p8`, `.p8.png` e `.png` comum (ignorado).
- [x] Launcher: cores, ano/fabricante e artes dos dois.
- [x] Teste no emulador com cartuchos livres, fora do git.
- [x] Revisão independente (correções abaixo), PR e merge.
- [x] Endereço público dos `.so`: Release `nucleos-2026-12-26` (só núcleos, OK do João).
- [ ] Teste no aparelho do João, só na versão final (decisão dele).

## Histórico
- 2026-12-26 (revisão independente e Release): o João liberou uma Release só de núcleos. Release `nucleos-2026-12-26` com os 4 `.so`, licenças e `SHA256SUMS`; `cores.txt` aponta para ela (download testado com o cache vazio). `publish.yml` passou a ignorar tags `nucleos-*` (senão tentaria gerar APK). Correções da revisão: NDK fixo no workflow (recompilado: mesmos hashes), ações fixadas por SHA e artefatos por 90 dias; avisos das 26 bibliotecas de `vendor/` do TIC-80 (+ Lua) em `tic80-THIRD-PARTY.txt` (blip_buf é LGPL 2.1, compatível); `supportedOnlyArchitectures` arm64/x86_64 nos dois núcleos; download com timeout e gravação atômica; o launcher mostra "Console de fantasia · 2015" no PICO-8, sem o nome da Lexaloffle. Decisões: o flavor Play com núcleos dinâmicos (não usado pelo Cartridge) pediria módulos `lemuroid_core_tic80`/`fake08` inexistentes; fica como está. A troca de cor dos sistemas antigos no visual original do Lemuroid (`MetaSystemID.color()` por posição) é a mesma de quando o upstream acrescenta um sistema.
- 2026-12-26 (PICO-8, branch `cartridge/nucleo-pico8`, que inclui a do TIC-80): o João decidiu que **todo teste é no emulador** até a versão final, e pausou o TIC-80. Como nenhum dos dois tinha núcleo x86_64 utilizável, criei o workflow `nucleos.yml`, que compila os dois no GitHub (grátis, sem Release pública; artefato baixado com `gh run download`). `cores.txt` aceita URL `-` (só cache). PICO-8: `SystemID.PICO8`, núcleo `fake08`, `.p8` e `.p8.png` (extensão composta em `CompoundExtensions`, para `.png` comum não virar jogo), controle de 2 botões, Lexaloffle · 2015 (só texto, sem logo), arte e wallpaper `pico8`. O TIC-80 compilado do `nesbox` abre jogos. No emulador: PICO-8 com o meu cartucho de teste, o `cartparsetest.p8.png` e o `ld45.p8` (Buzzsaw Cat, do repositório do fake-08) rodam; `time()` anda em tempo real (36→47 em 10,3 s), o "O" do PICO-8 é o B da tela e o "X" é o A; `foto.png` em `ROMs/pico8` foi ignorada; salvar estado ao sair funcionou. 121 testes.
- 2026-12-26 (TIC-80, branch `cartridge/nucleo-tic80`): sistema, núcleo, ícone próprio, launcher (Nesbox · 2017, arte `tic80`; o Epic Noir não tem wallpaper `tic80`, usa o padrão) e módulo `cartridge-cores` (tarefa `downloadCartridgeCores` lê `cores.txt`, confere o SHA-256 do `.so`, guarda em `~/.gradle/caches/cartridge-cores/` e entrega os `jniLibs` pela API de variantes). 113 testes. No emulador o console aparece com os cartuchos, mas **o jogo não abre**: o núcleo do buildbot (fork `libretro/TIC-80`, 1.2.50-dev, parado desde 2026-09) exige `RETRO_ENVIRONMENT_SET_FRAME_TIME_CALLBACK` ("Failed to set frame time callback") e o LibretroDroid não oferece. O `nesbox/TIC-80` atual trata isso como opcional, mas ninguém publica o `.so` Android dele: é preciso compilar (NDK, não instalado). Não existe URL fixa pública para os núcleos do buildbot (só `latest`; a área `stable` só tem APKs do RetroArch). O núcleo só aceita `.tic` (`libretro-core-info`).
- 2026-12-26: pesquisa (buildbot do libretro, repositórios do TIC-80, fake-08 e retro8, `libretro-core-info`, `CoreUpdaterImpl`). Fontes: https://buildbot.libretro.com/nightly/android/latest/ , https://github.com/nesbox/TIC-80 , https://github.com/jtothebell/fake-08 (LICENSE.MD, wiki "Android-Libretro-Instructions", issues #176, #200, #222, #271), https://github.com/Jakz/retro8 , https://github.com/libretro/libretro-core-info .
