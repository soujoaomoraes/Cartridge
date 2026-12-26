# Spec 0005: Launcher em pé (retrato)

**Status:** pronta. **Criada:** 2026-12-26. **Atualizada:** 2026-12-26.

## O que é
O launcher era travado em paisagem (`sensorLandscape`). Celular é usado em pé boa parte do tempo, e o tema C (estilo PS3, consoles na vertical) vai precisar da tela em pé. Esta entrega faz os dois temas que existem (Artflix e PS5) funcionarem nas duas posições, seguindo a rotação do aparelho.

## Casos de uso
- Como João, quero abrir o Cartridge com o celular em pé e escolher o jogo sem girar o aparelho.
- Como João, quero girar o celular e ver o launcher se ajustar na hora, sem recarregar.
- Na TV e com o celular deitado, tudo continua como antes.

## Fora do escopo
- Opção nas Configurações para travar a orientação (o aparelho já tem a trava de rotação; o app respeita).
- Tema C (spec própria).
- As outras telas (Configurações, jogo): já giravam no Lemuroid e não mudam.

## Como vai funcionar
Decisões minhas (o João deixou as decisões técnicas comigo em 2026-12-26, "não fica me pedindo confirmação"):
- **Manifest:** `LauncherActivity` com `screenOrientation="fullUser"` (segue o sensor e respeita a trava de rotação). Ela já tinha `configChanges` com `orientation`, então não é recriada ao girar.
- **Escala:** `ArtflixScale.of(largura, altura)` = lado menor / 540. Deitado é a altura (igual ao de antes); em pé é a largura, então ícones e capas têm o mesmo tamanho físico nas duas posições.
- **Artflix em pé:** arte grande no alto com a largura toda, até 300 unidades acima da base; painel diagonal sobre a base da arte; fileira logo abaixo; rodapé em duas linhas (contagem + Ajustes/Menu; dicas do controle). A arte do console (Art Book Next) fica só acima do painel.
- **PS5 em pé:** relógio e botões na linha do alto, ícones logo abaixo; o wallpaper (ou a tela do jogo, 4:3) numa faixa com a largura toda abaixo dos ícones, sumindo no preto; informações e capas embaixo como deitado; na barra dos jogos o nome do console sai para caber as 4 dicas.
- Sem custo e sem rede nova.

## Passos
- [x] Teste da escala (`ArtflixScaleTest`, 4 testes) falhando, depois passando.
- [x] Manifest em `fullUser`.
- [x] Artflix em pé (consoles e jogos).
- [x] PS5 em pé (consoles e jogos).
- [x] Previews em pé dos dois temas.
- [x] Teste no emulador: em pé e deitado, nos dois temas, foco em consoles e em jogos, girando com o app aberto.
- [x] Revisão independente e correções.
- [x] PR e merge.

## Histórico
- 2026-12-26: João mandou seguir os próximos passos sem pedir confirmação. Merge do PR #3 (tema B) feito e este branch (`cartridge/modo-em-pe`) aberto a partir do `master`.
- 2026-12-26: no emulador, o PS5 em pé mostrava a tela do jogo por cima dos ícones e cortava o nome do console na barra: a faixa da imagem passou a começar abaixo dos ícones (somando o recorte da câmera) e o nome sai da barra quando há 4 dicas. O fundo em pé ficou preto para a faixa não ter borda. No Artflix, a arte com 45% da altura deixava um vazio grande sobre o rodapé: passou a ir até 300 unidades acima da base.
- 2026-12-26: revisão independente sem achados críticos nem importantes; paisagem confirmada igual à de antes. Corrigido: "em pé" decidido uma vez só no `ArtflixFrame` (antes a moldura e o conteúdo podiam discordar numa janela quase quadrada com recorte); arte do console em pé limitada a 35% da largura.
- 2026-12-26: menores adiados (não aparecem em celular comum): em janela quase quadrada em pé (≤ 1,1) as informações do PS5 podem encostar nos ícones; a faixa do jogo no PS5 em pé é 4:3 fixa, então um jogo sem tela de título mostra só o miolo da capa; no Artflix em pé a faixa do recorte no topo fica com a cor de fundo; as contas de layout em pé não têm teste próprio (só a escala tem).
