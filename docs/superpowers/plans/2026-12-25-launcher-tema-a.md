# Launcher tema A (Artflix) — Plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Nova tela inicial do Cartridge: um launcher deitado, com carrossel de consoles no estilo Artflix, bloco ★ Favoritos, 5 paletas e controle completo pelo gamepad.

**Architecture:** Uma `LauncherActivity` nova, travada em paisagem, vira a entrada do app. Toda a lógica (blocos, seleção, URLs de arte, paletas) fica em funções puras com testes JUnit. O `LauncherViewModel` liga essas funções ao banco (`Flow<List<Game>>`), e o tema `ArtflixTheme` só desenha. O `MainActivity` continua sendo a biblioteca antiga, aberta pelo menu ☰.

**Tech Stack:** Kotlin 2.2, Jetpack Compose (Material3), Coil (já no projeto), Room, Dagger Android (`@ContributesAndroidInjector`), JUnit 4.

**Spec:** `docs/specs/0002-launcher-tema-a.md`

## Global Constraints

- Código novo em `lemuroid-app/src/main/java/com/swordfish/lemuroid/app/mobile/feature/launcher/`. Não renomear nem mover nada do Lemuroid.
- Nada muda no esquema do Room: só uma consulta nova no `GameDao`, sem migração.
- O launcher é só paisagem: `android:screenOrientation="sensorLandscape"` na `LauncherActivity`.
- Paleta padrão: Claro. Chave da preferência: `launcher_palette`.
- Arte grande alterna a cada **4000 ms**.
- Ordem dos blocos: ★ Favoritos primeiro (só se houver favorito), depois os MetaSystems com jogos, em ordem alfabética do nome exibido.
- Pixel art sem suavização: `FilterQuality.None` nas telas de título/jogo.
- Variante de compilação: `freeDynamicDebug`. Compilar com `JAVA_HOME=%LOCALAPPDATA%\Programs\jdk-17`. Rodar `gradlew --stop` antes de ligar o emulador (8 GB de RAM).
- Textos novos em `values/strings.xml` (inglês) e `values-pt-rBR/strings.xml`.
- Commits terminam com `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

## Review Focus

1. **Biblioteca com 1 ou 2 blocos:** a fileira não pode repetir o mesmo console para preencher a tela; mostra só os blocos que existem. (Teste `visibleTiles` na Task 2.)
2. **Tirar o último favorito estando dentro de ★ Favoritos:** o bloco some; a seleção vai para o bloco seguinte, sem crash, e a tela de jogos volta ao carrossel. (Testes `buildBlocks` e `reselect` na Task 2.)
3. **Busca de jogos em andamento:** a lista muda enquanto a pessoa navega; a seleção fica no mesmo console (pela chave) em vez de pular. (Teste `reselect` na Task 2.)
4. **Capa escolhida pela pessoa (`file:`/`content:`) ou capa nula:** a arte usa a própria capa ou cai no gradiente, sem montar URL quebrada. (Testes na Task 1.)
5. **Nomes longos** ("Legend of Zelda, The - A Link to the Past"): no máximo 2 linhas com reticências no painel, sem invadir a arte. (Preview "nome longo" na Task 5.)

---

### Task 1: URLs de arte e testes no módulo do app

**Files:**
- Modify: `buildSrc/src/main/java/deps.kt` (adicionar `const val junit = "junit:junit:4.13.2"` em `deps.libs`)
- Modify: `lemuroid-app/build.gradle.kts` (`testImplementation(deps.libs.junit)`)
- Create: `lemuroid-app/src/main/java/com/swordfish/lemuroid/app/mobile/feature/launcher/LauncherArt.kt`
- Modify: `lemuroid-app/src/main/java/com/swordfish/lemuroid/app/shared/covers/LibretroThumbnailInterceptor.kt:46`
- Test: `lemuroid-app/src/test/java/com/swordfish/lemuroid/app/mobile/feature/launcher/LauncherArtTest.kt`

**Interfaces:**
- Produces: `object LauncherArt { fun cover(url: String?): String?; fun title(url: String?): String?; fun snap(url: String?): String? }`

- [ ] **Step 1: Escrever os testes**

```kotlin
private const val BOX = "https://thumbnails.libretro.com/Nintendo%20-%20Super%20Nintendo%20Entertainment%20System/Named_Boxarts/Chrono%20Trigger%20(USA).png"

