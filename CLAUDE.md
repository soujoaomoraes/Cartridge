# Cartridge (fork do Lemuroid)

App Android de emulação, fork público de `Swordfish90/Lemuroid` (GPLv3). Objetivo do João: launcher estilo EmulationStation (carrossel de consoles, capa grande, uso na TV com controle) e, depois, núcleos novos (TIC-80, PICO-8). Plano original: `docs/referencias/plano-inicial.md`.

## Como trabalhamos
- Tudo vira arquivo em `docs/`: `docs/arquitetura/` (como está hoje), `docs/specs/` (uma spec por entrega, modelo em `docs/specs/_modelo.md`), `docs/referencias/` (guias e pesquisas). Docs com até 500 linhas. Atualize a spec ao começar, concluir ou descobrir algo.
- Ambiente, comandos e armadilhas: `docs/referencias/ambiente-de-desenvolvimento.md`. Leia antes de compilar.
- O João usa o VS Code, não o Android Studio. Para ver telas, use a pré-visualização (Compose Preview) e o emulador `Cartridge_Leve`. O notebook tem 8 GB de RAM: rode `gradlew --stop` antes de ligar o emulador.
- Variante de desenvolvimento: `freeDynamicDebug`.

## Regras do fork
- **Créditos:** nunca remova os avisos de autoria, o `COPYING` (GPLv3) nem o texto `cartridge_credits`. Código novo também é GPLv3.
- **Fácil de atualizar com o upstream:** não renomeie pacotes nem arquivos do Lemuroid sem necessidade. Prefira código novo em arquivos novos e mudanças pequenas nos arquivos originais.
- Não suba os `.so` dos núcleos nem jogos (ROMs) para o git.
- Push, release e qualquer publicação só com o OK do João.

## Onde paramos (atualizado 2026-12-25)
- **Feito:** fork público `github.com/soujoaomoraes/Cartridge`; app renomeado para **Cartridge** (`com.soujoaomoraes.cartridge`) com créditos ao Lemuroid (spec 0001, já no `master`). Compila e roda no emulador `Cartridge_Leve` (em pt-BR) com 10 jogos em `/sdcard/ROMs/{gba,md,snes}`.
- **Decidido com o João:** launcher no estilo **Artflix** (ES-DE) como tela inicial, só paisagem por enquanto; **5 paletas** (Claro, Escuro, Noite, Cor do console, Retrô) aprovadas; bloco **★ Favoritos** primeiro. Depois: tema B (PS5) e C (PS3 com consoles na **vertical**), escolhidos nas Configurações. Artes estilizadas (Art Book Next, CC BY-NC-SA) só por download dentro do app, nunca no repo (spec 0003, a escrever). Ele deixou as decisões técnicas comigo.
- **Launcher tema A concluído e no `master`** (PR #1, merge com OK do João em 2026-12-25). Spec 0002; como funciona: `docs/arquitetura/launcher.md`. 35 testes JUnit, roteiro no emulador, revisão independente corrigida. Depois do teste, o João pediu e ficou: paleta padrão **Cor do console**, painel até a borda (sem sobra na câmera) e botão **⚙ AJUSTES** no rodapé (Select no controle). Ele aprovou: "funcionou muito bem".
- **Para testar:** `.\gradlew.bat assembleFreeDynamicDebug`, `gradlew --stop`, ligar o `Cartridge_Leve` e `adb install -r lemuroid-app/build/outputs/apk/freeDynamic/debug/lemuroid-app-free-dynamic-debug.apk`. O app no emulador já tem a pasta ROMs escolhida e a paleta Cor do console.
- **Pendências menores do launcher** (anotadas na revisão, não corrigidas): seleção de jogo por índice (muda se entrar jogo novo durante a busca); X apertado duas vezes antes de atualizar não desfaz; `LauncherPalette.darkIcons` e `SettingsManager.launcherPalette()` sem uso; capas largas (SNES) ficam pequenas na fileira de jogos.
- **Próximos (sem ordem decidida, perguntar ao João):** spec 0003 (download das artes estilizadas Art Book Next), temas B (PS5) e C (PS3 vertical) com mockup antes, modo em pé, núcleos TIC-80/PICO-8. Cada um começa com brainstorming + spec + plano, num branch novo a partir do `master`.
- **Mockups aprovados** (locais, fora do git): `.superpowers/brainstorm/810-1798211285/content/` (`carrossel-v2.html` = A/B/C, `tema-a-cores.html` = paletas e Favoritos). Servidor: `start-server.sh --project-dir <cartridge>` da skill brainstorming; as imagens dos jogos ficam na mesma pasta.
- **Ideias guardadas:** modo em pé; núcleos TIC-80/PICO-8 (plano inicial); selo de desempenho por ROM; RomM.

