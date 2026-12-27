# Spec 0011: Os temas viram o frontend único do app

**Status:** em conversa (2026-12-27). Feedback do João no primeiro teste no celular dele (Galaxy M15).

## O que é
Os temas do launcher (Artflix, PS5, PS3) são o frontend do Cartridge. A interface antiga do Lemuroid (Início, Sistemas, Favoritos, Pesquisar com a barra de baixo) **não deve mais abrir**; das telas antigas fica só **Configurações**.

## Decisões do João (2026-12-27)
- **Tela antiga:** ao escolher a pasta de jogos, o app abriu a interface antiga e ficou nela ("Sistemas"). Os temas devem substituí-la por completo.
- **Menu ☰ sai.** "Biblioteca" e "Pesquisar" não precisam existir. "Trocar fundo deste console" vai para as **Configurações** (a pessoa escolhe o console), e o **Sobre** também.
- **Pesquisa dentro de cada tema:** uma 🔍 ao lado da ⚙; abre uma busca por cima do tema, nas cores da Paleta; escolher um resultado leva ao jogo no tema.
- **Fundos: replicar o PS5 nos outros temas** ("o do PS5 é meu favorito"). Foco nos consoles = wallpaper estilizado do console; foco nos jogos = tela de título do jogo. Hoje o Artflix usa a tela de título de um jogo como fundo do console (fica feio quando a imagem é ruim) e o PS3 não troca o fundo por jogo.
- **Capa do jogo sempre nas miniaturas** (hoje o Artflix usa a tela de jogo e o PS3 a tela de título nas miniaturas).
- **Favoritos com arte própria** (não mosaico). As artes `auto-favorites` do Epic Noir e do Art Book Next **não agradaram**. Ele quer "uma arte legal de um jogo ou vários jogos juntos". Arte oficial com personagens não pode ir no APK (direitos autorais); a proposta é montar com os favoritos dele, a partir das imagens que o app já baixa: F1 destaque de um jogo, F2 leque de capas, F3 telas em perspectiva (prévia `previa2.html`, fora do git). Aguardando a escolha.
- **Ícone próprio do app** (o atual parece o do Lemuroid): das 4 ideias (`previa.html`), gostou do **C (cartucho em pixel art, "um console que parece um cartucho")**, mas não do verde. Novas variações em `previa2.html` (C em roxo, vermelho e neon; cartucho-console em laranja e azul; cartucho com "C" grafite). Aguardando a escolha.
- **Artflix: a arte não deve ficar mudando.** Com o foco nos consoles, wallpaper do console parado; com o foco nos jogos, a tela de título do jogo escolhido (como o PS5).
- **Arrastar no Artflix** (esquerda/direita) não ficou bom: investigar no celular.
- **Botões na tela inicial:** as dicas de controle (A ABRIR, Y SURPRESA...) aparecem sem controle conectado. Mostrar só com controle, incluindo qual botão abre as Configurações. (Interpretação a confirmar com o João.) Dentro do jogo, o Lemuroid já esconde os botões de toque quando há controle (`GameViewModelTouchControls.isTouchControllerVisible`).
- **Núcleos:** não há escolha automática; cada console tem um padrão e a troca é em Configurações › Alterar Núcleos (vale para o console todo). OK para o João.
- **Fliperama:** hoje são dois "consoles" (FBNeo na pasta `fbneo`, MAME 2003-Plus na `mame2003plus`). O João quer que apareçam como **Arcade**. Opção a decidir: juntar os dois num bloco só "Arcade" no launcher.

## Fora do escopo
- Trocar a tela de Configurações do Lemuroid.

## Histórico
- 2026-12-27: criada com o feedback do primeiro teste no celular.
