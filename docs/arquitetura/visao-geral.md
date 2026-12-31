# Visão geral: como o Cartridge funciona

**Atualizado:** 2026-12-30. Este é o mapa. Os detalhes de cada parte ficam nos outros documentos de `docs/arquitetura/`:
- [`launcher.md`](launcher.md): tela inicial e temas;
- [`nucleos.md`](nucleos.md): núcleos, BIOS, Saturn, Wii e GameCube;
- [`jogos-java.md`](jogos-java.md): Jogos Java (motor do J2ME Loader, fora do LibretroDroid);
- [`jogar-com-amigos.md`](jogar-com-amigos.md): jogar com amigos na mesma rede (até 4, mudança no motor LibretroDroid);
- [`cabo-link.md`](cabo-link.md): cabo link do GBA pela rede (mGBA Splitscreen + jogar com amigos);
- [`ci.md`](ci.md): CI;
- [`release.md`](release.md): APK;
- [`pagina.md`](pagina.md): site.

O Cartridge é um fork do **Lemuroid** (GPLv3). O Lemuroid já fazia o trabalho pesado: achar os jogos, rodar os emuladores, controles de toque e salvar. O Cartridge trocou a tela inicial por um **launcher com temas** e acrescentou consoles e ajustes. Regra do fork: mudar pouco os arquivos do Lemuroid e pôr o que é novo em arquivos novos, para conseguir trazer as atualizações dele.

## Diagrama

```mermaid
flowchart TD
    P([Pessoa]) -->|toca / controle| L

    subgraph APP["Processo principal do app"]
        L["Launcher<br/>LauncherActivity + temas Artflix, PS5, PS3"]
        CFG["Configurações<br/>pasta de jogos, tema, artes, fundos"]
        IDX["Indexação da biblioteca<br/>LibraryIndexScheduler → LemuroidLibrary"]
        DB[("Banco Room<br/>RetrogradeDatabase:<br/>jogos, favoritos, último jogado")]
        ART["Artes e fundos<br/>Art Book Next, Epic Noir<br/>(WorkManager, baixados do GitHub dos autores)"]
    end

    subgraph SCAN["Como um arquivo vira jogo"]
        SAF["Pasta escolhida pela pessoa<br/>(seletor do Android, SAF)"]
        META["LibretroDBMetadataProvider<br/>CRC, serial, nome, extensão, pasta"]
        SER["SerialScanner<br/>cabeçalho do disco (PS1, PS2, GC, Wii...)"]
        BIOS["CartridgeBios<br/>BIOS pela pasta bios e neogeo.zip"]
    end

    subgraph GAME["Processo :game (separado)"]
        GA["GameActivity<br/>BaseGameScreenViewModel"]
        IN["GameViewModelInput<br/>escolhe o controle de cada porta (libretroId)"]
        SV["GameViewModelSaves<br/>SRAM, estados, salvamento automático"]
        TOUCH["Controles de toque<br/>lemuroid-touchinput (PadKit):<br/>círculos por console"]
        LD["LibretroDroid<br/>(desenha com OpenGL, toca o som, passa teclas)"]
        CORE["Núcleo libretro (.so)<br/>ex.: Dolphin, PPSSPP, PCSX ReARMed"]
        ASSET["Arquivos de apoio<br/>ex.: DolphinAssetsManager"]
    end

    CFG --> SAF
    SAF --> IDX
    IDX --> META
    IDX --> SER
    IDX --> BIOS
    META --> DB
    SER --> DB
    DB --> L
    ART --> L
    L -->|abrir jogo: GameInteractor / GameLauncher| GA
    GA --> IN
    GA --> SV
    TOUCH --> IN
    IN --> LD
    SV <--> LD
    LD <--> CORE
    ASSET --> CORE
    SV -->|arquivos .srm e .state| FS[("Armazenamento do app")]
```

