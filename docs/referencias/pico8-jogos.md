# Jogos de PICO-8: formatos, como baixar e o que roda (2026-12-31)

Teste com os jogos que o João baixou (itch.io e fórum da Lexaloffle), no emulador `Cartridge_Leve` e no Galaxy M15.

## Formatos
- **`.p8.png`** (imagem 160x205 do cartucho) e **`.p8`** (texto): o Cartridge abre direto. Um jogo = um cartucho de 32 KB.
- **`.zip`**: o app não lista zip de PICO-8. Tirar o `.p8.png` de dentro e copiar solto.
- **Versão para computador** (`data.pod` dentro do zip de Windows/Linux): o cartucho fica dentro do `data.pod`, sem compressão. O arquivo começa com `CPOD`; cada entrada começa com `CFIL`, com o tamanho (uint32 LE) em `+8`, o nome em `+12` e os dados em `+0x4c`. O jogo é a entrada de 0x8000 bytes com nome terminado em `.p8` (ROM de 32 KB; código comprimido em 0x4300, começando com `\0pxa`).
- **Versão para navegador** (itch.io): a página do jogo abre um iframe `html-classic.itch.zone/html/<id>/index.html`, que carrega um `.js` com `_cartdat=[...]` (a ROM; 32 KB por cartucho). Às vezes o `.js` se chama `pico8.js`, mas o certo é o `src` do script na página (ex.: `praxis_fighter_x.js`).
- **Fórum da Lexaloffle** (`lexaloffle.com/bbs/?pid=...`): a página tem o link `/bbs/cposts/<2 letras>/<nome>.p8.png`. É só baixar.

## Converter ROM em `.p8.png`
Cada pixel da imagem 160x205 guarda um byte: `A<<6 | R<<4 | G<<2 | B` (os 2 bits baixos de cada canal). Bytes 0 a 0x7fff são a ROM; o byte 0x8000 é a versão (41). A ROM tirada do `data.pod` do Ascent e a tirada do site deram o mesmo arquivo, byte a byte. Os scripts usados (`pod2png.py`, `js2png.py`) ficaram fora do repo; recriar é simples com a regra acima. A ferramenta fica no PC: o João não quer essa opção dentro do app.

## O que rodou (M15, Cartridge v1.2.1)
| Jogo | Origem | Resultado |
|---|---|---|
| Ascent, PWR (Pico World Race) | `data.pod` | roda |
| Birds With Guns, Praxis Fighter X | `.js` do itch | roda |
| High Stakes | fórum (`.p8.png`) | roda |
| Moss Moss | `.p8.png` dentro do zip | roda |
| Solitomb (4 cartuchos) | `.p8.png` | abre o título; parece jogo de mouse (cursor na tela) |
| Into Ruins (2 cartuchos) | `.p8.png` | abre ("Press ❎"), mas para no "Jump Down" (a investigar) |
| Poom (28 `.p8` + 4 `.lua`) | `.p8` | não abre: usa `#include` |

## Vários cartuchos (`load`)
O fake-08 aceita `load("nome")`: procura `nome.p8` e depois `nome.p8.png` na pasta do cartucho aberto (`retro_load_game` usa a pasta de `info->path`). O app copia para o cache (`storage-framework-games/pico8/`) só o jogo e os arquivos extras dele, então o outro cartucho não estava lá e o `load` falhava em silêncio. Conserto: `Pico8Multicart` + `StorageFilesMerger` juntam os irmãos (mesmo começo de nome) e os `.lua` como arquivos extras.

Dois cuidados (achados na revisão):
- **Título:** a busca tira o nome do jogo dos arquivos extras antes do principal (faixas `.bin` antes do `.cue`). Com irmãos como extras, o título vinha de um irmão e a pesquisa abria o "errado". No PICO-8 o nome vem só do próprio cartucho (`Pico8Multicart.filesForMetadata`, usado no `sortedFilesForScanning` do `LemuroidLibrary`). Jogos já gravados com o título errado só se corrigem ao apagar os dados do app de teste; o app publicado nunca teve esse erro.
- **Cache por jogo:** cada jogo de PICO-8 tem a própria pasta de cache (`pico8/<id do jogo>`, como o Dreamcast em `GameCacheUtils`), para dois jogos com `main.lua` não se misturarem.

Limites aceitos: o "mesmo começo de nome" pode juntar jogos sem relação (`super_x` e `super_y`), o que só custa copiar alguns arquivos a mais; `jogo2.p8` (sem `_` ou `-`) não vira irmão de `jogo.p8`; os `.lua` da pasta vão com todos os cartuchos dela.

Prova no M15 com dois cartuchos mínimos (`prova_1.p8` chama `load("prova_2")`): no v1.2.1 apertar o botão não faz nada; com o conserto, o cartucho 2 abre.

## Pendências achadas
- **`#include` de `.lua`** (Poom): o fake-08 só acha o `.lua` se souber a pasta do cartucho, mas o LibretroDroid entrega o jogo em memória (`need_fullpath` falso), e o `Cart` feito de memória não tem caminho. Caminho provável: no `nucleos.yml`, mudar o `retro_load_game` do fake-08 para abrir pelo caminho quando o arquivo existir.
- **Capa**: os jogos de PICO-8 aparecem sem imagem. O próprio `.p8.png` tem o desenho do cartucho e pode virar capa.
