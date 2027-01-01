# Releases do Cartridge (APK)

Como sai um APK instalável. Os núcleos têm Release própria (`nucleos-*`), descrita em `nucleos.md`.

## Regra do João
- A primeira Release com APK (v0.1, pré-lançamento) foi aprovada em 2026-12-26.
- **Para as próximas, avisar o João antes** de enviar a tag.
- **Plano (João, 2026-12-28):** sem v0.4. A próxima Release com APK é a **v1.0**, quando tiver Wii/GameCube (já no `master`), **Dreamcast** e **Jogos Java**. Ainda pede o OK dele.
- O João só testa no celular dele a versão final. Todo teste antes disso é no emulador `Cartridge_Leve`.

## Como publicar uma versão
1. No `lemuroid-app/build.gradle.kts`, suba o `versionCode` (+1 a cada Release) e ajuste o `versionName`.
2. Escreva as notas em `docs/releases/v<versão>.md`, em pt-BR e com os créditos. Sem esse arquivo, o workflow falha antes de compilar.
3. Teste o APK de release assinado no emulador (veja "Compilar localmente").
4. Sem memória no PC para o passo 3: Actions › Publish › "Run workflow" no `master` com a versão (`gh workflow run publish.yml -f versao=v1.3.0`) só compila e deixa o APK no artefato `apk`, sem publicar; teste esse APK no celular.
5. Faça o merge no `master`, crie a tag e envie: `git tag v0.2 && git push origin v0.2`.
6. O workflow `publish.yml` então:
   - compila o `freeBundleRelease` só para `arm64-v8a` (`-PcartridgeAbis=arm64-v8a`): **todos os núcleos vão dentro do APK** (spec 0011, passo 10; ver `nucleos.md`). A v0.1 usava o `freeDynamicRelease`, que baixava os núcleos ao abrir cada console;
   - assina o APK com a chave do Cartridge;
   - publica a Release como **versão estável** (desde a v1.1; até a v1.0 eram pré-lançamento), com `Cartridge-v<versão>.apk`, `SHA256SUMS` e as notas.

Tags `nucleos-*` não disparam o `publish.yml`, porque ele só reage a `v*`.

## Chave de assinatura
- Keystore PKCS12, alias `cartridge`, RSA 4096, validade de 30 anos, criado em 2026-12-26 com o `keytool` do JDK 17.
- Impressão SHA-256 do certificado: `84:92:67:16:55:32:4C:5F:A8:08:97:B6:DE:BD:16:96:F9:BA:5D:EE:08:FB:96:C6:AF:00:D6:98:3A:AA:AA:62`.
- Fica em dois **segredos do GitHub** e **nunca no git** (o `.gitignore` já ignora o `release.jks`):
  - `CARTRIDGE_KEYSTORE_BASE64`: o arquivo em base64;
  - `CARTRIDGE_KEYSTORE_PASSWORD`: a senha, que serve para o keystore e para a chave.
- O `build.gradle.kts` lê a senha da variável de ambiente `CARTRIDGE_KEYSTORE_PASSWORD`. O arquivo tem de estar em `release.jks`, na raiz do repo.
- **Backup:** fica na pasta `chave-assinatura/` do projeto (keystore, `senha.txt` e `LEIA-ME.txt`). Ela é ignorada pelo git (`/chave-assinatura/` no `.gitignore`; confira com `git check-ignore -v chave-assinatura/senha.txt`). O João também deve guardar cópias fora do PC.
- **Se a chave se perder,** versões novas não instalam por cima das antigas. A pessoa teria de desinstalar o app e perderia saves e configurações. Por isso o backup é obrigatório.

## Compilar localmente (para testar antes da tag)
```bash
cp chave-assinatura/cartridge-release.jks release.jks
export CARTRIDGE_KEYSTORE_PASSWORD="$(tr -d '\r\n' < chave-assinatura/senha.txt)"
./gradlew.bat :lemuroid-app:assembleFreeBundleRelease -PcartridgeAbis=arm64-v8a
# APK: lemuroid-app/build/outputs/apk/freeBundle/release/lemuroid-app-free-bundle-release.apk (~140 MB)
# Para o emulador (x86_64): troque por -PcartridgeAbis=x86_64 (~98 MB).
```

O release usa R8 (`isMinifyEnabled`), por isso o teste no emulador é obrigatório: o R8 pode remover classes que só são usadas por reflexão. Os Jogos Java são o caso mais sensível: os jogos são convertidos na hora e chamam as classes do motor pelo nome, e o 3D da Nokia vem de fora do APK. As regras ficam em `cartridge-j2me/consumer-rules.pro` e `cartridge-j2me-dexlib/consumer-rules.pro` (desde a v1.0); para conferir, procure `javax.microedition.lcdui.Canvas -> javax.microedition.lcdui.Canvas` em `lemuroid-app/build/outputs/mapping/freeBundleRelease/mapping.txt`.

## Versões
| Versão | versionCode | Data | Notas |
|---|---|---|---|
| v0.1 | 1 | 2026-12-26 | primeiro pré-lançamento |
| v0.2 | 2 | 2026-12-28 | frontend único, núcleos no APK (arm64, 108 MB), Android 7.0+ |
| v0.3 | 3 | 2026-12-28 | `neogeo.zip` como BIOS, arrastar na tela toda, README e página próprios (108 MB) |
| v1.0 | 4 | 2026-12-29 | Wii, Dreamcast, Jogos Java, Configurações em grupos, PS1 com recompilador (112 MB) |
| v1.1 | 5 | 2026-12-30 | primeira estável; jogar com amigos (beta) na mesma rede, até 4 jogadores |
| v1.2.0 | 6 | 2026-12-30 | saves no Google Drive (pasta "Cartridge" no Meu Drive) |
| v1.2.1 | 7 | 2026-12-31 | acertos do Drive: e-mail na tela, reconectar a mesma conta, backup do Android, cópias visíveis (OK do João) |
| v1.3.0 | 8 | 2026-12-31 | cabo link do GBA (beta), "Jogar com amigos (beta)" com aviso de Wi-Fi 5 GHz (OK do João) |
| v1.4.0 | 9 | 2027-01-01 | cabo com o jogo de cada um e jogos diferentes, capa e tela junto do jogo, telas da partida, PICO-8 com capa do cartucho (OK do João) |

A partir da v1.2.0 as versões têm três números (decisão do João, 2026-12-30): o terceiro é para correções (1.2.1), o do meio para novidades (1.3.0) e o primeiro para mudanças grandes (2.0.0). **Próxima novidade planejada: v1.3.0 = multiplayer do GBA por cabo link** (cada um com o seu jogo; trocar Pokémon, corridas, Bomberman), pesquisa feita em `docs/referencias/gba-cabo-link.md`: o único núcleo com cabo link no libretro é o gpSP (o VBA-M só tem fora do libretro; o mGBA não tem).
