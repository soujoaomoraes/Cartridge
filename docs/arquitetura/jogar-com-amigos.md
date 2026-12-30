# Jogar com amigos (mesma rede, até 4 jogadores)

**Atualizado:** 2026-12-30. Spec: [`../specs/0015-v2-jogar-junto-e-saves-na-nuvem.md`](../specs/0015-v2-jogar-junto-e-saves-na-nuvem.md).

Cada pessoa joga no próprio celular, vendo o jogo na própria tela, com o mesmo jogo aberto e na mesma rede (Wi-Fi ou o roteador de um dos celulares). Quem cria a partida é o **dono** e jogador 1; até 3 amigos entram como jogadores 2, 3 e 4, inclusive no meio do jogo.

## Para quem usa
- No jogo: ☰ › **Jogar com amigos**. Só aparece nos consoles com mais de um controle no mesmo aparelho e leves: NES, Super Nintendo, Mega Drive, Master System, N64, PS1, Atari 2600 e 7800, PC Engine, Arcade (FBNeo, MAME 2003 Plus), PICO-8 e TIC-80 (lista em `CartridgeNetplay.SUPPORTED_SYSTEMS`).
- Sem partida: **Criar partida**; as partidas do mesmo jogo achadas na rede ("Entrar na partida de <nome do celular>"); um campo para **digitar o endereço** do dono (quando o roteador bloqueia a busca).
- Numa partida: "Partida aberta: N de 4 jogando. Seu endereço: ..." (dono) ou "Você é o jogador N" (convidado), e **Sair da partida**.
- Avisos curtos na tela: partida criada, alguém entrou ou saiu, entrou como jogador N, conexão caiu, dessincronia, recusas (outro jogo, partida cheia, outra versão do Cartridge).
- **Saves:** o convidado joga o jogo do dono; depois que o jogo do dono chega e até fechar o jogo, nada é salvo no celular dele (save do jogo, salvamento automático, slots). Quem tentou entrar e foi recusado continua salvando normalmente. Durante a partida, carregar e reiniciar ficam bloqueados, e "Trocar disco" e "Configurações" somem do menu (mudariam o jogo num celular só). O Sega CD ficou de fora: a memória interna dele é um arquivo só para todos os jogos. Arcade: o recorde (hiscore) do convidado pode ficar com o do dono.

## Como funciona

```mermaid
sequenceDiagram
    participant D as Dono (jogador 1)
    participant C as Convidado (jogador 2 a 4)
    C->>D: HELLO (versão do protocolo, jogo)
    D->>C: WELCOME (vaga, quadro N, estado do jogo, save .srm)
    loop cada quadro f
        C->>D: INPUT (f + 4, botões e analógico)
        D->>C: FRAME (f, botões dos 4, quem está jogando)
    end
    D->>C: HASH (a cada 120 quadros, resumo da RAM do jogo)
    C-->>D: DESYNC (se o resumo for diferente)
```

- **Lockstep:** todos rodam o mesmo jogo, do mesmo estado, com os mesmos botões em cada quadro. Os botões de cada um valem 4 quadros depois de lidos (`DELAY`, uns 66 ms), tempo para chegarem pela rede. Um quadro só roda quando os botões de todos chegaram; se a rede atrasa, o jogo espera (aparece como "esperas" no log).
- **O dono é o centro:** só ele decide quem está em cada quadro e manda o quadro pronto. Por isso alguém pode entrar ou sair a qualquer hora sem dessincronizar os outros. Quando alguém entra, **todos** (o dono inclusive) recarregam o mesmo estado naquele quadro, porque o estado salvo de alguns núcleos não guarda tudo. Quem não responde por 60 s sai; o convidado que fica 60 s sem notícia do dono desiste e joga sozinho. Envios desistem depois de 4 s parados (a linha do jogo não pode travar). Sem convidados, o dono joga normalmente, sem o atraso de 4 quadros.
- **Mesmo jogo:** identificado por `console/título da base do libretro` (`CartridgeNetplay.gameId`), igual nos celulares mesmo com nomes de arquivo diferentes.
- **Conferência:** resumo (FNV-1a) da RAM do jogo (`RETRO_MEMORY_SYSTEM_RAM`; sem ela, do estado inteiro). Não se usa o estado inteiro porque o de alguns núcleos (Genesis Plus GX) guarda ponteiros e bytes de enchimento que mudam entre aparelhos.
- **Rede:** TCP na porta 55435, sem criptografia (só na rede local). Busca pelo NSD do Android: serviço `_cartridge._tcp` com o jogo no atributo `game`.
- **Botões:** os 16 botões do controle e os dois analógicos da porta 0 de cada aparelho (toque ou controle físico) viram a porta do jogador na partida. Toque na tela do jogo (ponteiro, DS) não passa.

