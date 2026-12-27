# Spec 0011: Os temas viram o frontend único do app

**Status:** em implementação (2026-12-27), um PR por passo. Nasceu do primeiro teste do João no celular dele (Galaxy M15), com o build de teste instalado pelo Wi-Fi. O João deu o OK para implementar em 2026-12-27 ("pode continuar o projeto").

## O que é
Os temas do launcher (Artflix, PS5, PS3) são o frontend do Cartridge. A interface antiga do Lemuroid (Início, Sistemas, Favoritos, Pesquisar, com a barra de baixo) **não deve mais abrir**. Das telas antigas fica só a de **Configurações** ("só as configurações que mantemos, por detalhes"). Junto vêm os ajustes que o João pediu depois de usar no celular.

## Casos de uso
- Como João, escolho a pasta de jogos e continuo no tema, sem cair na tela antiga.
- Como João, pesquiso um jogo de dentro do tema e vou direto para ele.
- Como João, vejo um fundo bonito em todos os temas: wallpaper estilizado nos consoles e a tela de título do jogo escolhido.
- Como João, sem controle conectado, vejo só botões de toque; com controle, vejo as dicas dos botões.

## Decisões do João (2026-12-27)
1. **Tela antiga não existe mais.** Hoje o botão "Escolher pasta de jogos" do launcher abre a `MainActivity` (`LauncherActivity.openLibrary(ROUTE_HOME)`), e a pessoa fica presa na tela "Sistemas". O launcher deve abrir o seletor de pasta direto (`StorageFrameworkPickerLauncher`) e voltar para o tema.
2. **Menu ☰ sai.** "Biblioteca" e "Pesquisar" não precisam existir. "Trocar fundo deste console" vai para as **Configurações**, onde a pessoa escolhe o console. O **Sobre** também vai para as Configurações.
3. **Pesquisa dentro de cada tema:** uma 🔍 ao lado da ⚙ nos três temas. Abre uma busca por cima do tema, nas cores da Paleta, com o teclado do Android. Os resultados aparecem enquanto a pessoa digita (capa, nome, console; todos os consoles). Escolher um resultado leva ao jogo no tema (abre o console dele com o jogo selecionado).
4. **Fundos iguais ao PS5 em todos os temas** ("o do PS5 é meu favorito"). Foco nos consoles: wallpaper estilizado do console (Epic Noir ou o escolhido pela pessoa). Foco nos jogos: tela de título do jogo escolhido (`LauncherArt.bigArt`).
   - **Artflix:** hoje usa a tela de título de um jogo do console como fundo, trocando com o tempo (`featuredGame(block, state.tick)`). Deve usar o wallpaper do console, **parado** ("a arte não precisa ficar mudando").
   - **PS3:** hoje fica sempre no wallpaper do console. Deve trocar para a tela de título do jogo escolhido, como o PS5.
5. **Capa do jogo sempre nas miniaturas.** Hoje o Artflix usa a tela de jogo (`LauncherArt.tileArt`) e o PS3 a tela de título nas miniaturas. Passam a usar a capa (`LauncherArt.cover`).
   - Origem das imagens: libretro-thumbnails (capa `Named_Boxarts`, tela de título `Named_Titles`, tela de jogo `Named_Snaps`), pelo nome que o LibretroDB acha para a ROM.
6. **Favoritos com arte própria, pronta.** Ilustração original do Cartridge, um personagem por tipo de jogo: estudante de anime/visual novel, lutadora, mascote raposa de plataforma, mago de RPG, piloto espacial e robozinho, com uma estrela dourada, cidade synthwave e chão de grade neon. Gerada pelo João no Gemini com o prompt de `docs/referencias/arte-favoritos-prompt.md`. Arquivos em `docs/referencias/arte-favoritos/`: `favoritos-deitado.png` (1344x756) e `favoritos-em-pe.png` (756x1344). Vai **dentro do APK** (personagens fictícios, sem direitos de terceiros) como wallpaper do bloco ★ Favoritos nos três temas; o lado esquerdo da deitada é escuro e vazio para o texto.
   - Recusados no caminho: artes `auto-favorites` do Epic Noir/Art Book Next, mosaico ou leque de capas, personagens em pixel art (cavaleira, robô e gosminha) e uma primeira imagem do Gemini com elementos que lembravam jogos famosos.
