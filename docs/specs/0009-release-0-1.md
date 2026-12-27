# Spec 0009: Release 0.1 com APK

**Status:** pronta. **Criada:** 2026-12-26. **Atualizada:** 2026-12-27.

## O que é
Primeira Release pública do Cartridge com um APK instalável, marcada como pré-lançamento. O João aprovou em 2026-12-26 ("acho que ter nos releases é legal a versão apk que pode ser instalada"; "podemos seguir dessa forma que sugeriu"). Até agora, só os núcleos tinham Release (`nucleos-2026-12-26`).

## Casos de uso
- Como pessoa que acha o repositório, quero baixar um APK assinado e instalar sem compilar nada.
- Como João, quero que as versões seguintes instalem por cima da 0.1 sem perder os saves (mesma chave).

## Fora do escopo
- Loja de apps (Play Store, F-Droid).
- Atualização automática dentro do app.
- Testar no celular do João: ele só testa a versão final.
- Build Play/bundle.

## Como vai funcionar
Detalhes em `docs/arquitetura/release.md`.
- Chave própria do Cartridge, criada com o `keytool` (grátis). Fica em dois segredos do GitHub e num backup com o João, nunca no git.
- `publish.yml` refeito:
  - dispara com a tag `v*`;
  - usa ações fixadas por SHA e `gh release create` no lugar do `marvinpinto@latest`;
  - compila só o `freeDynamicRelease`;
  - publica `Cartridge-v0.1.apk` + `SHA256SUMS` com notas em pt-BR (`docs/releases/v0.1.md`).
- Versão `0.1`, versionCode `1`. A numeração é própria e independe do `CORES_VERSION` dos núcleos do Lemuroid.
- **Risco:** o release usa R8 (minify). Antes da tag, o APK de release é testado no emulador.

## Passos
- [x] Chave criada e guardada em segredos do GitHub e no backup (pasta `chave-assinatura/` do projeto, ignorada pelo git, com LEIA-ME; movida para lá em 2026-12-27 a pedido do João).
- [x] `signingConfig` lê a senha do ambiente; versão 0.1.
- [x] `publish.yml` novo; notas `docs/releases/v0.1.md`; `docs/arquitetura/release.md`.
- [x] APK de release assinado compilado e testado no emulador: instalação nova, escolha da pasta, biblioteca lida, launcher Artflix, PICO-8 (ld45), TIC-80 (bunny, 60 FPS) e Mega Drive (núcleo baixado do LemuroidCores). Sem erros do R8.
- [x] PR #15, CI verde, merge.
- [x] Tag `v0.1` publicada pelo `publish.yml`: https://github.com/soujoaomoraes/Cartridge/releases/tag/v0.1 (pré-lançamento). APK baixado da Release: SHA-256 confere com o `SHA256SUMS`, certificado é o do Cartridge, instalou **por cima** do APK testado (mesma chave) mantendo biblioteca e configurações.

## Histórico
- 2026-12-26: a primeira compilação local de release travou por 34 min por falta de DNS no PC. Era a rede, não o código; foi refeita depois que a conexão voltou.
- 2026-12-26: o release não compilava no Gradle 9 porque as tarefas de lint (`lintVitalAnalyzeFreeDynamicRelease` e `generateFreeDynamicReleaseLintVitalReportModel`) leem a pasta `core-hashes` sem depender de `generateCoreHashes`. O problema já vinha do Lemuroid. Correção pequena no `lemuroid-app/build.gradle.kts`: as tarefas de lint do freeDynamic passam a depender dela. A compilação de release leva de 35 a 45 min neste notebook.
- 2026-12-27: o emulador travou (instalação pelo adb sem fim) depois de horas ligado; o salvamento rápido voltava travado. Resolvido com boot frio (`-no-snapshot-load`).
