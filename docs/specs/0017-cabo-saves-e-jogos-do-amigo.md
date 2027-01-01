# Spec 0017: cabo link com o save de cada um e jogos diferentes

**Status:** passos 1 a 5 feitos; passo 6: documentação feita, falta a Release v1.4.0 (pede OK do João). **Criada:** 2026-12-31. **Atualizada:** 2027-01-01.

## O que é
No cabo link de hoje (spec 0016), cada celular roda todos os GBAs com **uma ROM só**, e os GBAs dos convidados começam **sem save**. Serve para Mario Kart e Mario Bros., mas não para Pokémon: cada jogador precisa entrar com o próprio save, o Pokémon recebido precisa voltar para o celular dele, e dois amigos podem ter jogos diferentes (Fire Red × Leaf Green). O João quer **uma solução só para todos os jogos**: continua o jeito atual (cada celular roda todos os GBAs, pela rede passam só os botões), que já funciona sem atraso, com duas peças a mais: **o estado de cada um** (cada um continua exatamente de onde estava, como no VBA) e o jogo de cada um. Pesquisa em `docs/referencias/pokemon-cabo.md`.

## Casos de uso
- Como jogador de Pokémon Fire Red, quero tocar em ☰ › Cabo link › entrar e **continuar exatamente de onde eu estava**, já com o cabo ligado, trocar um Pokémon no Centro Pokémon e, ao sair, seguir jogando sozinho do mesmo ponto com o Pokémon novo.
- Como dono de Leaf Green, quero ligar o cabo com um amigo que tem Fire Red sem ninguém precisar mandar o jogo pela rede: o app acha sozinho, no meu celular, o jogo do meu amigo.
- Como jogador sem o jogo do amigo, quero um aviso claro dizendo qual jogo falta ("Seu amigo está jogando POKEMON FIRE (BPRE) e você não tem esse mesmo arquivo").
- Como jogador de Mario Kart, quero entrar com o meu save (recordes, personagens liberados), do mesmo jeito.

## Fora do escopo
- **Mandar a ROM pela rede** (nem temporária): seria distribuir o jogo. Cada celular precisa ter todas as ROMs da partida.
- **Cabo pela rede com cada celular rodando só o seu GBA:** descartado pelo João (uma solução só para todos os jogos; esse jeito trava jogos de ação).
- Escolher a ROM do amigo à mão: o app acha pela impressão digital; só o arquivo idêntico funciona, então a escolha manual não ajuda.
- Outros consoles; adaptador sem fio; jogos de GBA com cabo para GameCube.

## Como vai funcionar

### Identidade do jogo
- Cada ROM tem uma **impressão digital** (CRC32 dos bytes do arquivo, rápida e já usada pelo Lemuroid para reconhecer jogos; a confirmar se o banco do Lemuroid já guarda esse valor) e um **nome de dentro do cartucho** (título de 12 letras em 0xA0 e código de 4 letras em 0xAC do cabeçalho do GBA, ex.: `POKEMON FIRE` / `BPRE`). Vale para hack, tradução e arquivo renomeado.
- **Procura da ROM:** o app calcula a impressão digital dos jogos de GBA da biblioteca (só quando precisa, com cache) e acha o arquivo igual. Poucos segundos mesmo com muitos jogos.

### Como fica para o jogador
1. Cada um está no próprio jogo, em qualquer ponto. ☰ › **Cabo link**: um cria a partida, o outro entra.
2. Tela "Conectando…" de 1 a 3 segundos (o jogo reabre no modo cabo e os estados passam pela rede).
3. Os dois continuam **de onde estavam**, com o cabo ligado; a troca ou batalha é pelo menu do próprio jogo, como num GBA.
4. Ao sair, cada um continua sozinho do ponto onde parou. O aviso de hoje "o jogo recomeça do último save" deixa de existir.

### Estado de cada um (em vez do último save)
- Ao reabrir no modo cabo, o app já grava o **estado automático** do jogo normal (mGBA). Esse estado entra no GBA de cada um: o do dono no GBA 1; o do convidado vai no pedido de entrada (0,5 a 1 MB; o dono já manda ~1 MB hoje) e entra no GBA dele.
- **Reserva:** sem estado automático, ou se o estado do mGBA normal não entrar num GBA do Splitscreen (outra versão do núcleo; a conferir no passo 1), usa o save do jogo (`.srm`), começando da tela inicial do jogo.
- **Nada volta pela rede na saída:** cada celular roda todos os GBAs, iguais. O GBA do convidado no celular dele já tem o resultado (o Pokémon trocado); a cópia que cada celular tinha do GBA do outro é descartada.

