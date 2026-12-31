# Saves no Google Drive

Como funciona hoje (spec 0015, parte 2). Configuração do Google Cloud: `docs/referencias/google-drive.md`.

## Para quem usa
- Configurações › **Sincronização de saves** › **Configurar Google Drive**: abre o seletor de conta do Google, que pede só a permissão da pasta do app no Drive. Tocar de novo pergunta se quer desconectar.
- Ao conectar, o app liga sozinho (se a pessoa ainda não tiver escolhido): incluir os saves dos jogos, o envio automático e os estados (salvamento automático e slots) dos consoles leves. PS2, GameCube, Wii, PSP, 3DS, Saturn, Dreamcast e DOS ficam desmarcados (estados grandes); dá para marcar na mesma tela.
- Os arquivos ficam numa pasta **"Cartridge" visível no Meu Drive** (`saves/`, `states/<núcleo>/`, `state-previews/`, as mesmas subpastas do celular), para a pessoa poder baixar os saves e levar a outro emulador (pedido do João, 2026-12-30; a 1ª versão de teste usava a pasta escondida `appDataFolder`). Permissão `drive.file`: o app só vê o que ele criou. Arquivos e a pasta-raiz são achados por marcas (`appProperties`: `cartridgeRoot`, `cartridgeArea`, `localPath`), não pelo lugar: mover a pasta não atrapalha; o que for apagado no Drive volta no próximo envio, do celular; arquivo posto à mão na pasta o app não vê. O Drive guarda versões antigas de cada arquivo (~30 dias, "Gerenciar versões"). Nada passa por servidor nosso.

## Quando sincroniza
| Momento | Como | Onde no código |
|---|---|---|
| Antes de abrir um jogo | só os arquivos daquele jogo, até 8 s; sem resposta, abre com o do celular | `GameLauncher.pullFromDrive` → `SaveSyncManager.syncGame` |
| Ao sair do jogo | envio já, com qualquer rede | `GameLaunchTaskHandler` → `SaveSyncWork.enqueueAfterGameWork` |
| Ao ir para o fundo (botão Início, trocar de app, depois fechar o app) | o jogo salva e manda um aviso ao processo principal, que agenda o envio | `BaseGameScreenViewModel.requestBackgroundSave` → `CartridgeDriveReceiver` |
| Ao abrir o app e a cada 3 horas (Wi-Fi, bateria boa) | tudo | `MainProcessInitializer` e `SaveSyncWork.enqueueAutoWork` (do Lemuroid) |
| Botão "Sincronizar agora" | tudo | tela de Configurações (do Lemuroid) |

O envio fica no WorkManager, que só existe no processo principal (o jogo roda no processo `:game`). Por isso o jogo avisa por broadcast (`com.soujoaomoraes.cartridge.DRIVE_SYNC`); o WorkManager guarda o pedido e roda mesmo se o app for fechado logo depois, e espera a internet voltar.

## Conflito
Cada arquivo é comparado pela data de mudança (e pelo MD5 se as datas diferem): fica o mais recente, nos dois sentidos. Antes de trocar um arquivo do celular por um do Drive, o antigo vai para `Android/data/<app>/files/cartridge-drive-copias/<pasta>/<arquivo>` (só a última cópia de cada arquivo; a pessoa abre pelo cabo USB no computador ou pelo app Arquivos do Google, já que no Android 11+ a maioria dos gerenciadores não abre `Android/data`; some ao desinstalar o app; até a v1.2.0 ficava em `files/`, dentro do app). A primeira sincronização (Drive vence) vale para celular novo, app reinstalado, outra conta, ou configurações trazidas pelo backup do Android de outro celular (a data da última sincronização é de antes da instalação: `isFirstSync`); desconectar e ligar de novo a mesma conta segue a regra normal (`CartridgeDrive.isNewAccount`). O e-mail, que o Google quase nunca manda com só `drive.file`, é perguntado ao Drive (`about.get`) ao conectar. O envio depois de jogar aparece no painel de tarefas só enquanto roda (`PendingOperationsMonitor.SAVES_SYNC_AFTER_GAME`), sem deixar o app "ocupado" (`blocksGames = false`: abrir um jogo cancela o envio e traz o save antes), e o aviso "save mais novo trazido do Drive" conta só o que veio do Drive. O download vai para um `.baixando` e só troca no fim: rede caindo no meio não estraga o save.

## Código
| O quê | Onde |
|---|---|
| Conexão (`AuthorizationClient`, escopo `drive.file`; lembra o escopo ligado e pede reconexão se ele mudar, cliente do Drive com o token) | `lemuroid-app-ext-free/.../savesync/CartridgeDrive.kt` |
| Tela invisível de ligar/desligar | `CartridgeDriveActivity.kt` (mesma pasta) |
| Sincronização (baseada no `SaveSyncManagerImpl` do `lemuroid-app-ext-play`) | `CartridgeSaveSyncManager.kt`; o `SaveSyncManagerImpl.kt` do módulo livre virou um `typealias` para ela |
| Avisos ao processo principal | `lemuroid-app/.../shared/savesync/CartridgeDriveReceiver.kt` |

Por que não o login do Lemuroid: ele usa o `GoogleSignIn`, que o Google descontinuou. O `AuthorizationClient` (play-services-auth 21) pede só a permissão do Drive e devolve um token; o app é reconhecido pelo pacote e pela assinatura, então não há chave no código. Se a permissão for retirada (na conta Google), o envio para em silêncio até a pessoa conectar de novo.

## Limites
- Precisa dos serviços do Google no aparelho (sem eles, a tela avisa).
- Os saves dos Jogos Java ficam fora (estão na pasta do motor J2ME).
- Na partida de um amigo, o convidado não salva nada, então não envia nada.
- O nome do arquivo do jogo precisa ser o mesmo nos dois celulares (o save é `saves/<nome do arquivo>.srm`).
- Projeto do Google "Em teste": só os e-mails em "Usuários de teste" conseguem conectar (até 100).
