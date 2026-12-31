# Cabo link do GBA pela rede (pesquisa para a v1.3.0)

Pesquisa de 2026-12-30, feita só lendo código e documentação (nada testado ainda). Objetivo: dois a quatro celulares na mesma rede Wi-Fi jogando GBA "ligados por cabo" (trocas e batalhas de Pokémon, Mario Kart Super Circuit, Four Swords etc.). É diferente do "jogar com amigos" (`docs/arquitetura/jogar-com-amigos.md`), que junta vários controles num console só.

## Quais núcleos servem
- **gpSP** (`libretro/gpsp`, GPLv2 "ou posterior", compatível com a GPLv3; compila para Android arm64 com recompilador). É o único com cabo link no libretro. A opção `gpsp_serial` tem dois caminhos:
  - **Pacotes de rede (netpacket**, `RETRO_ENVIRONMENT_SET_NETPACKET_INTERFACE`, env 78). Não emula o cabo: imita o protocolo de jogos específicos (`serial_proto.c`): `mul_poke` (Pokémon da 3ª geração, ao menos Ruby/Sapphire), `mul_aw1`/`mul_aw2` (Advance Wars, "com pequenos problemas") e `rfu` (adaptador sem fio). Até 4 pontas e tolera a latência da rede.
  - **Cabo de verdade** (modo `cable`, commit `b14830e37` de 2026-12-25) pela nova `RETRO_ENVIRONMENT_GET_LINK_INTERFACE` (env 109, **experimental**). Emulação exata e igual em todo aparelho: multiplayer de 2 a 4, normal de 8 e 32 bits e GPIO. Em tese serve para qualquer jogo.
- **mGBA libretro** (o núcleo de GBA que o Cartridge usa hoje): sem link no libretro. Há um fork sem garantia (`RetroXR/mgba`, `sio_netlink.c`, env 109).
- **VBA-M libretro**: sem link no libretro. O link pela rede existe só no VBA-M usado sozinho, fora do libretro.
- Correções: a nota da spec 0015 de que "o gpSP imita o adaptador sem fio, não o cabo" está desatualizada. A frase "VBA-M tem cabo link pela rede", em `docs/arquitetura/release.md`, não vale para o Cartridge.

## Como as interfaces funcionam
- **Netpacket:** o núcleo entrega `retro_netpacket_callback {start, receive, stop, poll, connected, disconnected, protocol_version}`. O frontend chama `start(client_id, send_fn, poll_receive_fn)`; o 0 é o dono, que repassa os pacotes entre os convidados. `send_fn(flags, buf, len, to)` tem as opções "confiável" e "para todos". Cada celular roda o próprio jogo, sem lockstep. No Cartridge seria um modo novo em `cartridge-libretrodroid/src/netplay.cpp`, aproveitando o TCP em estrela, a busca na rede (NSD) e a tela de partida: umas 300 a 500 linhas mais o JNI.
- **Env 109 (link bus):** o RetroArch levou isso pela rede em 2026-12-25 (`network/netplay/netplay_link.c`). O transporte está em `libretro-common/link/link_net.c` (**MIT**, cerca de 1.100 linhas, independente do frontend): a gente fornece `link_send/poll/wait/usec` e chama `link_net_edge` antes de cada `retro_run`.
- **Risco principal (dedução):** o `link_sio.c` sincroniza os consoles a cada 4096 ciclos parados (cerca de 0,24 ms de jogo), sem margem extra para o `gba-sio`. O README do netplay do RetroArch admite que uma rede lenta faz os consoles esperarem. Com 2 a 5 ms de ping no Wi-Fi, o jogo pode ficar bem abaixo de 60 quadros/s.

## Alternativas
- a) Cada celular roda todos os GBAs, ligados localmente (`link_bus.c`, MIT), com os botões trocados pelo lockstep que já existe: exato e com o atraso do "jogar com amigos". Mas o LibretroDroid só carrega um núcleo, e o gpSP usa variáveis globais, então seria preciso carregar cópias do `.so`; gasta N vezes mais processador. Trabalho grande.
- b) O dono roda todos e manda o vídeo: atraso e uso de rede maiores, e também exige vários núcleos ao mesmo tempo.
- c) Só netpacket: rápido e barato, mas serve só para Pokémon R/S, Advance Wars e o adaptador sem fio (não pega Mario Kart).

## Recomendação
**gpSP + env 109 com `link_net.c`**, com o netpacket como reserva para Pokémon.
0. **Teste antes de codar** (meio dia): RetroArch nightly de Android + gpSP nightly no M15 e no Moto G35, netplay com "Link Cable", Mario Kart SC e Pokémon, medindo os quadros/s. Diz se o cabo de verdade aguenta o Wi-Fi. (Falta conferir se os nightlies já têm os commits de 25/12.)
1. gpSP compilado no CI e no APK como 2º núcleo de GBA, usado só no modo cabo (não há `CoreID` para ele hoje): 1 dia.
2. `link_net.{c,h}` e o `libretro.h` novo no `cartridge-libretrodroid`, env 109 sobre o TCP do `netplay.cpp`: 3 a 5 dias.
3. Se o passo 0 mostrar lentidão: modo netpacket (Pokémon e adaptador sem fio): 2 a 3 dias.
4. Tela "Cabo link", saves de cada um (cada celular joga o próprio jogo), testes no CI com 2 a 4 consoles simulados: 2 a 3 dias.
5. Teste entre os dois celulares, documentação e v1.3.0: 1 a 2 dias.

