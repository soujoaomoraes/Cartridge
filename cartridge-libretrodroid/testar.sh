#!/usr/bin/env bash
# Cartridge (GPLv3): teste do jogo com amigos (netplay.cpp) no Linux, sem emulador. Roda duas vezes:
# com os detectores de erro de memória e com o de corrida entre linhas.
set -euo pipefail
AQUI="$(cd "$(dirname "$0")" && pwd)"
SAIDA="${RUNNER_TEMP:-/tmp}"
for modo in address,undefined thread; do
    echo "== teste com -fsanitize=$modo"
    g++ -std=c++17 -g -O1 -Wall -Wextra -fsanitize="$modo" -pthread -I "$AQUI/src" \
        "$AQUI/src/netplay.cpp" "$AQUI/test/netplay_test.cpp" -o "$SAIDA/netplay_test"
    "$SAIDA/netplay_test"
done
