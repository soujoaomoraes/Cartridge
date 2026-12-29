# Spec 0014: Jogos Java

**Status:** em andamento (OK do João em 2026-12-29: "siga o projeto"). **Criada:** 2026-12-29. **Atualizada:** 2026-12-29.

## O que é
Os jogos Java dos celulares antigos (Nokia, Sony Ericsson, Motorola; ex.: Asphalt) viram **mais um console do Cartridge**, chamado **"Jogos Java"**: pasta própria, launcher, favoritos, os controles em círculo e o menu ☰. É a última peça da **v1.0** (com Wii, GameCube e Dreamcast, já no app).

A pesquisa, o teste dos motores e as decisões do João estão em [`docs/referencias/jogos-java.md`](../referencias/jogos-java.md). Resumo do que já está decidido:
- **Motor:** o do **J2ME Loader** (Apache-2.0), que rodou 5 de 6 jogos de teste, inclusive o Asphalt 3 em 3D. O SquirrelJME não abriu nenhum (2026-12-28).
- **Controle:** o **A com o botão "123"** (escolhido pelo João em 2026-12-28).
- **3D da Nokia (M3G, EPL-1.0) "como uma BIOS"** (decidido pelo João em 2026-12-29): arquivo separado que a pessoa põe na pasta `bios`. O 3D da Sony Ericsson e o da Motorola são Apache e vão dentro do app.
- Sem "salvar estado": vale o progresso que o próprio jogo guarda, como no celular antigo.

## Casos de uso
- Como jogador, coloco meus `.jar` numa pasta `java` (ou `j2me`) e eles aparecem no launcher com o nome e o ícone do próprio jogo.
- Como jogador, jogo com o direcional, o **5** (OK), as **teclas de função** (Soft◀ e Soft▶) e, tocando em **"123"**, o teclado numérico inteiro.
- Como jogador, uso os menus feitos de listas e telas do próprio celular (ex.: Speedchaser 3D) com o direcional e o 5.
- Como jogador, troco o **tamanho de tela** de um jogo no menu ☰ quando ele foi feito para outro celular.
- Como jogador sem o arquivo do 3D da Nokia, jogo os 2D e os 3D da Sony Ericsson. Ao abrir um jogo 3D da Nokia, vejo um aviso dizendo o que pôr na pasta `bios` e onde achar.
- Como jogador com o arquivo do 3D na pasta `bios`, jogo o Asphalt 3 e os outros 3D da Nokia.
- Como jogador, saio do jogo e volto depois: recordes e progresso salvos pelo jogo continuam lá.

## Fora do escopo
- Trazer jogos no app ou baixar o 3D da Nokia sozinho: nunca.
- Salvar estado, truques e avançar rápido.
- Internet, SMS, Bluetooth, câmera e localização dos jogos (multijogador, ranking online). O jogo recebe "sem conexão".
- Arquivos `.jad` sozinhos (sem o `.jar`) e baixar jogos pela internet, como o celular fazia.
- Jogos DoJa (i-mode japonês), BlackBerry e Mascot Capsule v4.
- Tela de configurações do J2ME Loader (filtros, teclado próprio dele, temas): o Cartridge usa só o motor.
- Traduzir os textos novos para outras línguas além de pt-BR e inglês.

## Como vai funcionar

