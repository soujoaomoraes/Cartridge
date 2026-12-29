# Jogos Java: como funcionam

**Atualizado:** 2026-12-29. Spec: [`../specs/0014-jogos-java.md`](../specs/0014-jogos-java.md). Pesquisa e decisões: [`../referencias/jogos-java.md`](../referencias/jogos-java.md). Detalhes do motor e das mudanças nos arquivos do J2ME Loader: [`../../cartridge-j2me/README.md`](../../cartridge-j2me/README.md).

Os jogos Java (J2ME) dos celulares antigos são mais um console do Cartridge, mas **não passam pelo LibretroDroid**: rodam no motor do **J2ME Loader** (Apache-2.0), copiado para o módulo `cartridge-j2me`. Para a pessoa, é igual aos outros consoles: pasta, launcher, favoritos, controle de toque e menu ☰.

## Diagrama

```mermaid
flowchart TD
    JAR["Pasta java ou j2me<br/>arquivos .jar"] --> IDX["Indexação<br/>JarInfo: nome e ícone do MANIFEST.MF"]
    ZIP["Pasta bios<br/>cartridge-m3g.zip (opcional)"] --> BIOS["CartridgeBios<br/>copia para files/system/java/"]
    IDX --> L["Launcher<br/>ícone do jogo, fundo do console"]
    L -->|GameLauncher| JGA

    subgraph GAME["Processo :game"]
        JGA["JavaGameActivity (app, GPL)<br/>converte o .jar, prepara o 3D"]
        MA["MicroActivity (motor, Apache)<br/>roda o jogo, desenha a tela"]
        TC["JavaTouchControls + JavaKeyInput<br/>controle A + 123 (PadKit)"]
        MENU["JavaGameMenu<br/>☰, tamanho, girar, tamanho automático"]
        M3G["m3g.dex + libjavam3g.so<br/>(3D da Nokia, EPL, só se a pessoa pôs o zip)"]
    end

    JGA -->|JavaGameInstaller| DEX[("files/java/converted/&lt;chave&gt;")]
    JGA -->|M3gModule| M3G
    JGA --> MA
    TC -->|teclas do celular| MA
    MENU --> MA
    M3G -.->|class loader por reflexão| MA
    MENU -->|reiniciar ou novo tamanho| RA["JavaRestartActivity<br/>(processo do app)"]
    RA -->|espera o :game fechar| JGA
```

## O caminho de um jogo
1. **Achar:** o `.jar` só conta numa pasta `java` ou `j2me` (`.jar` também é de outras coisas). O `JarInfo` lê o `MANIFEST.MF`: nome (`MIDlet-Name`) e ícone (`MIDlet-Icon` ou `MIDlet-1`), guardado em `cartridge-java-icones/`. Sem ícone, fica o do console.
2. **Launcher:** o ícone é pequeno (cerca de 32 px). Ele aparece nas miniaturas com pixels nítidos, mas não é esticado como arte grande: `LauncherArt.bigArt` não devolve os ícones de `cartridge-java-icones/`, e os temas PS5 e Artflix mostram o wallpaper do console (no PS3 ele já fica por baixo). A regra do PS5 vale para qualquer jogo sem arte grande, de qualquer console.
3. **Abrir:** o `GameLauncher` abre a `JavaGameActivity` no processo `:game`. Na primeira vez, o `JavaGameInstaller` converte o `.jar` para dex ("Preparando o jogo…") e guarda junto do SHA-256 do arquivo. Se o `.jar` mudar, converte de novo.
4. **3D da Nokia:** se o jogo usa `javax/microedition/m3g` (`M3gModule.usesM3g`) e o `cartridge-m3g.zip` não está na pasta `bios`, aparece um aviso com o link do repositório. Se está, o `M3gModule` confere a versão (`versao.txt`) e a ABI e extrai para `files/java-m3g/<versão>-<conteúdo>-<abi>`, com o dex só de leitura. O motor carrega o 3D por reflexão (`MicroLoader.setM3gClassLoader`): sem o zip, nada muda para os outros jogos.
5. **Jogar:** a `MicroActivity` do motor roda o jogo. O controle de toque do Cartridge (`JavaTouchControls`, layout J2ME da PadKit: direcional, 5, Soft◀, Soft▶, C, "123" para o teclado numérico e "2468", que faz o direcional mandar 2, 4, 6 e 8 na tela de jogo, guardado por jogo) vira teclas Android que o motor converte em teclas do celular (`JavaKeyInput`). O controle físico usa o mapa do `KeyMapper` (A = 5, B = C...). As telas nativas do jogo (listas, formulários, alertas) seguem as regras do `ScreenKeys`.
6. **Menu ☰:** o `JavaGameMenu` troca o menu do motor: continuar, reiniciar, tamanho da tela, girar, ver os controles e sair. Reiniciar e trocar o tamanho precisam de um processo novo (o motor guarda estado global): a `JavaRestartActivity`, no processo do app, espera o `:game` fechar e abre o jogo de novo.
7. **Tamanho automático:** muitos jogos foram feitos para telas menores e não dizem no manifesto. Na primeira abertura, o motor amostra a tela (`Canvas.copyScreen`, `MicroActivity.watchScreenUsage`) e o `ScreenUsage` vê que parte dela muda. Se o jogo cabe num tamanho comum menor, o app troca o tamanho, avisa e reabre o jogo uma vez. A marca `cartridge-tamanho-conferido`, na pasta de configuração do jogo, evita repetir. As regras exatas estão no `README` do motor.
8. **Salvar:** não há "salvar estado". O jogo guarda o próprio progresso (RMS) em `files/java/`, como no celular antigo.

## Segurança
- O motor roda o código dos jogos no processo `:game`, separado do app.
- O `Sandbox` só deixa o jogo abrir `file:` e `resource:`: rede, SMS e Bluetooth recebem "conexão não encontrada". Ele também recusa `capture://` (câmera e microfone).

## Licenças
- **`cartridge-j2me` e `cartridge-j2me-dexlib`:** Apache-2.0, inclusive as mudanças do Cartridge. Esses módulos nunca dependem do código GPL do app: o app chama o motor, e não o contrário.
- **3D da Nokia (M3G):** EPL-1.0, que não combina com a GPL. Fica fora do repositório e do APK, no repositório público [`cartridge-m3g`](https://github.com/soujoaomoraes/cartridge-m3g), que gera o `cartridge-m3g.zip` numa Release. Quem junta as duas coisas é a pessoa, no próprio celular. O mesmo vale para as sequências de tons da Nokia: foram reescritas do zero em Apache-2.0.
- O `SemCodigoEplTest` barra código EPL nos módulos do motor. No Sobre, os créditos explicam isso.
