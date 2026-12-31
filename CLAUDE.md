# Cartridge (fork do Lemuroid)

App Android de emulação, fork público de `Swordfish90/Lemuroid` (GPLv3), com cara de launcher de videogame (temas Artflix, PS5 e PS3), núcleos a mais (PICO-8, TIC-80, Saturn, Wii, Dreamcast) e Jogos Java. Página: https://soujoaomoraes.github.io/Cartridge/

## Onde fica cada coisa
- **Mapa do app (comece por aqui):** `docs/arquitetura/visao-geral.md`. Detalhes: `launcher.md`, `nucleos.md`, `jogos-java.md`, `release.md`, `ci.md`, `pagina.md` na mesma pasta.
- **Ambiente, comandos, celular e emulador:** `docs/referencias/ambiente-de-desenvolvimento.md`. Leia antes de compilar.
- **Specs** (uma por entrega, modelo em `docs/specs/_modelo.md`): `docs/specs/`. **Histórico** de decisões e testes até a v1.0: `docs/referencias/historico.md`.
- **Pastas:** `lemuroid-*` e `retrograde-*` são do Lemuroid (nomes mantidos de propósito); `cartridge-*` são nossas. Fora do git, de propósito: `bios-teste/` e `chave-assinatura/` (do João), `cartridge-m3g/` (cópia do repo do 3D da Nokia), `.superpowers/` (mockups) e as pastas `build`.

## Como trabalhamos
- Tudo vira arquivo em `docs/` (`arquitetura/` = como está hoje, `specs/`, `referencias/`), docs com até 500 linhas. Atualize a spec ao começar, concluir ou descobrir algo, e este arquivo ao fim de cada etapa (o João compacta o chat sempre).
- Cada entrega: branch próprio a partir do `master`, spec + plano, teste antes do código, emulador, revisão independente (subagente) antes do PR, merge com o CI verde (`master` protegido).
- O João usa o VS Code, não o Android Studio. Variante de desenvolvimento: `freeDynamicDebug`. O notebook tem 8 GB de RAM: `gradlew --stop` antes de ligar o emulador `Cartridge_Leve`. **Não limpar as pastas `build`** sem o João pedir.
- Celular do João (Galaxy M15) liberado para teste pelo Wi-Fi (a porta muda a cada reinício). Nunca mexer com ele bloqueado ou em uso; conferir o app na frente antes de cada toque; nunca apagar dados dele.

## Regras do fork
- **Créditos:** nunca remova os avisos de autoria, o `COPYING` (GPLv3) nem o texto `cartridge_credits`. Código novo também é GPLv3.
- **Fácil de atualizar com o upstream:** não renomeie pacotes nem arquivos do Lemuroid. Código novo em arquivos novos; mudanças pequenas nos originais, marcadas com um comentário `Cartridge`.
- `cartridge-j2me` é Apache-2.0 e nunca depende do código GPL do app. Nada de código EPL no repo nem no APK (o 3D da Nokia fica no repo `cartridge-m3g`; `SemCodigoEplTest`).
- Nunca subir `.so` dos núcleos, jogos (ROMs), BIOS nem segredos para o git.
- Push, PR e merge do Cartridge liberados pelo João ("não fica me pedindo confirmação"); Releases só de núcleos (`nucleos-*`) também. **Release com APK pede OK do João a cada vez.**

