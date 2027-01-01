# cartridge-libretrodroid

Mudanças do Cartridge no [LibretroDroid](https://github.com/Swordfish90/LibretroDroid), o motor que roda os jogos (de Filippo Scognamiglio, GPLv3). O motor não é copiado para cá: `compilar.sh` baixa o commit fixo, junta os arquivos abaixo e compila no GitHub Actions.

- `src/netplay.{h,cpp}`: jogar com amigos na mesma rede, até 4 jogadores ("lockstep"). Não depende do Android.
- `patches/0001-netplay.patch`: liga a partida ao motor (quadro em `step`, leitura de botões, ponte JNI e Java: `netplayHost`, `netplayJoin`, `netplayStop`, `netplayInfo`).
- `patches/0002-gravar-partida.patch`: gravação dos botões de uma partida para a ferramenta de teste.
- `patches/0003-cabo-entrada.patch` (spec 0017): `netplayJoinWithEntry` (o convidado leva o próprio jogo), `caboLoad`/`caboDump` (chamadas diretas ao núcleo do cabo, `LibretroDroidSession.caboLoad`/`caboDump`, rodam no quadro).
- `test/netplay_test.cpp` e `testar.sh`: teste com 4 aparelhos simulados, roda no CI.
- `test/jogador_simulado.py`: jogador de mentira (convidado ou dono) para testar um aparelho de verdade.

Como funciona e como testar: [`docs/arquitetura/jogar-com-amigos.md`](../docs/arquitetura/jogar-com-amigos.md). A versão publicada (`cartridge-N`) está em `deps.libretrodroid`; mudou algo aqui, suba o N.
