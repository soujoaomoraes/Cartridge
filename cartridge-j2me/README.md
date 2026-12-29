# cartridge-j2me: motor dos Jogos Java

O motor do **J2ME Loader**, usado pelo sistema "Jogos Java" do Cartridge ([spec 0014](../docs/specs/0014-jogos-java.md)).

- **Origem:** https://github.com/nikita36078/J2ME-Loader, tag `1.9.1`, commit `776f13e364380583338ce73af0bc984a7409f676`.
- **Autores:** Nikita Shakarun, Yury Kharchenko (woesss) e colaboradores do J2ME Loader, e os autores do MicroEmulator e das bibliotecas listadas em `src/main/assets/licenses.html`.
- **Licença:** Apache-2.0 ([`LICENSE`](LICENSE)). **As mudanças do Cartridge neste módulo também são Apache-2.0.** Assim o módulo separado do 3D da Nokia, que é EPL-1.0, depende só de código Apache e nunca do código GPL do Cartridge.
- O conversor de `.jar` para dex (`dexlib`) está no módulo [`cartridge-j2me-dexlib`](../cartridge-j2me-dexlib), que vem do mesmo commit e é Apache-2.0.
- As bibliotecas nativas (`libmicro3d`, `libmmapi_common`, `libmmapi_eas`, `libmmapi_tsf`, `liboboe`, `libc++_shared`) não são compiladas aqui. Vêm do APK oficial da Release 1.9.1, com SHA-256 conferido, pelo [`cartridge-cores/cores.txt`](../cartridge-cores/cores.txt).

## O que ficou de fora
- **Todo o código da Nokia/Symbian (EPL-1.0), que não combina com a GPL do app:**
  - o 3D da Nokia (M3G, JSR-184): `javax/microedition/m3g` e `cpp/m3g`. A pessoa põe esse 3D na pasta `bios`, como uma BIOS (spec 0014);
  - as sequências de tons (`javax/microedition/media/tone`, 13 arquivos). No lugar delas há uma implementação própria, Apache-2.0, escrita só a partir da especificação JSR-135, sem olhar o código da Nokia (ver "Arquivos novos");
  - a entrada "Symbian OS" de `src/main/assets/licenses.html`.
  O teste `SemCodigoEplTest` falha se algum texto de licença EPL ou "Nokia Corporation" voltar a estes módulos.
- **O app do J2ME Loader:** lista de jogos (`applist`, menos `AppItem` e `AppListModel`), `MainActivity`, configurações (`settings`, `ConfigActivity` e as telas e diálogos de `config`), seletor de arquivos (`filepicker` e os dois `Pick*ResultContract`), relatórios de erro (`crashes`, `EmulatorApplication`), sobre (`info`), `storage` e os diálogos do instalador (`InstallerDialog`, `BatchInstallerDialog`). Saíram também os layouts e os estilos do seletor de arquivos (`listitem_checkable`, `listitem_dir`, `list_row_jar`, `list_row_grid_jar`, `FilePickerTheme`, `nnf_separator_color`).
- **Bibliotecas:** ACRA, ffmpeg-kit, Volley, filepicker e a dependência do Oboe para compilar código nativo.
- **Permissões:** o manifesto só pede `VIBRATE`. O app já tem internet e microfone para outras coisas e o processo `:game` herda essas permissões. Por isso a trava fica no código (`Sandbox`, ver abaixo): o jogo só abre `file:` e `resource:` e não captura som nem imagem.

