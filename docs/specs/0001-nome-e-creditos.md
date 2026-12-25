# Spec 0001: Fork com nome próprio (Cartridge) e créditos ao Lemuroid

**Status:** concluída (no `master`). **Criada:** 2026-12-25. **Atualizada:** 2026-12-25.

## O que é
Transformar o fork do Lemuroid num app próprio chamado **Cartridge**, que se instala ao lado do Lemuroid oficial e deixa claro, no app e no repositório, que é baseado no trabalho de Filippo Scognamiglio (Swordfish90). É a base para as próximas entregas (carrossel estilo EmulationStation e novos núcleos).

## Casos de uso
- Como João, quero instalar o Cartridge sem desinstalar o Lemuroid, para comparar os dois.
- Como João, quero que o app e o repo agradeçam ao Lemuroid, para dar o crédito a quem construiu a base.

## Fora do escopo
- Ícone novo (entra junto com o visual do carrossel, na spec 0002).
- Renomear os pacotes Kotlin (`com.swordfish.lemuroid`): mudar centenas de arquivos dificultaria trazer as atualizações do Lemuroid.
- Traduzir o nome nos outros 25 idiomas: só inglês (padrão) e português do Brasil foram trocados.

## Como vai funcionar
- `applicationId` = `com.soujoaomoraes.cartridge` (debug: `.debug`). O `namespace` continua `com.swordfish.lemuroid`.
- Nome exibido: `Cartridge` / `Cartridge Debug` (`resValue lemuroid_name`).
- Textos com "Lemuroid" em `values/` e `values-pt-rBR/` passaram a dizer "Cartridge".
- **Créditos:** novo texto `cartridge_credits` (inglês e pt-BR), exibido no fim da janela de informações (botão "i" da tela inicial), com links para o Lemuroid e para o código do Cartridge. A licença GPLv3 (`COPYING`) e os avisos de autoria nos arquivos são mantidos.
- O repositório é público, um fork em `github.com/soujoaomoraes/Cartridge` ligado ao original, o que facilita trazer atualizações (`git fetch upstream`).

## Passos
- [x] Fork público e clone; compilar o original sem mudanças (baseline)
- [x] Trocar `applicationId` e nome
- [x] Texto de créditos na janela de informações
- [x] Compilar, instalar no emulador e conferir nome e créditos
- [x] README com créditos e o que muda em relação ao Lemuroid
- [x] Commit e push

## Histórico
- 2026-12-25: nome escolhido pelo João: **Cartridge** (descartados House Game, Love Gamers, Save State e Cartridge Club).
- 2026-12-25: baseline compilado e rodando no emulador. Ambiente e armadilhas em `docs/referencias/ambiente-de-desenvolvimento.md`.
- 2026-12-25: conferido no emulador (Android 14 em pt-BR): o app aparece como "Cartridge Debug", a tela inicial diz "Cartridge precisa verificar..." e os créditos aparecem no fim da janela "i". Instala ao lado do Lemuroid.
