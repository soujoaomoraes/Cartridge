# Spec 0016: cabo link do GBA pela rede (v1.3.0)

**Status:** em implementação (OK do João em 2026-12-31); passos 1 a 3 feitos. **Criada:** 2026-12-31. **Atualizada:** 2026-12-31.

## O que é
Dois a quatro celulares na mesma rede jogando GBA "ligados por cabo": Mario Kart Super Circuit, Mario Bros. Classic do Super Mario Advance, Four Swords, batalhas e trocas de Pokémon. O João quer manter o mGBA. A pesquisa (`docs/referencias/gba-cabo-link.md`) e o teste no RetroArch de 2026-12-31 mostraram o caminho: o núcleo **mGBA Splitscreen** roda 2 a 4 GBAs ligados dentro de um núcleo só (testado: Mario Bros. Classic a 60 quadros/s no M15), e o nosso "jogar com amigos" (`docs/arquitetura/jogar-com-amigos.md`) já faz o lockstep dos botões pela rede. Juntando os dois, **cada celular roda todos os GBAs** e pela rede passam só os botões.

## Casos de uso
- Como jogador, quero abrir um jogo de GBA, tocar em ☰ › **Cabo link** e criar uma partida, para um amigo na mesma rede entrar e jogarmos ligados.
- Como amigo, quero ver a partida aparecer na lista e entrar com um toque, vendo a tela do **meu** GBA.
- Como jogador sozinho, quero testar o cabo num celular só com um controle (ou trocando de jogador) para ver se o jogo aceita.

## Fora do escopo
- Jogos diferentes em cada GBA (Pokémon Ruby de um lado e Sapphire do outro): na v1.3.0 todos rodam o mesmo arquivo. Fica para depois, se o núcleo permitir.
- Bluetooth, internet fora da rede local, adaptador sem fio (RFU), e-Reader.
- Trocar o mGBA normal: ele continua sendo o núcleo de GBA de sempre; o Splitscreen só entra no modo cabo.
- Save states durante a partida (o lockstep usa estados internamente, mas o jogador não salva/carrega).

## Como vai funcionar
- **Núcleo:** `mgba-splitscreen` (MPL-2.0, compatível com GPLv3) compilado no `nucleos.yml` (CMake + NDK, `-DLIBMGBA_ONLY=ON -DBUILD_LIBRETRO_SPLITSCREEN=ON`, commit fixo `a8cb708e0`), arm64-v8a e x86_64, numa Release `nucleos-*` e dentro do APK. Novo `CoreID` só para o modo cabo; o GBA continua abrindo no mGBA de sempre.
- **Patch no núcleo** (`cartridge-cores/patches/mgba-splitscreen-sem-menu.patch`, aplicado pelo `nucleos.yml`): (1) número de jogadores pela opção `splitscreen_players`, sem a tela "HOW MANY PLAYERS?"; (2) GBAs montados já no `retro_load_game`, para o estado salvo ter tamanho desde o começo (o netplay precisa dele no `WELCOME`); tamanho do estado guardado por partida. (3) A "tela mostrada" **não precisou de patch**: o núcleo já tem a vista `focus` (só a tela de um GBA, em 480x320) e a opção `splitscreen_focus_player`, lidas a cada quadro e fora do estado do jogo; o app passa também `splitscreen_audio=player N` e `splitscreen_overlays=off` (`CaboLink.coreConfig`).
- **Rede:** o netplay que já existe (lockstep, margem automática, busca `_cartridge._tcp`, até 4). A porta do jogador N vira os botões do GBA N. O dono manda o estado inicial com os 2 a 4 GBAs; cada celular escolhe a própria tela.
- **Saves:** como no "jogar com amigos": o convidado joga o save do dono e nada é salvo no celular dele durante a partida. O save de cada GBA fica com o dono (todos os GBAs usam o mesmo arquivo de jogo).
- **Riscos:** (a) determinismo do núcleo no lockstep não provado: é o primeiro teste (conferência de RAM a cada 120 quadros já existe); (b) CPU com 4 GBAs num celular fraco (2 GBAs usaram ~44% de um núcleo do M15); (c) código do Splitscreen novo e pouco testado: commit fixo e testes no emulador antes; (d) custo zero: tudo no CI grátis e na rede local, sem servidor.

