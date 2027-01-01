# CI do Cartridge (GitHub Actions)

Três workflows em `.github/workflows/`, todos grátis (repo público, cota do GitHub Actions).

| Workflow | Quando roda | O que faz |
|---|---|---|
| `checkstyle.yml` ("Checkstyle") | push e PR para o `master` | ktlint do `cartridge-cores`, testes de unidade e APK `freeDynamicDebug` (guardado como artefato `apk-debug` por 3 dias, para instalar nos celulares de teste) |
| `libretrodroid.yml` ("LibretroDroid (Cartridge)") | push que mexa em `cartridge-libretrodroid`, na ação ou no `deps.kt` | teste do jogo com amigos (`testar.sh`) e o motor como artefato Maven |
| `nucleos.yml` ("Núcleos (Cartridge)") | manual, ou push que mexa no próprio arquivo | compila os núcleos TIC-80 e FAKE-08 (ver `nucleos.md`) |
| `publish.yml` (herdado do Lemuroid) | tag (menos `nucleos-*`) | APK de release; ainda precisa da chave de assinatura (passo 7 do `CLAUDE.md`) |

## Por que o Checkstyle não roda o ktlint do projeto todo

O Checkstyle veio do Lemuroid e rodava `./gradlew assembleDebug ktlintCheck`. No Cartridge ele falhou desde o primeiro PR (#11), por dois motivos:

1. **ktlint:** o código herdado do Lemuroid não passa no ktlint da versão atual do plugin. Exemplos: `SettingsManager.kt`, `CoreUpdaterImpl.kt` e `FileKt.kt`, que o Cartridge nunca alterou. Reformatar esses arquivos geraria conflitos a cada atualização vinda do Lemuroid.
2. **`assembleDebug`:** monta todos os flavors, inclusive o `playBundle`, que o Cartridge não usa. Ele quebrava em `packagePlayBundleDebug`.

Por isso, desde 2026-12-26, o CI faz o seguinte:
- roda o ktlint só no `cartridge-cores`, o único módulo que é todo do Cartridge;
- compila e testa só o `freeDynamicDebug`, que é a variante do Cartridge.

O código novo dentro dos módulos do Lemuroid continua sendo formatado antes do commit, assim:

```bash
./gradlew.bat -q --continue :lemuroid-app:ktlintMainSourceSetFormat :lemuroid-app:ktlintTestSourceSetFormat
# desfaz o que o ktlint mudou em arquivos do Lemuroid (mantém só os do Cartridge):
git status --short | awk '$1=="M"{print $2}' | grep "^lemuroid-app/src/main/java" \
  | grep -v "feature/launcher/\|ShaderChooser.kt" | xargs -r git checkout --
```

## Ações fixadas por SHA

As ações de terceiros ficam fixadas pelo SHA do commit, com a versão num comentário (por exemplo `actions/checkout@3d3c42e… # v7.0.1`). Assim, uma tag movida não muda o que roda. Para atualizar uma ação, busque o novo SHA com `gh api repos/<dono>/<ação>/git/ref/tags/<versão> --jq .object.sha`.

## Proteção do `master` (2026-12-28)

Ligada com OK do João (o GitHub sugeria "Protect this branch"; é grátis):
- ninguém faz force push nem apaga o `master`;
- o merge de um PR só entra com o check `build` (Checkstyle) verde. Se o nome do job mudar, atualize a regra (`gh api repos/soujoaomoraes/Cartridge/branches/master/protection`);
- sem revisão obrigatória (projeto de uma pessoa só) e admins podem passar por cima em emergência (`enforce_admins` desligado).

Se o CI travar no checkout (já aconteceu), cancele e rode de novo: `gh run cancel <id>` e `gh run rerun <id>`.

## Motor dos jogos (desde 2026-12-30)
O app usa o LibretroDroid com as mudanças do Cartridge (`com.swordfish:libretrodroid:cartridge-N`), que não existe em nenhum repositório público. A ação `.github/actions/libretrodroid` (usada no `checkstyle.yml` e no `publish.yml`, logo depois do Java) restaura o motor do cache (`~/.m2`), com chave pela versão do `deps.kt` e pelo conteúdo de `cartridge-libretrodroid`; se faltar, roda `compilar.sh` (uns 3 minutos). Ver [`jogar-com-amigos.md`](jogar-com-amigos.md).

## CI rápido (desde 2026-12-30)
Pedido do João: mudança que não precisa compilar entra logo, e as outras não refazem tudo.
- **Só página ou documentos:** se o PR (ou o push do merge) só mexe em `docs/`, `site/`, `fastlane/` ou num `.md` da raiz, o passo "O que mudou" (`git diff HEAD^1 HEAD`, checkout com `fetch-depth: 2`) desliga o resto e o check `build` fica verde em poucos segundos. Qualquer outro arquivo, inclusive um `.md` dentro de um módulo, compila. O submódulo `lemuroid-cores` só é baixado quando vai compilar.
- **Cache do Gradle:** `gradle/actions/setup-gradle` no lugar do `cache: gradle` do setup-java. O antigo só salvava quando os arquivos do Gradle mudavam e envelhecia: no PR #92 o Gradle refez 206 de 226 tarefas (7m52s). O novo salva a cada build do `master` e os PRs só leem, então um PR refaz só o que mudou desde o último `master`.
- Medidas (2026-12-30): antes, PR de código 5 a 9 min (PR #92: 206 de 226 tarefas refeitas, 7m52s de Gradle). Depois, PR #96 (código do Drive): **2m31s** no total, Gradle 1m33s com 119 de 226 tarefas do cache. O build do `master` que salva o cache leva mais (cerca de 9 min). Mudança só de docs: alguns segundos.
- **Barra de progresso no terminal:** `pwsh scripts/ci-progresso.ps1` (ou `-Branch <nome>`, `-Workflow publish.yml`) mostra a porcentagem estimada pela mediana das últimas rodadas que compilaram, a etapa atual e, no fim, verde ou vermelho com um bipe. O GitHub não informa quanto falta, então a barra é estimativa e para em 99% se a rodada passar do normal.
