# Jogos Java (J2ME) no Cartridge: pesquisa e decisões

**Criado:** 2026-12-28. Ainda **não é spec**: é a pesquisa e o que o João decidiu na conversa. Vira spec própria depois do Dreamcast.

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
Quase tudo é Apache, MIT, BSD, LGPL (MobileFFmpeg 3.0, MicroEmulator 2.1/Apache) ou MPL-2.0. **Exceção:** a implementação do **3D da Nokia (M3G)** vem de código da Nokia/Symbian sob **Eclipse Public License 1.0**, que não combina com a GPL. Caminhos: levar como peça separada (como o FBNeo, já aceito pelo João), deixar o 3D de fora (2D funciona) ou outra implementação. O 3D da Sony Ericsson (Mascot Capsule) vem do FreeJ2ME (licença a conferir).

**O "3D" não é BIOS:** os celulares antigos tinham uma biblioteca 3D de fábrica que os jogos chamavam; o emulador traz uma cópia em código. A pessoa não coloca nada.

### A ponte (se o SquirrelJME não servir)
Um núcleo do Cartridge que usa o motor do J2ME Loader por dentro do app: o jogo desenha numa imagem escondida, o núcleo manda a imagem para a tela de jogo do Cartridge (como os outros) e os círculos mandam as teclas. Para a pessoa fica igual aos outros consoles (sem salvar estado). Mais trabalho e risco que um núcleo comum; testar antes com um jogo livre.

## Plano decidido
1. **Primeiro testar o SquirrelJME** (é o caminho mais simples: núcleo comum). Teste local, sem mudar o app: baixar o núcleo do buildbot (x86_64 para o emulador), ligar um sistema "Jogos Java" só numa mudança local e rodar os 6 jogos abaixo; comparar com o J2ME Loader (APK do GitHub oficial) no emulador.
2. **Se não rodar bem** (provável nos 3D e nos jogos CLDC 1.1), seguir com a ponte do J2ME Loader.
3. Depois, spec própria. **O teste ainda espera o OK do João** (downloads: núcleo ~250 KB do buildbot e APK ~10 MB do GitHub do J2ME Loader).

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
