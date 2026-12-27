# Pesquisa: Sega Saturn e Nintendo Wii no Cartridge (2026-12-27)

Pedido do João (2026-12-26): adicionar GameCube, Wii e Saturn, testando um de cada vez. Em 2026-12-27 ele decidiu deixar o GameCube para o teste final no celular e seguir com Saturn e Wii.

## O que o app já tem
- **GameCube:** já existe no Lemuroid.
  - `SystemID.GCN` ("gcn") com `CoreID.DOLPHIN`.
  - Extensões `gcm`, `iso`, `gcz`, `rvz`, `m3u`.
  - Só `.gcm` é reconhecido pela extensão. Os outros só contam se estiverem numa pasta cujo caminho contenha "gcn" (`LibretroDBMetadataProvider.findByPathAndSupportedExtension`).
  - `supportedOnlyArchitectures = setOf("arm64-v8a")`: no emulador `Cartridge_Leve` (x86_64) o GameCube não aparece. Por isso o teste ficou para o celular.
- **Núcleo Dolphin:** o LemuroidCores (tag 1.18) tem `lemuroid_core_dolphin` para arm64-v8a, armeabi-v7a, x86 e x86_64. A pasta `Sys` vem do `DolphinAssetsManager`, que baixa o `dolphin.zip` do LemuroidCores.
- **BIOS:** o `BiosManager` importa a BIOS que a pessoa coloca na pasta de jogos. Ele reconhece o arquivo por CRC/MD5 e copia para a pasta de sistema. Hoje a lista cobre PS1, NDS, Lynx e outros. Para o Saturn, basta acrescentar os hashes. O app **nunca traz BIOS**.
- **Base de nomes e capas** (`libretro-db.sqlite`): não tem GameCube, Wii nem Saturn. Nesses consoles, os jogos aparecem pelo nome do arquivo e sem capa.

## Saturn: núcleos candidatos

| Núcleo | Licença | Android (buildbot) | BIOS | Desempenho e observações |
|---|---|---|---|---|
| **Beetle Saturn** (`mednafen_saturn`) | GPL-2.0-or-later | arm64 e x86_64 | **obrigatória** (`sega_101.bin` JP ou `mpr-17933.bin` US/EU) | o mais preciso; muito pesado (renderização por software); só aparelhos topo de linha |
| **YabaSanshiro** | GPL-2.0-or-later | arm64 e x86_64 | `saturn_bios.bin` (a ficha marca como obrigatória; a documentação diz que qualquer BIOS válida serve) | bem mais rápido, usa GPU (OpenGL ES 3.0), resolução interna maior; a documentação do libretro o chama de "desatualizado e sem manutenção" |
| **Yabause** | GPL-2.0-or-later | arm64 e x86_64 | **opcional** (emula a BIOS) | mais antigo e menos compatível; útil para testar sem BIOS |
| Kronos | GPL | **sem build Android** | obrigatória | descartado |

- **Licença:** GPL-2.0-*or-later* é compatível com o Cartridge (GPLv3).
- **Extensões:** `cue`, `chd`, `ccd`, `m3u` e também `iso`, `bin` e `mds`. `iso` e `bin` conflitam com outros consoles, então precisam de pasta com "saturn" no caminho, como já acontece com o GameCube.
- **Controle:** 8 direções; A, B, C, X, Y e Z; L e R; Start. Precisa de um layout de toque próprio, ou adaptar o de 6 botões do Mega Drive acrescentando L e R.
- **Dá para testar no emulador:** os três núcleos têm build x86_64. O Yabause roda sem BIOS. Há jogos *homebrew* livres de Saturn para teste.

## Wii: o mesmo Dolphin
- O núcleo libretro Dolphin cobre **GameCube e Wii**.
  - Extensões: `wbfs`, `rvz`, `iso`, `gcz`, `ciso`, `wia`, `dol`, `elf`, `wad`, `m3u`.
  - Licença GPL-2.0-or-later.
  - Exige OpenGL ES 3.0 ou Vulkan.
- **O Wii não precisa de BIOS.** O IPL do GameCube é opcional.
- **Controle é a parte difícil:** muitos jogos usam o ponteiro e o movimento do Wiimote.
  - O núcleo oferece perfis de controle: Wiimote, Wiimote + Nunchuk e Classic Controller, além de opções de IR (ponteiro).
  - Jogos que aceitam o Classic Controller, ou o Wiimote deitado, funcionam bem com controle ou toque.
  - Jogos que dependem de apontar ou balançar o Wiimote vão ficar ruins ou injogáveis no celular.
- **Detecção:** `wbfs` é exclusivo do Wii. `rvz` e `iso` são compartilhados com o GameCube e precisam da pasta "wii" no caminho. O nome do sistema "wii" não se confunde com "gcn".
- **Desempenho:** pesado. Na prática, só celular topo de linha recente roda bem.
- **Emulador:** o app restringe o Dolphin a arm64, apesar de existir build x86_64. Vale testar se o x86_64 ao menos abre um homebrew (`.dol`) no emulador; se não abrir, o Wii também fica para o teste no celular.

## Riscos
- **Fonte dos núcleos de Saturn:**
  - O LemuroidCores não tem nenhum deles.
  - A saída é compilar no nosso workflow (`nucleos.yml`), com commit e NDK fixos, e publicar numa Release `nucleos-*`, como fizemos com o TIC-80.
  - O buildbot "latest" muda sem aviso e quebraria o SHA-256 fixado.
  - Isso aumenta o APK (estimativa: alguns MB por núcleo e ABI).
- **Expectativa no celular:** Saturn e Wii são pesados. Sem testar no aparelho real não dá para prometer velocidade. O modelo do celular do João define o que esperar.
- **Sem capas** nos dois consoles, porque não estão na base de dados.

## Fontes
- Fichas oficiais dos núcleos (`libretro-core-info`): `mednafen_saturn_libretro.info`, `yabasanshiro_libretro.info`, `yabause_libretro.info`, `dolphin_libretro.info`. Lidas em 2026-12-27.
- Lista de núcleos Android do buildbot: `https://buildbot.libretro.com/nightly/android/latest/{arm64-v8a,x86_64}/`.
- https://docs.libretro.com/library/yabasanshiro/
- https://docs.libretro.com/library/dolphin/
- https://docs.libretro.com/library/bios/
- https://emulation.gametechwiki.com/index.php?title=Sega_Saturn_emulators
- https://kasoukuukan.com/en/2026/09/11/sega-saturn-emulator-android-2026-en/
