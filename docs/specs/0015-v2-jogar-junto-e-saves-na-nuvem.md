# Spec 0015: v2, jogo em dupla na mesma rede e saves no Google Drive

**Status:** em andamento (jogar com amigos feito e testado no emulador; falta o teste entre celulares). **Criada:** 2026-12-30. **Atualizada:** 2026-12-30.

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

### Jogar com amigos (lockstep na mesma rede, até 4 jogadores)
- **Onde:** no motor dos jogos, o LibretroDroid (de Swordfish90, GPLv3). O código da partida fica em `cartridge-libretrodroid/src/netplay.{h,cpp}` (não depende do Android); o patch `patches/0001-netplay.patch` só o liga ao motor. `cartridge-libretrodroid/compilar.sh` baixa o commit fixo, junta tudo e compila no GitHub Actions (escolha do João: nada de NDK no PC). A ação `.github/actions/libretrodroid` faz isso com cache nos workflows do app e da Release; a versão (`cartridge-N`) fica em `deps.libretrodroid` e muda a cada mudança no motor.
- **Por que no motor:** a cada atualização da tela o motor roda de 0 a 2 quadros, conforme o relógio, e lê os botões de onde estiverem (`step()` e `FPSSync`). Em dois aparelhos isso nunca bate. Com a mudança, antes de cada quadro o motor espera os botões de todos para aquele quadro.
- **Como:** quem cria a partida é o dono e jogador 1, e é o centro. Cada convidado lê os botões e o analógico do seu jogador (porta 0 local) e manda ao dono com alguns quadros de antecedência (a margem: era fixa em 4, hoje é automática, ver "Atraso"). O dono junta os de todos e devolve a cada convidado o quadro pronto (`FRAME`), com quem está jogando. Como só o dono decide quem está em cada quadro, dá para entrar e sair no meio do jogo. Quem entra recebe o estado do jogo e o save (`.srm`) do dono (`WELCOME`). Sem convidados, o dono joga normalmente, sem atraso. Conexão TCP, porta 55435. Quem não responde por 60 s sai da partida.
- **Conferência:** a cada 120 quadros o dono manda um resumo (hash FNV) da **RAM do jogo**, e cada convidado compara com o seu; se der diferente, todos são avisados. Não se compara o estado inteiro: o do Genesis Plus GX copia estruturas inteiras da memória (com ponteiros de função e bytes de enchimento), que mudam de um aparelho para o outro sem mudar o jogo; é a explicação provável do aviso no quadro 120 do teste descartável.
- **Mesmo jogo:** o jogo é identificado pelo console e pelo título da base do libretro (`md/Streets of Rage 3 (USA)`), igual em todos os celulares mesmo com nomes de arquivo diferentes. O dono recusa quem tem outro jogo, outra versão do protocolo, ou chega com 4 jogando.
- **Para quem usa:** ☰ › **Jogar com amigos** (só nos consoles com mais de um controle no mesmo aparelho e leves: NES, Super Nintendo, Mega Drive, Master System, N64, PS1, Atari 2600 e 7800, PC Engine, Arcade, PICO-8, TIC-80). Sem partida: "Criar partida", as partidas do mesmo jogo achadas na rede ("Entrar na partida de <nome do celular>", pelo NSD do Android, serviço `_cartridge._tcp`) e um campo para digitar o endereço (se o roteador bloquear a busca). Numa partida: quantos jogam, o endereço do dono e "Sair da partida". Avisos curtos na tela quando alguém entra ou sai, quando a conexão cai e se houver dessincronia.
- **Saves:** o convidado joga o jogo do dono, então, até fechar o jogo, nada é salvo no celular dele (nem save do jogo, nem salvamento automático, nem slots). Durante a partida, carregar e reiniciar ficam bloqueados para todos.
- **Testes:** `cartridge-libretrodroid/testar.sh` roda no CI um teste com 4 aparelhos simulados (jogo falso que mistura os botões de todos): todos iguais em cada quadro, entrada no meio, saída, recusa de outro jogo e da partida cheia, save do dono chegando, dessincronia acusada; com os detectores de erro de memória e de corrida entre linhas. `test/jogador_simulado.py` é um jogador de mentira (convidado ou dono) para testar um aparelho de verdade sem um segundo celular.
- **Riscos:** dessincronia (núcleos com detalhes que dependem do processador; a conferência avisa); aparelho lento segura os outros (o jogo anda na velocidade do mais lento); com a tela de um convidado desligada, a partida para até ele voltar (ou 60 s).
- **Fica para depois:** 4 jogadores no Super Nintendo precisam do Multitap ligado em todos os aparelhos no mesmo quadro (no Mega Drive, do Team Player ou do 4-Way Play); hoje o N64 é o console com 4 controles sem adaptador.

