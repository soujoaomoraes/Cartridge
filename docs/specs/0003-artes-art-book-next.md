# Spec 0003: Artes estilizadas dos consoles (Art Book Next)

**Status:** pronta, PR #2 aberto, aguardando OK do João para o merge (branch `cartridge/artes-art-book-next`). **Criada:** 2026-12-26. **Atualizada:** 2026-12-26.

## O que é
O tema A mostra hoje, na tela de consoles, a tela de título de um jogo. O João quer o visual "arte estilizada" dos temas de console portátil (R36S, ES-DE): um desenho próprio para cada console. O tema **Art Book Next**, de Anthony Caccese, tem essas artes, mas a licença é CC BY-NC-SA 2.0, diferente da GPL do app. Por isso as artes **não entram no repositório nem no APK**: o app as baixa do GitHub do autor quando o usuário pede, e mostra os créditos. Desenho combinado com o João em 2026-12-25 (antes da spec 0002) e retomado aqui porque ele deixou a escolha do próximo passo comigo.

## Casos de uso
- Como João, quero apertar um botão nas Configurações e ver cada console com a sua arte estilizada no launcher.
- Como João, quero escolher o estilo das artes (Pixel, Contorno ou Noir).
- Como João, quero pôr minhas próprias imagens numa pasta `_arte` dentro da pasta de jogos e vê-las no lugar das baixadas.
- Como autor das artes, quero ser creditado onde elas aparecem.

## Fora do escopo
- Logos em SVG do tema (o app não tem leitor de SVG; o ícone atual continua).
- Artes por jogo (capas e telas continuam vindo da libretro, como hoje).
- Temas B e C, modo em pé.
- Baixar artes automaticamente sem o usuário pedir.

## Como vai funcionar

### Onde a arte aparece
- **Tela de consoles:** a arte é uma faixa alta e inclinada (454×1080, fundo transparente). Ela fica **por cima da arte grande, encostada à direita**, com a altura toda da arte; a tela de título do jogo continua no fundo. Assim a faixa nunca é cortada nem esticada. O bloco ★ Favoritos usa `auto-favorites.png`.
- **Tela de jogos:** não muda (a arte grande é a tela do jogo selecionado).
- Sem artes baixadas e sem pasta própria, nada muda em relação a hoje.

### De onde vem
- Origem: `https://raw.githubusercontent.com/anthonycaccese/art-book-next-es-de/main/_inc/systems/<pasta>/<nome>.png`.
- Estilos: **Pixel** = pasta `artwork` (padrão), **Contorno** = `artwork-outline`, **Noir** = `artwork-noir`. O Noir não tem DOS: nesse caso o app baixa a versão Pixel do DOS para a pasta do Noir.
- Nomes por console (`MetaSystemID` → arquivo): NES `nes`, SNES `snes`, GENESIS `genesis`, GB `gb`, GBC `gbc`, GBA `gba`, N64 `n64`, GCN `gc`, SMS `mastersystem`, PSP `psp`, NDS `nds`, GG `gamegear`, ATARI2600 `atari2600`, PSX `psx`, PS2 `ps2`, ARCADE `arcade`, ATARI7800 `atari7800`, LYNX `atarilynx`, PC_ENGINE `pcengine`, NGP `ngpc`, WS `wonderswancolor`, DOS `dos`, NINTENDO_3DS `n3ds`; Favoritos `auto-favorites`. Conferido na árvore do repositório em 2026-12-26: todos existem.
- Tamanho: cerca de 1 MB (Pixel ou Contorno) a 12 MB (Noir) para os 24 arquivos.

### Download
- Configurações › Geral, logo abaixo de "Paleta do launcher": item **"Artes dos consoles (Art Book Next)"** com as opções Nenhuma (padrão), Pixel, Contorno e Noir.
- Quem reage à escolha é o launcher (que fica aberto por trás das Configurações), não a tela de Configurações: assim o arquivo do Lemuroid ganha só um item. Ao ver um estilo novo, se faltar arquivo, o launcher agenda um trabalho único no WorkManager (`ArtPackWork`, só com internet, até 3 tentativas) que baixa o que falta para `filesDir/artbook/<estilo>/` e apaga os outros estilos. Em Nenhuma, apaga tudo.
- O launcher relê as artes quando o estilo muda, quando o trabalho termina e sempre que volta para a frente (para pegar mudanças na pasta `_arte`).
- Cada arquivo é gravado primeiro com nome temporário e só depois renomeado, para um download interrompido não deixar imagem quebrada. Erro em um arquivo não para os outros; o trabalho tenta de novo mais tarde se faltar algum.
- Só baixa de um endereço fixo (sem URL vinda de fora), por HTTPS, com o `OkHttpClient` que o app já tem. Sem custo: GitHub raw é grátis.