## O caminho de um jogo, passo a passo
1. **Pasta:** a pessoa escolhe a pasta de jogos (Configurações › pasta de jogos), pelo seletor do Android (`StorageFrameworkPickerLauncher`). O app guarda a permissão para aquela pasta. No Android 16 do celular do João esse seletor já travou, e reiniciar o celular resolveu (ver `CLAUDE.md`).
2. **Indexação:** o `LibraryIndexScheduler` roda o `LemuroidLibrary`, que lê os arquivos pelo `StorageAccessFrameworkProvider`. Para cada arquivo, o `LibretroDBMetadataProvider` tenta, em ordem:
   1. CRC;
   2. serial (lido pelo `SerialScanner`);
   3. nome;
   4. extensão exclusiva de um console;
   5. cabeçalho de console conhecido;
   6. nome da pasta mais extensão aceita.

   O resultado (jogo, console e capa do banco libretro) vai para o banco Room. Arquivos de BIOS (pasta `bios`, `neogeo.zip`) vão para `filesDir/system/` pelo `CartridgeBios`. Eles não viram jogo.
3. **Launcher:** a `LauncherActivity` lê o banco (`GameDao`) e monta os blocos por console (`MetaSystemID`). Cada tema desenha esses blocos do seu jeito. Capas, artes e fundos vêm do banco libretro, do Art Book Next e do Epic Noir, ou de arquivos da própria pessoa (`_arte`, fundo escolhido).
4. **Abrir:** o `GameInteractor`/`GameLauncher` abre a `GameActivity` num **processo separado (`:game`)**. Se o jogo travar, o app não cai junto. O `largeHeap` do manifesto dá memória para estados grandes (o do Wii tem cerca de 109 MB).
5. **Rodar:**
   - o `GameLoader` acha o núcleo (`.so`) dentro do APK;
   - o **LibretroDroid** carrega esse núcleo, desenha a imagem e toca o som;
   - o `GameViewModelInput` diz ao núcleo qual controle está em cada porta, pelo `libretroId`;
   - os **controles de toque** (círculos, `lemuroid-touchinput`) e os controles físicos mandam as teclas.
6. **Salvar:** o `GameViewModelSaves` grava a memória do cartucho (`.srm`) e os estados (`.state`, com salvamento automático ao sair), pelo `SavesManager` e pelo `StatesManager`.

## Onde ficam os núcleos
- **APK de Release (`freeBundle`, só arm64):** todos os núcleos vão dentro do APK. Os do Lemuroid vêm do submódulo `lemuroid-cores` (LemuroidCores 1.18). Os do Cartridge (TIC-80, PICO-8, Saturn, Dreamcast) vêm do módulo `cartridge-cores`: baixados na compilação das Releases `nucleos-*`, com SHA-256 conferido.
- **Build de teste (`freeDynamic`):** baixa cada núcleo do GitHub na primeira vez que o console abre (`CoreUpdaterImpl`). Se o arquivo já estiver em `files/cores/1.18/`, usa esse. É assim que testamos no emulador núcleos que só existem para celular, como o Dolphin x86_64 compilado pelo `teste-wii.yml`.
- **Licenças:** a de cada núcleo fica em `assets/licenses/nucleos/` e aparece no Sobre.

## Lado de fora do app (GitHub Actions)
| Workflow | O que faz |
|---|---|
| `checkstyle.yml` | CI de cada PR: ktlint no `cartridge-cores`, testes e APK de teste. É o check `build`, que o `master` protegido exige. |
| `libretrodroid.yml` | Testa o jogo com amigos e compila o motor LibretroDroid com as mudanças de `cartridge-libretrodroid` (a ação `.github/actions/libretrodroid` faz o mesmo, com cache, no `checkstyle.yml` e no `publish.yml`). |
| `nucleos.yml` | Compila os núcleos próprios do Cartridge com NDK e commits fixos (e os patches de `cartridge-cores/patches/`) e gera os arquivos das Releases `nucleos-*`. |
| `teste-saturn.yml`, `teste-wii.yml` | Só teste: núcleos x86_64 e homebrew para o emulador. Nunca distribuídos. |
| `publish.yml` | Tag `v*`: compila, assina e publica o APK como pré-lançamento. Pede o OK do João. |
| `pages.yml` | Página do app no GitHub Pages (pasta `site/`). |

