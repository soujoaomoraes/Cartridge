# Spec 0013: Dreamcast e Configurações reorganizadas

**Status:** em andamento. **Criada:** 2026-12-28. **Atualizada:** 2026-12-28.

## O que é
Duas entregas na mesma spec, como o João pediu ("Fazendo também com Dreamcast. E aproveitar", 2026-12-28):
1. **Dreamcast** como console novo, pelo núcleo Flycast. É o terceiro dos consoles escolhidos para a v1.0 (Wii e GameCube já estão no app).
2. **Configurações reorganizadas.** O "Sobre" corta o texto (janela sem rolagem), mistura guia e créditos e fica no meio da lista, onde o João não o achou.

O João aprovou a proposta abaixo em 2026-12-28 ("do jeito que você faria e recomendou").

## Casos de uso
- Como jogador, coloco meus jogos de Dreamcast (`.chd`, `.cdi`, `.gdi` com as faixas, `.m3u`) numa pasta `dc` e eles aparecem no launcher com a arte do console.
- Como jogador sem BIOS, jogo assim mesmo. Quem tem a BIOS dele coloca na pasta `bios`.
- Como jogador, uso o controle de toque com A B X Y no círculo, direcional, analógico, gatilhos L e R e Start.
- Como pessoa nova no app, abro **Ajuda › Guia de uso** no fim das Configurações e leio, rolando, como montar a pasta de jogos.
- Como pessoa curiosa, abro **Ajuda › Sobre** e vejo a versão, a origem no Lemuroid, a licença e todos os créditos.

## Fora do escopo
- Trazer BIOS ou jogos no app: nunca.
- Naomi e Atomiswave (fliperamas do Flycast). Ficam para depois, se pedirem.
- Capas e nomes de jogos de Dreamcast. A base de dados do app não tem o Dreamcast, então os jogos aparecem pelo nome do arquivo, como no Saturn.
- Mudar o que existe dentro de "Configurações avançadas" e nas telas de controles, núcleos, BIOS e sincronização: só mudam de lugar.
- Traduzir os textos novos para as outras línguas herdadas do Lemuroid. Ficam em pt-BR e inglês.

## Como vai funcionar

### Dreamcast
- **Núcleo:** Flycast (`flyinghead/flycast`, GPL-2.0), compilado pelo `nucleos.yml` com commit e NDK fixos, para arm64-v8a e x86_64. Usa a mesma receita do CI do libretro. Vai para uma Release `nucleos-*` e para o `cartridge-cores/cores.txt` com SHA-256, como o Saturn, e para dentro do APK (sabor `freeBundle`).
- **Sistema:** `SystemID.DREAMCAST("dc")`, `MetaSystemID.DC`, Sega · 1998.
  - `.gdi` e `.cdi` só existem no Dreamcast e são achados em qualquer pasta.
  - `.chd` e `.m3u` também são de PS1, Saturn etc., então só contam numa pasta `dc`.
  - `.gdi` lista várias faixas (`track01.bin`, `track02.raw`...). O app junta as faixas ao `.gdi`, como já faz com `.cue`/`.bin` (`StorageFilesMerger`), para elas não virarem jogos soltos e irem junto quando o jogo abrir.
- **BIOS:** opcional (o Flycast emula a BIOS). `dc_boot.bin` e `dc_flash.bin` são reconhecidos pelo MD5 e vão para `system/dc/`, onde o Flycast procura.
- **Controle de toque:** layout próprio. A B X Y no círculo, na posição do controle de verdade (Y em cima, X à esquerda, B à direita, A embaixo), direcional, analógico, L e R (gatilhos) e Start. Conferir no código do Flycast como os gatilhos digitais L2/R2 chegam ao jogo, porque o LibretroDroid não manda eixo analógico de gatilho (lição do Wii).
- **Launcher:** `LauncherSystems` (Sega · 1998, cor), `ArtPack` (`dreamcast` no Art Book Next; conferir o nome no Epic Noir), ícone vetorial próprio.
- **Créditos e licenças:** `assets/licenses/nucleos/` e o texto do Sobre.
- **Teste:** no emulador, com jogos *homebrew* livres de Dreamcast. Os downloads pedem OK do João com nome, origem e tamanho. Depois, no celular dele.

### Configurações
Nova ordem dos grupos (a última linha é nova):
```
Jogos        Pasta de jogos · Procurar jogos de novo · BIOS
Aparência    Tema · Paleta · Artes · Fundo dos consoles
Tela e jogo  Salvar sozinho · Tela cheia · Modo HD · Qualidade · Filtro
Controles    Vibração ao tocar · Controles físicos
Avançado     Sincronizar saves (quando houver) · Núcleos · Configurações avançadas
Ajuda        Guia de uso · Sobre
```
- Os itens e as chaves de preferência continuam os mesmos: só mudam o grupo e a ordem. Ninguém perde ajuste.
- **Guia de uso** e **Sobre** viram **telas inteiras com rolagem**: rolam com o dedo e com o controle e funcionam na TV. As duas usam o mesmo `HtmlText` de hoje dentro de uma coluna com `verticalScroll`.
- **Guia de uso** (texto novo, curto): escolher a pasta; uma pasta por console, com a lista "Console → pasta" gerada pelo código (não escrita à mão); BIOS na pasta `bios`; menu do jogo segurando ☰; jogo que não aparece.
- **Sobre:** versão do app, o Cartridge como fork do Lemuroid, licença GPLv3 e código-fonte, e o `cartridge_credits` inteiro. Nenhum crédito sai.
- O grupo "Cartridge" deixa de existir: "Fundo dos consoles" vai para Aparência e o "Sobre" para Ajuda.
- Para continuar fácil de atualizar com o Lemuroid, a montagem nova fica em arquivos novos, e o `SettingsScreen.kt` só troca a ordem das chamadas.