### Entrada na partida (o que passa pela rede)
1. O convidado acha a partida na lista (como hoje) e, antes de reabrir no modo cabo, pergunta ao dono **quais jogos a partida usa** (impressão digital e nome de cada GBA ocupado).
2. O convidado procura esses jogos na biblioteca. Faltou algum: aviso com o nome e o código do cartucho, e não entra.
3. O convidado reabre no modo cabo já com a ROM de cada GBA (GBA do dono = a ROM do dono; o próprio GBA = a ROM dele) e manda, no pedido de entrada, **a identidade do jogo dele e o estado dele** (ou o `.srm`, na reserva).
4. O dono procura o jogo do convidado na própria biblioteca. Faltou: recusa com o aviso "Seu amigo está jogando ... e você não tem esse mesmo arquivo". Tem: **troca a ROM do GBA do convidado**, carrega o estado dele nesse GBA (ou escreve o save e reinicia só esse GBA; ninguém jogou com ele ainda), e aí tira o estado da partida e manda como hoje.
5. Dali em diante é o lockstep de hoje; a conferência de dessincronia continua valendo (todos rodam as mesmas ROMs, garantido pelas impressões digitais).
- O nome da partida na rede continua `caboN:gba/<título do dono>`, mas o motor deixa de recusar convidado com outro jogo: quem decide é a conferência das impressões digitais. Partida normal ("jogar com amigos") e cabo continuam separados.

### Saída da partida
- Cada celular grava **só o próprio GBA** no jogo normal dele: o save (`.srm`, id `0x100 + n` no núcleo; GBA 1 como hoje) e o **estado automático** do mGBA normal tirado desse GBA, para o jogo sozinho continuar do mesmo ponto. Nada passa pela rede.
- **Cópia de segurança** do `.srm` e do estado automático de cada um antes de começar (`.srm.antes-do-cabo`), porque sair no meio de uma troca pode estragar o save, como num GBA de verdade.

### Núcleo (patch do mGBA Splitscreen)
- Carregar uma ROM por GBA (o `_spLoadOne` já recebe a ROM de cada GBA): opção do núcleo com o caminho do arquivo (`splitscreen_rom2` a `splitscreen_rom4`), já que o nosso motor não usa subsistemas.
- Carregar e tirar o estado de **um** GBA só (o formato de estado do mGBA, para trocar com o mGBA normal).
- Trocar a ROM e o save de **um** GBA e reiniciá-lo com o jogo rodando (pedido do app pelo motor, antes de tirar o estado para o convidado).
- Tamanho certo do save dos GBAs 2 a 4 (o mesmo cuidado do `_spSaveSize` do GBA 1) e o tipo de save (Flash 128 KB nos Pokémon da 3ª geração) detectado de novo ao trocar.
- Nova Release `nucleos-*`.

### Beta
- Sai como **beta**, junto com "Cabo link (beta)" e "Jogar com amigos (beta)": testado só no M15 e no Moto G35. Melhora conforme os relatos de quem usar.

### Riscos
- **Relógio do cartucho:** hoje todos os GBAs partem do mesmo instante fixo (`RTC_FAKE_EPOCH`), para não dessincronizar. Ruby/Sapphire/Emerald guardam a hora no save; com outro relógio, eventos por hora podem ficar estranhos. Fire Red/Leaf Green não têm relógio. Medir no teste; se atrapalhar, o dono manda a hora dele na entrada.
- **Save estragado** se alguém sair no meio da troca: cópia de segurança e aviso no menu.
- Custo zero: tudo na rede local e no CI grátis. Nenhum dado sai da rede local.