## Módulos do código
| Módulo | Papel |
|---|---|
| `lemuroid-app` | Telas: launcher, jogo, menu do jogo, configurações. Inclui os testes do Cartridge. |
| `retrograde-app-shared` | Consoles (`GameSystem`, `SystemID`, `MetaSystemID`), controles por console, banco, BIOS, saves. |
| `lemuroid-touchinput` | Controles de toque (PadKit): um layout por console (ex.: `Wii.kt`, `GCN.kt`). |
| `lemuroid-metadata-libretro-db` | Reconhece o jogo pelo banco do libretro. |
| `lemuroid-app-ext-free` | Baixa núcleos no build de teste (`CoreUpdaterImpl`). |
| `cartridge-cores` | Núcleos próprios do Cartridge (lista fixa `cores.txt`). |
| `cartridge-libretrodroid` | Mudanças do Cartridge no motor LibretroDroid (jogo com amigos), compiladas no GitHub Actions. Ver [`jogar-com-amigos.md`](jogar-com-amigos.md). |
| `cartridge-j2me` | Motor dos Jogos Java (J2ME Loader, **Apache-2.0**; nunca depende do código GPL do app). Ver [`jogos-java.md`](jogos-java.md). |
| `cartridge-j2me-dexlib` | Conversor de `.jar` para dex do J2ME Loader (Apache-2.0). |
| `lemuroid-cores` (submódulo) | Núcleos do LemuroidCores para o APK de Release. |

## Como foi construído (specs)
1. **0001**, nome e créditos: o app virou Cartridge, mantendo os créditos ao Lemuroid.
2. **0002 a 0006**, launcher:
   - tema Artflix (A), as 5 paletas e os Favoritos;
   - artes do Art Book Next;
   - tema PS5 (B), com os fundos Epic Noir;
   - modo em pé;
   - tema PS3 (C).
3. **0007**, PICO-8 e TIC-80: primeiros núcleos próprios (`cartridge-cores`, `nucleos.yml`).
4. **0008**, trocar o fundo de cada console pelo app.
5. **0009**, primeira Release com APK (v0.1), assinada.
6. **0010**, Sega Saturn: Yabause e YabaSanshiro; a BIOS fica numa pasta `bios`.
7. **0011**, frontend único:
   - os temas substituem a tela do Lemuroid;
   - pesquisa e ícone;
   - núcleos dentro do APK;
   - Releases v0.2 e v0.3.
8. **0012**, Wii e conserto dos gatilhos do GameCube: mesmo núcleo Dolphin, três controles e `largeHeap`.
9. **0013**, Dreamcast e Configurações:
   - Flycast com um patch nosso (tamanho da imagem), Release `nucleos-2026-12-28`, cache por jogo;
   - Configurações em grupos (Ajuda no fim), Guia de uso e Sobre em telas com rolagem.

10. **0014**, Jogos Java:
   - motor do J2ME Loader no módulo `cartridge-j2me` (Apache), aberto pela `JavaGameActivity` em vez do LibretroDroid; o SquirrelJME não abriu nenhum jogo de teste;
   - controle A + "123", telas nativas, menu ☰ e tamanho de tela automático;
   - 3D da Nokia (EPL) "como uma BIOS", no repositório separado `cartridge-m3g`.

## O que vem (ver `CLAUDE.md`)
- **v1.0:** a próxima Release com APK (Wii, GameCube, Dreamcast e Jogos Java). Pede o OK do João.