## Onde está o código
| Parte | Arquivo |
|---|---|
| A partida (C++, sem Android) | `cartridge-libretrodroid/src/netplay.{h,cpp}` |
| Ligação com o motor (quadro, botões, JNI, Java) | `cartridge-libretrodroid/patches/0001-netplay.patch` |
| Compilação do motor | `cartridge-libretrodroid/compilar.sh`, ação `.github/actions/libretrodroid`, workflow `libretrodroid.yml` |
| Teste com 4 aparelhos simulados (CI) | `cartridge-libretrodroid/test/netplay_test.cpp`, `testar.sh` |
| Jogador de mentira (teste com um aparelho de verdade) | `cartridge-libretrodroid/test/jogador_simulado.py` |
| Estado, avisos, saves protegidos | `lemuroid-app/.../shared/game/netplay/CartridgeNetplay.kt`, `BaseGameScreenViewModel.kt` |
| Busca na rede | `lemuroid-app/.../shared/game/netplay/NetplayDiscovery.kt` |
| Tela do menu | `lemuroid-app/.../mobile/feature/gamemenu/GameMenuNetplayScreen.kt` |

O motor é o LibretroDroid (GPLv3) no commit fixo de `compilar.sh`, mais o código acima, publicado como `com.swordfish:libretrodroid:cartridge-N` (`deps.libretrodroid`). **Mudou o motor, suba o N** no `deps.kt` (o cache do CI usa o conteúdo da pasta, mas o Maven local do PC usa o número).

## Como testar
- **No CI:** `testar.sh` (4 aparelhos simulados, com ASan/UBSan e TSan), a cada push que mexa no motor.
- **Num aparelho só (emulador):** criar a partida pelo menu, `adb forward tcp:55435 tcp:55435` e `python jogador_simulado.py convidado 127.0.0.1 55435 "<jogo>" --estado estado.bin` (até 3 ao mesmo tempo; o `<jogo>` aparece no log `CartridgeNetplay`). Para o aparelho ser o convidado: `python jogador_simulado.py dono 55435 "<jogo>" estado.bin` no PC e, no emulador, digitar o endereço `10.0.2.2`.
- **Entre dois celulares (feito em 2026-12-30):** Galaxy M15 (dono) e Moto G35 (convidado), Mortal Kombat do Mega Drive, mesma rede Wi-Fi. A partida apareceu sozinha na lista do Moto; mais de 2 minutos juntos sem dessincronia. Ping entre os celulares: 4 a 5 ms (pior caso 11 ms); 60 quadros/s nos dois, sem esperas pela rede.
- **Atalho de teste (só na versão de desenvolvimento):** `adb shell setprop debug.cartridge.np host` (ou `guest:<ip>`) cria ou entra na partida ao abrir o jogo. **Limpe depois** (`setprop debug.cartridge.np ""`).

## Limites conhecidos
- 4 jogadores no Super Nintendo e no Mega Drive pedem o adaptador (Multitap; Team Player ou 4-Way Play), que tem de ser ligado em todos os aparelhos no mesmo quadro: ainda não feito. O N64 tem 4 controles sem adaptador.
- O jogo anda na velocidade do aparelho mais lento.
- Se a tela de um convidado apagar ou ele abrir o menu, a partida espera (até 60 s).
- Atraso: a margem fixa de 4 quadros (~67 ms, `DELAY` em `netplay.h`) vale para todos e se soma ao atraso normal da tela e do jogo. Numa rede de casa, 1 a 2 quadros bastariam (ver spec 0015, "Atraso").
- Pela internet fica para outra spec.