## Passos
- [x] 1. **Núcleo, estado e save por GBA:** carregar num GBA do Splitscreen um estado do mGBA normal e tirar de volta um estado de um GBA que o mGBA normal aceite; reserva com o save (escrever, reiniciar, ler de volta com o tamanho certo). Teste na ferramenta `scripts/cabo-teste` e no emulador. Release `nucleos-*`.
- [x] 2. **Motor e app, estado de cada um (mesmo jogo):** tela "Conectando…"; pedido de entrada leva o estado (ou o save); gancho no dono antes de tirar o estado da partida; saída grava estado e save do próprio GBA com cópia de segurança. Testes de unidade antes do código; teste M15 × Moto com dois saves de Emerald.
- [x] 3. **Núcleo, ROM por GBA:** opção `splitscreen_romN` e troca de ROM de um GBA com o jogo rodando. Teste na ferramenta com Fire Red × Leaf Green.
- [x] 4. **App, jogos diferentes:** impressão digital e nome do cartucho, procura na biblioteca, pergunta "quais jogos?" antes de reabrir, avisos. Testes de unidade antes do código.
- [ ] 5. **Teste real:** troca de Pokémon Fire Red × Leaf Green entre o M15 e o Moto, cada um entrando de onde estava (precisa de dois saves que já chegaram ao Centro Pokémon) e saindo com o Pokémon trocado; Mario Kart com o save de cada um.
- [ ] 6. Documentação (`docs/arquitetura/cabo-link.md`, README, página) e Release com APK (pede OK do João).

## Plano do passo 1 (núcleo)
- **Formato:** cada GBA do modo cabo guarda o estado com a mesma função do mGBA normal (`mCoreSaveStateNamed` com save e relógio); o estado da partida é um cabeçalho mais o estado de cada GBA. O mGBA normal grava o estado com o save dentro, mas **carrega sem o save** (só `SAVESTATE_RTC`): o save do jogo normal vem do `.srm`.
- **Pedidos do app por opções do núcleo** (o LibretroDroid entrega ao núcleo qualquer opção que o app mandar, lidas a cada quadro), valor `N:arquivo`, atendidas uma vez por valor:
  - `splitscreen_cartridge_estado`: carrega o estado no GBA N (com o save que vem dentro), põe o relógio no relógio fixo do modo cabo (`RTC_FAKE_EPOCH`) ajustado para agora (o estado traz o tipo de relógio de onde veio; o do mGBA normal é a hora real, que dessincronizaria) e reinicia o driver do cabo desse GBA (o tempo interno pulou; o cabo recalcula a diferença para os outros GBAs).
  - `splitscreen_cartridge_save`: reserva sem estado; põe o save no GBA N e reinicia só ele.
  - `splitscreen_cartridge_gravar`: grava o estado do GBA N com o relógio real (para o mGBA normal) e o save com o tamanho real em `arquivo.srm`.
  - Sinal de pronto: o arquivo de entrada vira `.ok` ou `.erro`; a saída é escrita em `.tmp` e renomeada (o `.srm` antes do estado).
- **Testes na ferramenta** (`--opcao-em "K chave=valor"`, `--carregar-cru`), com um estado do mGBA normal do Emerald: (1) o GBA 2 mostra a cena do estado e o GBA 1 segue no dele; (2) dono carrega o estado no GBA 2, salva a partida, convidado carrega: resumos iguais; (3) o estado e o `.srm` gravados abrem no mGBA normal; (4) reserva com o save.

## Plano do passo 2 (motor e app, mesmo jogo)
- **Chamada direta ao núcleo** (em vez das opções do passo 1, que só valem no quadro seguinte): o patch do mGBA Splitscreen exporta `cartridge_splitscreen_load(gba, tipo, dados, tamanho)` (tipo 0 = estado do mGBA normal, 1 = só o save), `cartridge_splitscreen_dump(gba, &estado, &tamanho, &save, &tamanho)` e `cartridge_splitscreen_free`, usando as mesmas funções testadas no passo 1. As opções continuam (ferramenta de teste).
- **Motor (cartridge-libretrodroid):** protocolo 4. `join` recebe a **entrada** do convidado (tipo + bytes); o HELLO a leva (até 8 MB, só no HELLO). O dono guarda a entrada de cada convidado e, no `admit`, antes de tirar o estado da partida, chama `Core.loadEntry(vaga, tipo, bytes)` para cada um que está entrando. O motor acha as funções do núcleo com `dlsym` opcional (outros núcleos não têm). Teste em `test/netplay_test.cpp`. Java: `netplayJoin(..., tipo, entrada)`, `caboLoad(gba, tipo, bytes)` e `caboDump(gba)`, pela sessão (linha do jogo).
- **App:**
  - Ao reabrir no modo cabo: **cópia de segurança** do estado automático do mGBA normal e do `.srm` em `files/cabo-antes/` (`CaboBackup`).
  - **Dono:** com o jogo pronto, carrega o próprio estado automático do mGBA normal no GBA 1 (sem estado, o GBA 1 já abriu com o `.srm`) e só então cria a partida.
  - **Convidado:** monta a entrada com o próprio estado automático do mGBA normal (ou o `.srm`; `CaboEntry`) e entra.
  - Tela **"Conectando…"** enquanto o convidado espera o dono.
  - **Saída** (dono e convidado): `caboDump` do próprio GBA; o save vai para o `.srm` do jogo e o estado para o estado automático do **mGBA normal**; o estado da partida não é mais gravado. O convidado deixa de ser "protegido" (grava só o próprio GBA).