## Passos
- [x] Flycast no `nucleos.yml`; compilar no CI (arm64 e x86_64). Run 52372507785, commit `fca27f0`.
- [x] Configurações: nova ordem e grupos, com testes antes do código (`SettingsLayoutTest`).
- [x] Guia de uso e Sobre como telas com rolagem; texto novo do guia (`HelpScreens.kt`, `HtmlParagraphsTest`).
- [x] Testar as Configurações no emulador (dedo e direcional; o ⓘ do topo abre o Guia).
- [x] Dreamcast: sistema, extensões, junção do `.gdi`, BIOS, núcleo e controle, com testes antes (`DreamcastTest`, 8 testes).
- [x] Launcher: nome, ano, cor, arte, wallpaper e ícone.
- [x] Release `nucleos-2026-12-28` com o Flycast (com o patch), licenças, patch e código-fonte com submódulos (404 MB, job `flycast-fonte`).
- [x] Teste no emulador com o 240p Test Suite (OK do João): imagem inteira com o patch, direcional, A, B, tempo real, salvamento automático.
- [x] Revisão independente (subagente), achados tratados (histórico).
- [ ] PR e merge; README (linha do Dreamcast) e docs de arquitetura.
- [x] Teste no celular do João (Galaxy M15): velocidade cheia, imagem inteira, botões e menu certos.

## Histórico
- 2026-12-28 (celular do João): build de teste instalado pelo Wi-Fi, 240p Test Suite em `/sdcard/jogos/dc/`. Velocidade cheia (Lag Test: 20,6 s de jogo em ~20 s), imagem na altura inteira deitado, direcional, A, B e o menu (o João abriu segurando ☰) funcionam. O ☰ que não abria no emulador era só o toque curto do `adb`: o menu abre segurando. **Spec 0013 concluída.**
- 2026-12-28 (revisão independente): **consertado** o cache: vários `.gdi` têm o mesmo nome (`disc.gdi`, `track01.bin`) e o cache do SAF do Lemuroid é uma pasta só por console (`cache/storage-framework-games/dc/`): o segundo jogo abriria os arquivos do primeiro. Agora o Dreamcast usa uma pasta por jogo (`dc/<id>/`, `GameCacheUtils.cachePath`), testado no emulador; os outros consoles ficam como no Lemuroid. **Consertado** também: `dc_flash.bin` vale pelo nome (o de um console de verdade tem outro CRC); o grupo se chama "Controles" (era "Entrada"); a lista de licenças de terceiros procura até 5 níveis (53 → 85 avisos; os `.so` saíram idênticos). **Não mudados:** `.GDI` maiúsculo já funciona (a extensão vira minúscula em `FileUtils.extractExtension`); faixa com maiúsculas diferentes do que o `.gdi` pede ou em subpasta continua descartada (copiada para o cache com outro nome, o Flycast também não acharia); sem teste do `StorageFilesMerger` (os testes do app não têm Android, e o `Uri` não funciona neles); a janela antiga de ajuda no `MainActivity` (código do Lemuroid) ficou, sem uso, para não mexer no arquivo original; o Guia em inglês com nomes de menu de outros idiomas fica para depois. 224 testes.
- 2026-12-28 (teste com jogo): 240p Test Suite em `/sdcard/ROMs/dc/` (OK do João). (1) **Tela preta no emulador com a GPU do PC** (`cannot delete VAO 0` no log): é do tradutor de GPU do emulador; com `-gpu swiftshader_indirect` o jogo aparece. Tirar o desenho em várias linhas (`reicast_threaded_rendering`) não mudou nada e foi desfeito. O teste de verdade é no celular. (2) **Imagem num quarto da tela** (canto de baixo à esquerda): o LibretroDroid cria a área de desenho com o `base_width/base_height` do núcleo e ignora o tamanho de cada quadro; o Flycast informava sempre 640x480 e o 240p Suite desenha 320x240. Trocar a resolução interna não resolve (o padrão já é 640x480; 320x240 só em build `LOW_RES`). Conserto: patch `cartridge-cores/patches/flycast-tamanho-da-imagem.patch` (tamanho-base = quadro desenhado), aplicado no `nucleos.yml` e publicado junto na Release. Também evita a imagem cortada se a pessoa aumentar a resolução interna.
- 2026-12-28: Configurações e Dreamcast implementados no branch `cartridge/dreamcast-spec` (222 testes). No emulador: grupos na ordem nova, "Ajuda" no fim, Guia e Sobre rolam com o dedo e com o direcional (cada bloco recebe foco), o ⓘ do topo agora abre o Guia (antes abria a janela que cortava). Flycast: botões conferidos no código (`map_gamepad_button`: JOYPAD_B = A, JOYPAD_A = B, JOYPAD_Y = X, JOYPAD_X = Y; gatilho digital L2/R2 vira 100%), BIOS em `system/dc/dc_boot.bin` e `dc_flash.bin` (CRC do System.dat do libretro), VMU na pasta de saves. Falta testar com um jogo: proposto o 240p Test Suite (GPL, Artemio Urbina, SourceForge, 1,4 MB), que tem tela de teste de controle; download espera OK do João.
- 2026-12-28: spec criada e aprovada pelo João. Flycast existe pronto no buildbot (arm64 ~6 MB, x86_64 ~5 MB), mas compilamos pelo nosso workflow, como os outros núcleos. Commit fixo `fca27f0` (2026-12-27).
