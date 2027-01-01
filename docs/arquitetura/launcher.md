# Launcher (tela inicial)

Como a tela inicial do Cartridge funciona hoje. Decisões e histórico: [spec 0002](../specs/0002-launcher-tema-a.md) (tema A), [0003](../specs/0003-artes-art-book-next.md) (artes) e [0004](../specs/0004-tema-b-ps5.md) (tema B).

## Visão geral

A entrada do app (`MAIN/LAUNCHER`) é a `LauncherActivity`, que segue a rotação do aparelho (`fullUser`: respeita a trava de rotação) e fica em tela cheia. Ela mostra duas telas:

1. **Consoles:** carrossel de blocos, um por console com jogos (agrupados por `MetaSystemID`: Mega Drive inclui Sega CD; Arcade junta FBNeo e MAME), em ordem alfabética do nome exibido. O bloco **★ Favoritos** vem primeiro e só existe se houver favorito.
2. **Jogos:** as capas do bloco aberto, em ordem alfabética.

Há dois temas, escolhidos em Configurações › Geral › **Tema do launcher** (`launcher_theme`): **Artflix** (A, padrão) e **Estilo PS5** (B). Os dois usam o mesmo estado e as mesmas teclas; só muda o desenho.

Os temas são o frontend único (spec 0011). Da biblioteca original do Lemuroid (`MainActivity`) só abrem as **Configurações**, pela ⚙ ou por Start/Select, e sem a barra de abas (`settingsOnly`): Início, Favoritos, Pesquisar e Sistemas não aparecem. "Escolher pasta de jogos" abre o seletor do Android direto (`StorageFrameworkPickerLauncher`) e volta ao tema. Nas Configurações, o grupo **Cartridge** (`CartridgeSettings.kt`) tem "Fundo dos consoles" e "Sobre o Cartridge" (ajuda e créditos).

## Arquivos

Tudo em `lemuroid-app/src/main/java/com/swordfish/lemuroid/app/mobile/feature/launcher/`:

| Arquivo | Papel |
|---|---|
| `LauncherActivity.kt` | Entrada do app. Teclas do controle (`dispatchKeyEvent`), voltar, escolher pasta, abrir as Configurações, abrir jogo (`GameInteractor`), módulo Dagger. |
| `LauncherViewModel.kt` | `LauncherState` + ações (`moveSystem`, `openSelected`, `closeBlock`, `moveGame`, `surpriseGame`...). Junta `GameDao.selectAllFlow()` com a paleta e incrementa `tick` a cada 4 s. |
| `LauncherCarousel.kt` | Funções puras: `buildBlocks`, `reselect`, `wrap`, `visibleTiles`, `featuredGame`, `surprise`. |
| `LauncherSystems.kt` | Fabricante, ano e cor de cada `MetaSystemID`. |
| `LauncherArt.kt` | Deriva tela de título (`Named_Titles`) e tela de jogo (`Named_Snaps`) da URL da capa do libretro. Capa da pessoa (`file:`/`content:`) fica igual. |
| `LauncherNavigation.kt` | O que cada seta faz conforme o tema (jogos em fileira ou em coluna) e o foco. |
| `ChosenWallpapers.kt` | Fundos escolhidos pela pessoa em Configurações › Fundo dos consoles (`WallpaperSettingsActivity`, lista de `WallpaperTargets`), em `filesDir/wallpapers-escolhidos/<nome>.jpg`; vêm antes da pasta `_arte` e do Epic Noir (`Wallpapers.pick`). Spec 0008. |
| `ConsoleFont.kt` | Fonte Bebas Neue (SIL OFL 1.1) do nome grande do console nos temas PS5 e PS3, como no Epic Noir. |
| `ps3/Ps3Theme.kt`, `ps3/Ps3Colors.kt`, `ps3/Ps3Layout.kt`, `ps3/Ps3Previews.kt` | Tema C (estilo PS3/XMB); `Ps3Colors` tira as cores da Paleta do app. |
| `LauncherCovers.kt` | Formato da capa por console (SNES/N64 largas, GB/GBA/PS1/DS quadradas, PSP alta, resto em pé) para a fileira de jogos. |
| `FavoriteToggles.kt` | Lembra o favorito pedido até o banco mostrar a mudança (X duas vezes rápido desfaz). |
| `ArtPack.kt` | Artes do Art Book Next: estilos (`ArtStyle`), nome por console, URLs, cópia segura (só PNG inteiro, até 8 MB). |
| `ArtPackFiles.kt` | Artes baixadas (`filesDir/artbook/<estilo>`) e pasta própria `_arte` (2 consultas ao provedor). |
| `ArtPackWork.kt` | Download no WorkManager, um trabalho por estilo; para ao ser cancelado. |
| `ArtDownloader.kt` | Baixa uma imagem para um temporário único e só renomeia se vier inteira e com a assinatura certa (PNG ou JPEG). Usado pelas artes e pelos wallpapers. |
| `LauncherThemeChoice.kt` | Os temas (Artflix, PS5) e a leitura da preferência. |
| `Wallpapers.kt` | Wallpapers do tema PS5 (Epic Noir): nomes, URLs e a escolha próprio › baixado › padrão. |
| `WallpaperWork.kt` | `WallpaperFiles` (`filesDir/wallpapers`) e o download no WorkManager. |
| `LauncherPalette.kt` | As 5 paletas (Claro, Escuro, Noite, Cor do console, Retrô). Padrão: Cor do console. |
| `LauncherTheme.kt` | Interface de tema + `LauncherActions` (o que a tela pode pedir à Activity). |
| `artflix/ArtflixTheme.kt` | Tema A: telas de consoles, jogos e biblioteca vazia. |
| `artflix/ArtflixParts.kt` | Peças do tema: moldura (arte grande, painel diagonal, barra, rodapé), blocos, ícones, gesto de arrastar. |
| `artflix/ArtflixPreviews.kt` | 7 previews (5 paletas, nome longo, biblioteca vazia) para o Compose Preview do VS Code. |
| `ps5/Ps5Theme.kt` | Tema B: ícones dos consoles em cima, informações à esquerda, capas embaixo; fundo = wallpaper (consoles) ou tela do jogo (jogos). Reaproveita `ArtflixScale`, `BlockIcon`, `FallbackImage`, `animatedSlotX` e `swipeSteps`. |
| `ps5/Ps5Layout.kt` | Contas da fileira de ícones (primeiro visível, posição de cada um). |
| `ps5/Ps5Previews.kt` | 3 previews (consoles, jogos, vazia). |

Fora da pasta: `GameDao.selectAllFlow()` (consulta só de leitura, sem migração), `LibretroThumbnailInterceptor` (espelhos para as 3 pastas do libretro), itens "Tema do launcher", "Paleta do launcher" e "Artes dos consoles" em Configurações > Geral (`pref_key_launcher_theme`, `pref_key_launcher_palette`, `pref_key_launcher_art`), e o extra `cartridge.route` lido no `MainActivity`.

## Artes dos consoles (Art Book Next)

Decisões e histórico: [spec 0003](../specs/0003-artes-art-book-next.md). As artes são CC BY-NC-SA 2.0: **nunca** entram no repo nem no APK; o app baixa do GitHub do autor quando a pessoa escolhe um estilo, e os créditos estão no Sobre.

- Quem reage à preferência `launcher_art` é o `LauncherViewModel`: cancela os trabalhos dos outros estilos e, se faltar arquivo, agenda `ArtPackWork` (KEEP, só com internet). Em Nenhuma, apaga `filesDir/artbook`.
- `LauncherState.systemArt` (nome → `ArtRef`) junta as baixadas com a pasta `_arte` (que tem prioridade). É relido quando o estilo muda, quando o trabalho do estilo muda de estado e no `onResume`.
- Na tela de consoles, a arte é uma faixa alta (454×1080) desenhada por cima da arte grande, encostada à direita (`sideArt` em `ArtflixFrame`). A tela de jogos não usa.
- Nomes dos arquivos (para a pasta `_arte` também): ver a tabela em `ArtPack.kt` (ex.: `snes`, `genesis`, `gba`, `auto-favorites` para ★ Favoritos).

## Tema B e wallpapers (Epic Noir)

