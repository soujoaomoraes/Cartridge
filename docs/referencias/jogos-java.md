# Jogos Java (J2ME) no Cartridge: pesquisa e decisões

**Criado:** 2026-12-28. É a pesquisa e o que o João decidiu na conversa. A entrega está na [spec 0014](../specs/0014-jogos-java.md).

## O que o João quer
- Jogar os jogos Java dos celulares antigos (Nokia, Sony Ericsson etc.; ex.: Asphalt, que ele jogava no Nokia C3) **como mais um console do Cartridge**: pasta própria, launcher, capas, favoritos, os nossos controles em círculo e o menu ☰.
- Usa os jogos dele (o app não traz jogos).
- Nome no app: **"Jogos Java"** (não "Celular Java").
- Sem "salvar estado" tudo bem: vale o progresso que o próprio jogo guarda (como no celular antigo).

## Controle: decidido (2026-12-28)
O João escolheu o **controle A com o botão "123"** ("foi genial"). Mockup: [`jogos-java/controle-a-e-123.png`](jogos-java/controle-a-e-123.png) (fonte HTML ao lado).
- **Modo normal (A):** esquerda = direcional (vale 2/4/6/8 e as setas); direita = **5** (OK; acelerar no Asphalt), **0**, **\*** e **#**; em cima, **Soft◀** e **Soft▶** (as teclas de função embaixo da tela dos celulares antigos), **123** e **C**; ☰ do menu.
- **"123" tocado (B):** o lado direito vira o teclado numérico completo (1 a 9, \*, 0, #) em círculos; o direcional continua. Tocar "123" de novo volta ao A.
- Feito com a PadKit, como os outros layouts (`lemuroid-touchinput`).

## Opções de motor
| | SquirrelJME | J2ME Loader | FreeJ2ME / FreeJ2ME-Plus |
|---|---|---|---|
| O que é | Núcleo libretro (RetroArch); máquina Java própria em C | App Android; converte o `.jar` para rodar na máquina Java do Android | Núcleo libretro que chama um Java de computador |
| Roda no Android | **Sim** (está no buildbot do libretro para Android arm64, ~250 KB, atualizado em 2026-12-28) | Sim (é feito para Android) | **Não** (precisa de JVM de PC) |
| Licença | **MPL-2.0** (combina com GPLv3) | **Apache-2.0** (combina com GPLv3); ver "terceiros" abaixo | GPLv3 + ASM (BSD) |
| Maturidade | **Fraca**: o próprio autor diz "trabalho em andamento, nem tudo roda"; o frontend libretro está **não concluído** no plano (`route.mkd`); contas com `float`/`double` incompletas; OpenGL ES/3D "longe demais no futuro" | **Alta**: roda a maioria dos jogos, inclusive 3D; 2,8 mil estrelas, ativo (dez/2026) | Boa no PC |
| Como entra no Cartridge | Igual aos outros consoles: um `.so` a mais, controles, sistema | **Ponte** (ver abaixo): o motor vai no código do app | Não serve |

### Terceiros do J2ME Loader (`app/src/main/assets/licenses.html`)
Quase tudo é Apache, MIT, BSD, LGPL (MobileFFmpeg 3.0, MicroEmulator 2.1/Apache) ou MPL-2.0. **Exceção:** o código da Nokia/Symbian sob **Eclipse Public License 1.0**, que não combina com a GPL: o **3D da Nokia (M3G)** e, descoberto na revisão de 2026-12-29, as **sequências de tons** (`javax.microedition.media.tone`, 13 arquivos; a lista de licenças do J2ME Loader só diz "Symbian OS"). As sequências de tons foram reescritas do zero (Apache-2.0, a partir da JSR-135). Decidido em 2026-12-29: o M3G vai "como uma BIOS" (seção abaixo). O 3D da Sony Ericsson (Mascot Capsule) e o da Motorola são Apache-2.0 (conferido no código) e vão dentro do app.

**O "3D" dos celulares** era uma biblioteca de fábrica que os jogos chamavam; o emulador traz uma cópia em código. Só o 3D da Nokia, por causa da licença EPL, a pessoa põe na pasta `bios` (ver abaixo).

### A ponte (se o SquirrelJME não servir)
Um núcleo do Cartridge que usa o motor do J2ME Loader por dentro do app: o jogo desenha numa imagem escondida, o núcleo manda a imagem para a tela de jogo do Cartridge (como os outros) e os círculos mandam as teclas. Para a pessoa fica igual aos outros consoles (sem salvar estado). Mais trabalho e risco que um núcleo comum; testar antes com um jogo livre.

## Plano decidido
1. **Primeiro testar o SquirrelJME** (é o caminho mais simples: núcleo comum). Teste local, sem mudar o app: baixar o núcleo do buildbot (x86_64 para o emulador), ligar um sistema "Jogos Java" só numa mudança local e rodar os 6 jogos abaixo; comparar com o J2ME Loader (APK do GitHub oficial) no emulador.
2. **Se não rodar bem** (provável nos 3D e nos jogos CLDC 1.1), seguir com a ponte do J2ME Loader.
3. Depois, spec própria. Teste feito em 2026-12-28 com o OK do João (ver "Resultado do teste" abaixo): **o SquirrelJME não serve; segue a ponte do J2ME Loader**.

## Resultado do teste (2026-12-28, emulador x86_64)
Downloads com OK do João: `squirreljme_libretro_android.so.zip` (x86_64, 254 KB, buildbot libretro, nightly de 2026-12-28; `.so` SHA-256 `cbd56255…ddf54d`) e `J2ME_Loader-1.9.1-open-release.apk` (11 MB, GitHub oficial, release 1.9.1; SHA-256 `e6ee4337…fabbc9`). Ficaram só na pasta temporária, fora do git.

### SquirrelJME: não serve (por enquanto)
- Teste com uma troca só local (o sistema TIC-80 apontado para o núcleo e aceitando `.jar`; nada foi para o git): **nenhum jogo abriu**. O LibretroDroid recebe `retro_load_game = false` ("Cannot load game") e o app mostra a tela de erro.
- Causa: o núcleo exige a **biblioteca de classes do SquirrelJME** (`squirreljme-0.3.0.jar` ou `squirreljme.jar`) na pasta de sistema (`squirreljme_libretro.info`), e **não há versão pronta para baixar** (o README diz "no stable released versions"; só compilando o projeto inteiro com Gradle).
- O próprio plano do autor (`route.mkd`, jun/2026) deixa o frontend libretro **desmarcado** ("[ ] RetroArch (libretro)").
- Conclusão: não compensa compilar a biblioteca para um núcleo que o autor ainda não terminou. Rever quando sair a 0.4.0.

### J2ME Loader 1.9.1: roda 5 dos 6
| Jogo | Resultado |
|---|---|
| Bounce (Nokia, 2D) | Roda (menu e fase). No modo "Aceleração de HW" sobrou um pedaço da tela de abertura na imagem do emulador. |
| Asphalt Urban GT (Gameloft 2004, MIDP 1.0) | **Não passa da carga**: erro do próprio jogo em `paint()` (`NullPointerException`, array nulo) em loop, nos modos HW e software e nas telas 240x320 e 176x208. Pode ser versão feita para outro aparelho; testar outra cópia depois. |
| Prince of Persia: Sands of Time (Gameloft) | Roda (abertura, menu, história). Esta versão só aceita **5** e as teclas de função, não o "F" do teclado do J2ME Loader. |
| Speedchaser 3D (M3G) | Roda, **corrida em 3D**. Menus são **listas nativas** (MIDP `List`), desenhadas pelo J2ME Loader como telas Android. |
| Playman Winter Games 3D (M3G, Sony Ericsson) | Roda, prova em 3D. |
| **Asphalt 3: Street Rules 3D** (o mais difícil) | **Roda, corrida em 3D** com HUD, velocímetro e posição; escolheu português sozinho. |

### O que isso muda na ponte
- **3D (M3G) é necessário**: 3 dos 6 jogos, inclusive o Asphalt 3, usam. A parte M3G do J2ME Loader é **EPL-1.0** (não combina com GPL). **Decisão do João (2026-12-29): o 3D da Nokia vai "como uma BIOS"** (ver a seção abaixo).
- **Telas nativas** (listas, formulários, alertas do MIDP) não são desenhadas no `Canvas`: a ponte precisa mostrá-las também (desenhar numa imagem ou abrir por cima do jogo).
- **Teclas**: os jogos variam entre "5", "F" (FIRE) e as teclas de função; o controle decidido (5 no lugar do OK, Soft◀/Soft▶) cobre isso.
- **Tamanho de tela por jogo**: cada jogo tinha um tamanho (176x208, 240x320...). O J2ME Loader guarda isso por jogo (`configs/<jogo>/config.json`); a ponte precisa de um padrão bom e de um ajuste.

## 3D "como uma BIOS" (decisão de 2026-12-29)
Opções vistas: (1) arquivo separado que a pessoa põe na pasta `bios`; (2) o app baixa sozinho, como o FBNeo; (3) mandar os jogos 3D para o app J2ME Loader instalado à parte; (4) reescrever o M3G em GPL (meses). **Escolhida a 1**: o Cartridge nunca traz nem baixa o código EPL; quem junta as duas coisas é a pessoa, no próprio celular (a GPL permite). O módulo é publicado num repositório separado, só com o código do 3D e a licença EPL-1.0 dele, e o README e o aviso do app apontam para ele.

Licenças conferidas no código do J2ME Loader (`master`, 2026-12-28):

| Parte | Onde | Licença | Vai para |
|---|---|---|---|
| 3D da Nokia (M3G, JSR-184), Java | `app/src/main/java/javax/microedition/m3g/` (34 arquivos) | EPL-1.0 (Nokia, código do Symbian) | módulo separado |
| 3D da Nokia, nativo | `app/src/main/cpp/m3g/` (gera `libjavam3g.so`, usa GLES 1.1) | EPL-1.0 | módulo separado |
| 3D da Sony Ericsson (Mascot Capsule v3) | `com/mascotcapsule/micro3d/v3/`, `ru/woesss/j2me/micro3d/`, `cpp/micro3d/` (o `utils.cpp` não tem cabeçalho: vale o `LICENSE` Apache-2.0 do repo) | Apache-2.0 (Yury Kharchenko) | dentro do app |
| 3D da Motorola iDEN | `com/motorola/iden/micro3d/` (18 arquivos) | Apache-2.0 (Yury Kharchenko) | dentro do app |

Separação: fora do próprio pacote, o M3G só é citado em **uma linha** (`MicroLoader.java`: `Graphics3D.setUnlitTexturesWorkaround(...)`), que vira chamada por reflexão. O módulo depende do app (`javax.microedition.lcdui.Graphics`), não o contrário. Plano técnico: o módulo é um par `m3g.jar` (dex) + `libjavam3g.so` por ABI na pasta `bios`; o app copia para a pasta privada (somente leitura, exigência do Android 14+ para dex), põe o dex na cadeia de classloaders dos jogos e carrega o `.so` por caminho (`System.load`) em vez de `System.loadLibrary`. Sem o módulo, os jogos 2D e os da Mascot Capsule rodam e os M3G mostram um aviso.

Quantos jogos isso afeta: no pacote de teste do João, **19 de 2.316** jogos usam M3G (menos de 1%); nenhuma lista pública dá o total.

## Jogos para o teste (do João; nunca no git)
Estão no notebook em `Downloads/` (pacote `1000_J2ME_Games_Pack/1000JavaGames.zip`, 2.316 `.jar` de 2003 a 2006, e `Asphalt-3-3D-Street-Rules_J2ME_EN_v116.jar`).

| Jogo | Caminho no zip | Testa |
|---|---|---|
| Bounce | `All Java Mobile Phone Games/B/Bounce/bounce.jar` | 2D simples da Nokia |
| Asphalt Urban GT | `828 Java Games/AsphaltUrbanGT.jar` | Asphalt 2D (Gameloft, 2004) |
| Prince of Persia: Sands of Time | `All Java Mobile Phone Games/P/Prince Of Persia - Sands Of Time/princeofpersiasot.jar` | 2D Gameloft mais pesado |
| Speedchaser 3D | `All Java Mobile Phone Games/S/Speedchaser3D(1pant)/Speedchaser3D_6630_6680.jar` | 3D da Nokia (M3G) |
| Playman Winter Games 3D | `All Java Mobile Phone Games/P/Playman Winter Games 3D/PlaymanWinterGames3D_K750I.jar` | 3D (M3G) em jogo Sony Ericsson |
| **Asphalt 3: Street Rules 3D** v1.1.6 | arquivo solto | **o mais difícil**: Gameloft, CLDC 1.1 (decimais), MIDP 2.0, M3G |

- O pacote tinha **4 `keygen.exe`** (Silverball, MVRPool, MGSkarting, Geopod): **apagados do zip** a pedido do João em 2026-12-28 (zip conferido: 7.279 arquivos, nenhum `.exe`).
- No pacote há 19 jogos com M3G e nenhum com Mascot Capsule nem de tela deitada (Nokia C3): esses dois tipos ficam sem teste por enquanto.

## Fontes
- SquirrelJME: https://github.com/SquirrelJME/SquirrelJME (`changelog.mkd`, `route.mkd`, `compatibility.mkd`); https://docs.libretro.com/library/squirreljme/
- Buildbot libretro Android: https://buildbot.libretro.com/nightly/android/latest/arm64-v8a/
- J2ME Loader: https://github.com/nikita36078/J2ME-Loader (LICENSE, `licenses.html`)
- FreeJ2ME-Plus: https://github.com/TASEmulators/freej2me-plus ; https://docs.libretro.com/library/freej2me_plus/
- Wiki do Batocera (J2ME): https://wiki.batocera.org/systems:j2me
