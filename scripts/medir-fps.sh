#!/usr/bin/env bash
# Mede os quadros por segundo que um app mostra na tela (spec 0020, passo 0).
# Lê do SurfaceFlinger o horário de cada quadro da SurfaceView do app (não precisa de root).
#
# Uso: scripts/medir-fps.sh <aparelho-adb> <trecho-do-pacote> [segundos]
#   ex.: scripts/medir-fps.sh adb-ZF525BX3LS-qGirZE._adb-tls-connect._tcp com.armsx2 60
# Rode com o jogo já em andamento (o menu do app não conta quadros).
set -euo pipefail
export MSYS_NO_PATHCONV=1
ADB="${ADB:-/c/Users/User/AppData/Local/Android/Sdk/platform-tools/adb.exe}"
DEV="${1:?aparelho}"; PKG="${2:?pacote}"; SEG="${3:-60}"

# Um app pode ter mais de uma SurfaceView (o Dolphin tem duas): fica a que tem quadros.
LAYER=""; MAIS=0
for L in $("$ADB" -s "$DEV" shell dumpsys SurfaceFlinger --list | tr -d '\r' \
    | grep -oE "SurfaceView\[${PKG}[^]]*\]\(BLAST\)#[0-9]+" || true); do
  N=$("$ADB" -s "$DEV" shell "dumpsys SurfaceFlinger --latency '$L'" | tr -d '\r' | awk 'NF==3 && $2>0 && $2<9e18' | wc -l)
  if [ "$N" -gt "$MAIS" ]; then MAIS=$N; LAYER=$L; fi
done
[ -n "$LAYER" ] || { echo "Nenhuma SurfaceView de $PKG. App na frente:" >&2; "$ADB" -s "$DEV" shell dumpsys window | grep mCurrentFocus >&2; exit 1; }
echo "Camada: $LAYER" >&2

TMP=$(mktemp)
# relógio do aparelho (mesma base dos horários do SurfaceFlinger)
INICIO=$("$ADB" -s "$DEV" shell cat /proc/uptime | cut -d. -f1)
FIM=$(( $(date +%s) + SEG + 1 ))
while [ "$(date +%s)" -lt "$FIM" ]; do
  # Cada chamada devolve os últimos 128 quadros: a cada 1 s nada se perde até 128 quadros/s.
  "$ADB" -s "$DEV" shell "dumpsys SurfaceFlinger --latency '$LAYER'" | tr -d '\r' \
    | awk 'NF==3 && $2>0 && $2<9e18 {print $2}' >> "$TMP"
  sleep 1
done

INICIO_NS=$(( INICIO * 1000000000 ))
# Quadros por segundo do relógio, só dentro da medição; resumo por mediana (pausas e cargas não puxam a conta).
sort -un "$TMP" | awk -v ini="$INICIO_NS" -v seg="$SEG" '
  { if ($1 >= ini) { s=int(($1-ini)/1e9); if (s>=1 && s<seg) n[s]++ } }
  END {
    k=0; for (s=1;s<seg;s++) { v[++k]=n[s]+0; linha=linha v[k] " " }
    asort(v); med=v[int((k+1)/2)]; p10=v[int(k*0.1)+1]; p90=v[int(k*0.9)]
    printf "por segundo: %s\n", linha
    printf "mediana=%d fps  10%%_piores=%d fps  90%%=%d fps\n", med, p10, p90
  }'
rm -f "$TMP"
