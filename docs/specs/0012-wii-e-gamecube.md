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
  - **Wiimote + Nunchuk** (padrão; `libretroId` 769): analógico esquerdo = Nunchuk, analógico direito = ponteiro, A, B, C, Z, 1, 2, +, −, Home e "balançar".
  - **Wiimote deitado** (513): direcional e 1, 2, A, B, +, −, Home.
  - **Classic Controller** (1025): direcional, dois analógicos, a, b, x, y, L, R, ZL, ZR, +, −, Home.
  - Os botões seguem o mapa RetroPad do Dolphin (`Source/Core/DolphinLibretro/Input.cpp`), copiado para uma tabela testada.
  - Layouts de toque novos, um por tipo, num arquivo próprio (`radial/layouts/Wii.kt`).
- **Launcher:** Nintendo · 2006, uma cor; arte `wii` (Art Book Next e Epic Noir), ícone vetorial próprio.
- **Créditos:** o Dolphin já está no Sobre e em `assets/licenses/nucleos/dolphin.txt`; só citar que agora também roda Wii.
- **Teste no emulador:** o workflow `teste-wii.yml` compila o Dolphin x86_64 (commit `fd4b3e5`, de agosto de 2026, a mesma época do `.so` do APK, que se identifica como "Dolphin 2606-339"; NDK fixo) e exemplos homebrew do devkitPro (Wii e GameCube; sem licença declarada, por isso só artefato de 7 dias, nunca distribuídos). O `.so` x86_64 entra só no build de teste, pela pasta de núcleos baixados do app (`run-as`), com o GameCube e o Wii liberados para x86_64 só numa mudança local que não vai para o git. Se o Dolphin não abrir no emulador (exige OpenGL ES 3), o teste passa para o celular.
- **Teste no celular:** com o núcleo arm64 de verdade, quando o João liberar o aparelho.
- **Release:** a v0.4 com o Wii pede o OK do João antes.

## Passos
- [ ] Workflow `teste-wii.yml`: Dolphin x86_64 e homebrew.
- [ ] Testes antes do código (`WiiTest`): sistema, extensões, cabeçalho, núcleo, controles e mapa de botões, launcher.
- [ ] Sistema Wii, extensões do GameCube e leitura do cabeçalho.
- [ ] Controles e layouts de toque do Wii.
- [ ] Launcher: nome, ano, cor, arte, wallpaper e ícone.
- [ ] Teste no emulador (GameCube e Wii) ou, se não der, no celular.
- [ ] Docs (README com a pasta `wii`, `docs/arquitetura/nucleos.md`), revisão independente, PR e merge.
- [ ] Teste no celular do João; depois pedir o OK da Release.

## Histórico
- 2026-12-28: pesquisa. O Dolphin do APK (LemuroidCores 1.18, arm64) já tem os controles do Wii e as opções de ponteiro; o `.so` x86_64 do LemuroidCores tem 0 byte. Nenhuma extensão nova conflita (`wbfs`, `dol`, `elf` não são usadas por outro console). Decidido (minhas escolhas técnicas, o João deixou comigo): mesmo núcleo, três controles com Wiimote + Nunchuk como padrão, ponteiro pelo analógico direito.