Decisões e histórico: [spec 0004](../specs/0004-tema-b-ps5.md). Os wallpapers são CC BY-NC-SA 2.0 (Epic Noir, de c64-dev & Chicuelo, adaptado por Anthony Caccese): **nunca** entram no repo nem no APK; o app baixa do GitHub do autor quando o tema PS5 é escolhido, e os créditos estão no Sobre.

- O `LauncherViewModel` lê `launcher_theme`, põe em `LauncherState.theme` e, no PS5, agenda `WallpaperWork` se faltar arquivo (único, KEEP, só com internet). Os arquivos ficam se o tema voltar a ser o A.
- `LauncherState.wallpapers` (nome → `ArtRef`) tem os baixados; `wallpaperOf(block)` escolhe o próprio (`_arte/<nome>-fundo.<ext>`, que já vem em `systemArt`) › o baixado › `_default`. DOS usa o `_default` (o Epic Noir não tem).
- `LauncherTheme.Systems` = foco nos consoles (wallpaper com altura toda, à direita, sombra à esquerda); `Games` = foco nos jogos (tela de título do jogo em tela cheia, botões Jogar e Favorito).

## Fluxo de dados

```
Room (games) ──selectAllFlow──┐
                              ├─ combine → buildBlocks → LauncherState.withBlocks → StateFlow
Preferência launcher_palette ─┘                                   │
                                                                  ▼
                              LauncherActivity → LauncherTheme.Systems / Games (Compose)
                                     ▲
           teclas, toque e menu ─────┘ → ViewModel (seleção) ou GameInteractor (jogar, favoritar)
```

- Quando a lista muda (busca de jogos em andamento, favorito marcado), `withBlocks` mantém a seleção no mesmo console pela chave e no mesmo jogo pelo id; se o bloco aberto sumiu (último favorito desmarcado), volta ao carrossel.
- A arte grande e a imagem de cada bloco alternam entre os jogos do bloco que têm capa, a cada `tick`.
- Medidas do tema vêm do mockup em 960×540 dp e escalam pela altura real da tela (`ArtflixScale`).

## Controles

| Tecla | Consoles | Jogos |
|---|---|---|
| ◀ ▶, L1/R1, arrastar | troca o console | troca o jogo |
| ▼ / ▲ | ▼ abre o console | ▲ volta aos consoles |
| A, Enter, toque no selecionado | abre o bloco | joga |
| B, Esc, voltar | fecha o app | volta aos consoles |
| Y | jogo surpresa da biblioteca | jogo surpresa do bloco |
| X | — | marca/desmarca favorito |
| Start, Select, Menu, toque em ⚙ | Configurações | Configurações |
| toque em 🔍 (PESQUISAR no Artflix) | pesquisa por cima do tema | pesquisa por cima do tema |

**Arrastar (v0.3, 2026-12-28):** arrastar para os lados em qualquer ponto da tela vale ◀ ▶ (pedido do João: antes só funcionava em cima da fileira). A `LauncherActivity` põe `swipeSteps` em volta do tema inteiro, com passo de 72 dp, e cada passo chama a mesma `navigate` das setas (no PS3 com a coluna aberta, troca de console). As fileiras têm o seu próprio `swipeSteps`, que vale primeiro quando o dedo está em cima delas; a fileira de capas do PS5 só segura o arrastar com o foco nos jogos. `LauncherSwipe.accumulate` soma o movimento e avisa os passos de uma vez. Desligado com a pesquisa aberta ou a biblioteca vazia.

**Pesquisa (spec 0011):** `LauncherSearch.kt` procura nos jogos que o launcher já tem (sem acento e sem diferença de maiúsculas; os que começam com o texto vêm antes; até 40; sem repetir Favoritos). `LauncherSearchOverlay.kt` é a tela, igual nos três temas, nas cores da Paleta. Escolher um resultado chama `LauncherViewModel.jumpTo`, que abre o console com o jogo selecionado. Com a pesquisa aberta, `dispatchKeyEvent` deixa as teclas para o campo de texto.

O Android usa a primeira seta depois de um toque só para sair do modo de toque. Por isso a Activity dá foco à tela (`requestFocusFromTouch`) sempre que a janela ganha foco.

