# Spec 0006: Tema C (estilo PS3)

**Status:** pronta. **Criada:** 2026-12-26. **Atualizada:** 2026-12-26.

## O que é
Terceiro visual do launcher, escolhido em Configurações › Tema do launcher: a "cruz" do XMB do PS3. Os consoles ficam numa linha no alto e os jogos descem numa coluna logo abaixo do console escolhido, sobre o wallpaper do console, tingido com a Paleta do app. É o tema C combinado com o João desde o início ("PS3 com consoles na vertical"), no mockup `carrossel-v2.html` aprovado em 2026-12-25.

## Casos de uso
- Como João, quero uma lista de jogos em coluna, rápida de percorrer com ▲ ▼, como no PS3.
- Como João, quero trocar de console com ◀ ▶ mesmo de dentro da lista.
- Funciona deitado (TV) e em pé (celular).

## Fora do escopo
- Cor do fundo por mês (o PS3 mudava a cor com o mês; aqui a cor vem da Paleta do app).
- Ícones de categoria do PS3 (Fotos, Música etc.) e sons.
- "Artes dos consoles": o tema usa só os ícones dos consoles; a opção continua nas Configurações, mas não muda o PS3.

## Como vai funcionar
Decisões minhas (o João liberou as decisões e pediu para não pedir confirmação, 2026-12-26), seguindo o mockup aprovado:
- `ps3/Ps3Theme.kt`: fundo `#0A2A6B → #1A4AA8 → #0B1D4D`; duas ondas senoidais animadas (9 s por volta) num `Canvas`, desenhadas a cada quadro sem recompor a tela.
- **Consoles:** linha no alto (84 unidades), o escolhido parado numa âncora (200 deitado, 60 em pé), passo de 120; ícone 64 com brilho branco suave quando o foco está nos consoles, 46 nos outros; nome embaixo do escolhido.
- **Jogos:** coluna sob o ícone do console (a partir de 190 unidades), tela de título 4:3 (altura 54, a escolhida 78) e nome; a escolhida mostra "Jogo N de M" e "★ Favorito". Cabem quantos a altura permitir; a lista rola mantendo a escolhida à vista (mesmas contas do PS5, `Ps5Layout`, no eixo vertical). Com o foco nos consoles a coluna aparece mais apagada.
- **Setas:** nova função pura `LauncherNavigation.move` (com testes) e `LauncherTheme.verticalGames`. Na coluna: ▲ ▼ andam, ▲ no primeiro volta aos consoles, ◀ ▶ trocam de console. Nos outros temas nada muda.
- **Toque:** tocar no console escolhido abre; em outro, troca. Tocar no jogo escolhido joga; em outro, escolhe. Arrastar na linha troca de console; arrastar na coluna troca de jogo.
- Relógio, ⚙ e ☰ no canto, barra com as dicas A/B/X/Y como no PS5.
- Sem custo, sem rede nova, sem arte de terceiros.

## Passos
- [x] Testes de `LauncherNavigation` (5) e do `parse("ps3")` falhando, depois passando.
- [x] Opção "Estilo PS3" nas Configurações (chaves e textos em pt-BR e inglês).
- [x] `Ps3Theme` e previews (deitado e em pé).
- [x] Teste no emulador: em pé e deitado, ▼ abre, ▲ ▼ andam, ◀ ▶ trocam de console, X favorita.
- [x] Revisão independente e correções.
- [x] PR e merge.

