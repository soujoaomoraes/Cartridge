# Spec 0012: Wii e teste do GameCube

**Status:** em andamento. **Criada:** 2026-12-28. **Atualizada:** 2026-12-28.

## O que é
Acrescentar o **Nintendo Wii** e testar de verdade o **GameCube**, que veio do Lemuroid mas nunca abriu um jogo aqui. Os dois usam o mesmo núcleo, o Dolphin. O João liberou em 2026-12-28 ("vamos seguir"), depois de aprovar a v0.3. Pesquisa: `docs/referencias/pesquisa-saturn-wii.md` e `docs/referencias/consoles-candidatos.md`. A regra dele: se funcionar no teste do emulador, entra, mesmo que não rode bem no Galaxy M15.

## Casos de uso
- Como jogador, ponho meus jogos de Wii (`.wbfs`, `.rvz`, `.iso` e outros) numa pasta `wii` e eles aparecem no launcher com arte e wallpaper do console.
- Como jogador, escolho o controle do Wii que combina com o jogo: Wiimote + Nunchuk (padrão), Wiimote deitado (jogos 2D) ou Classic Controller.
- Como jogador, miro o ponteiro do Wiimote com o analógico direito (toque ou controle).
- Como jogador de GameCube, abro meus jogos (`.iso`, `.gcm`, `.rvz`...) e jogo com o controle de toque que já existe.

## Fora do escopo
- Trazer BIOS, firmware ou jogos: nunca. O Wii não precisa de BIOS; o IPL do GameCube é opcional.
- Ponteiro pelo toque direto na tela (o Dolphin tem o modo, mas o app ainda não manda toques como ponteiro); balançar o Wiimote de verdade (sensor de movimento). Ficam para depois, se fizer falta.
- MotionPlus, Wiimote real por Bluetooth, menu do Wii, canais (`.wad`).
- Capas e nomes de jogo (a base do app não tem Wii nem GameCube): os jogos aparecem pelo nome do arquivo.
- Prometer velocidade no celular: Wii e GameCube são pesados.
- Dolphin x86_64 no APK: só para o teste no emulador.

## Como vai funcionar
- **Núcleo:** o mesmo `libdolphin_libretro_android.so` (arm64) que já vai no APK, do LemuroidCores 1.18. Ele já tem tudo do Wii: os tipos de controle (`WiiMote (sideways)`, `WiiMote + Nunchuk`, `WiiMote + Classic Controller`) e as opções de mira (`dolphin_ir_mode` etc.), conferidos nos textos do `.so`. Nada novo no APK. Os arquivos de apoio (`Sys`, `dolphin.zip`) continuam vindo do `DolphinAssetsManager`.
- **Sistema Wii:** `SystemID.WII("wii")`, `MetaSystemID.WII`, abreviação "Wii".
  - Extensões: `wbfs` (só do Wii, reconhecida em qualquer pasta); `rvz`, `iso`, `gcz`, `ciso`, `wia`, `dol`, `elf` e `m3u` só numa pasta com "wii" no caminho.
  - Cabeçalho: um `.iso` de Wii tem a marca `5D 1C 9E A3` no byte `0x18` (o GameCube usa `C2 33 9F 3D` no `0x1C`), lida pelo `SerialScanner`, como o app já faz com o GameCube.
  - Só `arm64-v8a`, como o GameCube.
- **GameCube:** acrescentar `dol` e `elf` (homebrew) às extensões, só pela pasta `gcn`. O resto continua como está.
- **Controles do Wii** (a pessoa escolhe em Configurações › Controles, que o Lemuroid já tem por porta; o app liga a porta pelo `libretroId`, como no Saturn):
  - **Wiimote + Nunchuk** (padrão; `libretroId` 769): analógico esquerdo = Nunchuk, analógico direito = ponteiro, A, B, C, Z, 1, 2, +, −, Home, "balançar" o Wiimote e o Nunchuk.
  - **Wiimote deitado** (513): direcional e 1, 2, A, B, +, −, Home.
  - **Classic Controller** (1281, o tipo "Pro" do Dolphin; ver histórico): direcional, dois analógicos, a, b, x, y, L, R, ZL, ZR, +, −, Home.
  - Os botões seguem o mapa RetroPad do Dolphin (`Source/Core/DolphinLibretro/Input.cpp`), copiado para uma tabela testada.
  - Layouts de toque novos, um por tipo, num arquivo próprio (`radial/layouts/Wii.kt`).
- **Launcher:** Nintendo · 2006, uma cor; arte `wii` (Art Book Next e Epic Noir), ícone vetorial próprio.
- **Créditos:** o Dolphin já está no Sobre e em `assets/licenses/nucleos/dolphin.txt`; só citar que agora também roda Wii.
- **Teste no emulador:** o workflow `teste-wii.yml` compila o Dolphin x86_64 (commit `fd4b3e5`, de agosto de 2026, a mesma época do `.so` do APK, que se identifica como "Dolphin 2606-339"; NDK fixo) e exemplos homebrew do devkitPro (Wii e GameCube; sem licença declarada, por isso só artefato de 7 dias, nunca distribuídos). O `.so` x86_64 entra só no build de teste, pela pasta de núcleos baixados do app (`run-as`), com o GameCube e o Wii liberados para x86_64 só numa mudança local que não vai para o git. Se o Dolphin não abrir no emulador (exige OpenGL ES 3), o teste passa para o celular.
- **Teste no celular:** com o núcleo arm64 de verdade, quando o João liberar o aparelho.
- **Release:** a v0.4 com o Wii pede o OK do João antes.

