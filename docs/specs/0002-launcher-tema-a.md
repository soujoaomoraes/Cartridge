# Spec 0002: Launcher em carrossel (tema A "Artflix") com paletas e Favoritos

**Status:** concluída (PR #1 no `master`). **Criada:** 2026-12-25. **Atualizada:** 2026-12-25.

## O que é
A tela inicial do Cartridge passa a ser um launcher de console, deitado (paisagem), inspirado no tema Artflix do ES-DE: arte grande no topo, nome do console num painel diagonal, fileira de consoles embaixo e navegação completa pelo controle. É o motivo do fork: abrir o app e sentir que ligou um videogame, no celular ou espelhado na TV com controle. Mockups aprovados: `.superpowers/brainstorm/*/content/carrossel-v2.html` (opção A) e `tema-a-cores.html` (paletas e Favoritos), locais e fora do git.

## Casos de uso
- Como João, quero abrir o app e escolher o console num carrossel grande, para jogar na TV com o controle sem tocar no celular.
- Como João, quero um bloco ★ Favoritos com os jogos marcados de todos os consoles, para chegar rápido nos que mais jogo.
- Como João, quero escolher a paleta (Claro, Escuro, Noite, Cor do console, Retrô) nas configurações.
- Como João, quero ainda acessar a biblioteca e as configurações antigas do Lemuroid a partir do launcher.

## Fora do escopo
- Modo em pé (retrato). O launcher trava em paisagem; as outras telas continuam como hoje.
- Temas B (PS5) e C (PS3 vertical): specs próprias depois. O seletor de tema só aparece quando houver mais de um.
- Download de artes estilizadas (Art Book Next, CC BY-NC-SA) e a pasta `ROMs/_arte/`: spec 0003.
- Mudanças no scanner, no banco (Room) ou nos núcleos. Também não mexe na interface de TV (Leanback) do Lemuroid.
- Vídeos, música de fundo e descanso de tela (o botão "Screensaver" do Artflix).

## Como vai funcionar

### Telas e navegação
O launcher é uma **Activity própria** (`LauncherActivity`), que vira a entrada `MAIN/LAUNCHER` do app, travada em paisagem no manifesto (`sensorLandscape`, com `configChanges` para não recriar). Assim ela não herda o `NavigationSuiteScaffold` nem o `handleTabInput` (L1/R1) do `MainActivity`, e o `MainActivity` quase não muda: Biblioteca, Pesquisar e Configurações abrem o `MainActivity` na rota certa. Atalhos, deep links e a interface de TV (Leanback) continuam como estão.

1. **Carrossel de consoles:** tela inicial da `LauncherActivity`, sem barras.
   - Topo: painel diagonal com o ícone e o nome do console (ex.: "SUPER NINTENDO", "Nintendo · 1990") e, à direita, a arte grande: tela de título de um jogo daquele console, que alterna a cada 4 s entre os jogos dele.
   - Embaixo: fileira horizontal de blocos (o selecionado fica na 2ª posição, maior e com borda na cor de destaque). Cada bloco mostra a tela de um jogo do console com uma camada na cor do console e o ícone por cima.
   - Barra de progresso (posição no carrossel) e rodapé: "N JOGOS" (ou "N FAVORITOS") + dicas de botão.
   - Cada bloco é um **MetaSystem** (`MetaSystemID`), igual ao agrupamento atual do app: Mega Drive com Sega CD, e um único Arcade (FBNeo + MAME2003+). Só aparecem os que têm jogos, em ordem alfabética do nome de exibição. **★ Favoritos** é sempre o primeiro bloco e some se não houver favoritos.
   - Biblioteca vazia (primeira vez): o launcher mostra uma mensagem curta e o botão "Escolher pasta de jogos", que abre o `MainActivity` (a Home atual cuida da escolha da pasta e da busca). Ao voltar, o launcher já mostra os consoles, porque os dados vêm de um Flow.
2. **Jogos do console** (segunda tela da `LauncherActivity`, recebendo o `MetaSystemID` ou `fav`): mesmo visual, com a arte grande = tela de título do jogo selecionado, nome e console/ano no painel, e embaixo uma fileira horizontal das capas (boxart) dos jogos em ordem alfabética.

### Controles
| Entrada | Carrossel de consoles | Jogos do console |
|---|---|---|
| ◀ ▶ (D-pad, analógico, setas, deslizar) | troca o console | troca o jogo |
| A / Enter / toque no bloco | abre os jogos do console | abre o jogo |
| B / Esc / voltar | fecha o app (padrão do Android) | volta ao carrossel |
| Y | Surpresa: jogo aleatório da biblioteca | Surpresa: jogo aleatório do console |
| X | — | marca/desmarca favorito (★ no rodapé) |
| ☰ Start/Menu / toque no ícone ☰ | abre o menu: Biblioteca, Pesquisar, Configurações, Sobre (o diálogo de ajuda que já existe, com os créditos) | idem |

"Biblioteca" leva à tela Home atual do Lemuroid (com a barra inferior de sempre). Voltar dessas telas retorna ao launcher.

### Dados (sem mudar o banco)
- Consoles e contagens: `GameDao.selectSystemsWithCount()` (Flow). Nome: `GameSystem.titleResId` (já traduzido). Fabricante, ano e cor de cada console: tabela nova do launcher, indexada por `SystemID`; console fora da tabela usa cinza e não mostra a linha "fabricante · ano".
- Jogos: as consultas atuais são `PagingSource`, que não servem para sortear o jogo do Y, alternar a arte e escolher a imagem de cada bloco. Entra uma consulta nova só de leitura no `GameDao`, `selectAllFlow(): Flow<List<Game>>`, e o launcher agrupa em memória por MetaSystem e favoritos (bibliotecas pessoais têm centenas a poucos milhares de jogos). Sem migração do banco.
- Abrir jogo: mesmo caminho do app hoje (`GameInteractor.onGamePlay`). Favoritar: `GameInteractor.onFavoriteToggle`.
- Imagens: a capa vem de `Game.coverFrontUrl`. Quando é uma URL do libretro (`thumbnails.libretro.com/.../Named_Boxarts/...`), a tela de título e a tela de jogo saem da mesma URL trocando a pasta para `Named_Titles` e `Named_Snaps`. Quando é uma imagem escolhida pela pessoa (`file:`/`content:`), a arte grande e o bloco usam essa capa mesmo; quando é nula, gradiente. O `LibretroThumbnailInterceptor` passa a aceitar essas duas pastas (hoje só aceita `Named_Boxarts`). Sem imagem: gradiente na cor do console. Pixel art escalada sem suavização (filtro "nearest").
- Ícones dos consoles: os vetores brancos que o próprio app já tem por MetaSystem (`MetaSystemID.imageResId`, GPL, do Lemuroid), pintados com a cor do texto nas paletas claras. Favoritos usa uma estrela. Nada de ativos externos nesta entrega.

### Paletas
Cinco paletas com estes tons (do mockup): Claro (`#f4f4f6`, destaque `#2ec4e6`), Escuro (`#16171c`/`#1d1f26`, destaque `#ff4d6d`), Noite (`#0b1633`/`#0f1f47`, destaque `#ffd166`), Cor do console (fundo e painel na cor de cada console, texto branco) e Retrô (`#e8dcc4`/`#efe5d0`, destaque `#c0392b`). Padrão: Cor do console (mudado a pedido do João depois do teste; era Claro). Escolha em Configurações > Geral > "Paleta do launcher", gravada nas preferências do app. Cada console tem uma cor definida numa tabela do launcher.

### Arquitetura
- Código novo em `lemuroid-app/.../app/mobile/feature/launcher/`, sem renomear nada do Lemuroid. A `LauncherActivity` segue o padrão de injeção de dependências das outras Activities (registro no módulo Dagger do app).
- `LauncherViewModel`: estado puro (lista de blocos, índice selecionado, jogo em destaque, paleta), sem depender de Compose. A lógica de navegação e montagem da lista fica em funções puras testáveis.
- `LauncherTheme`: interface com uma implementação `ArtflixTheme` que só desenha. Os temas B e C serão outras implementações, reaproveitando o ViewModel e os controles.
- Orientação: fixada no manifesto da `LauncherActivity`; as outras telas seguem livres.
- Uma função `@Preview` para cada paleta, para conferir no VS Code com a extensão Compose Preview.

### Riscos
- **Imagens grandes e RAM:** carregar as artes com o tamanho de exibição (Coil, já usado no app) e no máximo 7 blocos montados de cada vez.
- **Foco e controle:** o Compose tem foco por D-pad, mas pode conflitar com o tratamento de teclas do `MainActivity` (`handleTabInput`). O launcher trata as teclas dele e não deixa vazar.
- **Nomes do libretro:** tela de título ou de jogo podem não existir para alguns jogos (404). Nesse caso usa a capa e, por fim, o gradiente.

## Passos
- [x] Tabela de fabricante, ano e cor por console
- [x] Interceptor aceitando `Named_Titles` e `Named_Snaps`, mais a função que deriva as URLs (com teste)
- [x] Lógica pura do carrossel (lista, Favoritos primeiro, consoles vazios fora, navegação circular), com testes
- [x] `LauncherViewModel` ligado ao banco
- [x] Tela de consoles (tema Artflix), com previews das 5 paletas
- [x] Tela de jogos do console
- [x] Controles (D-pad, A, B, X, Y, Menu) e menu ☰
- [x] `LauncherActivity` como entrada do app, paisagem, biblioteca vazia, menu ☰ abrindo o `MainActivity`
- [x] Paleta nas Configurações
- [x] Teste no emulador com os 10 jogos (prints guardados só no notebook: têm capas de jogos, que não vão para o repositório público)

## Histórico
- 2026-12-25: João escolheu o estilo Artflix (prints do ES-DE), aprovou as 5 paletas e o bloco Favoritos, decidiu só paisagem por enquanto e deixou as decisões técnicas comigo. B (PS5) e C (PS3, com consoles na vertical) virão depois, selecionáveis nas configurações.
- 2026-12-25: revisão independente da spec contra o código. Decidido: blocos por MetaSystem, Voltar fecha o app, launcher em Activity própria (evita scaffold, L1/R1 e recriação ao girar), "Sobre" = diálogo de ajuda existente, capa personalizada usada direto, duas consultas novas sem paginação.
- 2026-12-25: no plano, trocados os ícones do RetroArch pelos vetores do próprio app (já cobrem todos os consoles, sem licença extra) e as duas consultas por uma só (`selectAllFlow`). Plano: `docs/superpowers/plans/2026-12-25-launcher-tema-a.md`.
- 2026-12-25: implementado em 7 tarefas no branch `cartridge/launcher-tema-a` (PR #1). 31 testes JUnit (URLs de arte, blocos, paletas, estado). Roteiro no emulador `Cartridge_Leve` aprovado nos 7 passos: carrossel com 3 consoles sem repetir, ★ Favoritos aparece primeiro e some ao desmarcar o último (sem fechar o app), jogo de GBA abre e volta ao launcher, menu ☰ abre Biblioteca/Configurações/Sobre, paleta Noite aplicada ao voltar, Esc fecha o app.
- 2026-12-25: decisões na execução: medidas do mockup escalam pela altura da tela (o emulador deitado tem ~360 dp, o mockup 540 dp); com até 6 blocos a fileira fica parada e só o destaque anda; teclas tratadas na Activity; tela cheia ocupando o recorte da câmera; a 1ª seta era engolida pelo Android ao sair do modo de toque (corrigido dando foco à tela); Configurações/Pesquisar abertas pelo menu voltam direto ao launcher; capas na tela de jogos com filtro suave (só telas de título e de jogo ficam sem suavização). Previews não renderizados por linha de comando: conferir no VS Code (Compose Preview).
- 2026-12-25: revisão independente do branch inteiro. Corrigido: o launcher agora fica "ocupado" durante busca de jogos, download de núcleos e save sync (igual à biblioteca, evita abrir jogo sem núcleo); tela de título ou de jogo inexistente (404) cai na capa e depois no gradiente; girar a tela nas Configurações abertas pelo menu não volta mais à raiz; botão A na biblioteca vazia abre a escolha de pasta; a imagem de cada bloco da fileira ficou fixa (só a arte grande alterna), para gastar menos dados.
- 2026-12-25: João testou no emulador e pediu: paleta padrão = Cor do console; tirar a sobra escura à esquerda (o painel agora vai até a borda, por baixo da câmera); um jeito visível de entrar nas Configurações (botão ⚙ AJUSTES no rodapé e botão Select do controle). Toque conferido: tocar seleciona, tocar de novo abre, arrastar troca.
- 2026-12-25: João aprovou ("funcionou muito bem") e autorizou o merge do PR #1 no `master`. Spec concluída.
