#!/usr/bin/env bash
# Cartridge (GPLv3): baixa o LibretroDroid (motor dos jogos, de Swordfish90, GPLv3) no commit fixo,
# põe as mudanças do Cartridge (src/ e patches/), compila e publica no Maven local (~/.m2), na
# versão que buildSrc/src/main/java/deps.kt pede. Roda no GitHub Actions (precisa do NDK e do CMake
# do SDK do Android). Uso: compilar.sh [pasta de trabalho]
set -euo pipefail

AQUI="$(cd "$(dirname "$0")" && pwd)"
RAIZ="$(dirname "$AQUI")"
COMMIT=ff29deb257cf835d20a44676f1c84c374778e855
VERSAO="$(sed -n 's/^ *const val libretrodroid *= *"com.swordfish:libretrodroid:\([^"]*\)".*/\1/p' "$RAIZ/buildSrc/src/main/java/deps.kt")"
LD="${1:-${RUNNER_TEMP:-/tmp}/libretrodroid}"

echo "LibretroDroid $COMMIT + Cartridge, versão $VERSAO, em $LD"
rm -rf "$LD"
git clone -q https://github.com/Swordfish90/LibretroDroid.git "$LD"
git -C "$LD" checkout -q "$COMMIT"
git -C "$LD" submodule update -q --init --recursive
cp "$AQUI"/src/* "$LD/libretrodroid/src/main/cpp/"
for patch in "$AQUI"/patches/*.patch; do
    git -C "$LD" apply --whitespace=nowarn "$patch"
done

{ yes || true; } | "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" "cmake;3.22.1" > /dev/null
cd "$LD"
chmod +x gradlew
./gradlew --no-daemon -q :libretrodroid:publishReleasePublicationToMavenLocal -Pversion="$VERSAO"
ls ~/.m2/repository/com/swordfish/libretrodroid/"$VERSAO"