### Motor: módulo `cartridge-j2me`
- Um **módulo Gradle novo** com o motor do J2ME Loader copiado de um commit fixo (anotado no `README` do módulo, com o `LICENSE` Apache e os créditos). Ficam: `javax.microedition.*` (menos `m3g`), as APIs dos fabricantes (`com.nokia`, `com.siemens`, `com.motorola`, `com.mascotcapsule`, `com.vodafone`, `com.jblend`...), `org.microemu`, o `MicroLoader`, o conversor de `.jar` (`dexlib`) e as partes nativas (`micro3d`, som MIDI `sonivox`/`mmapi`). Saem: o app do J2ME Loader (lista de jogos, configurações, ACRA, câmera, seletor de arquivos).
- **Licença:** o módulo continua Apache-2.0, **inclusive as nossas mudanças dentro dele**. Assim o módulo do 3D (EPL) depende só de código Apache, nunca do código GPL do Cartridge.
- **Sem código EPL no app:** além do M3G, o J2ME Loader traz as sequências de tons da Nokia (`javax.microedition.media.tone`, EPL-1.0). Elas saem e são reescritas do zero pelo Cartridge, em Apache-2.0, a partir da especificação JSR-135 (por quem não leu o código da Nokia). O teste `SemCodigoEplTest` barra a volta de qualquer arquivo EPL.
- Para atualizar com o J2ME Loader: trocar o commit e reaplicar as poucas mudanças, listadas no `README` do módulo (mesma regra do fork: mudar pouco).
- **Som:** o J2ME Loader usa o `ffmpeg-kit` para os sons que não são MIDI. O `ffmpeg-kit` foi arquivado e pesa muito. No passo 1, ver se dá para ficar só com o MIDI (`sonivox`) e o WAV pelo Android. Se algum jogo de teste perder som importante, decidir com o João.

### A tela de jogo Java
- Uma **`JavaGameActivity` nova** no processo separado `:game`, como os outros consoles. **Não passa pelo LibretroDroid**: o motor desenha numa `View` do Android, e por cima vão os controles de toque da PadKit e o ☰ do Cartridge. O processo fecha ao sair do jogo, porque o motor guarda estado global.
- **Abrir um jogo:** na primeira vez, o `.jar` é convertido (`converted.dex`) e guardado em `files/java/<id do jogo>/`, ao lado dos dados que o jogo salva (RMS). Nas outras vezes, abre direto. Mostrar "Preparando o jogo…" enquanto converte.
- **Teclas:** os círculos e o controle físico chegam como teclas do celular (`Canvas.KEY_NUM0..9`, `*`, `#`, as setas e as soft keys). No controle físico: direcional = setas, A = 5, B = C (voltar), X = Soft◀, Y = Soft▶, Start = Soft▶, L1 = \*, R1 = #, L2 = 0; Select e Guide abrem o menu (mudou no passo 4: sem isso, quem joga só com o controle não tinha como abrir o menu nem sair).
- **Telas nativas (listas, formulários, alertas):** o motor já as mostra como telas Android. Elas aparecem no lugar da imagem do jogo, com os mesmos controles: o direcional move o foco, o 5 escolhe e as soft keys acionam os comandos.
- **Menu ☰:** sair, reiniciar, tamanho de tela, girar a tela e ver os controles. Sem "salvar/carregar estado".
- **Tamanho de tela:** usa o atributo do jogo quando ele existe (`Nokia-MIDlet-Original-Display-Size` e parecidos no `MANIFEST.MF`). Senão, **240x320**, a tela do Nokia X2 e a mais comum. Opções no ☰: 128x160, 176x208, 176x220, 240x320, 320x240 e 360x640. Guarda por jogo.

### O sistema "Jogos Java"
- `SystemID.JAVA("j2me")`, `MetaSystemID`, `LauncherSystems` (Celulares · 2002, cor própria), `ArtPack` (procurar o J2ME no Art Book Next e no Epic Noir; se não tiver, só o ícone) e um ícone vetorial próprio, sem arte de terceiros.
- **Arquivos:** `.jar`. É uma extensão de outros usos também, por isso só conta nas pastas `java` ou `j2me`, como o `.chd` do Dreamcast.
- **Nome e capa:** lidos do `MANIFEST.MF` do próprio `.jar` (`MIDlet-Name`; ícone de `MIDlet-Icon` ou `MIDlet-1`). O ícone é pequeno e é ampliado sem borrar, com pixels nítidos. Sem ícone, mostra o ícone do console. Tudo vem do arquivo da pessoa: o app não baixa nem traz capas.
- A tela "Ajuda › Guia de uso" e o README ganham a pasta `java` e o arquivo do 3D.