**Riscos:** o env 109 tem dias de vida e é experimental (fixar o commit do gpSP); a velocidade no Wi-Fi não está provada; sem save states com o cabo ligado; o gpSP é menos fiel que o mGBA em alguns jogos.

Fontes: `libretro/gpsp` (`libretro/libretro.c`, `libretro_core_options.h`, `serial.c`, `serial_proto.c`, commits `b14830e37`, `5db42ed4c`, `5d433fb2a`), `libretro/RetroArch` (`libretro-common/include/libretro.h`, `libretro-common/link/link_net.c`, `network/netplay/netplay_link.c`, `network/netplay/README`).

## Segunda pesquisa (2026-12-31): mantendo o mGBA
O João não quer trocar o mGBA. O que se achou:
- **My Boy!** (código fechado): tem cabo link no mesmo aparelho, pelo Bluetooth e pelo Wi-Fi, só 2 jogadores, mesma versão nos dois. Não há nada público sobre *como* faz (nem descompilação nem entrevista); nenhum relato confiável de Mario Kart SC pela rede. John GBA e Pizza Boy não têm link.
- **Nosso mGBA** vem pronto do buildbot do libretro (`lemuroid-cores/lemuroid_core_mgba`), e o `libretro.c` oficial não liga nenhum driver de SIO e usa uma variável global para o núcleo (não dá para carregar duas cópias no mesmo processo).
- **mGBA oficial:** tem o `GBASIOLockstep` (multiplayer, normal de 8 e 32 bits), mas só entre instâncias no mesmo computador. Link pela rede: issue #2379 aberta.
- **Passar o cabo do mGBA pela rede** (fork RetroXR, env 109, ou um driver nosso exato) fica **descartado**: o lockstep por ciclos com 2,5 ms de ida no Wi-Fi deixaria as trocas quase paradas. Um driver "folgado" (usa o último valor do outro) é rápido mas imprevisível.
- **Preferido: "cada celular roda todos os GBAs"** com o [mGBA Splitscreen](https://github.com/Spuds0588/mgba-splitscreen) (MPL-2.0, compatível): 2 a 4 `mCore` num núcleo libretro só, ligados pelo lockstep do próprio mGBA, em rodízio numa linha só; cada um escolhe que tela vê. Pela rede passam só os botões, com o nosso netplay (lockstep de entradas, margem de 2 quadros). Cabo exato, em tese todos os jogos que o mGBA liga no PC. Riscos: CPU com 4 jogadores, código novo e feito com muita IA, determinismo no netplay não provado, ROMs diferentes por jogador (Ruby × Sapphire) a conferir. Esforço: 6 a 8 dias. Plano B: núcleo multi-instância nosso sobre o mGBA oficial (8 a 12 dias).
- Compilação para Android: CMake com o NDK, `-DLIBMGBA_ONLY=ON -DBUILD_LIBRETRO_SPLITSCREEN=ON`, commit fixo (`a8cb708e0`). Não existe no buildbot do libretro para Android.

## Teste no RetroArch (2026-12-31)
RetroArch nightly 1.22.2 no M15 e no Moto G35; núcleo `mgba_splitscreen_libretro_android.so` (1,6 MB) compilado no Actions por um workflow temporário (`cmake` com o NDK do runner, `-DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-24`, flags acima, alvo `mgba_splitscreen_libretro`, `llvm-strip`); o branch foi apagado depois do teste.
- **Teste 1, cabo no mesmo celular: passou.** Super Mario Advance com 2 GBAs no M15, ~60 quadros/s em cada, ~44% de um núcleo da CPU. Com o toque mapeado ora para a porta 1, ora para a 2 (Controles → Porta mapeada), os dois escolheram "Multi Jogadores", cada tela mostrou "P1" e "P2" e os dois entraram juntos no **Mario Bros. Classic** (Mario e Luigi nas duas telas). O cabo do mGBA funciona dentro do núcleo.
- **Teste 2, netplay do RetroArch entre os celulares: não dá com este núcleo.** "Falha em inicializar a Netplay" no dono e no convidado. Causa (no código, `libretro-splitscreen/libretro.c`): o núcleo só monta os GBAs no primeiro `retro_run`, depois da tela "HOW MANY PLAYERS?", que sempre aparece; até lá `retro_serialize_size()` devolve 0, e o netplay do RetroArch precisa do save state ao começar. Não é problema de rede (ping M15 × Moto de 33 a 55 ms pelo `ping`).
- **Consequência para a v1.3.0:** no Cartridge o netplay é nosso, então ele começa depois de os GBAs estarem montados (ou o núcleo ganha um patch: número de jogadores vindo da opção `splitscreen_players`, sem a tela, e tamanho do save state fixo desde o carregamento). O determinismo do núcleo no netplay continua sem prova e vira o primeiro teste da implementação.