## Histórico
- 2026-12-26: criado depois do merge do modo em pé (PR #4). No emulador, o brilho do console com `Modifier.shadow` saiu como uma mancha escura: trocado por um degradê radial branco.
- 2026-12-26: a revisão independente achou um problema **importante**: na coluna, um arraste rápido para baixo no primeiro jogo chamava "voltar" duas vezes no mesmo evento, e o segundo fechava o launcher. Reproduzido no emulador (`adb shell input swipe 400 520 400 1400 100` → foi para a tela inicial do Android). Correção: ação nova `LauncherActions.onClose` (só fecha a lista, nunca sai), usada nos toques e arrastes do PS3; o arraste vertical soma os passos e avisa uma vez só, e para no último jogo. Depois: três arrastes iguais e o launcher continua aberto. Também: brilho do console com `requiredSize` (antes saía cortado) e nome de variável repetido.
- 2026-12-26: menores adiados: ▼ segurado dá a volta na lista (o ▲ para no primeiro); nome de console muito longo passa da borda em pé; a onda cria dois `Path` por quadro; o arraste lateral nos consoles (peça comum aos três temas) ainda pode perder um passo num arraste muito rápido.
- 2026-12-26: o João testou: "ficou muito bom e fluido", mas quer o fundo próprio do Cartridge em vez do azul do PS3. Decisão minha: o fundo passa a seguir a Paleta do app (padrão "Cor do console", muda com o console), com a onda por cima. A fazer em seguida.
- 2026-12-26: feito (branch `cartridge/ps3-paleta`). `ps3/Ps3Colors.kt`: função pura `ps3Colors(paleta, cor do console)` dá o degradê de três paradas, a cor do texto (`ink`) e a cor da segunda onda. Em "Cor do console", a cor do console escurecida (55%, 25%, 70% para o preto) e texto branco; nas outras paletas, fundo e texto da própria paleta (assim Claro e Retrô têm texto escuro) e a onda na cor de destaque. A troca de console ou de paleta anima as cores em 450 ms (`animatedPs3Colors`), e elas chegam às partes da tela por `LocalPs3Colors`. O brilho do console usa a cor do texto (some nas paletas claras se fosse branco); a sombra da capa continua branca. Testado no emulador, em pé, nas 5 paletas.
- 2026-12-26: revisão independente: um **importante**: em "Cor do console", consoles claros (dourado dos Favoritos, Arcade, PC Engine) deixavam o meio do degradê claro demais para o texto branco (~4:1, abaixo de 3:1 nos textos com transparência). Correção: cada parada escurece até o branco ter contraste 5,5:1, com teste que passa por todas as cores de `LauncherSystems` mais Favoritos, desconhecido e branco puro. 5 testes novos (90 no total). Menor adiado: a troca de cor recompõe a tela inteira a cada quadro por 450 ms (só pesa em aparelho fraco).
- 2026-12-26: o João achou o fundo "ainda muito parecido" e pediu uma imagem de fundo com a nossa cara; escolheu (entre arte própria, wallpaper de cada console e imagem dele) o **wallpaper de cada console**, os mesmos do PS5 (Epic Noir, CC BY-NC-SA, baixados só no aparelho; ou o próprio `ROMs/_arte/<nome>-fundo.jpg`). Feito (branch `cartridge/ps3-wallpaper`): `LauncherThemeChoice.usesWallpapers` (PS5 e PS3) faz o app baixar e carregar os wallpapers também no PS3; o wallpaper ocupa a tela toda (recorte central), troca com esmaecimento, e um véu na cor da paleta cobre a imagem. A onda só aparece sem wallpaper. Revisão independente: (1) importante, contraste no topo nas paletas claras: o véu agora tem opacidade mínima calculada (`Ps3Colors.veilAlpha`) para 4,5:1 sobre o pior caso (preto sob texto escuro, cinza médio sob texto claro), com teste; (2) sugeriu alinhar a imagem à direita como no PS5: testei no emulador e ficou pior (aparece o título impresso no wallpaper atrás do relógio e a arte vira um pedaço ampliado), então fica o centro. Menores adiados: na primeira abertura a onda aparece antes do wallpaper, sem esmaecimento; depois de girar a tela, o Android desenha um quadro de foco num ícone até a primeira tecla (de antes, não é do wallpaper). 92 testes.
- 2026-12-26: o João pediu o nome do console no wallpaper, "que nem eles são mesmo" (no Epic Noir o nome aparece grande, em Bebas Neue, com fabricante e ano), em todos os temas. Escolheu o nome **embaixo** no PS3 (prévia `nome-do-console.html`). Feito (branch `cartridge/nome-do-console`): fonte Bebas Neue no APK (`res/font/bebas_neue.ttf`, SIL OFL 1.1, licença em `assets/licenses/bebas-neue-OFL.txt`, créditos no Sobre); PS3 mostra fabricante · ano e o nome grande acima da barra (76 em pé, 54 deitado, encolhe para caber), e a coluna de jogos reserva esse espaço (`Ps3Layout.listSpace`, deitado ainda cabem 3 jogos); PS5 usa a mesma fonte no nome do console (foco nos consoles). No Artflix o nome já aparece grande no painel. Revisão independente: (1) importante, no PS5 nomes longos quebravam em duas linhas e, deitado, encostavam nos ícones: agora uma linha que encolhe (`consoleNameSize`); (2) importante, com a fonte do sistema maior o nome passava da reserva: o nome grande não cresce com a fonte do sistema (testado com 130%). Também: tamanhos do nome junto da reserva em `Ps3Layout` (com teste) e tamanho mínimo. Menor adiado (de antes): com fonte do sistema grande, o nome pequeno sob o ícone do console fica cortado. 98 testes.
