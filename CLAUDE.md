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
