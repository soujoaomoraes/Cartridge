# Google Drive: projeto no Google Cloud

Configuração feita pelo João em 2026-12-30 para os saves no Google Drive (spec 0015, parte 2). Custo zero.

## O que existe
- **Projeto:** "Cartridge", na conta Google do João (console: https://console.cloud.google.com).
- **API:** Google Drive API ativada (APIs e serviços › Biblioteca).
- **Google Auth Platform** (antiga "Tela de consentimento OAuth"): público **Externo**, status **Em teste**, usuários de teste = Gmail do João (e de quem mais for usar, até 100). Escopo único: `https://www.googleapis.com/auth/drive.file` (só os arquivos que o app criou; permissão não sensível, sem verificação obrigatória). Adicionado pelo João em 2026-12-30 em **Acesso a dados › Adicionar ou remover escopos**; antes era `drive.appdata` (pasta escondida).
- **Clientes OAuth (tipo Android):** o Google reconhece o app pelo pacote e pela impressão SHA-1 da chave que o assina. Não há senha (client secret) em cliente Android; os IDs abaixo não são segredo.

| Nome | Pacote | SHA-1 da chave | ID do cliente |
|---|---|---|---|
| Cartridge | `com.soujoaomoraes.cartridge` | `68:B1:F7:DC:0A:10:0B:82:D3:EB:6A:34:52:37:A5:08:7D:2D:AD:EC` (chave do APK oficial, `chave-assinatura/`) | `7690527765-06q6ditvbsb26mvlnfg9llmcbugfav3b.apps.googleusercontent.com` |
| Cartridge teste | `com.soujoaomoraes.cartridge.debug` | `74:86:E7:86:A0:C4:FE:80:9C:24:79:48:C5:FD:84:24:A8:6D:AE:63` (`debug.keystore` do repo) | `7690527765-9aeav2rfo50to0an7ikkqn3t3t4qatvj.apps.googleusercontent.com` |

O app não precisa do ID nem do JSON baixado: o login (`AuthorizationClient` com o escopo `drive.file`, em `CartridgeDrive.kt`) acha o cliente pelo pacote e pela assinatura. O JSON não precisa ir para o repo.

## Como refazer (se a chave ou o pacote mudarem)
1. Console › Google Auth Platform › **Clientes** › **+ Criar cliente** › tipo **Android**.
2. Nome, pacote e SHA-1. Para tirar o SHA-1: `keytool -list -v -keystore <arquivo> -storepass <senha>` (o `keytool` vem no JDK 17, `C:/Users/User/AppData/Local/Programs/jdk-17/bin/`; a senha do `debug.keystore` é `android`).
3. Se mais gente for usar o app antes de publicar a tela de login: Google Auth Platform › **Público-alvo** › **Usuários de teste**.

## Publicar o app (sair do "Em teste")
Preparado em 2026-12-30 para o João liberar o Drive a qualquer pessoa. Grátis, sem servidor.

| Campo (Google Auth Platform › Informações da marca) | Valor |
|---|---|
| Nome do app | `Cartridge` |
| E-mail de suporte | o do João, ou um Gmail só do projeto: ele aparece na tela de permissão |
| Logotipo | **deixar vazio** (com logo o Google exige verificação da marca); se um dia quiser: `site/img/logo-120.png` (120×120) |
| Página inicial do app | `https://soujoaomoraes.github.io/Cartridge/` |
| Política de privacidade | `https://soujoaomoraes.github.io/Cartridge/privacidade.html` |
| Termos de serviço | `https://soujoaomoraes.github.io/Cartridge/termos.html` |
| Domínios autorizados | `soujoaomoraes.github.io` (só é exigido verificar no Search Console se pedir verificação da marca) |
| Contato do desenvolvedor | o e-mail do João (não aparece para quem usa) |

Depois: **Público › Publicar app** › confirmar. Com só `drive.file` (não sensível) e sem logo, não há verificação nem limite de 100 pessoas.

Logo (o João quis, 2026-12-30): `soujoaomoraes.github.io` verificado no Google Search Console pela tag HTML (`google-site-verification` no `<head>` de `site/index.html`; não remover, senão a verificação cai). Depois: logo em Informações da marca e pedido na Central de verificação (alguns dias).

Estado em 2026-12-30: propriedade **`https://soujoaomoraes.github.io/Cartridge/`** (tipo "Prefixo do URL", com C maiúsculo e barra no fim; o endereço com `c` minúsculo dá 404) verificada no Search Console. Central de verificação: acesso aos dados não precisa de verificação; a marca foi recusada porque o pedido saiu antes do Search Console ("site não registrado para você"). Esperar 24 h e marcar "Corrigi os problemas" › Continuar. A conta do Search Console precisa ser a dona do projeto no Cloud.