## Passos
- [x] Workflow `teste-wii.yml`: Dolphin x86_64 (8 min no CI) e homebrew.
- [x] Testes antes do código (`WiiTest`, 17 testes; 20 depois da revisão): sistema, extensões, cabeçalho, núcleo, controles e mapas de botões, gatilhos do GameCube, memória grande, launcher.
- [x] Sistema Wii, extensões do GameCube e leitura do cabeçalho.
- [x] Controles e layouts de toque do Wii; gatilhos do GameCube consertados.
- [x] Launcher: nome, ano, cor, arte, wallpaper e ícone.
- [x] Teste no emulador (GameCube e Wii).
- [x] Docs (README, `docs/arquitetura/nucleos.md`) e revisão independente (consertos no histórico).
- [x] PR e merge (PR #59, 2026-12-28).
- [x] Teste no celular do João (2026-12-28): Mario Kart Wii e New Super Mario Bros. Wii abrem e os controles funcionam; GameCube roda bem melhor.
- [ ] Ajuste de desempenho do Wii (decidir com o João; ver histórico).
- Release: **não haverá v0.4**; o Wii sai na **v1.0** junto com Dreamcast e Jogos Java (decisão do João, 2026-12-28).

## Histórico
- 2026-12-28: pesquisa. O Dolphin do APK (LemuroidCores 1.18, arm64) já tem os controles do Wii e as opções de ponteiro; o `.so` x86_64 do LemuroidCores tem 0 byte. Nenhuma extensão nova conflita (`wbfs`, `dol`, `elf` não são usadas por outro console). Decidido (minhas escolhas técnicas, o João deixou comigo): mesmo núcleo, três controles com Wiimote + Nunchuk como padrão, ponteiro pelo analógico direito.
- 2026-12-28: o Dolphin do APK se identifica como "Dolphin 2606-339"; pelas opções do `.so` (sem MotionPlus, sem a opção de mouse de 8 de agosto) é do `libretro/dolphin` de julho/agosto de 2026. O x86_64 de teste passou a usar o commit `fd4b3e5` (5 de agosto).
- 2026-12-28: achado no GameCube herdado do Lemuroid: o toque mandava L1, R1 e R2, mas o Dolphin libretro usa L2 = L, R2 = R e R1 = Z desde 2022. Consertado (`GameCubeKeys`).
- 2026-12-28: teste no emulador (Dolphin x86_64 em `files/cores/1.18/` por `run-as`). GameCube: o exemplo de sprites desenha. Wii: modo Wii, quatro Wiimotes conectados, o app liga o tipo 769; o 3D desenha; o Home do toque fecha o exemplo. Os três controles aparecem no menu do jogo; a troca vale ao reabrir (o Classic ligou a porta com 1025).
- 2026-12-28: defeito achado no teste: ao sair do jogo do Wii pelo menu, o app caía (`OutOfMemoryError`: o estado salvo tem ~109 MB e o limite da memória Java era 192 MB). Consertado com `android:largeHeap` (teste `gameProcessAsksForALargeHeap`); depois disso sair, salvar e carregar funcionam.
- 2026-12-28: revisão independente (subagente, só leitura). Consertado, com teste antes (206 testes, ktlint e APK ok):
  - **Classic Controller agora é o tipo CC_PRO (1281).** No tipo CC (1025) o Dolphin liga os gatilhos L/R só a eixos analógicos (`Trigger0+`/`Trigger1+`), que o LibretroDroid não manda: L e R não funcionavam. No CC_PRO tudo é digital: L/R = L1/R1, ZL/ZR = L2/R2 (os rótulos da tela não mudam).
  - **Wiimote deitado ganhou a inclinação pelo analógico esquerdo** (sem Nunchuk, o Dolphin liga a inclinação do Wiimote ao analógico esquerdo; ex.: corrida com o Wiimote deitado).
  - **GameCube por inclinação do celular:** "L2/R2" no lugar de "L1/R1", e o "Botão Z" agora manda R1 (só o GameCube usa essa opção).
  - **Botão "≋N" (sacudir o Nunchuk, L2)** no lado esquerdo do Nunchuk.
  - **Capa do Wii** no formato de caixa de DVD, como o GameCube.
  - Testado no emulador: o app liga a porta com 1281; o layout do Nunchuk mostra o "≋N" sem encostar em nada; sair salvando o estado não derruba o app. O exemplo não mostra o estado dos botões: o L/R do Classic fica conferido pelo `Input.cpp`.
  - **Deixado como está (menor):** pegar falta de memória no salvamento automático; a queda vista era dentro do código nativo (checagem de JNI), então um `try/catch` no Kotlin não garante nada; o `largeHeap` resolveu no teste. Limitações registradas em `docs/arquitetura/nucleos.md`.
- 2026-12-28: **teste no celular do João** (Galaxy M15, build de teste do `master`). Mario Kart Wii abriu e rodou com os controles funcionando, mas travou (como o PS2 no aparelho); New Super Mario Bros. Wii com pequenos engasgos; GameCube "rodou muito melhor", com um travamento pequeno. O João acha que é o limite do aparelho. **Ideia de ajuste (não feita, espera OK):** os engasgos curtos do Dolphin costumam ser a preparação de gráficos novos (shaders); hoje o app usa o modo mais seguro. Testar: compilação de shaders assíncrona (gráficos preparados com o jogo rodando) e `dolphin_main_cpu_thread` ligado (dois núcleos do processador; mais rápido, pode ser instável em alguns jogos).
- 2026-12-28: no caminho do teste, o seletor de pastas do Android 16 do celular travou (lista vazia e aviso de privacidade em qualquer pasta). Não era o app: reiniciar o celular resolveu. A pasta de jogos do João foi movida para `/sdcard/jogos` (com OK dele).
- 2026-12-28: **decisão do João sobre a Release:** não lançar a v0.4; lançar a **v1.0** quando tiver Wii + Dreamcast + Jogos Java.