### Saves no Google Drive
- **Base:** o Lemuroid já tem isso na versão da Play Store (`lemuroid-app-ext-play`, `SaveSyncManagerImpl`): sincroniza os saves do jogo (`.srm`), os saves do app (slots e automático) e as miniaturas, numa pasta escondida do Drive só do app (`appDataFolder`, permissão `drive.appdata`).
- **Custo:** zero. Projeto no Google Cloud grátis, API do Drive grátis, espaço do Drive da própria pessoa. **O João cria o projeto na conta dele** (passo a passo), porque criar conta ou serviço pede o OK dele.
- **Verificação do Google:** `drive.appdata` é permissão não sensível; apps só com permissões assim não são obrigados a passar pela verificação. A verificação de marca (nome e ícone no login) pede página num domínio verificado e política de privacidade. Até 100 pessoas, dá para deixar "em teste". Conferir a categoria no console ao criar.
- **Fluxo pedido pelo João:** baixar os saves do jogo antes de abrir (se houver versão mais nova no Drive) e enviar ao sair. Sem internet: joga com o local e envia depois. Conflito entre dois celulares: fica o mais recente, o outro vira cópia de segurança.
- **Pontos:** exige os serviços do Google no celular; o APK cresce com as bibliotecas do Google; o login precisa do nome do pacote e da impressão da chave de assinatura.

## Atraso (medido em 2026-12-30)
- Rede de casa entre o M15 e o Moto G35: 4 a 5 ms de ida e volta (pior caso 11 ms); 60 quadros/s nos dois, nenhuma espera pela rede.
- Antes, o motor usava uma margem fixa de 4 quadros (~67 ms) para todos, pensada para redes ruins. **Hoje a margem é automática** (motor `cartridge-4`): 2 quadros (~33 ms) entre o M15 e o Moto G35 (ida e volta de 5,2 ms).
- **Opções:**
  1. **Margem automática:** medir a rede quando alguém entra e usar a menor margem segura (1 a 2 quadros numa rede de casa). Mudança pequena.
  2. **Rollback** (Fightcade, GGPO, RetroArch): cada aparelho chuta o botão do outro e, se errar, volta e refaz os quadros. Atraso zero, mas salva o estado a cada quadro (pesa no N64 e no PlayStation) e o outro jogador pode "pular" na tela. Pede uma spec própria.
  3. **Run-ahead:** roda o jogo escondido 1 ou 2 quadros à frente para tirar o atraso interno do próprio jogo. Serve até jogando sozinho, mas dobra o uso do processador.

## Passos
- [x] 1. Teste descartável do jogo em dupla (branch `cartridge/netplay-teste`, não vai para o `master`).
- [x] 2. Dessincronia do quadro 120: a conferência passou a usar só a RAM do jogo (ver "Conferência"). Confirmar entre dois celulares.
- [x] 3. Jogar com amigos de verdade, até 4 jogadores: motor novo e teste no CI, "Jogar com amigos" no menu, achar a partida sozinho, conferir o jogo, saves do convidado protegidos, testes no emulador.
- [x] 4. Testar entre dois celulares (busca na rede, dessincronia entre aparelhos diferentes) com o Mortal Kombat (Mega Drive): funcionou em 2026-12-30. Ainda dá para testar o Street Fighter II Turbo (Super Nintendo) e 4 jogadores com um jogo de N64.
- [x] 4b. Menos atraso: margem automática (2 a 8 quadros, medida pela rede), testada entre os dois celulares em 2026-12-30. Rollback e run-ahead ficam para uma spec própria.
- [ ] 4c. Release v1.1 com o jogar com amigos (beta), com OK do João (2026-12-30).
- [ ] 5. Saves no Google Drive (com o projeto do Google Cloud criado pelo João).
- [ ] 6. Pesquisar o cabo do GBA (Street Fighter do GBA).
- [ ] 7. Documentação e Release v2.0 (pede OK).

