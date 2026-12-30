# Ambiente de desenvolvimento (notebook do João, Windows 11)

Tudo grátis e instalado na pasta do usuário, sem precisar de administrador. Editor: VS Code (sem Android Studio).

## O que está instalado

| Item | Onde | Observação |
|---|---|---|
| Java 17 (Microsoft OpenJDK) | `%LOCALAPPDATA%\Programs\jdk-17` | O projeto exige Java 17. Não está no PATH: defina `JAVA_HOME` ao compilar. |
| Android SDK | `%LOCALAPPDATA%\Android\Sdk` | platform-tools, `platforms;android-37.0`, `build-tools;36.0.0`, emulator |
| Imagem do emulador | `system-images;android-34;default;x86_64` | Android 14 sem serviços do Google (mais leve) |
| Emulador `Cartridge_Leve` | `%USERPROFILE%\.android\avd` | 720x1600, 1,5 GB de RAM, 2 núcleos, GPU do host, quick boot |
| Extensões do VS Code | `yuri-schimke.compose-preview`, `vscjava.vscode-gradle` | Pré-visualização das telas Compose sem emulador |
| Jogos de teste | `C:\Users\User\Games\cartridge-roms` | 10 jogos (GBA, Mega Drive, SNES) baixados do MEGA (`/JOGOS`) |

O caminho do SDK fica em `local.properties` (ignorado pelo git).

No emulador: idioma pt-BR (`adb root` + `setprop persist.sys.locale pt-BR` + reiniciar o zygote; a imagem sem Google permite root) e jogos em `/sdcard/ROMs/gba`, `/md`, `/snes` (nomes de pasta que o app recomenda). No primeiro uso do app, escolha a pasta `ROMs` em "Selecione o diretório". Renomear pasta só mudando maiúscula/minúscula falha no `/sdcard`: passe por um nome temporário.

Pré-visualização: extensão Compose Preview no VS Code (`yuri-schimke.compose-preview`, requer AGP 8.13+; o projeto usa 9.1.1). Ela renderiza as funções `@Preview` sem emulador.

## Comandos

```powershell
# Motor dos jogos (uma vez por versão de deps.libretrodroid): o app usa o LibretroDroid do Cartridge,
# compilado no GitHub Actions. Baixe o artefato "libretrodroid" do último workflow verde do branch:
#   gh run download <id> -n libretrodroid -D $env:TEMP\ld   (gh run list --workflow libretrodroid.yml)
# e copie o conteúdo para $env:USERPROFILE\.m2\repository\com\swordfish\libretrodroid\
# Compilar (variante sem Google, núcleos baixados sob demanda)
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\jdk-17"
.\gradlew.bat assembleFreeDynamicDebug
.\gradlew.bat --stop   # libera ~2 GB de RAM depois de compilar

# Emulador
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd Cartridge_Leve -no-boot-anim

# Instalar e abrir
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb install -r lemuroid-app\build\outputs\apk\freeDynamic\debug\lemuroid-app-free-dynamic-debug.apk
& $adb shell monkey -p com.soujoaomoraes.cartridge.debug -c android.intent.category.LAUNCHER 1
```

MEGAcmd: no Git Bash, use `MSYS_NO_PATHCONV=1` para caminhos do MEGA (`/JOGOS`), e no `mega-get` passe o destino local com barras invertidas (pelo PowerShell). Com barras normais ele responde "Write not allowed".

## Armadilhas encontradas

- **Submódulo `lemuroid-cores` (~1,2 GB):** traz os núcleos já compilados para 4 arquiteturas. A tarefa `generateCoreHashes` exige os `.so` para gerar o SHA-256 que confere o núcleo baixado pelo app. Usamos *sparse checkout* com só `x86_64` (emulador) e `arm64-v8a` (celulares), o que dá 516 MB:
  ```bash
  cd lemuroid-cores
  git sparse-checkout set --no-cone '/*' '!*.so' \
    '/lemuroid_core_*/src/main/jniLibs/x86_64/*.so' \
    '/lemuroid_core_*/src/main/jniLibs/arm64-v8a/*.so'
  ```
  Efeito colateral: num aparelho armeabi-v7a ou x86, o hash do núcleo não existe e o download falha. Para gerar APK de release, baixe todas as arquiteturas.
- **8 GB de RAM:** o Gradle (~2 GB) e o emulador (~2,8 GB) juntos travam o notebook. Pare o Gradle (`--stop`) antes de ligar o emulador e feche o Chrome. A imagem com Google APIs e o Android 16 eram pesados demais e foram removidos.
- **Primeira inicialização do emulador:** pode aparecer "System UI isn't responding". Toque em "Wait".
- **Internet instável:** downloads grandes (Adoptium, imagens do SDK) caíram no meio. Repita, ou use outro espelho (o JDK veio de `aka.ms/download-jdk`).
- **Compilação:** a primeira leva ~15 min. As seguintes levam poucos minutos.
- **Testes de unidade:** o projeto original não tinha nenhum. O plano do launcher adiciona JUnit 4 (`testImplementation`) e roda com `.\gradlew.bat :lemuroid-app:testFreeDynamicDebugUnitTest`.
- **Fins de linha:** o git do Windows avisa "LF will be replaced by CRLF". Commite com `git -c core.autocrlf=input commit ...` para não sujar o diff com fins de linha.

## Celular do João (Galaxy M15) pelo Wi-Fi
Pelo cabo USB o adb ficou preso em "offline" (driver do Windows). Pela **depuração sem fio** funciona sem código de pareamento, porque o celular já confia na chave do notebook (`~/.android/adbkey`):
1. No celular: Opções do desenvolvedor › **Depuração sem fio** ligada (mesmo Wi-Fi do notebook).
2. `adb mdns services` mostra `_adb-tls-connect._tcp  <ip>:<porta>` (a porta muda a cada vez que a depuração sem fio é ligada).
3. `adb connect <ip>:<porta>` e depois `adb -s <ip>:<porta> install -r <apk>`.
Aparelho: SM-M156B, Android 16, `arm64-v8a`, MediaTek mt6835 (Dimensity 6100+), 3,6 GB de RAM visíveis (4 GB), tela 1080x2340. O build de teste `com.soujoaomoraes.cartridge.debug` fica ao lado de outros apps (o Lemuroid original também está instalado). Nunca apague dados do aparelho.