7. **Ícone próprio do app: D1.** O atual parece o do Lemuroid. O novo é um cartucho em pixel art claro (`#f6efff`) com tela roxa (`#3a1d7a`) e pixels vermelhos (`#ff4d63`), sobre degradê diagonal de roxo `#5a2fc2` para vermelho `#e0303f`. O desenho (SVG, grade de 8 px em 132x132) está no fim de `.superpowers/brainstorm/favoritos-icone/content/previa4.html` (fora do git). Fazer o ícone adaptável do Android (frente + fundo) e o ícone redondo.
8. **Dicas de botão só com controle** (confirmado pelo João). Sem controle conectado, as dicas de controle (A ABRIR, B VOLTAR, X FAVORITO, Y SURPRESA) somem e ficam **só os botões de toque** (Jogar, ★ Favoritar, Surpresa, 🔍 e ⚙). Com controle, aparecem as dicas, inclusive **qual botão abre as Configurações**. A troca é automática ao conectar ou desconectar. Base: `InputDeviceManager.getGamePadsObservable()`. Os botões de toque já funcionam ("clicar nos botões de favorito, surpresa e jogar também funcionam").
   - Dentro do jogo nada muda: o Lemuroid já esconde os botões de toque com controle (`GameViewModelTouchControls.isTouchControllerVisible`). O João viu os botões de toque no jogo sem controle, o que está certo.
9. **Arrastar no Artflix** (esquerda/direita, nos consoles e nos jogos) não ficou bom. Investigar no celular dele, pelo Wi-Fi.
10. **Lista de consoles no GitHub:** o README deve listar em português os consoles que o Cartridge roda, a pasta de cada um e se precisa de BIOS. Hoje só tem a lista original do Lemuroid, em inglês.
11. **Núcleos:** não há escolha automática; cada console tem um padrão e a troca é em Configurações › Alterar Núcleos (vale para o console todo). O João achou bom e quer deixar assim.
12. **Fliperama: um bloco só "Arcade"** (resposta do João em 2026-12-27: "juntar em um bloco só chamado arcade"). Hoje são dois "consoles": FBNeo (pasta `fbneo`, nome "Arcade", 35 jogos no celular dele) e MAME 2003-Plus (pasta `mame2003plus`). O João não sabia que eram dois e quer que apareçam como **Arcade**. Recomendação feita: **um bloco só "Arcade"** no launcher juntando os dois, cada jogo abrindo no seu núcleo. O romset decide se o jogo roda (ROM do MAME quase nunca abre no FBNeo e vice-versa).

## Fora do escopo
- Trocar a tela de Configurações do Lemuroid (ela continua; só recebe "Fundo dos consoles" e "Sobre").
- Novos temas (ideias guardadas: "estilo Switch" e "CRT retrô").
- Escolha automática de núcleo por jogo.

## Passos (um PR por item, cada um com testes e conferido no emulador e no celular)
- [x] 1. Frontend único: pasta escolhida no launcher, sem `MainActivity` (decisão 1); tirar o ☰; "Fundo dos consoles" e "Sobre" nas Configurações (2).
- [x] 2. Pesquisa no tema (3).
- [x] 3. Fundos como o PS5 e capas nas miniaturas, no Artflix e no PS3 (4, 5).
- [ ] 4. Arte dos Favoritos nos três temas (6).
- [ ] 5. Dicas de botão só com controle, botões de toque sem controle (8).
- [ ] 6. Arrastar no Artflix (9).
- [ ] 7. Ícone D1 (7).
- [ ] 8. README com a lista de consoles (10).
- [ ] 9. Bloco "Arcade" único (12, aprovado).

