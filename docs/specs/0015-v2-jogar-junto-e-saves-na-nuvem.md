# Spec 0015: v2, jogo em dupla na mesma rede e saves no Google Drive

**Status:** em andamento (teste descartável do jogo em dupla feito). **Criada:** 2026-12-30. **Atualizada:** 2026-12-30.

## O que é
A v2 do Cartridge, pedida pelo João depois da v1.0, tem duas partes:
1. **Jogar com amigos na mesma sala:** mesmo Wi-Fi, ancoragem ou roteador do celular, cada um no seu celular, vendo o jogo na própria tela. Tem que ser o mais simples possível para quem usa.
2. **Saves no Google Drive:** a pessoa entra com a conta Google uma vez, e os saves (do jogo e do app) vão para o Drive dela e voltam em outro celular.

Pela internet (cada um na sua casa) fica para depois.

## Casos de uso
- Como João, quero jogar Mortal Kombat (Mega Drive), Street Fighter II Turbo e Super Mario Kart (Super Nintendo) com um amigo, cada um no seu celular, para jogar junto sem ligar dois controles num aparelho só.
- Como quem cria a partida, quero tocar em "Jogar com amigos" e ver o outro celular entrar sozinho, sem digitar IP nem porta.
- Como quem entra, quero ver "João está jogando Street Fighter II Turbo, entrar?" e jogar, e ser avisado se não tiver o mesmo jogo.
- Como jogador, quero que os meus saves fiquem no meu Google Drive, para trocar de celular ou reinstalar o app sem perder nada.

## Fora do escopo
- Jogo pela internet (rollback como o do RetroArch e servidores públicos): fica para outra spec.
- Cabo de ligação do Game Boy e do GBA (trocar Pokémon, Street Fighter do GBA): precisa de pesquisa à parte. O gpSP imita o adaptador sem fio do GBA, não o cabo. Alternativa sem esse problema: o Street Fighter II de Arcade.
- Consoles pesados no jogo em dupla (Wii, GameCube, Dreamcast, PS2, Saturn): o Galaxy M15 não aguenta.
- Jogos Java.
- Saves em outras nuvens além do Google Drive (a pasta de jogos sincronizada por outro app continua possível, sem código nosso).

## Como vai funcionar

### Jogo em dupla (lockstep na mesma rede)
- **Onde:** no motor dos jogos, o LibretroDroid (de Swordfish90, GPLv3). As mudanças ficam como patch em `cartridge-libretrodroid/patches/`, e o workflow `libretrodroid.yml` baixa o commit fixo, aplica e compila no GitHub Actions (escolha do João: nada de NDK no PC). Sai como repositório Maven (`com.swordfish:libretrodroid:<versão>`).
- **Por que no motor:** a cada atualização da tela o motor roda de 0 a 2 quadros, conforme o relógio, e lê os botões de onde estiverem (`step()` e `FPSSync`). Em dois aparelhos isso nunca bate. Com a mudança, antes de cada quadro o motor espera os botões dos dois jogadores para aquele quadro.
- **Como:** quem cria a partida é o jogador 1 e manda o estado do jogo (savestate) para quem entra, o jogador 2. Os dois começam do mesmo ponto. Cada aparelho lê os botões do seu jogador (porta 0 local) e manda ao outro com 4 quadros de antecedência (`DELAY`). O quadro só roda quando os dois botões chegaram. Conexão TCP (porta 55435). A cada 120 quadros os dois comparam um resumo (hash) do estado para achar dessincronia.
- **Para quem usa (a fazer):** ☰ › "Jogar com amigos" no jogo; os outros celulares acham a partida sozinhos na rede (NSD/mDNS, funciona na ancoragem); o app confere se o jogo é o mesmo (hash do arquivo).
- **Saves no jogo em dupla:** o convidado recebe o jogo do dono da partida, então não pode gravar nada por cima dos saves dele (nem save do jogo, nem salvamento automático).
- **Riscos:** dessincronia (núcleos com detalhes que dependem do processador; conferir com o hash); aparelho lento segura o outro (o jogo anda na velocidade do mais lento).

### Saves no Google Drive
- **Base:** o Lemuroid já tem isso na versão da Play Store (`lemuroid-app-ext-play`, `SaveSyncManagerImpl`): sincroniza os saves do jogo (`.srm`), os saves do app (slots e automático) e as miniaturas, numa pasta escondida do Drive só do app (`appDataFolder`, permissão `drive.appdata`).
- **Custo:** zero. Projeto no Google Cloud grátis, API do Drive grátis, espaço do Drive da própria pessoa. **O João cria o projeto na conta dele** (passo a passo), porque criar conta ou serviço pede o OK dele.
- **Verificação do Google:** `drive.appdata` é permissão não sensível; apps só com permissões assim não são obrigados a passar pela verificação. A verificação de marca (nome e ícone no login) pede página num domínio verificado e política de privacidade. Até 100 pessoas, dá para deixar "em teste". Conferir a categoria no console ao criar.
- **Fluxo pedido pelo João:** baixar os saves do jogo antes de abrir (se houver versão mais nova no Drive) e enviar ao sair. Sem internet: joga com o local e envia depois. Conflito entre dois celulares: fica o mais recente, o outro vira cópia de segurança.
- **Pontos:** exige os serviços do Google no celular; o APK cresce com as bibliotecas do Google; o login precisa do nome do pacote e da impressão da chave de assinatura.

## Passos
- [x] 1. Teste descartável do jogo em dupla (branch `cartridge/netplay-teste`, não vai para o `master`).
- [ ] 2. Entender a dessincronia acusada no quadro 120 (comparar os dois estados byte a byte).
- [ ] 3. Jogo em dupla de verdade: "Jogar com amigos" no menu, achar a partida sozinho, conferir o jogo, saves do convidado protegidos, testes.
- [ ] 4. Testar com Mortal Kombat (Mega Drive), Street Fighter II Turbo e Super Mario Kart (Super Nintendo) em dois celulares.
- [ ] 5. Saves no Google Drive (com o projeto do Google Cloud criado pelo João).
- [ ] 6. Pesquisar o cabo do GBA (Street Fighter do GBA).
- [ ] 7. Documentação e Release v2.0 (pede OK).

## Histórico
- 2026-12-30: spec criada. Ordem dos jogos combinada com o João: Mortal Kombat (Mega Drive), depois um jogo de Super Nintendo (o Super Mario Kart não está no MEGA dele; usado o Street Fighter II Turbo), depois pesquisar o Street Fighter do GBA. Jogos baixados do MEGA do João e copiados para `jogos/md` e `jogos/snes` no celular dele.
- 2026-12-30: **teste descartável funcionou.** Patch `0001-netplay.patch` (arquivo novo `netplay.cpp` e ligações em `step`, na leitura de botões e na ponte JNI) compilado pelo `libretrodroid.yml` (run 52668081051). Gatilho só pelo adb (`setprop debug.cartridge.np host` / `guest:<ip>`, `CartridgeNetplay.kt`). Celular do João (host) e emulador do PC (convidado) com Streets of Rage 3: conectaram, o estado de 1 MB passou, os dois rodaram juntos e o START do celular levou os dois para a abertura. O João achou as telas "bem parecidas". O emulador roda a uns 40 quadros por segundo e segura o celular (entre dois celulares deve ficar nos 60). A conferência por hash acusou diferença no quadro 120 mesmo sem botões: falta descobrir se é algo invisível (áudio, por exemplo) ou dessincronia de verdade.
- 2026-12-30: saves no Drive entram na v2 (pedido do João). Verificação do Google: grátis; com `drive.appdata` não é obrigatória.
