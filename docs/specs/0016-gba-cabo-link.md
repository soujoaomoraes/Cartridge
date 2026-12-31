# Spec 0016: cabo link do GBA pela rede (v1.3.0)

**Status:** em implementação (OK do João em 2026-12-31); passos 1 e 2 feitos. **Criada:** 2026-12-31. **Atualizada:** 2026-12-31.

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
- [ ] 3. Menu ☰ › **Cabo link** nos jogos de GBA (cria/entra na partida já no modo Splitscreen, com o número de jogadores da partida).
- [ ] 4. Teste entre o M15 e o Moto G35: Mario Bros. Classic e Mario Kart Super Circuit, medindo quadros/s e esperas.
- [ ] 5. Documentação (`docs/arquitetura/cabo-link.md`, README, página) e v1.3.0 (Release com APK pede OK do João).

## Histórico
- 2026-12-30: pesquisa (gpSP × mGBA); o João prefere manter o mGBA.
- 2026-12-31: RetroArch: cabo do Splitscreen funciona num celular só; o netplay do RetroArch não serve com esse núcleo (estado só existe depois da tela de jogadores). Rascunho desta spec.
- 2026-12-31: spec aprovada pelo João; passo 1 feito (PR `cartridge/cabo-link-nucleo`). Descobertas: o motor (LibretroDroid) não lê opções "v2", e o núcleo cai no formato antigo, que respeita as opções passadas pelo app; `SET_SYSTEM_AV_INFO` é aceito durante o carregamento. O save do jogo (`.srm`) é o do GBA 1, o mesmo arquivo do mGBA normal; os outros GBAs começam sem save (Pokémon com dois saves fica para depois, como "jogos diferentes em cada GBA").
- 2026-12-31: revisão independente achou o tamanho do save (128 KB fixo, estragaria o `.srm` do mGBA normal em jogos de save menor) e o tamanho do estado sem folga para o save; consertados no patch, com a RAM do GBA 1 exposta para a conferência e a vista certa desde o carregamento (`docs/arquitetura/nucleos.md`).
- 2026-12-31: teste no M15 depois dos consertos: abre direto com 2 GBAs, `.srm` com o tamanho real (512 bytes no Super Mario Advance) e aceito pelo mGBA normal; 45 a 72% de um núcleo do processador.
- 2026-12-31: passo 2. Leitura do núcleo atrás do que poderia dessincronizar: o relógio (RTC) usava a hora de cada celular (agora todos os GBAs partem do mesmo instante, `RTC_FAKE_EPOCH`, e o relógio fica dentro do estado) e o contador `stallRun` não era zerado ao carregar um estado (agora é). Release `nucleos-2026-12-31b`. Teste de 5 minutos entre o M15 (dono, GBA 1) e o Moto G35 (convidado, GBA 2) no Super Mario Advance: entrou no quadro 7191 (estado de 1 MB enviado), rede de 5 ms, margem de 2 quadros, 1150 toques aleatórios e ~19 mil quadros sem dessincronia; cada celular mostrou o seu GBA (Luigi no M15, Mario no Moto). Os toques escolheram "Um Jogador" em cada GBA: o cabo em si é testado no passo 4 (Mario Kart). Revisão independente: relógio e `stallRun` conferidos no código do mGBA (o relógio anda pelos quadros emulados e vai no estado, então o convidado recebe o do dono); o script agora só aprova se o convidado entrou e ninguém caiu (`conferir`). Limites conhecidos, anotados em `docs/arquitetura/nucleos.md`: a conferência só vê o GBA 1; fuso horário diferente entre os celulares dessincroniza jogos com relógio; o relógio do jogo fica parado enquanto não se joga; estados automáticos feitos com o núcleo `nucleos-2026-12-31` voltam ao relógio real (só nos aparelhos de teste); `cosf`/`sinf` do BIOS emulado podem diferir entre aparelhos (risco antigo, nunca visto).
