# Spec 0004: Tema B do launcher (estilo PS5)

**Status:** pronta, PR #3 aberto, aguardando OK do João para o merge (branch `cartridge/tema-b-ps5`). **Criada:** 2026-12-26. **Atualizada:** 2026-12-26.

## O que é
Segundo visual do launcher, escolhido em Configurações. Inspirado na tela inicial do PS5: fundo escuro de tela cheia, ícones dos consoles no alto, nome grande à esquerda e a fileira de capas embaixo. O João aprovou o mockup em 2026-12-26 (`.superpowers/brainstorm/1983-1798284553/content/tema-b.html`) com um ajuste: com o foco nos consoles, o fundo é um **wallpaper do console com personagens dos jogos** (tema Epic Noir), e a tela do jogo só aparece quando a seleção desce para os jogos.

## Casos de uso
- Como João, quero escolher em Configurações entre o tema Artflix (A) e o tema PS5 (B).
- Como João, quero ver um wallpaper bonito de cada console enquanto escolho o console, e a tela do jogo quando escolho o jogo.
- Como João, quero usar o controle do mesmo jeito nos dois temas, e também o toque.
- Como João, quero pôr meu próprio wallpaper para um console.
- Como autores do Epic Noir, queremos crédito.

## Fora do escopo
- Tema C (PS3) e modo em pé.
- Paletas no tema B (ele é sempre escuro; as 5 paletas continuam só no tema A).
- Faixa do Art Book Next no tema B (o wallpaper ocupa esse papel).
- Colagem de vários jogos por console: procurei (Colorful, ckau-book, TronkyFran, AlekFull, RetroArch); nenhum tema livre tem. O João aceitou o Epic Noir.

## Como vai funcionar

### Tela
- **Uma tela com dois andares.** Em cima, os ícones dos consoles (★ Favoritos primeiro, quando existe); o escolhido cresce e, com o foco em cima, ganha contorno e nome. Embaixo, as capas do console escolhido, no formato do console (`LauncherCovers`, um pouco menores).
- **Foco nos consoles** (`LauncherTheme.Systems`): fundo = wallpaper do console; texto à esquerda = fabricante e ano, nome do console, quantidade de jogos; as capas ficam esmaecidas.
- **Foco nos jogos** (`LauncherTheme.Games`, bloco aberto): fundo = tela de título do jogo (ou a capa, se não houver); texto = console, nome do jogo, "Jogo N de M"; botões **Jogar** e **Favorito** (tocáveis); a capa escolhida cresce e ganha contorno.
- Sombra escura da esquerda e de baixo sobre o fundo para o texto ficar legível. O contorno da seleção é branco, como no mockup aprovado; a cor do console aparece no fundo de reserva (degradê da cor para preto, quando não há wallpaper) e atrás das capas sem imagem.
- No canto superior direito: relógio, ⚙ (Configurações) e ☰ (menu). Barra inferior com as teclas (A, B, X, Y), tocáveis.
- Biblioteca vazia: tela escura com "Nenhum jogo ainda" e o botão de escolher a pasta.
- Medidas do mockup em 960×540 dp, escaladas pela altura real (igual ao tema A).

### Controles
Iguais aos do tema A, mais: **▼** nos consoles abre o console (desce para os jogos) e **▲** nos jogos volta. Vale para os dois temas (no A também faz sentido). Toque: ícone escolhe o console (tocar de novo abre); capa escolhe o jogo (tocar de novo joga); arrastar a fileira move a seleção.

### Escolha do tema
- Configurações › Geral, acima de "Paleta do launcher": **"Tema do launcher"** com Artflix (padrão) e PS5. Preferência `launcher_theme` (`artflix` | `ps5`).
- O `LauncherViewModel` lê a preferência e põe o tema no `LauncherState`; a Activity desenha o tema do estado.