## Histórico
- 2026-12-30: spec criada. Ordem dos jogos combinada com o João: Mortal Kombat (Mega Drive), depois um jogo de Super Nintendo (o Super Mario Kart não está no MEGA dele; usado o Street Fighter II Turbo), depois pesquisar o Street Fighter do GBA. Jogos baixados do MEGA do João e copiados para `jogos/md` e `jogos/snes` no celular dele.
- 2026-12-30: **teste descartável funcionou.** Patch `0001-netplay.patch` (arquivo novo `netplay.cpp` e ligações em `step`, na leitura de botões e na ponte JNI) compilado pelo `libretrodroid.yml` (run 52668081051). Gatilho só pelo adb (`setprop debug.cartridge.np host` / `guest:<ip>`, `CartridgeNetplay.kt`). Celular do João (host) e emulador do PC (convidado) com Streets of Rage 3: conectaram, o estado de 1 MB passou, os dois rodaram juntos e o START do celular levou os dois para a abertura. O João achou as telas "bem parecidas". O emulador roda a uns 40 quadros por segundo e segura o celular (entre dois celulares deve ficar nos 60). A conferência por hash acusou diferença no quadro 120 mesmo sem botões: falta descobrir se é algo invisível (áudio, por exemplo) ou dessincronia de verdade.
- 2026-12-30: saves no Drive entram na v2 (pedido do João). Verificação do Google: grátis; com `drive.appdata` não é obrigatória.
- 2026-12-30: **saves no Drive feitos e testados no M15** (branch `cartridge/saves-no-drive`): `AuthorizationClient` no lugar do `GoogleSignIn`; envio ao sair do jogo e ao ir para a tela inicial com o jogo aberto (aviso do processo do jogo ao app); antes de abrir um jogo, traz o save mais novo dele (até 8 s); na primeira sincronização de cada celular (e ao reconectar) o Drive vence, e o arquivo do celular vai para `cartridge-drive-copias`. A pedido do João, a pasta virou **"Cartridge" visível no Meu Drive** (permissão `drive.file`), para ele poder levar saves a outro emulador. A tela de configurações agora se atualiza sozinha ao conectar. Primeira sincronização: 79 arquivos em ~2 min; as seguintes, ~2 s. Detalhes em `docs/arquitetura/saves-no-drive.md`.
- 2026-12-30 (madrugada, João dormindo, liberou seguir sozinho): **até 4 jogadores** (pedido do João). Motor reescrito (`cartridge-libretrodroid/src/netplay.cpp`): o dono é o centro e manda o quadro pronto, então dá para entrar e sair no meio; quem entra recebe estado e save; botões e analógico; conferência pela RAM do jogo (explica o aviso do quadro 120). Teste no CI com 4 aparelhos simulados (todos iguais em milhares de quadros; ASan/UBSan e TSan). App: ☰ › Jogar com amigos, busca pelo NSD, endereço digitado, saves do convidado protegidos, carregar e reiniciar bloqueados. **Teste no emulador** (o celular estava bloqueado e ficou de fora): como dono, com 3 jogadores simulados (`jogador_simulado.py`), 4 jogando o Streets of Rage 3 de verdade a ~42 quadros/s, o 5º e o de outro jogo recusados, entradas e saídas no meio sem dessincronia; como convidado de um dono simulado, entrou pelo endereço, recebeu o estado, os botões do dono levaram o jogo à escolha de personagem, "Salvar" bloqueado com aviso, a queda do dono avisada e nada gravado ao fechar. Ficou para depois: Multitap (4 no Super Nintendo).
- 2026-12-30: revisão independente (subagente) achou, e foi corrigido: convidado recusado ficava sem salvar o próprio jogo (agora a proteção só liga quando o jogo do dono chega); envio do estado podia travar a linha do jogo se a rede caísse (tempo limite de 4 s); quem entra agora faz todos recarregarem o mesmo estado; convidado desiste depois de 60 s sem o dono; limite de 64 KB no que os convidados mandam; duas corridas entre linhas; Sega CD fora (memória interna compartilhada entre jogos); "Trocar disco" e "Configurações" somem na partida; porta ocupada avisa. Motor `cartridge-3`. Ficou anotado: opções do núcleo e tipo de controle diferentes entre os celulares podem dessincronizar (a conferência avisa).
- 2026-12-30: novo teste no emulador com o motor `cartridge-3`: como dono, 3 convidados simulados entraram nos quadros 199, 547 e 894 (cada entrada faz todos recarregarem o estado), jogaram juntos e saíram, sem dessincronia; "Trocar disco" e "Configurações" somem do menu durante a partida; como convidado, a recusa ("outro jogo", com aviso na tela) não impede entrar logo depois, o "Salvar" funciona normalmente depois da recusa, e depois de jogar com o dono nada é gravado ao fechar.
- 2026-12-30: parte 1 no `master` (PR #87, CI verde). Falta o passo 4: teste entre dois celulares.
- 2026-12-30: **teste entre dois celulares funcionou** (passo 4): Galaxy M15 do João como dono e Moto G35 como convidado, Mortal Kombat do Mega Drive. A partida apareceu sozinha na lista do Moto (busca na rede funciona), o convidado entrou no quadro 844 e os dois jogaram mais de 2 minutos sem dessincronia, a 60 quadros/s. Ping de 4 a 5 ms. O João perguntou como diminuir o atraso: opções em "Atraso". GBA: o modo atual junta controles num console só; o GBA precisa do cabo link entre dois jogos (passo 6).
- 2026-12-30: **margem automática** (pedido do João): o dono mede a rede quando alguém entra e escolhe a margem (2 a 8 quadros); protocolo 3, motor `cartridge-4`. Teste no CI ("Tudo certo" com os detectores) e entre os dois celulares: ida e volta de 5,2 ms, margem de 2 quadros (33 ms a menos de atraso), 7 esperas em ~3.100 quadros, sem dessincronia. O João pediu para marcar o jogar com amigos como **beta** no README e na página, e uma **Release v1.1** com ele antes dos saves no Drive (que fecham a v2.0). Google Cloud configurado pelo João (`docs/referencias/google-drive.md`).
