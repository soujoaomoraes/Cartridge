# Cabo link do GBA (beta)

**Atualizado:** 2026-12-31. Specs: [`0016-gba-cabo-link.md`](../specs/0016-gba-cabo-link.md) (feita, v1.3.0) e [`0017-cabo-saves-e-jogos-do-amigo.md`](../specs/0017-cabo-saves-e-jogos-do-amigo.md) (próxima: o estado de cada um e jogos diferentes).

Dois a quatro celulares na mesma rede jogando GBA "ligados por cabo": Mario Kart Super Circuit, Mario Bros. Classic, batalhas e trocas de Pokémon.

## Para quem usa
- No jogo de GBA: ☰ › **Cabo link (beta)**. **Criar partida com 2, 3 ou 4 GBAs**; os outros acham a partida na lista ("Entrar na partida de Galaxy M15 · 2 GBAs") ou digitam o endereço.
- O jogo fecha (salvando) e reabre no modo cabo. Quem cria é o GBA 1; cada um vê só o próprio GBA. Dali em diante, liga-se o cabo pelo menu do próprio jogo (Multi-Pak Link no Mario Kart, Centro Pokémon etc.).
- **Por enquanto (v1.3.0):** todos rodam o mesmo arquivo de jogo, e o jogo recomeça do último save feito dentro dele. Os GBAs dos convidados começam sem save, e nada é salvo no celular do convidado. O estado de cada um e jogos diferentes vêm na spec 0017.
- Funciona melhor no Wi-Fi de 5 GHz (no 2,4 GHz a margem automática tende a ficar maior: mais atraso nos botões, não dessincronia).

## Como funciona
- **Cada celular roda todos os GBAs** ligados (núcleo **mGBA Splitscreen** com patch nosso) e pela rede passam **só os botões**, no lockstep do [jogar com amigos](jogar-com-amigos.md). O "cabo" fica dentro do núcleo, com resposta instantânea, como o fio de verdade.
- Por que não passar o cabo pela rede: jogos de ação trocam dados pelo cabo várias vezes por quadro e esperam a resposta em microssegundos; pela rede (~7 ms de ida e volta) travariam.
- Nome da partida na rede: `caboN:gba/<título>` (N = número de GBAs). A porta do jogador N vira os botões do GBA N; o convidado troca a tela e o som para o GBA dele com `splitscreen_focus_player` e `splitscreen_audio` (fora do estado do jogo).
- Atraso: a margem é medida ao entrar (pior de 5 pings); no teste, 2 quadros (~33 ms) com 7 ms de rede.
- Núcleo, patch e a causa da dessincronia que foi consertada (`SIOMLT_SEND` e `RCNT` fora do save state do mGBA): [`nucleos.md`](nucleos.md), seção "Cabo link do GBA".

## Testes feitos (2026-12-31, Galaxy M15 × Moto G35, Wi-Fi 5 GHz)
- Mario Bros. Battle (Super Mario Advance) pelo cabo: 3 minutos, 732 toques aleatórios, sem dessincronia; "praticamente sem atraso" (João).
- Mario Kart Super Circuit, Multi-Pak Link com 2 jogadores: 2 minutos de corrida, cronômetros iguais, sem dessincronia.
- Pokémon Emerald (relógio do cartucho): 3 minutos, sem dessincronia. A troca não foi testada (precisa de saves no Centro Pokémon; fica para a spec 0017).

## Como testar
- `scripts/teste-cabo-sincronia.sh preparar|rodar|limpar|conferir` (dois celulares por `adb`, toques aleatórios, veredito pelo log `CartridgeNetplay`).
- Atalhos da versão de desenvolvimento: `adb shell setprop debug.cartridge.cabo 2` (ou `2:2`) e `debug.cartridge.np host|guest:<ip>`; gravação de partida com `debug.cartridge.gravar`. Limpe depois (`teste-cabo-sincronia.sh limpar`).
- Ferramenta no celular: `scripts/cabo-teste/` (ver `nucleos.md`).
- Cuidado: toques aleatórios com o B tiram o GBA 2 da tela do cabo (ele vai jogar sozinho); isso é o comportamento do jogo, não defeito.