## Mudanças do Cartridge nos arquivos do J2ME Loader
Ao atualizar o J2ME Loader: copie o novo commit, apague o que está em "O que ficou de fora" e refaça estas mudanças. Todas estão marcadas com o comentário `Cartridge`.
1. `javax/microedition/shell/MicroLoader.java`: as duas chamadas ao `Graphics3D` do M3G (`initGraphics3D` e `setUnlitTexturesWorkaround`) passam por `callM3g`, que usa reflexão no class loader dado por `setM3gClassLoader`. Sem ele (sem o módulo do 3D), não faz nada; se o 3D falhar, registra no log.
2. `javax/microedition/util/ContextHolder.java`: `getAppContext()` devolve um contexto guardado por `setAppContext`, que o `setCurrentActivity` preenche. Antes ele vinha do `EmulatorApplication`. **Quem usa o motor fora da `MicroActivity` (o conversor, por exemplo) chama `ContextHolder.setAppContext` antes**; sem isso, o `getAppContext()` falha com uma mensagem clara.
3. `ru/playsoftware/j2meloader/config/Config.java`: `startApp` não abre a `ConfigActivity`. Se o jogo ainda não tem configuração, cria a padrão (`ProfileModel`); a que já existe nunca é apagada. Depois abre o jogo. A pasta do motor é `files/java` (interna do app, sem permissão de armazenamento) e a pasta "e:" dos jogos fica sempre dentro dela. A configuração nova vem sem o teclado virtual do J2ME Loader (o controle de toque é o do Cartridge), com fundo preto e com o tamanho de tela do manifesto do jogo (`ScreenSize`; senão 240x320). `Config.readManifest` lê o manifesto do jogo convertido.
4. `ru/playsoftware/j2meloader/util/FileUtils.java`: `getFilePicker()` usa sempre o seletor do Android (`SAFFileResultContract`).
5. `ru/playsoftware/j2meloader/appsdb/*.java`: `EmulatorApplication.getInstance()` virou `ContextHolder.getAppContext()`.
6. `res/values/styles.xml` e `res/values*/colors.xml`: sem os estilos e cores do seletor de arquivos (sem comentário nos `colors.xml`: só saiu a linha `nnf_separator_color`).
7. `src/main/AndroidManifest.xml`: reescrito. Só a `MicroActivity`, no processo `:game` do Cartridge.
8. `javax/microedition/io/Connector.java`: todo `open*` passa por `Sandbox.checkConnection`.
9. `javax/microedition/media/Manager.java`: `createPlayer(String)` chama `Sandbox.checkPlayerLocator` (sem `capture://`).
10. `src/main/assets/licenses.html`: sem a entrada "Symbian OS".
11. `javax/microedition/shell/MicroActivity.java`: se a configuração do jogo não abre, apaga e fecha o processo (antes reabria o jogo pela tela de configurações, que não existe aqui); o diálogo de saída não tem o botão "Configurações". `Config.startApp` devolve se abriu o jogo.
12. `javax/microedition/lcdui/keyboard/KeyMapper.java`: o mapa padrão ganhou os botões do controle físico (A = 5, B = C, X = Soft◀, Y e Start = Soft▶, L2 = 0, L1 = \*, R1 = #); a `MicroActivity` abre o menu também com Select e Guide (`onKeyUp`).
13. Telas nativas e menu de comandos (regras em `ScreenKeys`): `MicroActivity.dispatchKeyEvent` manda as teclas para o menu de comandos aberto (`Displayable.dispatchMenuKey`) e, nas telas nativas, faz o 5 e o A confirmarem, as soft keys clicarem os botões da barra (`Screen.clickSoftKey`, `ScreenSoftBar.clickSoftKey`) ou do diálogo (`Alert.clickDialogButton`) e as setas tirarem a janela do modo de toque, acordarem a seleção da lista e, se ninguém usar a seta, moverem o foco. `AbstractSoftKeysBar`: o menu guarda a posição escolhida, marca o item como "ativado" (`simple_list_item_activated_1`), fecha com soft key ou C e, no Android 10+, deixa os toques passarem (`setTouchModal(false)`); `MicroActivity.dispatchTouchEvent` fecha o menu num toque fora do controle de toque (marca `ScreenKeys.TOUCH_CONTROLS_TAG`). Só o soltar das teclas cujo apertar o menu usou fica com ele (`ScreenKeys.Pairs`); o das outras segue para o jogo. No controle físico, o popup e o diálogo do `Alert` têm o foco: lá as setas e o A são os do Android, e X, Y e Start passam por `setOnKeyListener`. `openOptionsMenu` fecha o menu de comandos antes de abrir o do motor.
14. Menu ☰ e tela do Cartridge (`MicroActivity`): `setCartridgeMenu` troca o menu do motor pelo do app (☰, Select, Guide e o voltar do Android; a barra de título deixa de mostrar o menu do motor); `pauseGame`, `resumeGame`, `exitGame` (sair sem a pergunta do motor), `setScreenOrientation` e `getAppPath` servem a esse menu; as constantes `ORIENTATION_*` ficaram públicas. `setControlsArea` reserva o espaço do controle de toque: a tela do jogo (Canvas ou nativa) fica acima dele em pé e entre os dois lados deitado, com fundo preto atrás do controle e o fundo claro do tema nas telas nativas. As barras do sistema ficam escondidas também nas telas nativas. Com o menu ☰ aberto, o `onResume` não retoma o jogo (só o fechar do menu retoma). No manifesto, `enableOnBackInvokedCallback="false"`: sem o voltar preditivo do Android 16, a tecla voltar continua abrindo o ☰.

## Arquivos novos do Cartridge (Apache-2.0)
- `src/cartridge/java/org/acra/`: `ACRA` e `ErrorReporter` sem envio de nada, só para o motor funcionar igual.
- `src/cartridge/java/com/arthenica/ffmpegkit/`: classes vazias no lugar do ffmpeg-kit. O efeito é que os sons WAV em ADPCM não são convertidos e só tocam se o Android aceitar o formato. MIDI, WAV comum, AMR e MP3 tocam normalmente.
- `src/cartridge/java/javax/microedition/media/tone/`: sequências de tons (`ToneControl` e `Manager.playTone` da JSR-135) convertidas para MIDI. Escrita do zero a partir da especificação pública, sem o código da Nokia.
- `src/cartridge/java/com/soujoaomoraes/cartridge/j2me/Sandbox.java`: a trava de rede e captura.
- `src/cartridge/java/com/soujoaomoraes/cartridge/j2me/JavaGameInstaller.java`: converte o `.jar` (o mesmo conversor do J2ME Loader) para `files/java/converted/<chave>/` numa pasta temporária e só depois troca pela definitiva. Guarda o SHA-256 do `.jar` (`cartridge-source.sha256`): se o arquivo mudar, converte de novo; se não, abre direto.
- `src/cartridge/java/com/soujoaomoraes/cartridge/j2me/ScreenKeys.java`: o que cada tecla faz nas telas nativas e no menu de comandos, e a marca das camadas do controle de toque.
- `src/cartridge/java/com/soujoaomoraes/cartridge/j2me/ScreenSize.java`: tamanho de tela pelo manifesto (`Nokia-MIDlet-Original-Display-Size`, `Nokia-MIDlet-Target-Display-Size`, `MIDxlet-Application-Resolution`; senão 240x320) e as opções do menu ☰.
- `src/test/java/`: testes (`SemCodigoEplTest`, `SandboxTest`, `ScreenKeysTest`, `ScreenSizeTest` e os das sequências de tons), rodados no CI por `:cartridge-j2me:testDebugUnitTest`.
- `build.gradle.kts`: módulo de biblioteca no lugar do app do J2ME Loader. `FULL_EMULATOR = true`.