## Passos
- [x] 1. Núcleo no `nucleos.yml` com o patch; Release `nucleos-2026-12-31`; `CoreID.MGBA_SPLITSCREEN` (fora da escolha de núcleos do GBA), `CaboLink` e `CaboLinkTest`. Teste no emulador (2026-12-31, Kirby & the Amazing Mirror): abre direto com 2 GBAs ligados ("link attached: 2 players"), mostra só o GBA escolhido; o estado salvo guarda os dois (GBA 1 voltou no menu de arquivos e o GBA 2 no título). Atalho de teste na versão de desenvolvimento: `adb shell setprop debug.cartridge.cabo 2` (ou `2:2` para ver o GBA 2); limpe depois.
- [x] 2. Teste de determinismo no lockstep, conferência de RAM sem dessincronia por 5 minutos. Feito em 2026-12-31 em dois celulares, M15 (dono) e Moto G35 (convidado), com `scripts/teste-cabo-sincronia.sh`: 1150 toques aleatórios nos dois, do quadro 7191 ao 26434, nenhuma dessincronia. **Limites do teste:** a conferência resume só a RAM do GBA 1; cada GBA estava em "Um Jogador" (o cabo não trocou dados) e o jogo não tem relógio. Ficam para os passos 3 e 4: conferência com a RAM de todos os GBAs, teste com o cabo em uso (Mario Kart, Mario Bros. Classic) e com um jogo de relógio (Pokémon Ruby/Sapphire/Emerald).
- [x] 3. Menu ☰ › **Cabo link** nos jogos de GBA (cria/entra na partida já no modo Splitscreen, com o número de jogadores da partida). Feito em 2026-12-31 (núcleo `nucleos-2026-12-31c`, conferência com a RAM de todos os GBAs) e testado no M15 × Moto G35 sem atalho de teste (ver Histórico).
- [ ] 4. Teste entre o M15 e o Moto G35: Mario Bros. Classic e Mario Kart Super Circuit, medindo quadros/s e esperas.
- [ ] 5. Documentação (`docs/arquitetura/cabo-link.md`, README, página) e v1.3.0 (Release com APK pede OK do João).

## Plano do passo 3

### Como fica para o jogador
1. No jogo de GBA, ☰ › **Cabo link** (ao lado de "Jogar com amigos", só nos jogos de GBA).
2. A tela mostra:
   - **Criar partida com 2 GBAs / 3 GBAs / 4 GBAs**.
   - **Partidas de cabo achadas na rede** ("Entrar na partida de Galaxy M15 · 2 GBAs").
   - Campo de endereço, como no "Jogar com amigos" (com o nº de GBAs escolhido).
   - Aviso: "O jogo recomeça do último save do próprio jogo" (o estado do mGBA normal não passa para o modo cabo).
3. Ao escolher, o jogo fecha e reabre sozinho no modo cabo: o dono mostra o GBA 1 e o convidado, o GBA que o dono der a ele.

### Como funciona por dentro
- **Nº de GBAs no nome da partida:** `gameId` = `cabo<N>:gba/<título>` (o número vai no começo para nunca ser cortado no anúncio da rede, que corta o fim). A tela do cabo procura os três (`cabo2:`, `cabo3:`, `cabo4:`), e o convidado sabe N antes de abrir o núcleo. O motor recusa quem chega com outro `gameId` (`DIFFERENT_GAME`), então a partida normal e a do cabo nunca se misturam. O motor aceita até 4 celulares em qualquer partida: quem entra como jogador acima de N sai sozinho com o aviso "partida cheia" (`CaboLink.fits`).
- **Reabrir no modo cabo:** novo resultado do menu `RESULT_CABO_LINK` (papel, N, endereço, porta). O `BaseGameActivity` fecha o jogo (salva como sempre) e pede ao `GameLauncher` para reabrir com `CaboLink.coreConfig(N, 1)` e uma ação pendente (criar ou entrar), levada nos extras do intent.
- **Ação pendente:** o `BaseGameScreenViewModel`, depois que o jogo carregou, chama `CartridgeNetplay.host`/`join` com o `gameId` do cabo (mesmo ponto do atalho de teste atual).
- **Tela do convidado:** ao entrar (`Event.Joined(player)`), o app troca `splitscreen_focus_player` e `splitscreen_audio` para o GBA dele com `LibretroDroidSession.updateVariables` (o núcleo lê essas opções a cada quadro e elas não fazem parte do estado do jogo).
- **Saves:** iguais ao "jogar com amigos": o convidado não grava nada; o dono grava o `.srm` do GBA 1 (o mesmo do mGBA normal) e o estado automático fica na pasta `mgba_splitscreen`.
- **Sair:** "Sair da partida" fecha o jogo e reabre no mGBA normal? Proposta: não; sair da partida deixa o jogo no modo cabo até fechar (mais simples e sem surpresa).