### 3D da Nokia como BIOS
- **Repositório novo e público, `cartridge-m3g`**, só com o código do 3D da Nokia (os 35 arquivos Java de `javax/microedition/m3g` e o nativo `cpp/m3g`), a licença EPL-1.0 e os créditos da Nokia. Um workflow do GitHub Actions compila contra o `cartridge-j2me` (Apache) e publica um arquivo **`cartridge-m3g.zip`** numa Release. Dentro do zip vão `m3g.dex`, `libjavam3g.so` (arm64-v8a e x86_64) e `versao.txt`.
- A pessoa baixa o zip e põe na pasta `bios`. O `CartridgeBios` reconhece o zip pelo nome e copia para `files/system/java/`.
- **No jogo:** a cópia fica somente leitura (o Android 14+ exige isso para dex), o `m3g.dex` entra na cadeia de classloaders do jogo e o `.so` é carregado por caminho. A única linha do motor que chama o M3G (`MicroLoader`: `Graphics3D.setUnlitTexturesWorkaround`) passa a ser feita por reflexão e só quando o módulo existe.
- **Sem o arquivo:** o app olha o `.jar` antes de abrir. Se ele usar classes `javax/microedition/m3g/`, aparece o aviso: "Este jogo usa o 3D da Nokia. Coloque o arquivo cartridge-m3g.zip na pasta bios", com o link do repositório. Os outros jogos abrem normalmente.
- **Versão:** o `versao.txt` do zip precisa bater com a versão que o app espera. Senão, aviso pedindo o zip novo.
- **Licença:** o Cartridge nunca traz nem baixa o código EPL. Quem junta as duas coisas é a pessoa, no próprio celular, o que a GPL permite. O Sobre e o README explicam isso.

### Tamanho, custo e segurança
- O motor sem o app do J2ME Loader e sem o `ffmpeg-kit` deve somar poucos MB ao APK arm64. Medir no passo 1.
- O motor roda o código dos jogos dentro do processo `:game`, que já é separado do app. O manifesto não ganha permissões. Como o app já tem internet e microfone para outras coisas, a trava fica no código: o `Sandbox` só deixa o jogo abrir `file:` e `resource:` (o resto recebe "conexão não encontrada", como um celular sem rede) e recusa `capture://` (câmera e microfone).
- Custo zero: o GitHub Actions do `cartridge-m3g` fica na cota grátis de repositórios públicos.

## Passos
- [x] 1. Módulo `cartridge-j2me` com o motor (commit fixo, `README`, `LICENSE`) compilando no Cartridge. Medir o tamanho e decidir o som (`ffmpeg-kit`).
- [x] 2. `JavaGameActivity` abrindo um `.jar` de teste no emulador, com conversão, guarda em `files/java/` e o processo fechando ao sair.
- [x] 3. Sistema "Jogos Java" (`SystemID`, `MetaSystemID`, launcher, ícone, pasta `java`/`j2me`), com nome e ícone lidos do `MANIFEST.MF`. Testes de unidade para ler o manifesto, para o `.jar` fora da pasta `java` e para o aviso do 3D.
- [x] 4. Controle A + "123" na PadKit e o controle físico, com as teclas de celular.
- [x] 5. Telas nativas (listas e formulários) com o direcional, o 5 e as soft keys (testado com o Bounce e o Spruce TicTacToe; o Speedchaser 3D fica para o passo 7, porque precisa do 3D).
- [ ] 6. Menu ☰ (tamanho de tela por jogo, girar, sair) e tamanho de tela pelo manifesto.
- [ ] 7. Repositório `cartridge-m3g` (público, EPL), workflow e Release do zip. O app reconhece o zip na pasta `bios`, carrega o 3D e avisa quando ele falta. Teste com o Asphalt 3, o Speedchaser 3D e o Playman.
- [ ] 8. Os 6 jogos de teste no emulador; depois, no celular do João.
- [ ] 9. Guia de uso, README, Sobre (créditos do J2ME Loader e da Nokia), arquitetura e `CLAUDE.md`.
- [ ] 10. **v1.0**: Release com APK **só com o OK do João**.

