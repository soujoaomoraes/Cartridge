# Plano de Fork do Lemuroid — Novos Núcleos, UI e Integração em Nuvem

## 1. Visão Geral do Projeto

Este documento serve como guia técnico e roteiro de execução para criar um fork próprio do Lemuroid (`Swordfish90/Lemuroid`), mantendo a base de emulação e o overlay `RadialGamePad` (escrito em Kotlin), mas adicionando novos núcleos de emulação (com foco inicial em **PICO-8** e **TIC-80**), além de planejar evoluções futuras como interface estilo EmulationStation, indicador de desempenho por ROM e integração com nuvem/RomM.

* **Repositório base:** https://github.com/Swordfish90/Lemuroid
* **Stack principal:** Kotlin, Jetpack Compose, LibretroDroid, Room (banco local), Android NDK.
* **Licença:** GNU GPLv3 — permite criar fork, modificar nome/ícone, adicionar núcleos, temas e distribuir APKs, desde que o código-fonte das modificações continue público sob GPLv3 e os créditos originais sejam mantidos.

---

## 2. Preparação do Ambiente e Setup Inicial

* **Fazer o fork no GitHub** de `Swordfish90/Lemuroid` para a sua conta pessoal.
* **Clonar o repositório localmente** e abrir no Android Studio.
* **Configurar o ambiente Android:**
  * Instalar SDK e **Android NDK** compatíveis com a versão do Gradle do projeto.
  * Configurar variáveis/chaves locais (caso queira compilar a flavor da Play Store com Google Drive Cloud Saves, será necessário criar credenciais OAuth no Google Cloud Console; para testes iniciais, usar a flavor padrão sem Google Services / F-Droid).
* **Compilar e rodar a versão original (Baseline):**
  * Garantir que o APK compila e roda corretamente no aparelho de teste antes de fazer qualquer modificação.
* **Trocar `applicationId` e nome do app** (ex.: `app.seufork.lemuroid`) para permitir instalar lado a lado com o Lemuroid oficial no celular.

---

## 3. Fase 1: Adição de Novos Núcleos (Libretro Cores)

O Lemuroid usa o **LibretroDroid** para executar núcleos compilados em `.so` (ARM64) e o padrão **RetroPad** para mapear controles físicos e o overlay na tela (`RadialGamePad`).

### 3.1. Prioridade Alta (Primeiros Testes)

| Sistema | Core Libretro recomendado | Extensões de ROM | Layout de Controle (`RadialGamePad`) | Observações Técnicas |
| :--- | :--- | :--- | :--- | :--- |
| **PICO-8** | `fake-08` (principal) ou `retro8` | `.p8`, `.p8.png` | Reutilizar preset de 2 botões + D-Pad (estilo Game Boy) | Ensinar o scanner a reconhecer `.p8.png` como jogo e não ignorar como imagem; a própria imagem serve como capa nativa. |
| **TIC-80** | `tic80` | `.tic` | Reutilizar preset de 2 botões + D-Pad | Tela nativa 240x136 (16:9), ótima para celular e TV; cartuchos minúsculos. |

### 3.2. Expansões Futuras (Backlog de Cores)

* **Dreamcast (`flycast`):** biblioteca forte (*Sonic Adventure*, *Crazy Taxi*, *Marvel vs. Capcom 2*); reutilizar layout de 4 botões + analógico + L/R.
* **TurboGrafx-16 / PC Engine + CD (`mednafen_pce_fast`):** 2 botões + Start/Select.
* **Neo Geo Pocket Color (`mednafen_ngp`) e WonderSwan (`mednafen_wswan`):** portáteis leves, 2–4 botões.
* **Sega Saturn (`yabasanshiro`):** opção mais leve para Android.
* **DOS (`dosbox_pure`) e ScummVM (`scummvm`):** exigem atenção extra para teclado virtual / toque como mouse.

### 3.3. Pontos do Código a Mapear com a IA

Ao trabalhar com sua IA assistente no repositório, peça para ela localizar e alterar de forma incremental:

* **Definição de sistemas (`GameSystem` / `SystemID`):** adicionar identificadores, nomes, extensões suportadas e associação ao core.
* **Módulo de empacotamento/download de cores:** incluir as libs compiladas (`libfake08_libretro_android.so` e `tic80_libretro_android.so`) para ABI `arm64-v8a` (ou configurar o download dinâmico).
* **Scanner / Indexer de ROMs:** garantir que extensões compostas (`.p8.png`) sejam detectadas corretamente e gerem metadados/capa local.
* **Configuração do overlay (`ControllerConfig` / presets do `RadialGamePad`):** vincular os novos sistemas aos presets existentes (2 botões + D-Pad).
* **Controles físicos:** validar o mapeamento automático via RetroPad.

