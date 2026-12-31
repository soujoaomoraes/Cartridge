# Spec 0017: cabo link com o save de cada um e jogos diferentes

**Status:** aprovada pelo João em 2026-12-31; a fazer. **Criada:** 2026-12-31. **Atualizada:** 2026-12-31.

## O que é
No cabo link de hoje (spec 0016), cada celular roda todos os GBAs com **uma ROM só**, e os GBAs dos convidados começam **sem save**. Serve para Mario Kart e Mario Bros., mas não para Pokémon: cada jogador precisa entrar com o próprio save, o Pokémon recebido precisa voltar para o celular dele, e dois amigos podem ter jogos diferentes (Fire Red × Leaf Green). O João quer **uma solução só para todos os jogos**: continua o jeito atual (cada celular roda todos os GBAs, pela rede passam só os botões), que já funciona sem atraso, com duas peças a mais: o save de cada um e o jogo de cada um. Pesquisa em `docs/referencias/pokemon-cabo.md`.

## Casos de uso
- Como jogador de Pokémon Fire Red, quero entrar na partida do meu amigo com o **meu save**, trocar um Pokémon e sair com ele no meu save.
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

### Entrada na partida (o que passa pela rede)
1. O convidado acha a partida na lista (como hoje) e, antes de reabrir no modo cabo, pergunta ao dono **quais jogos a partida usa** (impressão digital e nome de cada GBA ocupado).
2. O convidado procura esses jogos na biblioteca. Faltou algum: aviso com o nome e o código do cartucho, e não entra.
3. O convidado reabre no modo cabo já com a ROM de cada GBA (GBA do dono = a ROM do dono; o próprio GBA = a ROM dele) e manda, no pedido de entrada, **a identidade do jogo dele e o save dele** (`.srm`, até 128 KB).
4. O dono procura o jogo do convidado na própria biblioteca. Faltou: recusa com o aviso "Seu amigo está jogando ... e você não tem esse mesmo arquivo". Tem: **troca a ROM do GBA do convidado**, escreve o save dele nesse GBA e reinicia só esse GBA (ninguém jogou com ele ainda), e aí tira o estado e manda como hoje.
5. Dali em diante é o lockstep de hoje; a conferência de dessincronia continua valendo (todos rodam as mesmas ROMs, garantido pelas impressões digitais).
- O nome da partida na rede continua `caboN:gba/<título do dono>`, mas o motor deixa de recusar convidado com outro jogo: quem decide é a conferência das impressões digitais. Partida normal ("jogar com amigos") e cabo continuam separados.

### Saída da partida
- O celular do convidado lê o save do GBA dele (id `0x100 + n` do núcleo, igual nos dois celulares) e grava no `.srm` **do jogo dele**. O dono grava o GBA 1 como hoje. Nada passa pela rede.
- **Cópia de segurança** do `.srm` de cada um antes de começar (`.srm.antes-do-cabo`), porque sair no meio de uma troca pode estragar o save, como num GBA de verdade.

### Núcleo (patch do mGBA Splitscreen)
- Carregar uma ROM por GBA (o `_spLoadOne` já recebe a ROM de cada GBA): opção do núcleo com o caminho do arquivo (`splitscreen_rom2` a `splitscreen_rom4`), já que o nosso motor não usa subsistemas.
- Trocar a ROM e o save de **um** GBA e reiniciá-lo com o jogo rodando (pedido do app pelo motor, antes de tirar o estado para o convidado).
- Tamanho certo do save dos GBAs 2 a 4 (o mesmo cuidado do `_spSaveSize` do GBA 1) e o tipo de save (Flash 128 KB nos Pokémon da 3ª geração) detectado de novo ao trocar.
- Nova Release `nucleos-*`.

### Riscos
- **Relógio do cartucho:** hoje todos os GBAs partem do mesmo instante fixo (`RTC_FAKE_EPOCH`), para não dessincronizar. Ruby/Sapphire/Emerald guardam a hora no save; com outro relógio, eventos por hora podem ficar estranhos. Fire Red/Leaf Green não têm relógio. Medir no teste; se atrapalhar, o dono manda a hora dele na entrada.
- **Save estragado** se alguém sair no meio da troca: cópia de segurança e aviso no menu.
- Custo zero: tudo na rede local e no CI grátis. Nenhum dado sai da rede local.

## Passos
- [ ] 1. **Núcleo, save por GBA:** escrever o save de um GBA e reiniciá-lo; ler o save de volta com o tamanho certo. Teste na ferramenta `scripts/cabo-teste` (o jogo mostra "Continuar" com o save escrito; o save lido volta igual) e no emulador. Release `nucleos-*`.
- [ ] 2. **Motor e app, save de cada um (mesmo jogo):** pedido de entrada leva o save; gancho no dono antes de tirar o estado; saída grava o `.srm` do convidado com cópia de segurança. Testes de unidade antes do código; teste M15 × Moto com dois saves de Emerald.
- [ ] 3. **Núcleo, ROM por GBA:** opção `splitscreen_romN` e troca de ROM de um GBA com o jogo rodando. Teste na ferramenta com Fire Red × Leaf Green.
- [ ] 4. **App, jogos diferentes:** impressão digital e nome do cartucho, procura na biblioteca, pergunta "quais jogos?" antes de reabrir, avisos. Testes de unidade antes do código.
- [ ] 5. **Teste real:** troca de Pokémon Fire Red × Leaf Green entre o M15 e o Moto, cada um com o seu save (precisa de dois saves que já chegaram ao Centro Pokémon), e Mario Kart com o save de cada um.
- [ ] 6. Documentação (`docs/arquitetura/cabo-link.md`, README, página) e Release com APK (pede OK do João).

## Histórico
- 2026-12-31: pesquisa (`docs/referencias/pokemon-cabo.md`). O João perguntou se dava para emular só o cabo e mandar os botões: o cabo leva dados do jogo, não botões, e passar o cabo pela rede trava jogos de ação (a resposta do cabo vem em microssegundos; a rede leva ~7 ms). O João quer uma solução só para todos os jogos: fica o jeito atual com o save de cada um e a ROM de cada um achada no próprio celular pela impressão digital (ideia do João: o aviso pede o jogo do amigo; virou procura automática, porque só o arquivo idêntico funciona). Spec aprovada.