@Test fun titleSwapsFolder() = assertEquals(BOX.replace("/Named_Boxarts/", "/Named_Titles/"), LauncherArt.title(BOX))
@Test fun snapSwapsFolder() = assertEquals(BOX.replace("/Named_Boxarts/", "/Named_Snaps/"), LauncherArt.snap(BOX))
@Test fun coverIsUnchanged() = assertEquals(BOX, LauncherArt.cover(BOX))
@Test fun customCoverIsKept() {
    val f = "file:///storage/emulated/0/capa.png"
    assertEquals(f, LauncherArt.title(f)); assertEquals(f, LauncherArt.snap(f))
}
@Test fun contentUriIsKept() = assertEquals("content://x/y", LauncherArt.title("content://x/y"))
@Test fun nullStaysNull() { assertNull(LauncherArt.title(null)); assertNull(LauncherArt.snap(null)); assertNull(LauncherArt.cover(null)) }
@Test fun blankIsNull() = assertNull(LauncherArt.title("  "))
```

- [ ] **Step 2: Rodar e ver falhar**

Run: `.\gradlew.bat :lemuroid-app:testFreeDynamicDebugUnitTest --tests "*LauncherArtTest"`
Expected: FAIL (`LauncherArt` não existe)

- [ ] **Step 3: Implementar `LauncherArt`**

Só troca a pasta quando a URL é do host `thumbnails.libretro.com` e contém `/Named_Boxarts/`; senão devolve a URL original (ou `null` se vazia).

- [ ] **Step 4: Interceptor aceita as três pastas**

Em `libretroMirrors`, trocar `category != "Named_Boxarts"` por `category !in setOf("Named_Boxarts", "Named_Titles", "Named_Snaps")`.

- [ ] **Step 5: Rodar os testes**

Run: o mesmo do Step 2. Expected: PASS (7 testes)

- [ ] **Step 6: Commit** — `Launcher: URLs de tela de título e de jogo a partir da capa`

---

### Task 2: Blocos do carrossel e dados dos consoles (lógica pura)

**Files:**
- Create: `.../feature/launcher/LauncherSystems.kt`
- Create: `.../feature/launcher/LauncherCarousel.kt`
- Test: `lemuroid-app/src/test/.../feature/launcher/LauncherCarouselTest.kt`

**Interfaces:**
- Consumes: `Game` (entity), `MetaSystemID`, `GameSystem.findById(id).metaSystemID()`
- Produces:
  - `data class LauncherSystemInfo(val manufacturer: String, val year: Int?, val color: Long)`
  - `object LauncherSystems { val FAVORITES_COLOR: Long = 0xFFD4A017; val UNKNOWN_COLOR: Long = 0xFF5A5F6B; fun info(id: MetaSystemID): LauncherSystemInfo? }`
  - `sealed interface LauncherBlock { val key: String; val games: List<Game> }` com `data class Favorites(override val games: List<Game>) : LauncherBlock` (`key = "fav"`) e `data class System(val meta: MetaSystemID, val title: String, override val games: List<Game>) : LauncherBlock` (`key = meta.name`)
  - `fun buildBlocks(games: List<Game>, titleOf: (MetaSystemID) -> String): List<LauncherBlock>`
  - `fun reselect(previousKey: String?, previousIndex: Int, blocks: List<LauncherBlock>): Int`
  - `fun wrap(index: Int, size: Int): Int`
  - `fun visibleTiles(selected: Int, size: Int, before: Int = 1, after: Int = 4): List<Int>` (índices dos blocos a desenhar, na ordem da tela)
  - `fun featuredGame(block: LauncherBlock, tick: Int): Game?` (alterna entre os jogos do bloco que têm capa; se nenhum tem, o primeiro)
  - `fun surprise(games: List<Game>, random: kotlin.random.Random): Game?`

Tabela de `LauncherSystems.info` (fabricante, ano, cor ARGB):

| MetaSystemID | Fabricante | Ano | Cor |
|---|---|---|---|
| NES | Nintendo | 1983 | 0xFFA8262B |
| SNES | Nintendo | 1990 | 0xFF4B3F8A |
| GENESIS | Sega | 1988 | 0xFF1340B8 |
| GB | Nintendo | 1989 | 0xFF5E7A2E |
| GBC | Nintendo | 1998 | 0xFF7B2FBF |
| GBA | Nintendo | 2001 | 0xFF5A3FD0 |
| N64 | Nintendo | 1996 | 0xFF1F7A3A |
| GCN | Nintendo | 2001 | 0xFF5B4BB7 |
| SMS | Sega | 1985 | 0xFFC0392B |
| PSP | Sony | 2004 | 0xFF2D2D35 |
| NDS | Nintendo | 2004 | 0xFF6F7682 |
| GG | Sega | 1990 | 0xFF2B2B2B |
| ATARI2600 | Atari | 1977 | 0xFF8B5A2B |
| PSX | Sony | 1994 | 0xFF3C4658 |
| PS2 | Sony | 2000 | 0xFF1B2A6B |
| ARCADE | Fliperama | null | 0xFFB8860B |
| ATARI7800 | Atari | 1986 | 0xFF6E4B2A |
| LYNX | Atari | 1989 | 0xFFD35400 |
| PC_ENGINE | NEC | 1987 | 0xFFE67E22 |
| NGP | SNK | 1998 | 0xFF2C3E50 |
| WS | Bandai | 1999 | 0xFF16A085 |
| DOS | PC | 1981 | 0xFF34495E |
| NINTENDO_3DS | Nintendo | 2011 | 0xFFB03A2E |

- [ ] **Step 1: Escrever os testes** (helpers no teste: `game(id, systemId, title, fav = false, cover: String? = "u$id")` monta `Game` com `systemId` = dbname (`snes`, `md`, `scd`, `gba`); `titles(m)` devolve `mapOf(GBA to "Game Boy Advance", GENESIS to "Mega Drive", SNES to "Super Nintendo")[m] ?: m.name`; `blocks(vararg keys)` monta blocos com essas chaves)

```kotlin
@Test fun favoritesFirstThenAlphabetical() {
    val b = buildBlocks(listOf(game(1,"snes","B",fav=true), game(2,"gba","A"), game(3,"md","C")), ::titles)
    assertEquals(listOf("fav", "GBA", "GENESIS", "SNES"), b.map { it.key })   // títulos: Game Boy Advance, Mega Drive, Super Nintendo
}
@Test fun noFavoritesNoFavoritesBlock() = assertEquals(listOf("SNES"), buildBlocks(listOf(game(1,"snes","A")), ::titles).map { it.key })
@Test fun segaCdJoinsGenesis() = assertEquals(2, buildBlocks(listOf(game(1,"md","A"), game(2,"scd","B")), ::titles).single().games.size)
@Test fun gamesSortedByTitle() = assertEquals(listOf("A","B"), buildBlocks(listOf(game(1,"snes","B"), game(2,"snes","A")), ::titles).single().games.map { it.title })
@Test fun emptyLibraryNoBlocks() = assertEquals(emptyList<LauncherBlock>(), buildBlocks(emptyList(), ::titles))
@Test fun reselectKeepsSameKey() = assertEquals(2, reselect("SNES", 0, blocks("fav","GBA","SNES")))
@Test fun reselectMissingKeyClampsIndex() = assertEquals(1, reselect("fav", 3, blocks("GBA","SNES")))
@Test fun reselectEmpty() = assertEquals(0, reselect("SNES", 2, emptyList()))
@Test fun wrapNegative() = assertEquals(4, wrap(-1, 5))
@Test fun tilesNoRepeatWhenFew() = assertEquals(listOf(0, 1), visibleTiles(selected = 0, size = 2))
@Test fun tilesOneBlock() = assertEquals(listOf(0), visibleTiles(0, 1))
@Test fun tilesWrapAround() = assertEquals(listOf(6, 0, 1, 2, 3, 4), visibleTiles(0, 7))
@Test fun featuredCyclesOnlyGamesWithCover() {
    val b = LauncherBlock.Favorites(listOf(game(1,"snes","A"), game(2,"snes","B",cover=null), game(3,"snes","C")))
    assertEquals(listOf(1, 3, 1), (0..2).map { featuredGame(b, it)!!.id })
}
@Test fun featuredNoCoverReturnsFirst() =
    assertEquals(7, featuredGame(LauncherBlock.Favorites(listOf(game(7,"snes","A",cover=null))), 5)!!.id)