### Wallpapers (Epic Noir)
- Origem: `https://raw.githubusercontent.com/anthonycaccese/epic-noir-revisited-es-de/master/_inc/systems/artwork/<nome>.jpg` (1160×1080, cerca de 3,2 MB os 24). Tema de c64-dev & Chicuelo, adaptado por Anthony Caccese; licença **CC BY-NC-SA 2.0**: como na spec 0003, **nunca** entra no repo nem no APK, o app baixa do GitHub do autor e credita no Sobre.
- Nomes iguais aos do Art Book Next (`ArtPack`), mais `_default` (reserva). O Epic Noir não tem DOS: o DOS usa o `_default`.
- Quando o tema escolhido é PS5 e falta arquivo, o launcher agenda `WallpaperWork` (WorkManager, único, só com internet, até 3 tentativas) que baixa para `filesDir/wallpapers/`. Escolher o tema PS5 é o pedido do usuário; não há download no tema A. Os arquivos ficam se o usuário voltar ao tema A (3 MB, evita baixar de novo).
- Mesmas proteções da spec 0003: temporário único e renomeio no fim, para ao ser cancelado, até 8 MB por arquivo, e só aceita JPEG (assinatura `FF D8 FF`).
- **Wallpaper próprio:** arquivo `<nome>-fundo.<png|jpg|jpeg|webp>` na mesma pasta `_arte` da spec 0003 (ex.: `snes-fundo.jpg`). Aproveita a mesma leitura da pasta (sem consulta extra). Ordem: próprio › baixado › `_default` baixado › degradê.
- Imagem do wallpaper com `ContentScale.Crop` alinhada à direita e filtro suave (não é pixel art).

### Riscos
- Custo zero (GitHub raw). Sem dados do usuário enviados. Endereço fixo por HTTPS.
- Licença NC: o app é gratuito e não comercial; as artes ficam fora do APK, como já fazemos.

## Passos
- [x] Mockup aprovado pelo João (com wallpaper Epic Noir)
- [x] Preferência "Tema do launcher" + tema no estado + Activity escolhe o tema
- [x] Teclas ▼/▲ para abrir/voltar
- [x] Wallpapers: nomes, URLs, escolha (próprio › baixado › padrão), JPEG aceito, download no WorkManager
- [x] Tema PS5 em Compose (telas de consoles, jogos e vazia) + previews
- [x] Créditos do Epic Noir no Sobre
- [x] Testes unitários, build, teste no emulador
- [x] Revisão independente, correções
- [x] Docs (arquitetura do launcher, CLAUDE.md), PR #3 com OK do João
- [ ] OK do João para o merge

## Histórico
- 2026-12-26: João aprovou o layout do mockup B; pediu que o fundo dos consoles não fosse a tela do jogo, e sim uma imagem estilizada e bonita. Testei Colorful e fundos do RetroArch (fotos/desenhos de console: ele não gostou), depois Epic Noir e AlekFull (wallpapers com personagens). Procurei colagens com vários jogos (ckau-book, TronkyFran): só fotos de console. Decidido: Epic Noir.
- 2026-12-26: implementado (75 testes no launcher). No emulador: 24 wallpapers baixados ao escolher PS5; consoles, jogos, toque e teclas ▼/▲ ok. Ajustes do teste: nome do console sob o ícone empurrava os vizinhos; letras das teclas sumiam (padding da fonte); emenda na borda do wallpaper (agora some no preto e usa o formato da imagem); título de 2 linhas cobria os botões (informações ancoradas acima das capas); capa escolhida encostava na vizinha.
- 2026-12-26: revisão independente (sem críticos). Corrigido: capa escolhida saía da tela com 6+ jogos (a fileira agora mostra só as capas que cabem e rola); tema A piscava ao abrir no tema PS5 (a tela espera a preferência); wallpapers só apareciam no fim do download (o trabalho avisa o progresso a cada arquivo); download continuava ao voltar ao tema A (agora é cancelado); ícones podiam passar por baixo do relógio em telas 4:3 (quantos ícones cabem depende da largura). Ficou como está: wallpaper próprio de outro formato "pula" de largura ao carregar (só visual).