## Histórico
- 2026-12-27: criada com o feedback do primeiro teste no celular. Prévias (fora do git) em `.superpowers/brainstorm/favoritos-icone/content/` (`previa.html` a `previa5.html`).
- 2026-12-27: o João escolheu o ícone D1, aprovou a ideia de um personagem por tipo de jogo e gerou a arte dos Favoritos no Gemini (deitada e em pé, guardadas em `docs/referencias/arte-favoritos/`). Confirmou as dicas de botão só com controle e pediu a lista de consoles no README. Spec fechada para implementar.
- 2026-12-27: o João aprovou o bloco único "Arcade" e liberou a implementação. **Passo 1 feito:** "Escolher pasta de jogos" abre o seletor do Android direto e volta ao tema; o ☰ saiu dos três temas; Start, Select e Menu abrem as Configurações; a `MainActivity` aberta pelo launcher mostra só as Configurações, sem a barra de abas; grupo novo **Cartridge** nas Configurações com "Fundo dos consoles" (lista de consoles com a miniatura do fundo atual; tocar escolhe na galeria, "Restaurar" volta ao padrão) e "Sobre o Cartridge". 150 testes. Testado no emulador (troca e restauração de fundo, Sobre, voltar cai no tema, biblioteca vazia › pasta › tema cheio); no celular, falta (a depuração sem fio estava desligada). Revisão independente: (1) depois de escolher a pasta, nada mostrava que a indexação estava rodando, e a tela vazia não tinha saída por toque. Corrigido: a tela vazia dos três temas mostra "Procurando jogos…" durante a indexação (`LauncherState.scanning`, de `PendingOperationsMonitor`) e um botão "Configurações" (`LauncherEmpty.kt`); 154 testes. (2) "Fundo dos consoles" ainda não muda nada no Artflix, que não usa wallpaper: resolve no passo 3.
- 2026-12-27: **passo 2 feito.** 🔍 ao lado da ⚙ nos três temas (no Artflix, "PESQUISAR" no rodapé). Abre `LauncherSearchOverlay` por cima do tema, nas cores da Paleta, com o teclado aberto. A busca (`LauncherSearch`) é na memória do launcher, sem ir ao banco: ignora maiúsculas e acentos, mostra primeiro os nomes que começam com o texto e depois os que o contêm, até 40 resultados, sem repetir os Favoritos. Escolher um resultado abre o console com o jogo selecionado (`LauncherState.jumpTo`); "Pesquisar" no teclado escolhe o primeiro; voltar ou ✕ fecha. 162 testes. Testado no emulador no Artflix e no PS5. Achado para o passo 6: no Artflix, com até 7 jogos a fileira não anda, e em pé o 4º jogo selecionado fica fora da tela (vale para setas, arraste e pesquisa).
  - Revisão independente do passo 2: com o controle, o foco podia ir para os botões do tema escondidos por baixo da pesquisa (corrigido: o tema sai do foco com a pesquisa aberta, e o fundo da pesquisa não recebe foco); se o jogo escolhido sumiu da biblioteca, `jumpTo` não muda nada. 163 testes; setas e Enter conferidos no emulador.
- 2026-12-27: **passo 3 feito.** Os três temas usam o wallpaper do console (`usesWallpapers` para todos), então o Artflix também baixa os do Epic Noir e "Fundo dos consoles" passa a valer nele. Artflix: o fundo dos consoles é o wallpaper, parado; sem wallpaper, a tela de título do primeiro jogo com capa, também parada. PS3: com o foco nos jogos, o fundo é a tela de título do jogo escolhido, sob o véu da Paleta; a coluna usa as capas. As miniaturas de jogo do Artflix e do PS5 já usavam a capa. **Decisão minha:** os blocos de console do Artflix ficam com a tela de jogo. Com a capa, a imagem saía cortada e o nome do console aparecia de lado (visto no emulador). Esses blocos não são miniaturas de jogo. Para o João olhar: em pé, no PS3, a tela de título de um jogo de GBA (240×160) fica muito ampliada e pixelada no fundo (o véu mantém o texto legível). 163 testes; testado no emulador (Artflix consoles, PS3 jogos).
  - Revisão independente do passo 3. No PS3, se a imagem do jogo faltasse (sem rede ou sem capa), o wallpaper sumia. Corrigido: o wallpaper fica sempre por baixo, e a transição entre jogos agora faz o fade de verdade. **Aviso de dados:** quem usa o Artflix passa a baixar sozinho os wallpapers do Epic Noir (um JPEG por console, alguns MB cada), como já acontecia no PS5, inclusive em dados móveis.
