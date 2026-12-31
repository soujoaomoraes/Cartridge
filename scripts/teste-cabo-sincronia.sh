#!/usr/bin/env bash
# Cartridge (GPLv3): teste de sincronia do cabo link do GBA (spec 0016, passo 2).
# Dois aparelhos com a versão de desenvolvimento e o mesmo jogo de GBA, na mesma rede:
#   1. ./teste-cabo-sincronia.sh preparar <dono> <convidado> <ip-do-dono>
#      (liga os atalhos: dono = modo cabo 2 GBAs + cria a partida; convidado = mostra o GBA 2 + entra)
#   2. Abra o jogo no dono e, depois, no convidado.
#   3. ./teste-cabo-sincronia.sh rodar <dono> <convidado> <minutos> "<xA yA xB yB ...>" "<... do convidado>"
#      (toques aleatórios nos botões dos dois, enquanto vigia o log CartridgeNetplay)
#   4. ./teste-cabo-sincronia.sh limpar <dono> <convidado>
#   ./teste-cabo-sincronia.sh conferir <pasta-dos-logs> (refaz o veredito do "rodar"; precisa de dono.log e convidado.log)
# O veredito só aprova se o convidado entrou de fato, ninguém saiu ou parou e não houve dessincronia.
# Limite: a conferência do motor resume só a RAM do GBA 1 (ver spec 0016).
# <dono>/<convidado> = endereço do adb (ex.: 192.168.1.4:35327). Botões: pares "x y" da tela de cada aparelho.
set -euo pipefail
ADB="${ADB:-adb}"
export MSYS_NO_PATHCONV=1

uso() { echo "uso: $0 preparar <dono> <convidado> <ip-do-dono> | rodar <dono> <convidado> <minutos> \"<botões do dono>\" \"<botões do convidado>\" | limpar <dono> <convidado> | conferir <pasta>" >&2; exit 2; }

# Veredito a partir dos logs: 0 = sincronia ok, 1 = falha (motivo na tela).
conferir() {
    local pasta="$1"
    [ -f "$pasta/dono.log" ] && [ -f "$pasta/convidado.log" ] || { echo "RESULTADO: faltam os logs em $pasta"; return 1; }
    if ! grep -q "convidado: entrou" "$pasta/convidado.log"; then
        echo "RESULTADO: o convidado não entrou na partida (nada foi testado)"; return 1
    fi
    if grep -qh "DESSINCRONIZOU\|dessincronizou" "$pasta"/*.log; then
        echo "RESULTADO: DESSINCRONIA"; grep -h "DESSINCRONIZOU\|dessincronizou" "$pasta"/*.log; return 1
    fi
    if grep -qh "saiu no quadro\|parou de responder\|parou (erro\|recusou um convidado" "$pasta"/*.log; then
        echo "RESULTADO: a partida caiu no meio"; grep -h "saiu no quadro\|parou de responder\|parou (erro\|recusou" "$pasta"/*.log; return 1
    fi
    grep -h "estado:" "$pasta/dono.log" | tail -1 || true
    echo "RESULTADO: sem dessincronia (convidado entrou e ficou até o fim)"
}

acao="${1:-}"
[ "$acao" = conferir ] && { [ $# -eq 2 ] || uso; conferir "$2"; exit $?; }
[ $# -ge 3 ] || uso
dono="$2"; convidado="$3"

case "$acao" in
preparar)
    [ $# -eq 4 ] || uso
    ip="$4"
    "$ADB" -s "$dono" shell setprop debug.cartridge.cabo 2
    "$ADB" -s "$dono" shell setprop debug.cartridge.np host
    "$ADB" -s "$convidado" shell setprop debug.cartridge.cabo 2:2
    "$ADB" -s "$convidado" shell setprop debug.cartridge.np "guest:$ip"
    for d in "$dono" "$convidado"; do "$ADB" -s "$d" logcat -c; done
    echo "Atalhos ligados. Abra o jogo no dono e depois no convidado."
    ;;
rodar)
    [ $# -eq 6 ] || uso
    minutos="$4"; read -r -a botoesDono <<< "$5"; read -r -a botoesConvidado <<< "$6"
    for b in "${#botoesDono[@]}" "${#botoesConvidado[@]}"; do
        if [ "$b" -eq 0 ] || [ $((b % 2)) -ne 0 ]; then echo "botões: pares \"x y\" (veio $b números)" >&2; exit 2; fi
    done
    log="${TMPDIR:-/tmp}/cabo-sincronia"; mkdir -p "$log"
    # Sem -d: traz o que já está no log (a entrada do convidado) e segue acompanhando.
    "$ADB" -s "$dono" logcat -s CartridgeNetplay > "$log/dono.log" 2>&1 &
    p1=$!
    "$ADB" -s "$convidado" logcat -s CartridgeNetplay > "$log/convidado.log" 2>&1 &
    p2=$!
    trap 'kill "$p1" "$p2" 2>/dev/null || true' EXIT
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
    sleep 6 # deixa passar mais uma linha de estado
    kill "$p1" "$p2" 2>/dev/null || true
    wait "$p1" "$p2" 2>/dev/null || true
    trap - EXIT
    echo "Toques: $toques em $minutos minutos. Logs em $log"
    grep -h "entrou\|margem\|ida e volta" "$log"/*.log || true
    conferir "$log"
    ;;
limpar)
    for d in "$dono" "$convidado"; do
        "$ADB" -s "$d" shell setprop debug.cartridge.cabo '""'
        "$ADB" -s "$d" shell setprop debug.cartridge.np '""'
    done
    echo "Atalhos desligados."
    ;;
*)
    uso
    ;;
esac
