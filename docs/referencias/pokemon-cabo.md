# Pokémon pelo cabo link: cada um com o seu save (e jogos diferentes)

Pesquisa de 2026-12-31, depois do passo 4 da spec 0016. Decisão do João: a v1.3.0 sai com o cabo como está (beta, os dois no mesmo jogo) e o Pokémon vem numa spec própria.

## O problema hoje
- Cada celular roda **todos** os GBAs (mGBA Splitscreen + nosso netplay em lockstep). O núcleo carrega **uma ROM** para todos.
- O GBA 1 usa o `.srm` do dono. Os GBAs 2 a 4 começam **sem save**, e o que eles salvam só fica no estado automático do modo cabo, no celular do dono.
- Para Mario Kart e Mario Bros. isso não importa. Para Pokémon (troca e batalha), cada jogador precisa entrar com o **próprio save**, e o resultado (o Pokémon recebido) precisa voltar para o celular dele.

## O que o núcleo já tem (código em `src/platform/libretro-splitscreen/`)
- **Um save por GBA:** cada GBA tem o próprio buffer de save (`p->saveData`, tamanho de Flash 1M). O GBA 1 sai como `RETRO_MEMORY_SAVE_RAM`; os outros saem por ids próprios (`0x100` = GBA 2, `0x101` = GBA 3, `0x102` = GBA 4; convenção do TGB Dual), declarados como `sav2`, `sav3`, `sav4` nos subsistemas.
- **O save vai dentro do estado:** `mCoreSaveStateNamed(..., SAVESTATE_SAVEDATA | SAVESTATE_RTC)`. Quando o convidado recebe o estado do dono, recebe junto o save de todos os GBAs.
- **Subsistemas "GBA Link 2/3/4 Player"** aceitam uma ROM por jogador, mas o próprio núcleo avisa que ainda usa só a ROM do jogador 1 ("distinct ROMs per player are NOT loaded yet"). `_spLoadOne` já recebe a ROM de cada GBA; falta `sp_load`/`_doLoad` receberem uma lista.
- O nosso motor (`cartridge-libretrodroid`) **não** chama `retro_load_game_special` (subsistemas).

## Parte 1: cada um com o seu save (mesmo jogo)
Como ficaria:
1. **Ao entrar,** o convidado manda o `.srm` dele junto com o pedido de entrada (o motor já manda estado e save do dono no sentido contrário).
2. **O dono,** antes de tirar o estado para o convidado, escreve esse save no buffer do GBA do convidado (id `0x100 + n`) e **reinicia só aquele GBA**. Ninguém joga com ele antes de o convidado entrar, então reiniciar não atrapalha ninguém. O GBA volta na tela inicial, e o "Continuar" do jogo já mostra o save do convidado.
3. O estado tirado em seguida leva esse save. Os dois celulares continuam iguais, então a conferência de dessincronia segue valendo.
4. **Ao sair,** o celular do convidado lê o save do GBA dele (o mesmo id `0x100 + n`, que existe igual no celular dele) e grava no `.srm` dele. Não precisa mandar nada pela rede.
5. **Segurança:** cópia do `.srm` de cada um antes de começar (`.srm.antes-do-cabo`), porque sair no meio de uma troca pode estragar o save, como num GBA de verdade.

A confirmar no teste:
- se escrever no buffer e reiniciar o GBA basta para o jogo ler o save novo; o save do mGBA aponta para o buffer pelo `VFileFromMemory`, mas o tipo de save (Flash 128 KB nos Pokémon da 3ª geração) é detectado no começo;
- o tamanho certo do save que volta para o convidado (o mesmo cuidado do `_spSaveSize` do GBA 1);
- o relógio do cartucho de cada GBA: hoje o patch usa um relógio único e determinístico para todos.

Mudanças:
- patch do núcleo: reiniciar um GBA só, e o tamanho do save dos GBAs 2 a 4;
- motor: a mensagem de entrada leva o save do convidado, e o dono ganha um gancho "antes de tirar o estado";
- app: na saída, gravar o save do GBA do convidado e fazer a cópia de segurança.

Tamanho: médio, cabe numa spec só.

## Parte 2: jogos diferentes (ex.: Emerald × Fire Red)
1. **Núcleo:** `sp_load` recebe uma ROM por GBA (o `_spLoadOne` já está pronto para isso). O app passa a ROM dos GBAs 2 a 4 por uma **opção do núcleo com o caminho do arquivo** (ex.: `splitscreen_rom2`), já que o motor não usa subsistemas. O núcleo lê esse arquivo na hora de montar os GBAs.
2. **Cada celular precisa ter todas as ROMs**, porque cada um roda todos os GBAs. **A ROM nunca vai pela rede** (seria distribuir o jogo). O nome da partida passa a levar o código (hash) de cada ROM; quem entra procura a ROM na própria biblioteca e, se não tiver, vê "Para entrar você também precisa do Pokémon Fire Red".
3. O estado do jogo não leva a ROM, então ROM diferente com o mesmo hash não existe: o hash garante que todos rodam os mesmos jogos.

Tamanho: maior. Mexe no carregamento do núcleo, no nome da partida, na busca da ROM na biblioteca e na tela de entrar. Depende da parte 1.

## Outros caminhos considerados
- **Cada celular roda só o próprio GBA, e o cabo passa pela rede** (como o mGBA de PC com duas janelas, mas por rede): é o jeito natural para jogos diferentes, e serviria para a troca de Pokémon (poucas trocas pelo cabo, aguenta esperar). Porém jogos de ação trocam dados pelo cabo várias vezes por quadro e esperam a resposta em microssegundos; pela rede (~7 ms de ida e volta) eles travariam. O João quer **uma solução só para todos os jogos** (2026-12-31), então fica "cada celular roda todos os GBAs".
- **Mandar a ROM do dono para o convidado:** descartado (distribuição de jogo).
- **Netplay do RetroArch:** não funciona com esse núcleo (pesquisa em `gba-cabo-link.md`).

## Regras do próprio jogo (não são do emulador)
- Ruby/Sapphire só trocam com Fire Red/Leaf Green depois de certos pontos da história (Pokédex nacional). Emerald troca com todos da 3ª geração.
- Troca e batalha acontecem no 2º andar do Centro Pokémon; o jogo salva antes e depois.

## Decisão (2026-12-31)
Spec 0017 (`docs/specs/0017-cabo-saves-e-jogos-do-amigo.md`): o jeito atual, com o save de cada um (parte 1) e a ROM de cada um (parte 2). Para jogos diferentes, quem entra **não escolhe** a ROM à mão: o app procura na biblioteca o arquivo com a mesma impressão digital (só o arquivo idêntico funciona) e, se não achar, avisa com o nome e o código do cartucho.

## Ordem sugerida (antes da decisão)
1. v1.3.0 com o cabo em beta (mesmo jogo, aviso "Pokémon com o save de cada um vem depois").
2. Spec 0017, parte 1: save de cada um, testada com dois saves reais de Emerald (troca entre os dois).
3. Parte 2 (jogos diferentes), se a parte 1 ficar boa.
