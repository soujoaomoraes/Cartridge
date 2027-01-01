# Spec 0019: Jogar com amigos: "Conectando…" e o que acontece ao desconectar

**Status:** feita (PR #124) e testada M15 × Moto; entra na v1.4.0, como beta. **Criada:** 2027-01-01. **Atualizada:** 2027-01-01.

## O que é
No cabo link do GBA (spec 0017), a entrada ficou escura com "Conectando…" e quem sai continua no próprio GBA. No "Jogar com amigos" dos outros consoles (spec 0015), quem entra vê o próprio jogo e de repente ele pula para o ponto do dono; e, quando a conexão cai ou o convidado sai, ele segue jogando o jogo do amigo sem salvar nada, sem aviso claro. O João pediu (2027-01-01) para levar o "Conectando…" aos outros consoles e acertar essas regras.

## Casos de uso
- Como convidado, quero ver "Conectando…" enquanto o jogo do amigo chega, sem o pulo de tela.
- Como convidado, quando a conexão cai, quero escolher entre reconectar e fechar o jogo.
- Como convidado que saiu da partida, quero reconectar ou voltar ao meu próprio jogo.

## Fora do escopo
- O cabo link do GBA: lá cada um tem o próprio GBA e continua sozinho com o progresso (fica como está).
- O dono da partida: quando um convidado sai ou cai, o jogo dele continua e salva normalmente (não muda).
- Rollback e o teste do PS1 e do N64 (ficam para a spec do rollback; decisão do João).

## Como vai funcionar
- **Conectando:** ao tocar em "Entrar na partida", o convidado vê a tela escura com "Conectando…" e **Cancelar** (a mesma do cabo) até o jogo do dono chegar (evento `Joined`) ou a entrada falhar.
- **A conexão caiu (convidado):** o jogo pausa e aparece a tela "A conexão caiu" com **Reconectar** (entra de novo no mesmo endereço e recebe o jogo do dono como estiver) e **Fechar o jogo**. Não há mais "continuar sozinho": como nada é salvo, não levaria a lugar nenhum.
- **O convidado saiu (☰ › Sair da partida):** aparece a tela "Desconectado" com **Reconectar** e **Reiniciar jogo** (reabre o jogo dele, do próprio save; ideia do João).
- Saves do convidado continuam protegidos como hoje (nada é salvo no jogo do amigo).
- Tudo marcado como beta, como o resto do "Jogar com amigos".

## Passos
- [x] Plano e testes (estado da tela: conectando, caiu, desconectado; `NetplayScreenTest`).
- [x] "Entrando na partida…" com Cancelar para o convidado.
- [x] Tela "A conexão caiu" (Reconectar, Fechar o jogo).
- [x] Tela "Desconectado" (Reconectar, Reiniciar jogo).
- [ ] Testar M15 × Moto (Mortal Kombat do Mega Drive).
- [ ] Documentar (`docs/arquitetura/jogar-com-amigos.md`).

## Histórico
- 2027-01-01: pedido do João depois do teste do cabo. Recomendação aceita: pausar com Reconectar e Fechar o jogo quando a conexão cai; a tela "Desconectado" com Reconectar e Reiniciar jogo foi ideia dele.
- 2027-01-01: feito no PR #124. Como funciona: `NetplayScreen.next` decide a tela a partir do estado da partida (`CartridgeNetplay.status`); `BaseGameScreenViewModel.followNetplayScreen` pausa o núcleo em "A conexão caiu" e "Desconectado" e o solta ao sair delas; Reconectar usa o último endereço (`CartridgeNetplay.rejoin`); Reiniciar jogo fecha sem salvar e reabre o jogo com o próprio save (extra `PLAY_GAME_RESULT_RESTART`, capa "Reiniciando…"). Revisão independente: aviso em texto só quando a **primeira** entrada falha; "Fechar o jogo" mantém a pausa até fechar; Reconectar que falha volta à tela de onde partiu (do "Desconectado" continua com Reiniciar jogo); a tela não pisca ao reconectar. Limites beta: ao sair pelo ☰ o jogo ainda roda até ~3 s antes do "Desconectado"; com controle físico ou TV os botões dessas telas ainda não pedem foco (Voltar fecha o jogo). Falta o teste M15 × Moto.
- 2027-01-01: **teste M15 × Moto passou** (Mortal Kombat, Mega Drive): entrar, conexão caída, sair pelo ☰ e reconectar funcionaram (João).