### Conferência de todos os GBAs (achado da revisão do passo 2)
- No patch, `RETRO_MEMORY_SYSTEM_RAM` passa a devolver as RAMs de trabalho de todos os GBAs, uma depois da outra (256 KB por GBA), copiadas só quando o motor pede (a cada conferência, de 120 em 120 quadros). Assim a conferência do motor vê uma dessincronia em qualquer GBA. Nova Release `nucleos-*`.

### Testes antes do código
- `CaboLinkTest`: `gameId` do cabo com N; leitura de N a partir do `gameId` achado na rede (2 a 4, e recusa de valores fora disso); ação pendente ida e volta pelo `Bundle`.
- Teste do menu: "Cabo link" aparece só no GBA.
- Teste manual: M15 cria com 2 GBAs, Moto acha na lista e entra; cada um vê o seu GBA; Mario Bros. Classic no "Multi Jogadores" (passo 4 com Mario Kart).

### Arquivos
- `CaboLink.kt` (gameId, N, ação pendente), `CartridgeNetplay.kt` (aceitar `gameId` de fora), `NetplayDiscovery.kt` (busca por vários `gameId`), nova `GameMenuCaboLinkScreen.kt`, `GameMenuHomeScreen.kt`/`GameMenuNavigationRoutes.kt`/`GameMenuActivity.kt` (rota nova), `GameMenuContract.kt` (`RESULT_CABO_LINK`), `BaseGameActivity.kt` e `BaseGameScreenViewModel.kt` (reabrir e ação pendente), `GameLauncher.kt` (coreConfig de fora), textos em `strings.xml` (en e pt-BR). Mudanças nos arquivos do Lemuroid com comentário `Cartridge`.