@Test fun surpriseEmptyIsNull() = assertNull(surprise(emptyList(), Random(1)))
@Test fun everyMetaSystemHasInfo() = MetaSystemID.entries.forEach { assertNotNull(it.name, LauncherSystems.info(it)) }
```

`visibleTiles`: se `size <= before + after + 1`, devolve todos os índices começando em `wrap(selected - before)` sem repetir; senão, a janela `selected-before .. selected+after` com `wrap`.

- [ ] **Step 2: Rodar e ver falhar** — `--tests "*LauncherCarouselTest"`, Expected: FAIL
- [ ] **Step 3: Implementar `LauncherSystems.kt` e `LauncherCarousel.kt`.** Jogos cujo `systemId` não resolve para um `GameSystem` ficam fora (não quebram).
- [ ] **Step 4: Rodar os testes** — Expected: PASS
- [ ] **Step 5: Commit** — `Launcher: blocos do carrossel, Favoritos e dados dos consoles`

---

### Task 3: Paletas e preferência

**Files:**
- Create: `.../feature/launcher/LauncherPalette.kt`
- Modify: `lemuroid-app/src/main/res/values/keys.xml` (`pref_key_launcher_palette` = `launcher_palette`, `translatable="false"`)
- Modify: `lemuroid-app/src/main/res/values/keys.xml` (array `pref_key_launcher_palette_values` = `claro, escuro, noite, console, retro`, ao lado de `pref_key_haptic_feedback_mode_values`)
- Modify: `values/strings.xml` e `values-pt-rBR/strings.xml` (array `pref_key_launcher_palette_display_names`: en Light, Dark, Night, Console color, Retro; pt-BR Claro, Escuro, Noite, Cor do console, Retrô; e `settings_title_launcher_palette`: Launcher palette / Paleta do launcher)
- Modify: `.../feature/settings/general/SettingsScreen.kt` (novo `LemuroidSettingsList` no grupo Geral, título "Paleta do launcher" / "Launcher palette")
- Modify: `.../feature/settings/SettingsManager.kt` (`suspend fun launcherPalette(): String`)
- Test: `lemuroid-app/src/test/.../launcher/LauncherPaletteTest.kt`

**Interfaces:**
- Produces: `enum class LauncherPalette(val key: String, val background: Long?, val panel: Long?, val ink: Long, val muted: Long, val accent: Long, val track: Long, val darkIcons: Boolean) { CLARO, ESCURO, NOITE, CONSOLE, RETRO; companion object { fun parse(key: String?): LauncherPalette } }`. `background`/`panel` nulos em `CONSOLE` = usar a cor do console (fundo escurecido em 35).

Valores (do mockup aprovado):

| Paleta | key | background | panel | ink | muted | accent | track | darkIcons |
|---|---|---|---|---|---|---|---|---|
| CLARO | claro | F4F4F6 | F4F4F6 | 16182A | 555B6E | 2EC4E6 | D8D9DF | true |
| ESCURO | escuro | 16171C | 1D1F26 | F2F3F7 | 9AA0AD | FF4D6D | 2C2F38 | false |
| NOITE | noite | 0B1633 | 0F1F47 | EEF3FF | 9FB0D8 | FFD166 | 1D2D5A | false |
| CONSOLE | console | null | null | FFFFFF | FFFFFFB0* | FFFFFF | FFFFFF40* | false |
| RETRO | retro | E8DCC4 | EFE5D0 | 3A2F2A | 7A6A5C | C0392B | D4C5A8 | true |

(*: com alfa — gravar como `0xB0FFFFFF` e `0x40FFFFFF`; os outros com `0xFF` na frente.)

- [ ] **Step 1: Testes** — `parse("noite") == NOITE`, `parse(null) == CLARO`, `parse("xyz") == CLARO`, `entries.map { it.key } == listOf("claro","escuro","noite","console","retro")` e esses mesmos `key` iguais a `pref_key_launcher_palette_values` (ler o XML não dá em teste JVM: deixe a lista duplicada só no teste).
- [ ] **Step 2: Ver falhar.** **Step 3: Implementar** enum, chave, arrays, `SettingsManager.launcherPalette()` (segue o padrão de `hapticFeedbackMode()`, padrão `"claro"`) e o item no grupo Geral (segue o padrão do item de háptico, com `indexPreferenceState`).
- [ ] **Step 4: Testes PASS e compilação** — `.\gradlew.bat assembleFreeDynamicDebug` termina com `BUILD SUCCESSFUL`.
- [ ] **Step 5: Commit** — `Launcher: paletas e escolha nas configurações`

---

### Task 4: Consulta no banco e LauncherViewModel

**Files:**
- Modify: `retrograde-app-shared/src/main/java/com/swordfish/lemuroid/lib/library/db/dao/GameDao.kt` (`@Query("SELECT * FROM games ORDER BY title ASC, id DESC") fun selectAllFlow(): Flow<List<Game>>`)
- Create: `.../feature/launcher/LauncherViewModel.kt`

**Interfaces:**
- Consumes: `buildBlocks`, `reselect`, `featuredGame`, `surprise` (Task 2); `LauncherPalette.parse` (Task 3); `RetrogradeDatabase.gameDao()`; `SharedPreferencesProvider` (para ler e observar a paleta).
- Produces:
  - `data class LauncherState(val blocks: List<LauncherBlock> = emptyList(), val selected: Int = 0, val openBlockKey: String? = null, val selectedGame: Int = 0, val tick: Int = 0, val palette: LauncherPalette = LauncherPalette.CLARO, val loaded: Boolean = false)` com `val isEmpty get() = loaded && blocks.isEmpty()` e `val openBlock: LauncherBlock?`
  - `class LauncherViewModel(db: RetrogradeDatabase, prefs: SharedPreferencesProvider, appContext: Context) : ViewModel()` com `val state: StateFlow<LauncherState>`, `fun moveSystem(delta: Int)`, `fun openSelected()`, `fun closeBlock(): Boolean` (true se havia bloco aberto), `fun moveGame(delta: Int)`, `fun surpriseGame(): Game?` (do bloco aberto, senão de todos), `fun selectedGame(): Game?`, e um `Factory` no padrão dos outros ViewModels do app.
- Comportamento fixado: `tick` incrementa a cada 4000 ms enquanto o ViewModel vive; ao mudar a lista, `selected = reselect(chaveAnterior, selected, novos)`; se o bloco aberto sumir (ex.: último favorito removido), `openBlockKey = null`; `selectedGame` é limitado ao tamanho do bloco aberto. Título de cada MetaSystem via `appContext.getString(meta.titleResId)`.

- [ ] **Step 1: Implementar a consulta e o ViewModel** (a lógica testável já está nas funções da Task 2; o ViewModel só as combina com `combine(gameDao.selectAllFlow(), paletteFlow)`).
- [ ] **Step 2: Compilar** — `assembleFreeDynamicDebug` → `BUILD SUCCESSFUL`; testes das Tasks 1 a 3 continuam PASS.
- [ ] **Step 3: Commit** — `Launcher: ViewModel ligado à biblioteca`

---

### Task 5: Tema Artflix (telas de consoles e de jogos) com previews

**Files:**
- Create: `.../feature/launcher/LauncherTheme.kt` (`interface LauncherTheme { @Composable fun Systems(state: LauncherState, actions: LauncherActions); @Composable fun Games(state: LauncherState, actions: LauncherActions) }` e `data class LauncherActions(val onSelectSystem: (Int) -> Unit, val onOpen: () -> Unit, val onSelectGame: (Int) -> Unit, val onPlay: (Game) -> Unit, val onMenu: () -> Unit)`)
- Create: `.../feature/launcher/artflix/ArtflixTheme.kt` (`object ArtflixTheme : LauncherTheme`)
- Create: `.../feature/launcher/artflix/ArtflixParts.kt` (painel diagonal, arte grande, fileira de blocos, barra de rodapé)
- Create: `.../feature/launcher/artflix/ArtflixPreviews.kt`
- Modify: `values/strings.xml` e `values-pt-rBR/strings.xml`: `launcher_games_count` (plural: "%d jogo"/"%d jogos"), `launcher_favorites_count`, `launcher_favorites` ("Favoritos"), `launcher_favorites_subtitle` ("De todos os consoles"), `launcher_key_menu` ("MENU"), `launcher_key_open` ("ABRIR"), `launcher_key_play` ("JOGAR"), `launcher_key_surprise` ("SURPRESA"), `launcher_key_favorite` ("FAVORITO"), `launcher_key_back` ("VOLTAR"), `launcher_empty_title` ("Nenhum jogo ainda"), `launcher_empty_action` ("Escolher pasta de jogos")

**Interfaces:**
- Consumes: `LauncherState`, `LauncherBlock`, `LauncherSystems`, `LauncherPalette`, `LauncherArt`, `visibleTiles`, `featuredGame`; ícone `MetaSystemID.imageResId` (vetor branco; com `palette.darkIcons` usar `ColorFilter.tint(ink)`); Favoritos usa `Icons.Filled.Star`.

Layout em dp, a partir do mockup (`tema-a-cores.html`, tela 960×540):
- Arte grande: ocupa da esquerda 34% até a direita, do topo até 215/540 da altura acima da base; `ContentScale.Crop`, `FilterQuality.None`, gradiente vertical do transparente (55%) para a cor de fundo (100%).
- Painel: largura 50%, mesmo topo/base da arte, forma com `GenericShape` (pontos `(0,0) (w,0) (0.74w,h) (0,h)`), cor `panel`.
- Ícone 80 dp + nome em caixa alta 32 sp `FontWeight.Black` (máx. 2 linhas, reticências) + "Fabricante · Ano" 12 sp `muted`, a 46 dp da esquerda e 62 dp do topo.
- Fileira: blocos 190×132 dp, cantos 7 dp, espaço 18 dp, o selecionado na 2ª posição, com escala 1.08 e borda 4 dp `accent`; cada bloco = tela de jogo (`LauncherArt.snap`) + camada da cor do console com alfa 0x99 (sem arte: cor cheia) + ícone 78 dp. Animação de posição com `animateFloatAsState`.
- Barra de progresso 3 dp a 48 dp da base (`track`/`accent`, largura `(selected+1)/size`); rodapé 44 dp com a contagem à esquerda e as dicas de botão à direita, 12 sp negrito `ink`.
- Tela de jogos: mesma estrutura; o painel mostra o título do jogo e "Console · Ano"; a fileira mostra as capas (`LauncherArt.cover`, `ContentScale.Fit`, altura 150 dp) do bloco aberto; rodapé com JOGAR / FAVORITO / SURPRESA / VOLTAR.
- Biblioteca vazia: tela na paleta com `launcher_empty_title` e um botão `launcher_empty_action`.

- [ ] **Step 1: Previews** — em `ArtflixPreviews.kt`, `@Preview(widthDp = 960, heightDp = 540)` para cada paleta (5) com um estado falso (Favoritos + SNES + Mega Drive + GBA, capas `null` para não depender de rede), mais um preview "nome longo" (bloco aberto em "Legend of Zelda, The - A Link to the Past") e um "biblioteca vazia".
- [ ] **Step 2: Implementar `ArtflixTheme` e `ArtflixParts`.**
- [ ] **Step 3: Conferir** — compilar (`BUILD SUCCESSFUL`) e renderizar os previews (extensão Compose Preview do VS Code ou `compose-render render`). Esperado: as 7 imagens batem com o mockup, o nome longo quebra em 2 linhas com reticências sem invadir a arte, e com 2 blocos aparecem só 2 na fileira.
- [ ] **Step 4: Commit** — `Launcher: tema Artflix com previews das 5 paletas`

---

### Task 6: LauncherActivity, controles e entrada do app

**Files:**
- Create: `.../feature/launcher/LauncherActivity.kt`
- Modify: `lemuroid-app/src/main/java/com/swordfish/lemuroid/app/LemuroidApplicationModule.kt` (`@PerActivity @ContributesAndroidInjector(modules = [LauncherActivity.Module::class]) abstract fun launcherActivity(): LauncherActivity`)
- Modify: `lemuroid-app/src/main/AndroidManifest.xml` (mover o `intent-filter` `MAIN`/`LAUNCHER` do `MainActivity` para a `LauncherActivity`; nela `android:exported="true"`, `android:screenOrientation="sensorLandscape"`, o mesmo `android:configChanges` usado pelas outras Activities, tema `@style/LemuroidMaterialTheme`)
- Modify: `.../feature/main/MainActivity.kt` (ler o extra `EXTRA_ROUTE` no `onCreate` e navegar para `MainRoute.valueOf(...)` depois de montar o `NavHost`; nada mais)

**Interfaces:**
- Consumes: `LauncherViewModel` (Task 4), `ArtflixTheme` (Task 5), `GameInteractor`, `GameLaunchTaskHandler`.
- Produces: `const val EXTRA_ROUTE = "cartridge.route"` no `companion object` da `LauncherActivity`; valores usados: `"HOME"`, `"SEARCH"`, `"SETTINGS"`.

Comportamento fixado:
- Herda `RetrogradeComponentActivity()` e implementa `BusyActivity` (`isBusy() = false`). O `Module` fornece `GameInteractor(activity, retrogradeDb, false, shortcutsGenerator, gameLauncher)`, no padrão de `MainActivity.Module`.
- `onActivityResult` com `BaseGameActivity.REQUEST_PLAY_GAME` chama `gameLaunchTaskHandler.handleGameFinish(true, this, resultCode, data)`, igual ao `MainActivity`.
- Teclas, em `onPreviewKeyEvent` do conteúdo, só no `KeyDown`:

| Tecla | Consoles | Jogos |
|---|---|---|
| `DPAD_LEFT`/`DPAD_RIGHT`, setas, `BUTTON_L1`/`BUTTON_R1` | `moveSystem(∓1)` | `moveGame(∓1)` |
| `BUTTON_A`, `DPAD_CENTER`, `ENTER` | `openSelected()` | `GameInteractor.onGamePlay(jogo)` |
| `BUTTON_B`, `ESCAPE`, voltar do sistema | `finish()` | `closeBlock()` |
| `BUTTON_Y` | jogar `surpriseGame()` | jogar `surpriseGame()` |
| `BUTTON_X` | — | `GameInteractor.onFavoriteToggle(jogo, !jogo.isFavorite)` |
| `BUTTON_START`, `MENU` | abre o menu ☰ | abre o menu ☰ |

  O analógico esquerdo chega como D-pad pelo sistema; não tratar à parte. Toque: tocar num bloco seleciona (e, se já selecionado, abre); arrastar na fileira para os lados troca o bloco.
- Menu ☰ (`DropdownMenu` ancorado no ícone ☰ do rodapé, navegável pelo D-pad): Biblioteca → `MainActivity` com `EXTRA_ROUTE="HOME"`; Pesquisar → `"SEARCH"`; Configurações → `"SETTINGS"`; Sobre → a `LauncherActivity` mostra um `LemuroidAlertDialog` com `HtmlText` de `lemuroid_help_content` (com `$SYSTEMS` substituído, como no `MainActivity.kt:483-499`) + `cartridge_credits`. Não mexer no diálogo do `MainActivity`.
- Biblioteca vazia: o botão abre `MainActivity` com `"HOME"`.

- [ ] **Step 1: Implementar** Activity, módulo Dagger, manifesto e o extra no `MainActivity`.
- [ ] **Step 2: Compilar** → `BUILD SUCCESSFUL`. **Step 3:** `.\gradlew.bat --stop`, ligar o `Cartridge_Leve`, instalar, abrir pelo ícone. Esperado: o app abre deitado no launcher.
- [ ] **Step 4: Roteiro no emulador** (pasta `/sdcard/ROMs` com `gba`, `md`, `snes` já copiada; na primeira vez, escolher a pasta pelo botão da tela vazia):
  1. Carrossel mostra Game Boy Advance, Mega Drive e Super Nintendo; com 3 blocos, a fileira não repete nenhum.
  2. Setas trocam o console; a arte grande troca a cada ~4 s.
  3. Enter abre os jogos do SNES; seta muda o jogo; `adb shell input keyevent KEYCODE_BUTTON_X` marca Chrono Trigger; Esc volta e aparece ★ Favoritos primeiro.
  4. Abrir ★ Favoritos, desmarcar Chrono Trigger: o bloco some e o app volta ao carrossel sem fechar.
  5. Enter num jogo abre o emulador; ao sair do jogo, volta ao launcher.
  6. Menu → Biblioteca abre a tela antiga; voltar retorna ao launcher. Menu → Configurações → Geral → Paleta do launcher = Noite; voltar mostra o launcher em Noite.
  7. Esc no carrossel fecha o app.
  Guardar prints (`adb exec-out screencap -p`) dos passos 1, 3 e 6.
- [ ] **Step 5: Commit** — `Launcher: LauncherActivity como entrada do app, com controles e menu`

---

### Task 7: Documentação e fechamento

**Files:**
- Modify: `docs/specs/0002-launcher-tema-a.md` (marcar passos, registrar no histórico o resultado do roteiro e as decisões tomadas na execução)
- Create: `docs/arquitetura/launcher.md` (como o launcher funciona hoje: arquivos, fluxo de dados, como criar um tema novo implementando `LauncherTheme`)
- Modify: `README.md` (linha "O que muda": launcher em carrossel com 5 paletas e Favoritos)

- [ ] **Step 1: Escrever/atualizar os três arquivos** (até 500 linhas cada).
- [ ] **Step 2: Rodar todos os testes** — `.\gradlew.bat :lemuroid-app:testFreeDynamicDebugUnitTest` → PASS; e `.\gradlew.bat ktlintCheck` → sem erros nos arquivos novos.
- [ ] **Step 3: Commit** — `Docs: launcher tema A`
