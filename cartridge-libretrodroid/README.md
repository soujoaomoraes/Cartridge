# cartridge-libretrodroid

Mudanças do Cartridge no [LibretroDroid](https://github.com/Swordfish90/LibretroDroid), o motor que roda os jogos (de Filippo Scognamiglio, GPLv3). O motor não é copiado para cá: o workflow `.github/workflows/libretrodroid.yml` baixa o commit fixo, aplica os arquivos de `patches/` e compila.

- `0001-netplay.patch`: jogo em dupla na mesma rede ("lockstep"). Arquivo novo `netplay.cpp` e ligações no quadro (`step`), na leitura de botões e na ponte com o app (`netplayStart`, `netplayStop`, `netplayStatus`). Em teste (v2).

Para usar no PC: baixe o artefato do workflow (`gh run download`) para `~/.m2/repository/com/swordfish/libretrodroid` e aponte `deps.libretrodroid` para `com.swordfish:libretrodroid:<versão>`.