### Pasta própria
- Se a pasta de jogos escolhida tiver uma subpasta `_arte`, um arquivo `_arte/<nome>.png` (mesmos nomes da tabela acima) tem prioridade sobre o baixado. Assim o João pode usar qualquer arte que tiver no celular, sem o app distribuir nada.
- Ordem de procura para cada console: pasta própria → estilo baixado → nada (fica como hoje). Aceita `.png`, `.jpg`, `.jpeg` e `.webp`, nome sem diferença de maiúsculas (`SNES.png` vale). Funciona mesmo com o estilo em Nenhuma.

### Créditos
- O texto `cartridge_credits` (Menu › Sobre) ganha: "Artes dos consoles (download opcional): tema Art Book Next, de Anthony Caccese e colaboradores (tenlevels, Joppa Fallston, theUnBurn), licença CC BY-NC-SA 2.0. Baixadas do GitHub do autor, nunca incluídas no app." O item das Configurações já diz "Art Book Next" no título (o resumo mostra o estilo escolhido, padrão do componente do Lemuroid).

### Código
- Novo `launcher/ArtPack.kt`: estilos (`ArtStyle`), tabela de nomes, URLs e a junção pasta própria + baixadas (lógica pura, testada em `ArtPackTest`).
- Novo `launcher/ArtPackFiles.kt`: lista os arquivos baixados e os da pasta `_arte` (pela pasta de jogos guardada em `external_folder`).
- Novo `launcher/ArtPackWork.kt`: o `CoroutineWorker` do download (sem injeção do Dagger; OkHttp que o app já usa).
- `LauncherViewModel` passa o caminho da arte de cada bloco no estado; o tema A desenha a faixa.
- Mudanças pequenas em arquivos do Lemuroid: `SettingsScreen.kt` (um item), `keys.xml`, `strings.xml` e o registro do worker se precisar.

## Passos
- [x] Ajustes pequenos do launcher (no mesmo branch): seleção pelo jogo, X duas vezes, capas no formato do console, limpar código sem uso.
- [x] `ArtPack` com testes (nomes, URL, junção, Noir sem DOS, cópia segura, nomes de trabalho).
- [x] Download no WorkManager e item nas Configurações.
- [x] Faixa na tela de consoles + créditos.
- [x] Pasta própria `_arte`.
- [x] Testar no emulador (baixar, trocar estilo, Nenhuma apaga, sem internet não quebra, trocas rápidas, troca de imagem na `_arte`).
- [x] Revisão independente e correções.
- [x] PR #2 aberto (com OK do João, 2026-12-26).
- [ ] OK do João para o merge.

## Histórico
- 2026-12-25: desenho combinado com o João (botão nas Configurações, créditos no app, pasta própria `ROMs/_arte/`).
- 2026-12-26: o João deixou a escolha do próximo passo comigo ("faça e pode escolher por qual começar"). Conferidos licença (CC BY-NC-SA 2.0), nomes e formato das artes (faixa 454×1080). Decidido mostrar a faixa por cima da arte grande, à direita, em vez de cortá-la.
- 2026-12-26: implementado e testado no emulador (24 arquivos por estilo, troca de estilo apaga o anterior, offline não quebra e baixa quando a rede volta, `_arte` tem prioridade).
- 2026-12-26: revisão independente achou 4 problemas importantes no download (Nenhuma não cancelava; estilo completo deixava vivo o trabalho de outro estilo, que apagava o escolhido; worker ignorava cancelamento e dois podiam escrever no mesmo `.tmp`; leitura da `_arte` fazia uma consulta por arquivo da pasta de ROMs). Corrigidos: um trabalho por estilo com KEEP + cancelar os outros, worker para ao ser cancelado, temporário único, só grava PNG inteiro até 8 MB, `_arte` com 2 consultas e `mapLatest`, chave de cache com data de modificação. Os 3 cenários da revisão passaram no emulador. 60 testes JUnit.
- Ficou de fora (menor): duas gravações de favorito podem chegar fora de ordem no banco (`GameInteractor` usa um `GlobalScope.launch` por gravação), raro; e o worker não tem testes próprios (depende de WorkManager/rede).
