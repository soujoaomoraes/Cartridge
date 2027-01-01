# Cabo link do GBA (beta)

**Atualizado:** 2027-01-01. Specs: [`0016-gba-cabo-link.md`](../specs/0016-gba-cabo-link.md) (feita, v1.3.0) e [`0017-cabo-saves-e-jogos-do-amigo.md`](../specs/0017-cabo-saves-e-jogos-do-amigo.md) (feita, v1.4.0: o jogo de cada um e jogos diferentes).

Dois a quatro celulares na mesma rede jogando GBA "ligados por cabo": Mario Kart Super Circuit, Mario Bros. Classic, batalhas e trocas de Pokémon.

## Para quem usa
- No jogo de GBA: ☰ › **Cabo link (beta)**. **Criar partida com 2, 3 ou 4 GBAs**; os outros acham a partida na lista ("Entrar na partida de Galaxy M15 · 2 GBAs") ou digitam o endereço.
- O jogo fecha (salvando) e reabre no modo cabo, atrás de uma tela "Conectando…". Quem cria é o GBA 1; cada um vê só o próprio GBA. Dali em diante, liga-se o cabo pelo menu do próprio jogo (Multi-Pak Link no Mario Kart, Centro Pokémon etc.).
- **Cada um entra com o próprio jogo, de onde estava** (o estado automático do mGBA, como no jogo normal; sem ele, o save) e, ao sair pelo ☰ › Sair, **cada celular grava só o próprio GBA** no jogo normal, que continua do mesmo ponto (com o Pokémon trocado, por exemplo). Antes de entrar, o app guarda uma cópia do jogo em `files/cabo-antes/` (a anterior fica como `.anterior`).
- No ☰, embaixo de "Cabo link (beta)", aparece o status: "Conectado · você é o GBA 2 · 2 de 2 GBAs", "Esperando os outros · 1 de 2 GBAs" ou "Conectando…" (o mesmo em "Jogar com amigos").
- **Jogos diferentes (v1.4.0):** cada um pode entrar com o seu jogo (Fire Red × Leaf Green). Pela rede não passa jogo: **cada celular precisa ter o arquivo de todos os jogos da partida** na biblioteca, idêntico. O app acha sozinho pela impressão digital (CRC32) e, se faltar, avisa qual jogo ("Seu amigo está jogando POKEMON FIRE (BPRE)..."). Vale para tradução, hack e arquivo renomeado, desde que o arquivo seja o mesmo.
- **Limite beta:** com 3 ou 4 GBAs, quem já está jogando também precisa ter o jogo de quem chega.
- Funciona melhor no Wi-Fi de 5 GHz (no 2,4 GHz a margem automática tende a ficar maior: mais atraso nos botões, não dessincronia).

## Como funciona
- **Cada celular roda todos os GBAs** ligados (núcleo **mGBA Splitscreen** com patch nosso) e pela rede passam **só os botões**, no lockstep do [jogar com amigos](jogar-com-amigos.md). O "cabo" fica dentro do núcleo, com resposta instantânea, como o fio de verdade.
- Por que não passar o cabo pela rede: jogos de ação trocam dados pelo cabo várias vezes por quadro e esperam a resposta em microssegundos; pela rede (~7 ms de ida e volta) travariam.
- Nome da partida na rede: `caboN:gba/<título>` (N = número de GBAs). A porta do jogador N vira os botões do GBA N; o convidado troca a tela e o som para o GBA dele com `splitscreen_focus_player` e `splitscreen_audio` (fora do estado do jogo).
- Atraso: a margem é medida ao entrar (pior de 5 pings); no teste, 2 quadros (~33 ms) com 7 ms de rede.
- **O jogo de cada um (spec 0017, motor `cartridge-6`, protocolo 4):** o convidado leva o próprio estado (ou o save; sem nada, um save em branco) no `HELLO`. O dono põe o próprio jogo no GBA 1 e, antes de mandar a partida, o do convidado no GBA dele (`cartridge_splitscreen_load`, chamada direta ao núcleo); se o núcleo recusar, o convidado é recusado (`ENTRY_REFUSED`) e nada muda no jogo dele. Ao sair, `cartridge_splitscreen_dump` tira estado e save do GBA do próprio celular e o app grava no estado automático do mGBA e no `.srm` (`CaboSession`, `CaboSaves`). Estado automático com versão errada ou mais velho que o save (regra do jogo normal, `SavesCoherencyEngine`) não é usado.
- **Jogos diferentes (spec 0017, motor `cartridge-9`, protocolo 5):** antes de reabrir, o convidado pergunta à partida quais jogos ela usa (`QUERY`/`INFO`); o `WELCOME` leva a ROM de cada GBA ocupado e o núcleo troca a ROM de um GBA com o jogo rodando (opção `splitscreen_romN`). Quem não tem a ROM recebe `ROM_MISSING`. No app: `RomFingerprint` (CRC32 + título e código do cabeçalho do GBA), `CaboRoms` (procura na biblioteca, com cache) e `CaboSession`. Quem sai continua sozinho no próprio GBA.
- Núcleo, patch e a causa da dessincronia que foi consertada (`SIOMLT_SEND` e `RCNT` fora do save state do mGBA): [`nucleos.md`](nucleos.md), seção "Cabo link do GBA".

## Testes feitos (2026-12-31, Galaxy M15 × Moto G35, Wi-Fi 5 GHz)
- Mario Bros. Battle (Super Mario Advance) pelo cabo: 3 minutos, 732 toques aleatórios, sem dessincronia; "praticamente sem atraso" (João).
- Mario Kart Super Circuit, Multi-Pak Link com 2 jogadores: 2 minutos de corrida, cronômetros iguais, sem dessincronia.
- Pokémon Emerald (relógio do cartucho): 3 minutos, sem dessincronia. A troca não foi testada (precisa de saves no Centro Pokémon; fica para a spec 0017).

- **2027-01-01, spec 0017 passo 2:** Emerald com dois saves de jogadores diferentes (Mattia no M15, MEMORY no Moto): cada um entrou com o próprio treinador, 40 mil quadros (~11 min) sem dessincronia, **troca de Pokémon pelo Cable Club funcionou** (Mightyena ↔ Ditto) e, ao sair, cada celular ficou com o Pokémon recebido no jogo normal.

## Como testar
- `scripts/teste-cabo-sincronia.sh preparar|rodar|limpar|conferir` (dois celulares por `adb`, toques aleatórios, veredito pelo log `CartridgeNetplay`).
- Atalhos da versão de desenvolvimento: `adb shell setprop debug.cartridge.cabo 2` (ou `2:2`) e `debug.cartridge.np host|guest:<ip>`; gravação de partida com `debug.cartridge.gravar`. Limpe depois (`teste-cabo-sincronia.sh limpar`).
- Ferramenta no celular: `scripts/cabo-teste/` (ver `nucleos.md`; `--direto-em` testa as chamadas diretas da spec 0017).
- APK de desenvolvimento do PR: artefato `apk-debug` do `checkstyle.yml` (3 dias), mesma chave do `debug.keystore` do repo, instala por cima do app de desenvolvimento sem apagar dados.
- Cuidado: toques aleatórios com o B tiram o GBA 2 da tela do cabo (ele vai jogar sozinho); isso é o comportamento do jogo, não defeito.
- **2027-01-01, spec 0017 passo 5:** Fire Red × Leaf Green (traduções BR) M15 × Moto: cada um com o próprio save, troca pelo Centro Pokémon funcionou, e ao sair cada um continuou do mesmo ponto (PRs #115, #116, #119 e #120).
