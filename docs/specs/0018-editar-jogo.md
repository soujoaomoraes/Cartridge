# Spec 0018: Editar jogo (nome, capa e imagem do jogo)

**Status:** a fazer (depois do passo 2 da spec 0017). **Criada:** 2027-01-01. **Atualizada:** 2027-01-01.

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
- **Pasta `_arte/jogos/`** dentro da pasta de jogos, para trocar em massa: `<nome do arquivo do jogo>.png|jpg|webp` = capa; `<nome do arquivo>-tela.png|jpg|webp` = imagem do jogo. Mesma leitura da `_arte` dos consoles (spec 0003).
- **Ordem:** escolhido no app › arquivo da `_arte/jogos` › libretro › sem imagem (o mesmo modelo do fundo dos consoles, spec 0008).
- Reaproveitar a tela e o `CustomCoverManager` do Lemuroid (mudanças pequenas, marcadas `Cartridge`); a imagem do jogo escolhida no app fica em `filesDir`, como a capa (some se o app for desinstalado; a pasta `_arte/jogos` é a forma permanente).
- Sem custo e sem rede: tudo local.

## Passos
- [ ] Plano e testes da ordem das imagens (função pura).
- [ ] Botão "Editar jogo" nos três temas e tela traduzida (nome, capa, imagem do jogo, voltar ao original).
- [ ] Pasta `_arte/jogos/`.
- [ ] Testar no emulador e no M15 (jogo sem capa: Fogo Vermelho/Folha Verdinha).
- [ ] Documentar (`docs/arquitetura/launcher.md`, ajuda do app).

## Histórico
- 2027-01-01: pedido do João durante o teste do cabo link (as traduções de Fire Red e Leaf Green não têm capa); nome "Editar jogo" e pasta para alteração em massa combinados com ele. Fica para depois do passo 2 da spec 0017.
