#!/usr/bin/env bash
# Cartridge (GPLv3): teste de sincronia do cabo link do GBA (spec 0016, passo 2).
# Dois aparelhos com a versão de desenvolvimento e o mesmo jogo de GBA, na mesma rede:
#   1. ./teste-cabo-sincronia.sh preparar <dono> <convidado> <ip-do-dono>
#      (liga os atalhos: dono = modo cabo 2 GBAs + cria a partida; convidado = mostra o GBA 2 + entra)
#   2. Abra o jogo no dono e, depois, no convidado.
#   3. ./teste-cabo-sincronia.sh rodar <dono> <convidado> <minutos> "<xA yA xB yB ...>" "<... do convidado>"
#      (toques aleatórios nos botões dos dois, enquanto vigia o log CartridgeNetplay)
#   4. ./teste-cabo-sincronia.sh limpar <dono> <convidado>
# <dono>/<convidado> = endereço do adb (ex.: 192.168.1.4:35327). Botões: pares "x y" da tela de cada aparelho.
set -euo pipefail
ADB="${ADB:-adb}"
export MSYS_NO_PATHCONV=1

acao="$1"; dono="$2"; convidado="$3"

case "$acao" in
preparar)
    ip="$4"
    "$ADB" -s "$dono" shell setprop debug.cartridge.cabo 2
    "$ADB" -s "$dono" shell setprop debug.cartridge.np host
    "$ADB" -s "$convidado" shell setprop debug.cartridge.cabo 2:2
    "$ADB" -s "$convidado" shell setprop debug.cartridge.np "guest:$ip"
    for d in "$dono" "$convidado"; do "$ADB" -s "$d" logcat -c; done
    echo "Atalhos ligados. Abra o jogo no dono e depois no convidado."
    ;;
rodar)
    minutos="$4"; read -r -a botoesDono <<< "$5"; read -r -a botoesConvidado <<< "$6"
    log="${TMPDIR:-/tmp}/cabo-sincronia"; mkdir -p "$log"
    "$ADB" -s "$dono" logcat -s CartridgeNetplay > "$log/dono.log" 2>&1 &
    p1=$!
    "$ADB" -s "$convidado" logcat -s CartridgeNetplay > "$log/convidado.log" 2>&1 &
    p2=$!
    fim=$(( $(date +%s) + minutos * 60 ))
    toques=0
    while [ "$(date +%s)" -lt "$fim" ]; do
        pids=()
        for lado in dono convidado; do
            if [ "$lado" = dono ]; then d="$dono"; b=("${botoesDono[@]}"); else d="$convidado"; b=("${botoesConvidado[@]}"); fi
            i=$(( (RANDOM % (${#b[@]} / 2)) * 2 ))
            "$ADB" -s "$d" shell input swipe "${b[$i]}" "${b[$((i + 1))]}" "${b[$i]}" "${b[$((i + 1))]}" $(( 80 + RANDOM % 400 )) &
            pids+=($!)
        done
        wait "${pids[@]}" 2>/dev/null || true
        toques=$((toques + 2))
    done
    kill "$p1" "$p2" 2>/dev/null || true
    echo "Toques: $toques. Logs em $log"
    grep -h "entrou\|margem\|ida e volta" "$log"/*.log || true
    if grep -qh "DESSINCRONIZOU\|dessincronizou" "$log"/*.log; then
        echo "RESULTADO: DESSINCRONIA"; grep -h "DESSINCRONIZOU\|dessincronizou" "$log"/*.log; exit 1
    fi
    echo "RESULTADO: sem dessincronia em $minutos minutos"
    ;;
limpar)
    for d in "$dono" "$convidado"; do
        "$ADB" -s "$d" shell setprop debug.cartridge.cabo '""'
        "$ADB" -s "$d" shell setprop debug.cartridge.np '""'
    done
    echo "Atalhos desligados."
    ;;
*)
    echo "uso: $0 preparar|rodar|limpar ..." >&2; exit 2
    ;;
esac
