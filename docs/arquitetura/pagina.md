# Página do app (GitHub Pages)

Endereço: https://soujoaomoraes.github.io/Cartridge/ (grátis, GitHub Pages).

- **Arquivos:** pasta `site/` (HTML, CSS e JS simples, sem framework, sem rastreador, sem cookies). Fonte Bebas Neue no próprio site (SIL OFL 1.1, `site/fonts/OFL.txt`).
- **Publicação:** `.github/workflows/pages.yml` publica a pasta `site/` a cada push no `master` que mexa nela (ou pelo botão "Run workflow").
- **Botão de download:** `site/app.js` pergunta à API pública do GitHub qual é a Release mais nova com um `Cartridge-*.apk` e aponta o botão para ela. As versões são pré-lançamento, e o link `releases/latest` do GitHub ignora pré-lançamentos, por isso a API. Se a API falhar, o botão leva à lista de Releases. **Não precisa mexer na página a cada Release.**
- **Prints:** `site/prints.json` lista as imagens de `site/img/print-*.webp`. Regra: só telas com arte própria do Cartridge e jogos homebrew (nada de capa, personagem ou wallpaper de jogo comercial, nem as artes Epic Noir/Art Book Next). Os atuais foram tirados no emulador em 2026-12-28 (tema PS5 em pé e deitado, cartucho de teste do PICO-8).
- **Capa:** a arte própria dos Favoritos (`cartridge_favoritos_deitado.webp`).
