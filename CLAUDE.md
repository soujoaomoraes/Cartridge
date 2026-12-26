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

## Onde paramos (atualizado 2026-12-26)
- **Feito:** fork público `github.com/soujoaomoraes/Cartridge`; app renomeado para **Cartridge** (`com.soujoaomoraes.cartridge`) com créditos ao Lemuroid (spec 0001, já no `master`). Compila e roda no emulador `Cartridge_Leve` (em pt-BR) com 10 jogos em `/sdcard/ROMs/{gba,md,snes}`.
- **Decidido com o João:** launcher no estilo **Artflix** (ES-DE) como tela inicial, só paisagem por enquanto; **5 paletas** (Claro, Escuro, Noite, Cor do console, Retrô) aprovadas; bloco **★ Favoritos** primeiro. Depois: tema B (PS5) e C (PS3 com consoles na **vertical**), escolhidos nas Configurações. Ele deixou as decisões técnicas e a ordem dos próximos passos comigo ("faça e pode escolher por qual começar", 2026-12-26).
- **Launcher tema A no `master`** (PR #1, merge com OK do João em 2026-12-25). Spec 0002; como funciona: `docs/arquitetura/launcher.md`. Depois do teste dele: paleta padrão **Cor do console**, painel até a borda, botão **⚙ AJUSTES**.
- **Pronto no branch `cartridge/artes-art-book-next` (local, sem push):** (1) ajustes da revisão do launcher (seleção pelo jogo, X duas vezes desfaz, capas no formato do console, código sem uso removido); (2) **spec 0003, artes Art Book Next**: Configurações › "Artes dos consoles" (Nenhuma/Pixel/Contorno/Noir) baixa do GitHub do autor, faixa à direita na tela de consoles, pasta própria `ROMs/_arte/<nome>.png`, créditos no Sobre; (3) correções da revisão independente. 60 testes, testado no emulador. **Falta: OK do João para push + PR + merge.** O emulador ficou com o estilo Pixel.
- **Para testar:** `.\gradlew.bat assembleFreeDynamicDebug`, `gradlew --stop`, ligar o `Cartridge_Leve` e `adb install -r lemuroid-app/build/outputs/apk/freeDynamic/debug/lemuroid-app-free-dynamic-debug.apk`. Compilar com o emulador ligado leva 10+ min; desligado, uns 5.
- **Pendências menores:** duas gravações de favorito podem chegar fora de ordem no banco (raro, `GameInteractor` usa `GlobalScope`); worker das artes sem teste próprio.
- **Próximos (escolho eu, avisando o João):** temas B (PS5) e C (PS3 vertical) com mockup antes, modo em pé, núcleos TIC-80/PICO-8 (o Art Book Next já tem arte `tic80` e `pico8`). Cada um começa com spec + plano, num branch novo a partir do `master`.
- **Mockups aprovados** (locais, fora do git): `.superpowers/brainstorm/810-1798211285/content/` (`carrossel-v2.html` = A/B/C, `tema-a-cores.html` = paletas e Favoritos). Servidor: `start-server.sh --project-dir <cartridge>` da skill brainstorming; as imagens dos jogos ficam na mesma pasta.
- **Ideias guardadas:** modo em pé; núcleos TIC-80/PICO-8 (plano inicial); selo de desempenho por ROM; RomM.