- **Testes:** unidade (`CaboEntry`, `CaboBackup`, motor); ferramenta com as funções exportadas; M15 × Moto com dois saves de Emerald em pontos diferentes.

## Plano do passo 4 (app e motor, jogos diferentes)
Problema de fundo: as ROMs ficam na pasta de jogos (acesso pelo Android, `content://`), que só o lado Kotlin lê; o motor não abre esses arquivos. Então o dono precisa saber **antes** qual jogo o convidado traz, para ter os bytes da ROM prontos quando o pedido de entrada chegar.
- **Identidade da ROM** (`RomFingerprint`, app): CRC32 do arquivo + título (0xA0) e código (0xAC) do cabeçalho, em texto `CRC32:CÓDIGO:TÍTULO`. Cache em `files/cabo-roms.json` por arquivo, tamanho e data, para não reler 16 MB a cada vez. Procura na biblioteca: jogos de GBA do banco, só os de mesmo tamanho primeiro.
- **Motor (protocolo 5):**
  - `QUERY` (convidado → dono, conexão curta, sem entrar): leva a identidade do jogo do convidado. O dono responde `INFO` com um texto do app (`setMatchInfo`) e fecha. O motor guarda as identidades perguntadas para o app (`takeQueries`).
  - `HELLO` passa a levar também a identidade da ROM do convidado. Em `applyEntries`, se ela é diferente da do GBA do convidado, o gancho `Core::loadRom(slot, id)` troca a ROM antes do estado; sem ROM preparada, recusa com `ROM_MISSING` (erro 9).
  - No cabo, o nome da partida na rede deixa de ter o título (`caboN:gba`): qualquer jogo de GBA pode entrar, quem decide são as identidades.
- **Dono (app):** ao criar, põe no `matchInfo` a ROM de cada GBA (todos com a dele). A cada 200 ms lê as perguntas; para cada identidade, procura na biblioteca e, achando, lê os bytes e entrega ao motor (`caboPrepareRom`); o `matchInfo` passa a dizer quais estão prontas e quais faltam, e o próximo GBA livre.
- **Convidado (app), ao tocar em Entrar:** pergunta (`QUERY`) até o dono dizer "pronta" ou "falta" (até 10 s; "Conectando…" no menu). Falta no dono: aviso "Seu amigo não tem o seu jogo (...)". Procura na própria biblioteca as ROMs dos outros GBAs; faltando: aviso "Você não tem o jogo do seu amigo: <título> (<código>)". Tudo certo: reabre no modo cabo levando as ROMs dos outros GBAs; depois do primeiro quadro troca essas ROMs (`caboRom`) e entra com o próprio jogo e a própria identidade.
- **Mesmo jogo** continua como hoje (nenhuma troca). Dono antigo (v1.3.0, protocolo 4) e convidado novo não se conectam: "versão diferente".
- Testes de unidade antes do código: `RomFingerprint` (CRC e cabeçalho), escolha das ROMs por GBA, texto do `matchInfo`; no motor, `QUERY`/`INFO` e `ROM_MISSING` no `netplay_test.cpp`.

