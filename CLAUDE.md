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
- Push, PR e merge do Cartridge liberados pelo João em 2026-12-26 ("não fica me pedindo confirmação"). Release pública (APK) continua só com o OK dele.

## Onde paramos (atualizado 2026-12-26)
- **Feito:** fork público `github.com/soujoaomoraes/Cartridge`; app renomeado para **Cartridge** (`com.soujoaomoraes.cartridge`) com créditos ao Lemuroid (spec 0001, já no `master`). Compila e roda no emulador `Cartridge_Leve` (em pt-BR) com 10 jogos em `/sdcard/ROMs/{gba,md,snes}`.
- **Decidido com o João:** launcher no estilo **Artflix** (ES-DE) como tela inicial, só paisagem por enquanto; **5 paletas** (Claro, Escuro, Noite, Cor do console, Retrô) aprovadas; bloco **★ Favoritos** primeiro. Depois: tema B (PS5) e C (PS3 com consoles na **vertical**), escolhidos nas Configurações. Ele deixou as decisões técnicas e a ordem dos próximos passos comigo ("faça e pode escolher por qual começar", 2026-12-26).
- **Launcher tema A no `master`** (PR #1, merge com OK do João em 2026-12-25). Spec 0002; como funciona: `docs/arquitetura/launcher.md`. Depois do teste dele: paleta padrão **Cor do console**, painel até a borda, botão **⚙ AJUSTES**.
- **Artes Art Book Next no `master`** (PR #2, merge com OK do João em 2026-12-26): spec 0003 (Configurações › "Artes dos consoles": Nenhuma/Pixel/Contorno/Noir, baixadas do GitHub do autor; pasta própria `ROMs/_arte/<nome>.png`; créditos no Sobre) + ajustes da revisão do launcher (seleção pelo jogo, X duas vezes desfaz, capas no formato do console). 60 testes. O app no emulador está com o estilo Pixel.
- **Tema B (estilo PS5) no `master`** (PR #3, merge em 2026-12-26; spec 0004): Configurações › Tema do launcher (Artflix ou Estilo PS5). Ícones dos consoles em cima, capas embaixo; com o foco nos consoles o fundo é um wallpaper do tema **Epic Noir** (CC BY-NC-SA, baixado do GitHub do autor ao escolher o PS5, nunca no APK; wallpaper próprio em `ROMs/_arte/<nome>-fundo.jpg`); com o foco nos jogos, a tela do jogo. ▼/▲ abrem e fecham o console nos dois temas. O João procurou colagens com vários jogos por console (estilo R36S): nenhum tema livre tem; aceitou o Epic Noir.
- **Modo em pé no `master`** (spec 0005, PR #4): o launcher segue a rotação do aparelho (`fullUser`); escala pelo lado menor da tela; Artflix e PS5 com arranjo próprio em pé. 80 testes, testado no emulador nas duas posições.
- **Tema C (estilo PS3) no `master`** (spec 0006, PR #5): consoles numa linha no alto, jogos em coluna com a tela de título, fundo azul com a onda. Setas por `LauncherNavigation` (na coluna ▲ ▼ andam, ◀ ▶ trocam de console). 86 testes. O emulador ficou com o tema PS3 e em pé (`user_rotation 0`).
- **Autonomia (2026-12-26):** o João disse "pode seguir para os próximos passos e não fica me pedindo confirmação". Faço merge/push/PR do Cartridge sem pedir OK; só paro para algo destrutivo, pago ou fora do Cartridge. Mockups ainda são mostrados, sem travar o resto.
- **Para testar:** `.\gradlew.bat assembleFreeDynamicDebug`, `gradlew --stop`, ligar o `Cartridge_Leve` e `adb install -r lemuroid-app/build/outputs/apk/freeDynamic/debug/lemuroid-app-free-dynamic-debug.apk`. Compilar com o emulador ligado leva 10+ min; desligado, uns 5.
- **Pendências menores:** duas gravações de favorito podem chegar fora de ordem no banco (raro, `GameInteractor` usa `GlobalScope`); workers das artes e dos wallpapers sem teste próprio; wallpaper próprio de formato diferente "pula" de largura ao carregar (só visual).
- **Próximos passos, na ordem que eu sugiro** (o João deixou a escolha comigo; avisar qual vou fazer):
  1. ~~Merge do PR #2~~ (feito 2026-12-26).
  2. ~~Tema B (estilo PS5)~~ (PR #3, merge 2026-12-26).
  3. ~~Modo em pé~~ (spec 0005, PR #4, merge 2026-12-26).
  4. ~~Tema C (estilo PS3)~~ (spec 0006, PR #5, merge 2026-12-26). O João ainda não viu: mostrar os prints e ajustar o que ele pedir.
  5. **Núcleos TIC-80 e PICO-8 (próximo):** spec 0007 com a pesquisa e o plano (núcleos no APK por módulo `cartridge-cores`, baixados na compilação com SHA-256 fixado, sem `.so` no git). Pesquisa inicial (2026-12-26): PICO-8 pelo núcleo `fake08` (MIT, sem ligação com a Lexaloffle; há relato de erro no RetroArch Android, testar); TIC-80 tem núcleo libretro oficial (falta achar o `.so` Android arm64 e x86_64 para o emulador). O app só baixa núcleos do `Swordfish90/LemuroidCores` (`CoreUpdaterImpl`), que não tem esses dois: precisa de outra fonte (buildbot do libretro ou compilar). o Art Book Next já tem as artes `tic80` e `pico8` (só acrescentar em `ArtPack`).
  6. **Outros núcleos (pedido do João em 2026-12-26): GameCube, Wii e Sega Saturn, testando um de cada vez** (ele pediu assim). **Descoberta (2026-12-26): o Lemuroid já tem GameCube** (`SystemID.GCN`, núcleo `dolphin` baixado do LemuroidCores, extensões `gcm`/`iso`/`gcz`/`rvz`): falta só testar com um jogo. Wii e Saturn não existem no app. Pesquisar antes: núcleos libretro candidatos (Wii: o mesmo `dolphin`; Saturn: `yabasanshiro`, `beetle_saturn`, `kronos`), se rodam em Android/arm64, licença, se o Saturn exige BIOS (o app não pode trazer BIOS: a pessoa coloca a sua) e o desempenho esperado no celular. Os dois são pesados; vale testar num aparelho real antes de prometer.
  - Cada um num branch novo a partir do `master`, com spec + plano, testes e revisão independente antes do PR. Push/PR/merge liberados pelo João (2026-12-26).
- **Mockups aprovados** (locais, fora do git): `.superpowers/brainstorm/810-1798211285/content/` (`carrossel-v2.html` = A/B/C, `tema-a-cores.html` = paletas e Favoritos) e `.superpowers/brainstorm/1983-1798284553/content/tema-b.html` (tema B com wallpapers Epic Noir). Servidor: `start-server.sh --project-dir <cartridge>` da skill brainstorming; as imagens dos jogos ficam na mesma pasta.
- **Ideias guardadas:** modo em pé; núcleos TIC-80/PICO-8 (plano inicial); selo de desempenho por ROM; RomM.

