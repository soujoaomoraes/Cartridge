# Spec 0018: Editar jogo (nome, capa e imagem do jogo)

**Status:** em andamento (botão, tela e imagem do jogo feitos; falta a pasta `_arte/jogos`, que entra na v1.4.0). **Criada:** 2027-01-01. **Atualizada:** 2027-01-01.

## O que é
Jogo que o banco do libretro não reconhece (tradução, hack, jogo caseiro) fica sem capa, e hoje não há como pôr uma. A tela "Editar jogo" do Lemuroid (`feature/editgame`: nome e capa da galeria, `CustomCoverManager`) ainda existe no app, mas ficou sem caminho desde o frontend único (spec 0011) e sem tradução ("Edit game"). O João pediu (2027-01-01) um botão **"Editar jogo"** para trocar o nome, a capa e a imagem do jogo, e uma forma de trocar várias de uma vez pelo PC.

## Casos de uso
- Como jogador, quero trocar a capa e a imagem de um jogo sem arte, escolhendo uma foto do celular.
- Como jogador, quero mudar o nome que aparece (ex.: "Fogo Vermelho" em vez do nome do arquivo).
- Como quem organiza a coleção no PC, quero pôr muitas capas de uma vez numa pasta, sem tocar jogo por jogo.

## Fora do escopo
- Baixar capas de outros sites (ScreenScraper, SteamGridDB etc.).
- Mudar o console do jogo ou juntar jogos.
- Editar as artes dos consoles (já existem: `_arte/<console>.png` e "Trocar fundo").

## Como vai funcionar
- **Botão "Editar jogo"** na tela de um jogo nos três temas (junto de Jogar e Favorito; com controle, no mesmo lugar das outras ações). Abre a tela de edição com três campos:
  - **Nome**: o que aparece no app (o arquivo não muda).
  - **Capa**: imagem pequena da fileira de jogos (galeria do Android, sem permissão).
  - **Imagem do jogo**: a grande, em tela cheia quando o jogo está em foco (hoje a tela de título do libretro, `LauncherArt`).
  - "Voltar ao original" para cada imagem.
- **Pasta `_arte/jogos/`** dentro da pasta de jogos, para trocar em massa: `<nome do arquivo do jogo, sem extensão>.png|jpg|jpeg|webp` = capa; `<nome>-tela.png|jpg|jpeg|webp` = imagem do jogo. Maiúsculas e minúsculas não importam. Mesma leitura da `_arte` dos consoles (spec 0003): poucas consultas ao provedor, sem uma por arquivo.
- **O que se escolhe no app vai para a pasta** (pedido do João, 2027-01-01): com permissão de escrita na pasta de jogos, "Salvar" grava a capa em `_arte/jogos/<nome>.<ext>` e a imagem do jogo em `<nome>-tela.<ext>` (cria `_arte` e `jogos` se faltarem; apaga a versão antiga do mesmo jogo com outra extensão). Assim a arte não some ao desinstalar o app, vai junto ao copiar a pasta e dá para ver no PC. "Voltar ao original" apaga o arquivo daquele jogo na pasta.
- **Permissão de escrita:** o Lemuroid pedia só leitura da pasta de jogos. A escolha da pasta passa a pedir leitura e escrita (também quando a pessoa escolhe a mesma pasta de novo). Sem escrita (quem escolheu a pasta numa versão antiga), a arte fica dentro do app, como antes, e a tela de edição avisa: "Para gravar na pasta `_arte/jogos`, escolha a pasta de jogos de novo em Configurações."
- **Ordem:** escolhido no app e guardado no app › arquivo da `_arte/jogos` › libretro › sem imagem (o mesmo modelo do fundo dos consoles, spec 0008). Imagem do jogo: escolhida no app › `<nome>-tela` › tela de título do libretro › a capa (a da pasta, se houver).
- **Onde vale:** nos três temas do launcher, na pesquisa e na tela de edição. Atalhos na tela inicial do Android e canais da TV continuam com a capa do banco (fora do escopo).
- **Cache:** ao gravar, o app tira a imagem antiga da memória do carregador de imagens; troca feita pelo PC aparece ao voltar ao app (a pasta é relida ao abrir o launcher).
- Reaproveitar a tela e o `CustomCoverManager` do Lemuroid (mudanças pequenas, marcadas `Cartridge`); a imagem do jogo escolhida no app fica em `filesDir`, como a capa (some se o app for desinstalado; a pasta `_arte/jogos` é a forma permanente).
- Sem custo e sem rede: tudo local.