## Histórico
- 2026-12-30: pesquisa (gpSP × mGBA); o João prefere manter o mGBA.
- 2026-12-31: RetroArch: cabo do Splitscreen funciona num celular só; o netplay do RetroArch não serve com esse núcleo (estado só existe depois da tela de jogadores). Rascunho desta spec.
- 2026-12-31: spec aprovada pelo João; passo 1 feito (PR `cartridge/cabo-link-nucleo`). Descobertas: o motor (LibretroDroid) não lê opções "v2", e o núcleo cai no formato antigo, que respeita as opções passadas pelo app; `SET_SYSTEM_AV_INFO` é aceito durante o carregamento. O save do jogo (`.srm`) é o do GBA 1, o mesmo arquivo do mGBA normal; os outros GBAs começam sem save (Pokémon com dois saves fica para depois, como "jogos diferentes em cada GBA").
- 2026-12-31: revisão independente achou o tamanho do save (128 KB fixo, estragaria o `.srm` do mGBA normal em jogos de save menor) e o tamanho do estado sem folga para o save; consertados no patch, com a RAM do GBA 1 exposta para a conferência e a vista certa desde o carregamento (`docs/arquitetura/nucleos.md`).
- 2026-12-31: teste no M15 depois dos consertos: abre direto com 2 GBAs, `.srm` com o tamanho real (512 bytes no Super Mario Advance) e aceito pelo mGBA normal; 45 a 72% de um núcleo do processador.
- 2026-12-31: passo 2. Leitura do núcleo atrás do que poderia dessincronizar: o relógio (RTC) usava a hora de cada celular (agora todos os GBAs partem do mesmo instante, `RTC_FAKE_EPOCH`, e o relógio fica dentro do estado) e o contador `stallRun` não era zerado ao carregar um estado (agora é). Release `nucleos-2026-12-31b`. Teste de 5 minutos entre o M15 (dono, GBA 1) e o Moto G35 (convidado, GBA 2) no Super Mario Advance: entrou no quadro 7191 (estado de 1 MB enviado), rede de 5 ms, margem de 2 quadros, 1150 toques aleatórios e ~19 mil quadros sem dessincronia; cada celular mostrou o seu GBA (Luigi no M15, Mario no Moto). Os toques escolheram "Um Jogador" em cada GBA: o cabo em si é testado no passo 4 (Mario Kart). Revisão independente: relógio e `stallRun` conferidos no código do mGBA (o relógio anda pelos quadros emulados e vai no estado, então o convidado recebe o do dono); o script agora só aprova se o convidado entrou e ninguém caiu (`conferir`). Limites conhecidos, anotados em `docs/arquitetura/nucleos.md`: a conferência só vê o GBA 1; fuso horário diferente entre os celulares dessincroniza jogos com relógio; o relógio do jogo fica parado enquanto não se joga; estados automáticos feitos com o núcleo `nucleos-2026-12-31` voltam ao relógio real (só nos aparelhos de teste); `cosf`/`sinf` do BIOS emulado podem diferir entre aparelhos (risco antigo, nunca visto).
- 2026-12-31: passo 3. ☰ › Cabo link (só GBA): criar com 2, 3 ou 4 GBAs, entrar numa partida achada na rede (o nome `caboN:gba/<título>` traz o nº de GBAs) ou pelo endereço; o jogo fecha (salvando) e reabre no modo cabo pelo `GameLaunchTaskHandler` (o `GameLauncher` se registra nele e espera o processo antigo soltar a trava); o convidado troca para o próprio GBA quando entra (`splitscreen_focus_player`/`splitscreen_audio` com o jogo rodando, guardado para o menu não voltar ao GBA 1). Núcleo `nucleos-2026-12-31c`: `RETRO_MEMORY_SYSTEM_RAM` com as RAMs de todos os GBAs. Teste M15 (dono) × Moto G35 (convidado) no Super Mario Advance, só pelo menu: o M15 reabriu com 2 GBAs e anunciou a partida; o Moto a achou na lista ("Galaxy M15 5G · 2 GBAs"), reabriu, entrou como jogador 2 e passou sozinho para a tela do GBA 2; em "Multi Jogadores" o GBA 1 viu o GBA 2 pelo cabo (P1 e P2) e abriu o menu do Mario Bros. (Classic/Battle); nenhuma dessincronia. Notas: o ☰ por `adb` precisa de toque e soltura separados (`input motionevent DOWN/UP`); a tecla Voltar fecha o jogo.
- 2026-12-31: revisão independente do passo 3 (nada crítico). Consertos: quem entra além do número de GBAs sai sozinho com aviso; a tela da partida aberta mostra o N certo; reabertura pelo atalho da tela inicial (a tela de atalho fica aberta até o jogo reabrir, para receber o resultado); a espera pela trava sai da tela principal; o envio do save ao Drive não é agendado e cancelado à toa na reabertura; endereço digitado precisa ser IPv4 completo; escolha do cabo descartada se o jogo não puder fechar; opções do núcleo sem chave repetida. Teste de novo no M15 (dono) com o APK novo: reabriu com 2 GBAs e anunciou a partida; o Moto estava bloqueado, então o lado do convidado não foi repetido (o código dele só ganhou a conferência de partida cheia).
- 2026-12-31: passo 4 começado (M15 dono × Moto G35 convidado, Super Mario Advance, só pelo menu; o Moto não tem o Mario Kart Super Circuit). Problema achado: no "Multi Jogadores" o GBA 1 mostra P1 e P2 (P2 apagado, não pronto) e entra sozinho no Mario Bros.; o GBA 2 fica parado em "Multi Jogadores", sem P1/P2, em qualquer ordem de escolha. No teste do RetroArch (núcleo original, mesmo celular) os dois mostravam P1 e P2 e entravam juntos. Pistas: o botão A do GBA 2 (vindo do convidado) não teve efeito nenhuma vez, enquanto Start e as setas funcionaram; sem dessincronia; logs do núcleo sem travamento (cabo ligado, ids 0 e 1). Descartados: assistente do Four Swords (sai desligado no carregamento) e a montagem sem a tela de jogadores (usa o mesmo `_doLoad`). Próximo: medir, com registro dos botões por porta, se o A do convidado chega ao GBA 2.