**Fundos em todos os temas (spec 0011):** `LauncherThemeChoice.usesWallpapers` vale para os três temas, então o Artflix também baixa os wallpapers. No Artflix, a arte grande da tela de consoles é o wallpaper do console, parado. Sem wallpaper, aparece a tela de título do primeiro jogo com capa, também parada. Os blocos de console continuam com a tela de jogo, que cabe no formato largo. As miniaturas de jogo usam a capa nos três temas.

**Arte dos Favoritos (spec 0011):** o bloco ★ tem fundo próprio, uma ilustração original do Cartridge que vem no APK (`FavoritesArt.kt`, `res/drawable-nodpi/cartridge_favoritos_deitado.webp` e `cartridge_favoritos_em_pe.webp`; originais em `docs/referencias/arte-favoritos/`). Ela entra em `LauncherState.bundledWallpapers` e `Wallpapers.pick` a usa depois do fundo escolhido no app e do `_arte/auto-favorites-fundo`, antes do baixado. `ArtRef.portraitUri` guarda a versão em pé; cada tema chama `forScreen(portrait)` na hora de desenhar. O Epic Noir `auto-favorites` não é mais baixado.

## Capa e tela junto do jogo (spec 0018, v1.4.0, beta)
- **Para quem usa:** `capa`/`cover` e `tela`/`screen` (`.png`, `.jpg`, `.jpeg`, `.webp`, maiúsculas ou não) na pasta do jogo ou dentro do `.zip` dele. Têm prioridade sobre a capa do libretro; a mais nova ganha se houver as duas grafias. Sem botão "Editar" (os PRs #114 e #117 foram desfeitos no #125).
- **Pasta:** só vale numa pasta com um jogo só (`singleGameFolders`); PICO-8 com vários cartuchos e discos sem `.m3u` ficam sem arte da pasta.
- **Zip:** lê só o índice (`GameArtFiles.withZip`, `ZipFile` no `/proc/self/fd`) e extrai as imagens (até 10 MB cada) para `cacheDir/arte-dos-zips/<id>/`, com uma marca `.lido`. Imagens dentro do zip não contam no tamanho do jogo (`DocumentFileParser`, `sizeWithoutArt`), senão um jogo pequeno sumiria da lista.
- **PICO-8:** o próprio `.p8.png` é a capa (`ownCover`, PR #126), menos quando a etiqueta é de uma cor só (cartucho convertido sem etiqueta: mostra o nome; `isBlankLabel`, PR #128). Numa pasta com vários cartuchos, só o principal aparece: o de nome igual ao da pasta ou o `<pasta>_0`; os outros `<pasta>_*` somem da lista mas ficam na pasta (`Pico8Carts`, aplicado em `LauncherViewModel` antes de `buildBlocks`, PR #129).
- **Código:** `GameFolderArt` (mapa id do jogo → `Art(cover, screen)`, recarregado pela `LauncherActivity` só quando a lista de jogos muda; um arquivo trocado no PC aparece na próxima abertura do app), `LocalGameFolderArt`, `gameCover`/`gameBigArt` nos três temas e na pesquisa, `LauncherArt.coverUrl`/`bigArt`/`tileArt`.
- **Limites:** o destaque do Artflix e os atalhos do Android ainda usam só a capa do libretro. A tela de TV do Lemuroid (`MainTVActivity`) não esconde os cartuchos extras do PICO-8. Um favorito que virou cartucho escondido some também de ★ Favoritos.
- **Testado no M15 (2027-01-01):** Pokémon Unbound numa pasta própria com `capa.jpg` e `tela.png` (capa na fileira e na pesquisa, tela grande); cartuchos de PICO-8 com a etiqueta como capa.

## Tema C (estilo PS3)

Decisões e histórico: [spec 0006](../specs/0006-tema-c-ps3.md). `ps3/Ps3Theme.kt`: fundo com o wallpaper do console (o mesmo do PS5; `LauncherThemeChoice.usesWallpapers`), recorte central, coberto por um véu nas cores da Paleta (`ps3Colors`, opacidade mínima `veilAlpha` para o texto ler); sem wallpaper, degradê da paleta com duas ondas animadas (desenhadas num `Canvas`, sem recompor a tela); consoles numa linha no alto com o escolhido parado numa âncora (200 unidades deitado, 60 em pé); jogos numa coluna logo abaixo, com a capa de cada um (spec 0011). Com o foco nos jogos, o fundo passa a ser a tela de título do jogo escolhido (`GameBackdrop`), sob o mesmo véu. O jogo escolhido cresce e mostra "Jogo N de M" e "★ Favorito". Sem rede e sem arte nova. A janela de jogos visíveis reaproveita `Ps5Layout` (`fitting`, `firstIcon`, `iconX`, agora no eixo vertical).

- `LauncherTheme.verticalGames` = `true` só no PS3. As setas passam por `LauncherNavigation.move(nav, inGames, verticalGames, selectedGame)`, que devolve um `LauncherMove` (`System`, `Game`, `Open`, `Close`, `CloseAndSystem`, `None`); a `LauncherActivity` só executa. Na coluna: ▲ ▼ andam nos jogos, ▲ no primeiro volta aos consoles, ◀ ▶ saem da coluna e trocam de console.

## Modo em pé

Decisões e histórico: [spec 0005](../specs/0005-modo-em-pe.md). A Activity não é recriada ao girar (`configChanges` inclui `orientation`); o Compose só refaz o layout.

- `ArtflixScale.of(largura, altura)` usa o **lado menor** / 540 (altura deitado, largura em pé): os itens têm o mesmo tamanho físico nas duas posições. `ArtflixScale.isPortrait` = altura > largura. `ref(dp)` converte dp reais em unidades do mockup (os dois temas medem a largura disponível assim).
- **Artflix em pé:** arte grande com a largura toda, do topo até 300 unidades acima da base; painel diagonal (210 de altura) sobre a base da arte; arte do console só acima do painel; fileira 40 abaixo da arte; rodapé em duas linhas (contagem + Ajustes/Menu; dicas do controle) e a barra de progresso sobe junto.
- **PS5 em pé:** relógio e botões na linha do alto; ícones logo abaixo (a conta de quantos cabem não desconta o canto); wallpaper ou tela do jogo (4:3) numa faixa com a largura toda abaixo dos ícones, sumindo no preto em cima e embaixo; na barra dos jogos o nome do console some (as 4 dicas ocupam tudo).

## Como criar um tema novo (C...)

1. Criar `feature/launcher/<nome>/<Nome>Theme.kt` com `object <Nome>Theme : LauncherTheme`, implementando `Systems(state, actions)` e `Games(state, actions)`. Use só `LauncherState` para ler e `LauncherActions` para agir; a lógica já está no ViewModel e nas funções puras.
2. Reaproveitar `LauncherArt`, `LauncherSystems`, `visibleTiles` e `featuredGame`. As paletas podem ser as mesmas ou próprias do tema.
3. Adicionar previews deitado (960×540) e em pé (411×891), e testar as duas posições (use `ArtflixScale.of`/`isPortrait`).
4. Acrescentar o tema em `LauncherThemeChoice`, em `themeOf` da `LauncherActivity` e nos arrays `pref_key_launcher_theme_values`/`_display_names` (`keys.xml`), com o nome nas duas línguas.

## Testes

`lemuroid-app/src/test/.../feature/launcher/`: `LauncherArtTest`, `LauncherCarouselTest`, `LauncherPaletteTest`, `LauncherStateTest`, `LauncherCoversTest`, `FavoriteTogglesTest`, `ArtPackTest`, `ArtDownloadTest`, `WallpapersTest`, `LauncherThemeChoiceTest`, `ps5/Ps5LayoutTest` e `artflix/ArtflixScaleTest` e `LauncherNavigationTest` e `ps3/Ps3ColorsTest` (JUnit 4, 106 testes). Rodar:

```
.\gradlew.bat :lemuroid-app:testFreeDynamicDebugUnitTest
```

**Dicas de botão (spec 0011):** `LauncherHints.of(onGame, gamepad, ownPlayButtons)` monta o rodapé e `HintMark` desenha o selo (letra, "START" largo) ou o ícone de toque. `LauncherState.gamepad` vem de `InputDeviceManager.getEnabledInputsObservable()` na `LauncherActivity` (`repeatOnLifecycle(STARTED)`).