## Passos
- [ ] Plano e testes da ordem das imagens (função pura).
- [x] Botão "Editar" nos três temas (PS5: junto de Jogar e Favoritar; Artflix e PS3: rodapé; controle: Select num jogo) e tela do Lemuroid traduzida (nome, desenvolvedor, escolher no banco de jogos, imagem da galeria, voltar ao original). A imagem escolhida vale como capa e como imagem grande (`LauncherArt` usa a própria capa quando ela não é do libretro).
- [ ] Imagem grande separada da capa.
- [ ] Pasta `_arte/jogos/`: leitura (ordem das imagens com teste), gravação do que se escolhe no app e permissão de escrita.
- [ ] Testar no emulador e no M15 (jogo sem capa: Fogo Vermelho/Folha Verdinha).
- [ ] Documentar (`docs/arquitetura/launcher.md`, ajuda do app).

## Histórico
- 2027-01-01: pedido do João durante o teste do cabo link (as traduções de Fire Red e Leaf Green não têm capa); nome "Editar jogo" e pasta para alteração em massa combinados com ele. Fica para depois do passo 2 da spec 0017.
- 2027-01-01: imagem do jogo separada da capa (PR da branch `cartridge/spec-0018-imagem-do-jogo`): na tela de edição, acima do nome, com "Voltar à imagem original"; guardada em `imagens-do-jogo/tela_<id>.<uuid>.<ext>` (pasta do app, sem mexer no banco); ordem no launcher: escolhida › tela de título do libretro › capa (`GameScreenArt`, `LauncherArt.bigArt(url, custom)`). Falta a pasta `_arte/jogos`.
- 2027-01-01: parte 1 feita (PR #114): a tela "Editar jogo" do Lemuroid aberta pelo tema (`LauncherActivity.editGame` abre o `MainActivity` com a rota `EDIT_GAME` e o jogo; ao fechar, volta ao tema). A edição sobrevive a uma nova leitura da pasta (o app só atualiza a hora dos jogos que já conhece). **Testada pelo João no Moto: deu certo.**
- 2027-01-01: decisão do João: o que se escolhe no app vira arquivo na `_arte/jogos` (não só fica dentro do app). Pasta entra antes da v1.4.0.
- 2027-01-01: pasta `_arte/jogos` feita (PR #123). Revisão independente achou e foi consertado: ícone de jogo Java (também `file:`) era tomado por capa escolhida no app (agora só a pasta `custom-covers` conta); a biblioteca percorria `_arte` e uma capa `Celeste.p8.png` viraria jogo de PICO-8 (a leitura da pasta de jogos agora pula `_arte`); GIF/HEIC eram gravados e nunca lidos (agora só PNG, JPEG e WebP vão para a pasta; os outros ficam no app); a imagem trocada com o mesmo nome continuava a antiga (o endereço leva a data do arquivo, `#v<data>`); uma falha ao gravar apagava a arte antiga (agora grava num `.parcial` e só então troca); sem permissão de escrita, a arte da pasta fica fixa na tela de edição. **Limites (beta):** a chave é o nome do arquivo sem extensão, então dois jogos com o mesmo nome em consoles diferentes (`Sonic.md` e `Sonic.sms`) dividem a arte; um jogo chamado `x-tela` tem a capa lida como imagem do jogo `x`; atalhos do Android e canais da TV continuam com a capa do banco; o destaque da arte grande do console só alterna entre jogos com capa no banco.
