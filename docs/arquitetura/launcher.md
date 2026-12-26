# Launcher (tela inicial)

Como a tela inicial do Cartridge funciona hoje. Decisões e histórico: [spec 0002](../specs/0002-launcher-tema-a.md).

## Visão geral

A entrada do app (`MAIN/LAUNCHER`) é a `LauncherActivity`, travada em paisagem (`sensorLandscape`) e em tela cheia. Ela mostra duas telas:

1. **Consoles:** carrossel de blocos, um por console com jogos (agrupados por `MetaSystemID`: Mega Drive inclui Sega CD; Arcade junta FBNeo e MAME), em ordem alfabética do nome exibido. O bloco **★ Favoritos** vem primeiro e só existe se houver favorito.
2. **Jogos:** as capas do bloco aberto, em ordem alfabética.

A biblioteca original do Lemuroid (`MainActivity`) continua existindo e abre pelo menu ☰ (Biblioteca, Pesquisar, Configurações). O menu também tem "Sobre", com a ajuda e os créditos.

## Arquivos

Tudo em `lemuroid-app/src/main/java/com/swordfish/lemuroid/app/mobile/feature/launcher/`:

| Arquivo | Papel |
|---|---|
| `LauncherActivity.kt` | Entrada do app. Teclas do controle (`dispatchKeyEvent`), voltar, menu ☰, diálogo Sobre, abrir jogo (`GameInteractor`), módulo Dagger. |
| `LauncherViewModel.kt` | `LauncherState` + ações (`moveSystem`, `openSelected`, `closeBlock`, `moveGame`, `surpriseGame`...). Junta `GameDao.selectAllFlow()` com a paleta e incrementa `tick` a cada 4 s. |
| `LauncherCarousel.kt` | Funções puras: `buildBlocks`, `reselect`, `wrap`, `visibleTiles`, `featuredGame`, `surprise`. |
| `LauncherSystems.kt` | Fabricante, ano e cor de cada `MetaSystemID`. |
| `LauncherArt.kt` | Deriva tela de título (`Named_Titles`) e tela de jogo (`Named_Snaps`) da URL da capa do libretro. Capa da pessoa (`file:`/`content:`) fica igual. |
| `LauncherCovers.kt` | Formato da capa por console (SNES/N64 largas, GB/GBA/PS1/DS quadradas, PSP alta, resto em pé) para a fileira de jogos. |
| `FavoriteToggles.kt` | Lembra o favorito pedido até o banco mostrar a mudança (X duas vezes rápido desfaz). |
| `ArtPack.kt` | Artes do Art Book Next: estilos (`ArtStyle`), nome por console, URLs, cópia segura (só PNG inteiro, até 8 MB). |
| `ArtPackFiles.kt` | Artes baixadas (`filesDir/artbook/<estilo>`) e pasta própria `_arte` (2 consultas ao provedor). |
| `ArtPackWork.kt` | Download no WorkManager, um trabalho por estilo; para ao ser cancelado. |
| `LauncherPalette.kt` | As 5 paletas (Claro, Escuro, Noite, Cor do console, Retrô). Padrão: Cor do console. |
| `LauncherTheme.kt` | Interface de tema + `LauncherActions` (o que a tela pode pedir à Activity). |
| `artflix/ArtflixTheme.kt` | Tema A: telas de consoles, jogos e biblioteca vazia. |
| `artflix/ArtflixParts.kt` | Peças do tema: moldura (arte grande, painel diagonal, barra, rodapé), blocos, ícones, gesto de arrastar. |
| `artflix/ArtflixPreviews.kt` | 7 previews (5 paletas, nome longo, biblioteca vazia) para o Compose Preview do VS Code. |

Fora da pasta: `GameDao.selectAllFlow()` (consulta só de leitura, sem migração), `LibretroThumbnailInterceptor` (espelhos para as 3 pastas do libretro), itens "Paleta do launcher" e "Artes dos consoles" em Configurações > Geral (`pref_key_launcher_palette`, `pref_key_launcher_art`), e o extra `cartridge.route` lido no `MainActivity`.

## Artes dos consoles (Art Book Next)

Decisões e histórico: [spec 0003](../specs/0003-artes-art-book-next.md). As artes são CC BY-NC-SA 2.0: **nunca** entram no repo nem no APK; o app baixa do GitHub do autor quando a pessoa escolhe um estilo, e os créditos estão no Sobre.

- Quem reage à preferência `launcher_art` é o `LauncherViewModel`: cancela os trabalhos dos outros estilos e, se faltar arquivo, agenda `ArtPackWork` (KEEP, só com internet). Em Nenhuma, apaga `filesDir/artbook`.
- `LauncherState.systemArt` (nome → `ArtRef`) junta as baixadas com a pasta `_arte` (que tem prioridade). É relido quando o estilo muda, quando o trabalho do estilo muda de estado e no `onResume`.
- Na tela de consoles, a arte é uma faixa alta (454×1080) desenhada por cima da arte grande, encostada à direita (`sideArt` em `ArtflixFrame`). A tela de jogos não usa.
- Nomes dos arquivos (para a pasta `_arte` também): ver a tabela em `ArtPack.kt` (ex.: `snes`, `genesis`, `gba`, `auto-favorites` para ★ Favoritos).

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
| A, Enter, toque no selecionado | abre o bloco | joga |
| B, Esc, voltar | fecha o app | volta aos consoles |
| Y | jogo surpresa da biblioteca | jogo surpresa do bloco |
| X | — | marca/desmarca favorito |
| Start, Menu, toque no ☰ | menu ☰ | menu ☰ |
| Select, toque em ⚙ AJUSTES | Configurações | Configurações |

O Android usa a primeira seta depois de um toque só para sair do modo de toque. Por isso a Activity dá foco à tela (`requestFocusFromTouch`) sempre que a janela ganha foco.

## Como criar um tema novo (B, C...)

1. Criar `feature/launcher/<nome>/<Nome>Theme.kt` com `object <Nome>Theme : LauncherTheme`, implementando `Systems(state, actions)` e `Games(state, actions)`. Use só `LauncherState` para ler e `LauncherActions` para agir; a lógica já está no ViewModel e nas funções puras.
2. Reaproveitar `LauncherArt`, `LauncherSystems`, `visibleTiles` e `featuredGame`. As paletas podem ser as mesmas ou próprias do tema.
3. Adicionar previews.
4. Hoje a Activity usa `ArtflixTheme` fixo (`private val theme`). Quando houver mais de um tema, entra uma preferência "Tema do launcher" em Configurações > Geral, no mesmo padrão da paleta, e a Activity escolhe o tema por ela.

## Testes

`lemuroid-app/src/test/.../feature/launcher/`: `LauncherArtTest`, `LauncherCarouselTest`, `LauncherPaletteTest`, `LauncherStateTest`, `LauncherCoversTest`, `FavoriteTogglesTest`, `ArtPackTest` e `ArtDownloadTest` (JUnit 4, 60 testes). Rodar:

```
.\gradlew.bat :lemuroid-app:testFreeDynamicDebugUnitTest
```
