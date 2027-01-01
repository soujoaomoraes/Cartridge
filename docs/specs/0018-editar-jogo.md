# Spec 0018: Capa e imagem do jogo pela pasta (sem "Editar jogo")

**Status:** feita (PRs #125 a #129; entra na v1.4.0, como beta). **Criada:** 2027-01-01. **Atualizada:** 2027-01-01.

## O que é
Jogo que o banco do libretro não reconhece (tradução, hack, jogo caseiro, PICO-8, Java) fica sem capa. O primeiro desenho foi um botão "Editar jogo" (nome, capa e imagem pela galeria) e uma pasta `_arte/jogos`. O João mudou de ideia (2027-01-01): como outros frontends, a arte fica **junto do jogo**. Cada jogo na própria pasta, com `capa.png` e `tela.png` do lado (ou dentro do zip). Assim a arte "anda" com o jogo: quem copia a pasta ou o zip leva tudo, e o app não precisa de tela de edição.

## Casos de uso
- Como jogador, quero pôr a capa e a imagem de um jogo só colocando `capa.png` e `tela.png` na pasta dele.
- Como quem guarda os jogos em zip, quero que a capa dentro do zip apareça sem fazer nada.
- Como quem tem jogos de Neo Geo no MAME 2003-Plus, quero o `neogeo.zip` uma vez só, na pasta `bios`, mesmo com um jogo por pasta.

## Fora do escopo
- Trocar nome, capa ou imagem pelo app (o botão "Editar jogo" sai; o nome vem do libretro ou do arquivo).
- Gravar qualquer coisa dentro do zip ou na pasta de jogos (o app só lê).
- Save dentro do zip: o save muda toda hora; fica no app e vai para o Google Drive.
- Baixar capas de outros sites.

## Como vai funcionar
- **Nomes aceitos** (maiúsculas tanto faz; `.png`, `.jpg`, `.jpeg` ou `.webp`):
  - capa (fileira de jogos): `capa` ou `cover`;
  - imagem do jogo (a grande, em tela cheia): `tela` ou `screen`.
- **Onde:** na pasta do arquivo do jogo, **quando ela tem um jogo só** (uma pasta de console com vários jogos não "empresta" a mesma capa para todos; jogo de vários arquivos, como `.cue`/`.bin`/`.m3u`, conta como um). Ou dentro do zip do jogo (o app já abre zip com um jogo; a ROM é o arquivo grande, as imagens são pequenas).
- **Ordem da capa:** pasta › dentro do zip › libretro (como hoje) › sem capa. **Imagem do jogo:** pasta › zip › tela de título do libretro › a capa.
- Os jogos continuam dentro da pasta do console (`Jogos/gba/Pokemon Fire Red/...`): quando o arquivo sozinho não diz o console, o app olha o nome do console no caminho.
- `.png` solto não vira jogo (o PICO-8 só aceita `.p8.png`).
- O app lê as pastas (e só o índice dos zips) quando a lista de jogos muda e guarda o resultado; trocar uma imagem pelo PC vale na próxima vez que o app abrir do zero. Imagem de dentro do zip é copiada uma vez para o cache do app (`arte-dos-zips`).
- Na busca de jogos, `capa`/`tela` dentro do zip não contam no tamanho do jogo (o Lemuroid só vê o zip como "um jogo" quando a ROM é 90% dele; sem isso, um jogo pequeno com uma capa grande sumiria da lista).
- **Limites (beta):** pasta com dois cartuchos de PICO-8 (multicart) ou discos sem `.m3u` conta como vários jogos e fica sem arte; o destaque do Artflix e os atalhos do Android ainda usam só a capa do libretro; no MAME 2003-Plus, um clone de romset "split" ainda precisa do jogo-pai na mesma pasta (só o `neogeo.zip` é resolvido).
- **Sai:** botão "Editar jogo" (três temas, Select no controle, rota `EDIT_GAME`), imagem do jogo escolhida pela galeria (`GameScreenArt`, `imagens-do-jogo/`). A pasta `_arte/jogos` do PR #123 não entra (PR fechado sem merge). A tela do Lemuroid (`feature/editgame`) continua no código, sem caminho, para não mexer nos arquivos do Lemuroid.
- **`neogeo.zip` no MAME 2003-Plus:** esse núcleo só procura a BIOS na pasta do jogo (o `libretro_content_path`; a pasta de sistema não serve para ROMs). O app já abre os jogos de uma cópia numa pasta interna por console (`GameCacheUtils`). Antes de abrir um jogo do MAME 2003-Plus, o app copia o `neogeo.zip` da pasta de sistema (vindo da pasta `bios`) para essa pasta interna, ao lado da cópia do jogo. O `neogeo.zip` passa a ser BIOS em qualquer pasta (como no FBNeo), e acaba o "abrir o `neogeo.zip` uma vez".

## Passos
- [x] Botão "Editar" nos três temas e tela do Lemuroid traduzida (PR #114) e imagem do jogo separada (PR #117): **serão desfeitos** pelo redesenho.
- [x] Plano e testes: nomes aceitos, pasta com um jogo só, ordem das imagens, `neogeo.zip` como BIOS no MAME.
- [x] Ler `capa`/`tela` da pasta do jogo e de dentro do zip.
- [x] Tirar o botão "Editar jogo" e a imagem pela galeria.
- [x] `neogeo.zip` da pasta `bios` copiado para a pasta interna do MAME 2003-Plus.
- [x] Testar no emulador e no celular (Fogo Vermelho/Folha Verdinha com `capa.png`; um zip com capa).
- [x] Documentar (`docs/arquitetura/launcher.md`, `nucleos.md`, README e ajuda do app).

## Histórico
- 2027-01-01: pedido do João durante o teste do cabo link (as traduções de Fire Red e Leaf Green não têm capa); nome "Editar jogo" e pasta para alteração em massa combinados com ele.
- 2027-01-01: parte 1 feita (PR #114): a tela "Editar jogo" do Lemuroid aberta pelo tema. Testada pelo João no Moto.
- 2027-01-01: imagem do jogo separada da capa (PR #117, `GameScreenArt`).
- 2027-01-01: pasta `_arte/jogos` feita no PR #123 (o app grava nela o que se escolhe na tela; testes e revisão ok), mas não testada pelo João.
- 2027-01-01: **redesenho pelo João:** a arte fica junto do jogo, com `capa` e `tela` na pasta de cada jogo ou dentro do zip, também em inglês (`cover`, `screen`); sem botão Editar; o PR #123 é fechado sem merge. Pediu também o `neogeo.zip` como BIOS no MAME 2003-Plus, como já é no FBNeo. Pesquisa: o MAME 2003-Plus só procura BIOS e jogo-pai na pasta do jogo (`src/fileio.c`, `osd_get_path` usa só o `libretro_content_path`; documentação do núcleo: "place the BIOS in the same directory as the game romset").
- 2027-01-01: feito no PR #125 (`GameFolderArt`, `GameArtFiles`, `CartridgeBios.placeBesideGame`). Revisão independente: imagem dentro do zip fazia jogo pequeno sumir da lista (agora descontada no `DocumentFileParser`); o zip era descompactado inteiro (agora só o índice, via `ZipFile` no `/proc/self/fd`); releitura a cada volta ao launcher (agora só quando a lista de jogos muda); `neogeo.zip` só copiado para a pasta interna do app; id sem caminho (Downloads) não conta como pasta.
- 2027-01-01: teste no M15: Pokémon Unbound numa pasta própria com `capa.jpg` e `tela.png` (ok); `neogeo.zip` movido para `bios` e Metal Slug no MAME 2003-Plus abriu. O teste achou um erro do PR #124 (o jogo fechava ao abrir: `reconnectOrigin` lido no `init` antes de existir), consertado no PR #127.
- 2027-01-01: PICO-8: o próprio `.p8.png` vira a capa (PR #126); etiqueta de uma cor só (cartucho convertido) mostra o nome (PR #128, escolha do João); jogo de vários cartuchos numa pasta aparece uma vez só (PR #129, pedido do João: Poom aparecia 30 vezes). As etiquetas dos 6 jogos convertidos do João (Ascent, Birds with Guns, High Stakes, Moss Moss, Praxis Fighter X, PWR) foram refeitas no PC com uma foto da tela de cada jogo, sem mexer nos dados do jogo (originais em `Downloads/PICO-8/backup-sem-etiqueta`).
- 2027-01-01: João preferiu manter "Sega Genesis" como nome do console (é o nome do Lemuroid).