## Onde paramos (2026-12-30)
- **v1.0 publicada e instalada no celular do João** (spec 0014 concluída; APK de 112 MB, pré-lançamento). Versões e Releases: `docs/arquitetura/release.md`.
- **Faxina antes da v2** (pedido do João): `crowdin.yml` do Lemuroid apagado, `fastlane` com textos e prints do Cartridge, este arquivo enxugado (histórico em `docs/referencias/historico.md`).
- **v2 em andamento (spec 0015, `docs/specs/0015-v2-jogar-junto-e-saves-na-nuvem.md`):** (1) **jogar com amigos na mesma rede, até 4 jogadores**: feito na madrugada de 2026-12-30 e no `master` (PR #87), testado no emulador com jogadores simulados e entre dois celulares (M15 e Moto G35, 2026-12-30: busca na rede e sincronia ok); como funciona e como testar em `docs/arquitetura/jogar-com-amigos.md`. O motor LibretroDroid agora é o do Cartridge (`cartridge-libretrodroid`, compilado no Actions; versão em `deps.libretrodroid`, hoje `cartridge-3`; para compilar no PC, baixe o artefato, ver `docs/referencias/ambiente-de-desenvolvimento.md`). **Próximo:** menos atraso (margem automática; ver "Atraso" na spec); depois Multitap (4 no Super Nintendo). (2) saves no Google Drive: o João vê em 2026-12-31 (base do Lemuroid em `lemuroid-app-ext-play`; ele cria o projeto grátis no Google Cloud).
- **v1.1 publicada (2026-12-30), primeira estável.** **Saves no Google Drive feitos e testados no M15** (pasta "Cartridge" visível no Meu Drive, permissão `drive.file`; `docs/arquitetura/saves-no-drive.md`, `docs/referencias/google-drive.md`); **v1.2.0 publicada em 2026-12-30** (PR #92, APK 118 MB, estável; assinatura confere com o cliente Android do Google). Versões com três números daqui em diante; **v1.3.0 = multiplayer do GBA por cabo link** (`docs/arquitetura/release.md`). Google: site verificado no Search Console; acesso aos dados não precisa de verificação; a verificação da marca (logo) precisa ser pedida de novo em 2026-12-31 ("Corrigi os problemas"), ver `docs/referencias/google-drive.md`. v1.2.0 instalada no M15.
- **2026-12-30, noite:** CI rápido no `master` (PR #95: docs não compilam; cache do setup-gradle; PR de código de ~8 min para 2m31s; barra `pwsh scripts/ci-progresso.ps1`, `docs/arquitetura/ci.md`). **Acertos do Drive no `master` (PR #96)**, para a **v1.2.1** (falta testar no M15 e o OK do João para a Release). **Cabo link do GBA (v1.3.0):** pesquisa em `docs/referencias/gba-cabo-link.md` (só o gpSP tem link no libretro; próximo passo sugerido: teste com o RetroArch nos dois celulares antes de programar).
- **PC do João (2026-12-30):** 8 GB de RAM; desligar o Gradle (`gradlew --stop`) depois de cada compilação. Disco limpo com OK dele (GTA V e a conta "Outros" apagados, backups de fotos que já estavam no MEGA apagados): 73 GB livres.
- **Opcional combinado:** ajuste de desempenho do Wii (shaders assíncronos, dois núcleos; spec 0012).
- **Pendências menores:** com fonte do sistema grande, o nome sob o ícone do console no PS3 fica cortado; depois de girar a tela ou voltar da galeria, a primeira seta é usada pelo Android e um quadro de foco aparece até a primeira tecla; ao abrir o PS3, a onda aparece um instante antes do wallpaper; a troca de cor recompõe a tela inteira por 450 ms; imagem enorme da galeria é copiada inteira; duas gravações de favorito podem chegar fora de ordem no banco (raro, `GameInteractor` usa `GlobalScope`); workers das artes e dos wallpapers sem teste próprio; wallpaper próprio de formato diferente "pula" de largura ao carregar; banner de TV ainda não existe.
- **Ideias guardadas:** temas "estilo Switch" e "CRT retrô" (o PS5 é o favorito do João); selo de desempenho por ROM; RomM; jogos `.exe` (Winlator/WinNative).
- **Mockups aprovados** (fora do git): `.superpowers/brainstorm/810-1798211285/content/` (temas A/B/C, paletas) e `.superpowers/brainstorm/1983-1798284553/content/` (tema B, fundo do PS3, nome do console). Servidor: `start-server.sh --project-dir <cartridge>` da skill brainstorming.