---

## 4. Fase 2: Testes e Validação

### 4.1. Dispositivo e Cenários de Teste

* **Aparelho principal de teste:** smartphone Android (ex.: Moto G35 5G) tanto no toque (com o overlay `RadialGamePad`) quanto espelhado na TV via Miracast com controle físico.
* **O que validar:**
  * Scanner detecta os arquivos `.p8`, `.p8.png` e `.tic` sem travar.
  * Capa do `.p8.png` aparece na biblioteca corretamente.
  * O jogo abre, emite áudio sem cortes e salva/carrega *save states*.
  * Botões do overlay respondem com fluidez (incluindo deslize entre botões).
  * Controle físico Bluetooth/USB funciona sem remapeamento manual.

### 4.2. Cartuchos Recomendados para Teste

* **PICO-8 (baixar em `lexaloffle.com/bbs`):** *Celeste (Classic)*, *Celeste 2: Lani’s Trek*, *PICOHOT*, *Just One Boss*, *Dusk Child*, *Combo Pool*, *Pico Off-Road*.
* **TIC-80 (baixar em `tic80.com/play/games/top`):** *8 Bit Panda*, *Balmung*, *The Sky House*, *Portal TIC-80*, *Turns of War*, *MinetiC*.

---

## 5. Fase 3: Evoluções Futuras (Roadmap)

### 5.1. Interface Alternativa estilo EmulationStation

* Criar uma nova camada de UI em **Jetpack Compose** no módulo `lemuroid-app`, consumindo os mesmos dados já salvos pelo Lemuroid no banco local (Room).
* Elementos: carrossel horizontal de sistemas/consoles, lista de jogos com capa/fundo em tela cheia e suporte total a navegação por foco (`focusRequester` / D-Pad) para uso confortável na TV.

### 5.2. Selo de Compatibilidade / Desempenho por ROM

* **Nível 1 (Hardware vs. Console):** ler especificações do aparelho (`Build.SOC_MODEL`, RAM disponível, versão OpenGL/Vulkan) e exibir badge **Verde** (roda liso), **Amarelo** (pode exigir frameskip/ajustes) ou **Vermelho** (pesado para o aparelho).
* **Nível 2 (Por Jogo):** arquivo JSON leve mapeado pelo hash **CRC32/MD5** da ROM (que o Lemuroid já calcula no scan) para sinalizar títulos com bugs conhecidos em determinados cores.

### 5.3. Integração com Nuvem / Biblioteca Remota (Download sob Demanda)

* Em vez de *streaming* real de bytes (alto risco de travamento em consoles de CD), adotar o modelo **"Listar da nuvem -> Baixar para cache local -> Jogar -> Limpar cache quando desejar"**.
* **Opção recomendada:** integrar com **RomM** (ROM Manager self-hosted via Docker), que já fornece API REST pronta para listar jogos, metadados/capas, download sob demanda e sincronização de saves.
* **Alternativa:** integração via API do Google Drive ou MEGA (mais trabalhosa para autenticação e paginação).

---

## 6. Checklist Prático de Execução com a IA

* [ ] Criar fork de `Swordfish90/Lemuroid` no GitHub e clonar localmente.
* [ ] Compilar o APK original sem alterações no Android Studio.
* [ ] Alterar `applicationId` e nome do app para instalação paralela.
* [ ] Mapear com a IA todos os arquivos que registram `GameSystem`, cores e `ControllerConfig`.
* [ ] Adicionar e testar o núcleo **TIC-80** (`.tic`).
* [ ] Adicionar e testar o núcleo **PICO-8** (`fake-08`, `.p8` e `.p8.png`).
* [ ] Testar overlay `RadialGamePad` e controle físico no celular e na TV.
* [ ] Planejar a Fase 3 (UI estilo EmulationStation, badges de desempenho ou integração RomM).

---

## 7. Prompt Inicial Sugerido para usar com sua IA

> "Estou criando um fork pessoal do Lemuroid (Swordfish90/Lemuroid) em Kotlin/Jetpack Compose. Meu primeiro objetivo é adicionar suporte a TIC-80 (core tic80, extensão .tic) e PICO-8 (core fake-08, extensões .p8 e .p8.png). Analise a estrutura do repositório e liste exatamente quais arquivos e classes precisam ser modificados para registrar um novo GameSystem, vincular o core Libretro, ensinar o scanner a reconhecer essas extensões (usando o .p8.png como capa) e reutilizar o preset de controle de 2 botões + D-Pad do RadialGamePad."