## Histórico
- 2026-12-28: teste dos motores (SquirrelJME não serve; J2ME Loader roda 5 de 6) e controle A + "123" escolhido.
- 2026-12-29: licenças conferidas no código do J2ME Loader. O M3G é EPL-1.0 e só uma linha fora dele o usa; Mascot Capsule e Motorola são Apache. O João escolheu o 3D da Nokia "como uma BIOS" (caminho 1). Spec escrita.
- 2026-12-29: o João aprovou a spec ("siga o projeto"). Também decidiu: **núcleos continuam dentro do APK e sem botão de doação** (doação exigiria tirar FBNeo e MAME do APK, que proíbem pedir doações; ele preferiu manter como está).
- 2026-12-29: **passo 1 feito.** Módulos `cartridge-j2me` (motor) e `cartridge-j2me-dexlib` (conversor), cópia do J2ME Loader 1.9.1 (commit `776f13e`) sem o M3G e sem as telas do app; mudanças listadas em `cartridge-j2me/README.md`. **Som:** sem o `ffmpeg-kit` (ele só convertia WAV em ADPCM; ficou uma classe vazia no lugar), MIDI e o resto tocam. **Nativo:** o PC não tem NDK (2 GB, disco a 91%); as 6 bibliotecas nativas vêm do APK oficial 1.9.1 pelo `cores.txt`, que agora aceita `<pacote>#<caminho>`. **Tamanho:** cerca de 0,9 MB de nativo por ABI (comprimido) mais o código Java; o APK de teste subiu cerca de 2 MB. Achado: o motor chama o M3G em dois lugares (`initGraphics3D` também), os dois por reflexão. 224 testes passando; o app abre no emulador.
- 2026-12-29: **revisão independente do passo 1** achou mais código EPL da Nokia: as sequências de tons (`javax.microedition.media.tone`). O PR #72 ainda não tinha merge. Pacote retirado e reescrito do zero (Apache, a partir da JSR-135, por um agente que não leu o código da Nokia); entrada "Symbian OS" retirada do `licenses.html`; teste `SemCodigoEplTest` no CI. Também: `Sandbox` (rede e captura), `Config.startApp` não apaga mais a configuração salva, `callM3g` com class loader explícito e log, `ContextHolder` com erro claro.
- 2026-12-29: **passos 2 e 3 feitos (juntos).** O launcher abre o `.jar` pela `JavaGameActivity` (processo `:game`): copia o arquivo, converte na primeira vez (`JavaGameInstaller`, guarda em `files/java/`) e passa para a `MicroActivity` do motor, que fecha o processo ao sair. Até o passo 4 o controle é o teclado virtual do próprio J2ME Loader. Sistema "Jogos Java" (`j2me`) com pasta `j2me` ou `java` (o `.jar` fora delas não vira jogo), ícone próprio de celular, "Celulares · 2002" no launcher. Nome e ícone vêm do `MANIFEST.MF` na procura de jogos (`JarInfo`: `MIDlet-Name`, senão o nome do `MIDlet-1`; `MIDlet-Icon`, senão o ícone do `MIDlet-1`). Testado no emulador: Bounce e Prince of Persia abrem, a bola anda, a reabertura não converte de novo, sair volta ao launcher. Achados: (1) o Epic Noir não tem fundo para `j2me`, então o console usa o fundo padrão; (2) o Bounce desenha 128×128 numa tela de 240×320 e sobra a imagem da abertura embaixo: resolve no passo 6 (tamanho da tela pelo manifesto/por jogo); (3) o menu do jogo e o "Sair" ainda são os do J2ME Loader (passo 6); (4) a procura não relê jogos já cadastrados, então nome e ícone só aparecem para `.jar` novos (não afeta ninguém: o sistema é novo). 236 testes passando.
- 2026-12-29: **revisão independente dos passos 2 e 3**, consertos: (1) sair da tela de erro fecha o processo `:game` (antes a trava ficava presa e nenhum jogo, de nenhum console, abria); (2) girar a tela durante a preparação não a corta mais (`configChanges`, como a tela de jogo); (3) a chave do jogo (pasta dos saves e da configuração) vem do **nome do arquivo**, não do endereço: trocar a pasta de jogos não perde os saves; (4) dois toques rápidos não abrem duas telas (`singleTop`); (5) jogos Java não cancelam as tarefas de fundo do app (não há fim de jogo para reagendar); (6) configuração ilegível não abre o jogo em laço: é apagada e o processo fecha; (7) sem o botão "Configurações" no diálogo de saída do motor (só reabria o jogo). Testado no emulador com um `.jar` quebrado: aparece a mensagem, voltar fecha o processo e o Bounce abre em seguida. **Ficou para depois:** o atalho externo de jogo espera um resultado que o jogo Java não devolve (a tela de carregamento fica por trás); "jogado por último" não é marcado para jogos Java; ícones de jogos removidos não são apagados (poucos KB); `.jar` cujo nome tenha "java" em qualquer pasta vira jogo (mesma regra herdada dos outros consoles).
- 2026-12-29: **passo 4 feito.** Controle de toque A + "123" como no desenho aprovado: direcional com Soft◀ e "123" em cima; à direita, círculo com #, \*, 5 e 0, mais C, Soft▶ e ☰; o "123" troca o círculo pelo teclado do celular (1 a 9, \*, 0, #) e volta. Layouts em `lemuroid-touchinput` (`J2ME.kt`, no molde do Saturn); no app, `JavaTouchControls` põe duas camadas (uma por lado, presas nos cantos de baixo) por cima da tela do motor quando ela abre, e `JavaKeyInput` transforma cada toque em tecla Android (setas, `KEYCODE_0..9`, `STAR`, `POUND`, `SOFT_LEFT/RIGHT`, `DEL` = C), que o motor traduz em tecla do celular. Assim o módulo Apache não depende do código GPL. Os toques fora dos controles chegam ao jogo (jogos de toque, listas). O teclado virtual do J2ME Loader fica desligado e o fundo é preto. Controle físico: A = 5, B = C, X = Soft◀, Y e Start = Soft▶, Select = 0, L1 = \*, R1 = # (L1/R1 decididos por mim: o \* e o # ficam à mão). O ☰ abre por enquanto o menu do motor (o do Cartridge é o passo 6). Testado no emulador: no Bounce a seta move a bola e para cima pula, o "123" troca o teclado, o Start do controle pausa; deitado, os controles ficam dos lados. Achados para o passo 6: a barra de título do motor e uma faixa branca (barra do sistema) aparecem deitado; nas telas nativas o ☰ cobre o comando "BACK" do jogo. 242 testes passando.
- 2026-12-29: **revisão independente do passo 4**, consertos: (1) no controle físico, Select e Guide abrem o menu (o B virou C e ninguém mais chegava ao menu sem tocar na tela); o 0 foi para o L2; (2) deitado, cada lado do controle tem no máximo 230 dp de largura (com 300 dp as áreas de toque cobriam ~70% da tela); (3) as teclas são soltas antes da pausa do motor (Android 10+). Ficou para depois: os ajustes do controle de toque (tamanho, posição) ainda não valem para os Jogos Java; configurações criadas antes deste passo continuam com o teclado do J2ME Loader (só nos aparelhos de teste).
- 2026-12-29: **passo 5 feito.** Telas nativas (listas, formulários, alertas) e o menu de comandos ("Menu" da soft key) respondem ao controle de toque e ao físico: setas movem, 5 e A escolhem, Soft◀/X e Soft▶/Y/Start clicam os botões da barra ou do alerta, C fecha o menu. Achado no caminho: as teclas do controle de toque não passam pela parte do Android que sai do modo de toque, e cada toque no controle põe a janela nesse modo; aí a lista esconde o item escolhido e a primeira tecla só o mostra de novo. Por isso a `MicroActivity` sai do modo de toque, acorda a seleção e só então manda a tecla; nos formulários, ela mesma move o foco. O menu de comandos guarda a própria posição e marca o item como "ativado" (aparece mesmo no modo de toque); no Android 10+ ele deixa os toques passarem para o controle e fecha num toque fora dele. Regras em `ScreenKeys` (módulo Apache), com testes. O Speedchaser 3D fecha sem o 3D da Nokia (passo 7); testado no emulador com o menu do Bounce (lista nativa) e o Spruce TicTacToe (Canvas com menu, lista de escolha e alerta). Para o passo 6: nas telas nativas a barra do sistema aparece, os controles ficam claros sobre o fundo branco e o ☰ cobre o botão da direita ("OK", "BACK"); no Android 9 e antes, um toque no controle ainda fecha o menu de comandos. 25 testes do motor.