## Histórico
- 2026-12-31: pesquisa (`docs/referencias/pokemon-cabo.md`). O João perguntou se dava para emular só o cabo e mandar os botões: o cabo leva dados do jogo, não botões, e passar o cabo pela rede trava jogos de ação (a resposta do cabo vem em microssegundos; a rede leva ~7 ms). O João quer uma solução só para todos os jogos: fica o jeito atual com o save de cada um e a ROM de cada um achada no próprio celular pela impressão digital (ideia do João: o aviso pede o jogo do amigo; virou procura automática, porque só o arquivo idêntico funciona). Spec aprovada.
- 2026-12-31: ideia do João: entrar com o **estado atual** de cada um, não com o último save; cada um continua de onde estava (como no VBA), com uma tela "Conectando…" curta. Nada volta pela rede na saída (cada celular roda todos os GBAs; cada um guarda o próprio). Spec ajustada.
- 2026-12-31: decisão do João: estes recursos saem como **beta**; o mesmo vale para qualquer recurso ainda pouco testado. Melhoramos conforme os relatos.
- 2026-12-31: **passo 1, núcleo** (branch `cartridge/spec-0017-passo1`; núcleo compilado pelo `nucleos.yml` sem Release ainda). Testes na ferramenta no Moto G35 com o Emerald (estado do mGBA normal tirado do app na cena do Professor Birch): (1) estado carregado no GBA 2 no quadro 200: o GBA 2 mostra a cena e o GBA 1 segue a abertura; (2) dono carrega no GBA 2 e salva a partida no quadro 400, convidado roda sozinho 300 quadros e carrega: 1099 quadros com resumos de RAM e do estado inteiro iguais; (3) GBA 2 gravado no quadro 1000 abre no **mGBA normal do app** (0.11-199, o mesmo `libmgba_libretro_android.so`) com a mesma cena, estado e `.srm` (128 KB); (4) reserva com o save: só o GBA 2 recomeça; estado estragado é recusado (`.erro`) sem travar. Relógio conferido nos arquivos: o estado gravado sai com a hora real (`RTC_NO_OVERRIDE`) e a partida leva o relógio fixo (`RTC_FAKE_EPOCH`) nos dois GBAs. Achado: o mGBA normal carrega o estado **sem** o save (`retro_unserialize` só com `SAVESTATE_RTC`); o app grava também o `.srm`.
- 2026-12-31: **revisão independente do passo 1** achou: (a) carregar estado no **GBA 1** (o do dono) com o cabo ligado podia desajustar o relógio do cabo (a troca de modo acontece no meio do carregamento, com o tempo já trocado) e parar os outros GBAs; nos outros GBAs, avisos fora de hora e uma sincronização sem resposta; (b) estado recusado (outro jogo) ainda trocava o save daquele GBA; (c) pedido antigo podia ser atendido de novo ao abrir o jogo. Conserto: o núcleo guarda o estado do cabo de **todos** os GBAs antes de mexer num, devolve depois (com a diferença de tempo do GBA mexido corrigida) e só então avisa o modo novo; estado recusado devolve o GBA como estava (cópia feita antes); pedidos já presentes ao abrir contam como atendidos; `.sav` com 16 bytes de relógio no fim é aceito; erro ao gravar cria `arquivo.erro`. Falta testar na ferramenta com 3 GBAs, carregando no GBA 1.
- 2027-01-01: **passo 1 concluído.** Testes com o núcleo novo e o antigo no Moto G35 (Emerald): (a) **3 GBAs, estado carregado no GBA 1**: no antigo, o aviso de modo do cabo sai com o tempo errado, o cabo faz só 1 sincronização depois e o GBA 1 fica com a tela preta; no novo, 376 sincronizações e os três GBAs andam; (b) **estado de outro jogo** (título trocado, save aleatório dentro): no antigo o save aleatório vaza para o GBA; no novo o GBA fica com o save que tinha; (c) dono × convidado com 3 GBAs e o estado no GBA 1 e no GBA 2: 1099 quadros iguais (RAM e estado inteiro); (d) estado gravado abre no mGBA normal; troca de save só reinicia aquele GBA e aceita `.sav` com 16 bytes a mais. Release `nucleos-2027-01-01` (`--latest=false`); o `cores.txt` passa a apontar para ela no passo 2, quando o app usar as opções novas. **Próximo: passo 2.**
- 2027-01-01: **passo 2 em andamento** (branch `cartridge/spec-0017-passo2`, PR #113 em rascunho). Núcleo com `cartridge_splitscreen_load/dump/free` (Release `nucleos-2027-01-01b`, no `cores.txt`), testado na ferramenta no Moto (`--direto-em`): dono põe o próprio estado no GBA 1 e o do convidado no GBA 2 e tira a partida; convidado carrega: 1199 quadros iguais; GBA gravado abre no mGBA normal; save direto e estado de outro jogo recusado sem mexer no save. Motor `cartridge-6` (protocolo 4): teste com 4 aparelhos simulados ok (entradas de 3 bytes e 300 KB aplicadas uma vez, antes de todos recomeçarem). App: `CaboSaves`, `CaboSession`, "Conectando…". **Revisão independente** achou e foi corrigido: (1) entrada que o núcleo do dono não aceita deixava o convidado jogar (e gravar ao sair) o GBA de outro: agora o dono o recusa (`ENTRY_REFUSED`); (2) quem não tem jogo herdava o GBA de quem saiu: agora entra com save em branco, e leitura que falha não entra; (3) o estado automático agora segue as regras do jogo normal (versão e save mais novo, `SavesCoherencyEngine`); (4) o dono só grava o GBA 1 se o próprio jogo entrou; (5) erros não derrubam o app; (6) "Conectando…" com limite de 30 s e falhas que não eram avisadas; (7) memória das entradas; (8) a cópia de segurança anterior fica como `.anterior`; JNI checa falta de memória. Aceito: dono antigo (v1.3.0) com convidado novo mostra "conexão perdida" em vez de "versão diferente". Falta: CI do app e teste M15 × Moto com dois saves de Emerald.
- 2027-01-01, manhã: **teste real do passo 2 M15 × Moto passou** (APK de desenvolvimento do CI, que agora guarda o APK por 3 dias; mesma chave `debug.keystore` do repo, instala por cima sem apagar dados). Saves baixados pelo João (Emerald de jogadores diferentes: "Mattia" 262 h no M15, "MEMORY" 999 h no Moto, este convertido do formato GameShark `.sps`). Moto criou, M15 entrou: cada um com o próprio treinador, 40 mil quadros (~11 min) sem dessincronia; **troca de Pokémon pelo Cable Club funcionou** (Mattia deu Mightyena e recebeu Ditto de MEMORY); ao sair (☰ › Sair, sem sair da partida antes), cada celular gravou só o próprio GBA no jogo normal, com o Pokémon recebido no time. Pedidos do João no teste, feitos no mesmo PR: capa "Conectando…" no lugar da tela inicial enquanto o jogo reabre (`CaboRelaunchCover`) e status da partida no ☰ ("Conectado · você é o GBA 2 · 2 de 2 GBAs", também em Jogar com amigos; `MatchSummary`). A leitura do jogo na entrada saiu da linha principal (StrictMode).
- 2027-01-01: João conferiu a capa "Conectando…" e o status no ☰: tudo certo. **Passo 2 concluído** (PR #113). No M15 e no Moto ficaram as traduções BR de Fire Red e Leaf Green (`jogos/gba/Pokemon - Fire Red (BR).gba` e `Leaf Green (BR)`, CRC32 `5f3e1c72` e `a2aac1c0`, cabeçalhos BPRE/BPGE v1.1) e saves de MEMORY (Fire Red com 6 Charmanders no M15, Leaf Green com 6 Bulbasaurs no Moto), prontos para os passos 3 a 5. Os saves de Emerald de antes do teste ficaram no PC (scratchpad `backup17`).
- 2027-01-01: **passo 3 feito** (branch `cartridge/spec-0017-passo3`). Em vez de opções `splitscreen_romN`, uma chamada direta como as do passo 2: `cartridge_splitscreen_rom(gba, dados, tamanho)` (`sp_player_load_rom`: `loadROM` do mGBA descarrega a ROM e o save de antes; save em branco, reinício só desse GBA, tipo de save detectado de novo; arquivo que não é de GBA é recusado e o GBA fica como estava). Assim o dono troca a ROM do GBA de quem entra e o convidado troca as dos outros GBAs antes de carregar a partida, pelo mesmo caminho. Ferramenta: `--direto-em "K N rom ARQ"` e `--rom-gba "N ARQ"`. Testes no Moto com as traduções BR: dono com Fire Red no GBA 1 e Leaf Green (com o save de MEMORY) no GBA 2; convidado com Leaf Green de base que troca o GBA 1 para Fire Red e carrega a partida: 799 quadros com toques aleatórios e 2199 quadros até a tela de título (Charizard no GBA 1, Venusaur no GBA 2) iguais; o GBA 2 gravado abre no mGBA normal no Leaf Green, com o save igual ao que entrou; arquivo que não é ROM recusado. Release `nucleos-2027-01-01c` no `cores.txt`.
- 2027-01-01, tarde: **passo 4 feito** (branch `cartridge/spec-0017-passo4`, PR #116). Mudanças em relação ao plano:
  - O convidado **não reabre** o jogo com as ROMs dos outros GBAs. O `WELCOME` passou a levar a ROM de cada GBA, e o motor de cada convidado troca as diferentes (`Core::loadRom`) antes de carregar o estado. Isso vale também para quem já estava jogando quando alguém entra com outra ROM.
  - O dono recusa com `ROM_MISSING` (9) quem traz uma ROM que ele não tem. O convidado que não tem a ROM de algum GBA cai com o mesmo erro.
  - Sem cache de CRC (`cabo-roms.json`). A busca lê só o cabeçalho de cada jogo de GBA e calcula o CRC das candidatas.
  - O texto da pergunta (`CaboMatchInfo`) é `base=`, `ready=` e `missing=`.
  - Motor `cartridge-7` (protocolo 5, patch `0004-cabo-roms.patch`). Nome da partida de cabo sem o título (`cabo2:gba`).
- 2027-01-01: **revisão independente do passo 4.** Consertado no mesmo PR:
  - Criar a partida apagava o texto da resposta: com jogos diferentes, ninguém entrava na primeira tentativa.
  - Cada pergunta deixava uma conexão e uma linha abertas no dono. Agora elas são fechadas a cada conexão nova (`reapClosed`).
  - ROM trocada com a entrada recusada deixava os GBAs diferentes entre os celulares. Agora todos recarregam.
  - A identidade de ROM que vem da rede é validada (só letras visíveis, fila de no máximo 32).
  - Resposta vazia conta como "ainda procurando". Sem ler a própria ROM, o celular não entra no cabo.
  - A leitura da ROM e o CRC saem da linha principal. No zip, vale o arquivo que o Lemuroid carrega.
  - **Limite conhecido (beta):** com 3 ou 4 GBAs, quem já está jogando precisa ter a ROM de quem chega; quem não a tem cai com `ROM_MISSING`. Quem chega com outro jogo espera 2,5 s para os outros a prepararem (cada um confere a cada segundo). Em 2 GBAs (Fire Red × Leaf Green) o limite não aparece.
- 2027-01-01: primeiro teste do passo 5 (Moto com Leaf Green cria, M15 com Fire Red entra) falhou, e os registros dos dois celulares mostraram duas causas:
  - **Quem entra caía com "não encontrou o jogo".** O dono manda a ROM dos 4 GBAs, mas a partida tinha 2; o M15 tentava trocar a ROM dos GBAs 3 e 4, que não existem. Agora o app diz ao motor quantos GBAs a partida tem (`netplaySetRomSlots`) e só esses trocam. Motor `cartridge-8`, com teste de 2 GBAs e jogos diferentes. A procura das ROMs funcionou: cada celular achou o jogo do outro.
  - **No M15, criar a partida dava erro.** O jogo demorava a abrir (busca do save no Google Drive, até 8 s), o João tocava de novo, e o segundo toque abria outra cópia do jogo no mesmo processo, que caía ("A session is already active"). Agora o toque repetido é ignorado enquanto um jogo está abrindo (`GameLauncher`).
  - As capas não tinham relação com o erro.
- 2027-01-01: **segundo teste do passo 5 (M15 com Fire Red cria, Moto com Leaf Green entra): funcionou**, com troca entre os dois. O João notou duas coisas:
  - **Ao entrar, aparecia o jogo fechando, a tela inicial, o jogo abrindo do começo e só depois o save.** Agora o jogo antigo fecha sem animação e já coberto pelo "Conectando…", e o jogo novo fica com a tela escura e "Conectando…" até receber o estado de cada um.
  - **Quem saiu do cabo pelo GBA 2 ficou sem botões** (o GBA 1, no outro celular, seguiu normal). Fora da partida, o motor mandava o controle do celular para o GBA 1, escondido. Agora o controle continua no GBA que o celular mostra (`setLocalPort`, `Netplay::localInputPort`, motor `cartridge-9`, com teste).
  - Revisão: como a tela escura cobre o ☰, o "Conectando…" ganhou um botão **Cancelar** (desiste do cabo e o jogo segue sozinho, como no tempo limite de 30 s). O jogo que está fechando para o cabo tem a própria capa, que nenhum aviso da rede desliga.
- 2027-01-01: **passo 5 concluído.** Terceiro teste M15 (Fire Red, cria) × Moto (Leaf Green, entra) com o APK do PR #120: a entrada ficou escura só com "Conectando…" até o save aparecer, e quem saiu pelo GBA 2 continuou jogando com os botões. O João aprovou ("deu tudo certo").
