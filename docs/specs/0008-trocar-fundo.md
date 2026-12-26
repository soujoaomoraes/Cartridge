# Spec 0008: Trocar o fundo de um console pelo app

**Status:** pronta. **Criada:** 2026-12-26. **Atualizada:** 2026-12-26.

## O que é
Nos temas PS5 e PS3 o fundo de cada console é um wallpaper do Epic Noir. Hoje, para trocar, é preciso pôr um arquivo `ROMs/_arte/<nome>-fundo.jpg` na pasta de jogos, o que é difícil para quem não mexe com arquivos. O João perguntou "e se a pessoa quiser mudar, ela consegue?" e escolheu poder trocar **o wallpaper de um console** pelo próprio app.

## Casos de uso
- Como jogador, quero escolher uma foto ou imagem da galeria como fundo do console que está na tela.
- Como jogador, quero voltar ao fundo padrão daquele console.

## Fora do escopo
- Trocar o pacote de wallpapers inteiro (outro tema do ES-DE).
- Recortar ou ajustar a imagem dentro do app (ela é recortada no centro, como os wallpapers).
- O tema Artflix, que não usa wallpaper.

## Como vai funcionar
- **Menu ☰ do launcher**, só nos temas com wallpaper (`LauncherThemeChoice.usesWallpapers`): "Trocar fundo deste console" e, se já houver um escolhido, "Voltar ao fundo padrão". Vale para o console selecionado (e para ★ Favoritos, nome `auto-favorites`).
- **Galeria:** seletor de fotos do Android (`ActivityResultContracts.PickVisualMedia`, só imagens). Não pede permissão de armazenamento.
- **Onde fica:** o app copia a imagem para `filesDir/wallpapers-escolhidos/<nome>.jpg` (temporário + renomear, como os downloads). Não escreve na pasta de jogos (o app só tem leitura lá). Some se o app for desinstalado; o arquivo `_arte/<nome>-fundo` continua sendo a forma "permanente".
- **Ordem:** escolhido no app › `_arte/<nome>-fundo` › baixado do Epic Noir › padrão. Fica em `Wallpapers.pick` (função pura, com teste).
- **Segurança e custo:** nada sai do aparelho; imagem grande não trava (cópia em segundo plano; o Coil reduz ao tamanho da tela ao mostrar). Custo zero.

## Passos
- [x] `Wallpapers.pick` com o mapa dos escolhidos primeiro (teste antes).
- [x] Arquivos: copiar, apagar e listar os escolhidos (`ChosenWallpapers`), com testes numa pasta temporária (inclui nome inválido como `../fora`).
- [x] ViewModel: carregar os escolhidos e recarregar depois de trocar ou voltar.
- [x] Menu e seletor de fotos na `LauncherActivity`; textos em pt-BR e inglês.
- [x] Testar no emulador, revisão, PR e merge.

## Histórico
- 2026-12-26: feito (branch `cartridge/trocar-fundo`). No emulador (PS3, em pé): menu ☰ › "Trocar fundo deste console" abre o seletor de fotos do Android sem pedir permissão; a imagem escolhida vira o fundo do GBA (arquivo `files/wallpapers-escolhidos/gba.jpg`); "Voltar ao fundo padrão" só aparece com um fundo escolhido, apaga o arquivo e volta o Epic Noir. A primeira seta depois de voltar da galeria não troca de console (comportamento já conhecido do modo de toque do Android). Revisão independente: (1) importante, se o Android encerrasse o app com a galeria aberta, a imagem se perdia sem aviso: o console de destino agora fica no estado salvo da tela (testado com "Não manter atividades" ligado: a imagem foi salva e apareceu); menores corrigidos: duas escolhas seguidas gravam uma de cada vez (`Mutex`) e temporários de cópia interrompida são apagados (com teste). Menores adiados: imagem enorme é copiada inteira (o Coil reduz ao mostrar); a URI usa `File.toURI()` (`file:/...`) em vez de `Uri.fromFile`, para o teste rodar sem Android. 106 testes.
- 2026-12-26: criada a pedido do João (escolheu "o wallpaper de um console" entre trocar o wallpaper, o tema ou o pacote inteiro).
