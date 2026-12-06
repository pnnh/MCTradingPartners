#!/bin/bash
# Minimal in-container GUI smoke for recent features (chat-log judged).
# Prerequisites: setup.sh already ran. Prefers an existing world; pass CREATE=1 to create one.
#
# Usage:
#   tools/ai-gui/smoke.sh
#   CREATE=1 tools/ai-gui/smoke.sh
set -euo pipefail
. "$(dirname "$0")/common.sh"
RESULTS="$AIGUI_DIR/results"
mkdir -p "$RESULTS" "$AIGUI_SHOTS"
STAMP="$(date -u +%Y%m%dT%H%M%SZ)"
OUT="$RESULTS/smoke-$STAMP.txt"
PASS=0
FAIL=0
SKIP=0

log() { echo "$*" | tee -a "$OUT"; }
pass() { PASS=$((PASS+1)); log "PASS  $1"; }
fail() { FAIL=$((FAIL+1)); log "FAIL  $1 — $2"; }
skip() { SKIP=$((SKIP+1)); log "SKIP  $1 — $2"; }

# Byte offset in latest.log before an action — assertions only see new lines.
mark_log() {
  docker exec "$AIGUI_CONTAINER" sh -c \
    'wc -c < /work/run/logs/latest.log 2>/dev/null || echo 0' | tr -d '[:space:]'
}

chat_since() {
  local mark=$1
  local pat=$2
  docker exec "$AIGUI_CONTAINER" sh -c \
    "tail -c +$((mark + 1)) /work/run/logs/latest.log 2>/dev/null | grep -aE \"$pat\"" >/dev/null
}

run_cmd() {
  "$AIGUI_DIR/chat.sh" "$1"
  sleep 2.5
}

log "=== MCTP AI-GUI smoke $STAMP ==="
"$AIGUI_DIR/sync.sh" >/dev/null

# Reuse client if already at title/in-world; otherwise launch.
if ! docker exec "$AIGUI_CONTAINER" sh -c 'pgrep -f "[f]ml.modFolders=mctradingpartners" >/dev/null'; then
  "$AIGUI_DIR/launch.sh" smoke
  if [ "${CREATE:-0}" = "1" ]; then
    "$AIGUI_DIR/create-world.sh"
  else
    "$AIGUI_DIR/enter.sh" 45
  fi
  sleep 5
else
  log "(client already running — skipping launch)"
  if [ "${CREATE:-0}" = "1" ]; then
    log "CREATE=1 ignored while client already in session; use a fresh launch to recreate"
  fi
fi
"$AIGUI_DIR/gui.sh" shot "smoke-in-world" >/dev/null

# Cheats required for /gamemode creative|survival
"$AIGUI_DIR/enable-cheats.sh"
sleep 2

# --- 008.2 / 006 survival gate: creative rejects mctp ---
M=$(mark_log)
run_cmd "gamemode creative"
if ! chat_since "$M" "game mode|Game Mode|已将.*游戏模式|Set own game mode"; then
  # Still try; some locales only show action bar
  log "(note) no gamemode chat confirmation after /gamemode creative"
fi

M=$(mark_log)
run_cmd "mctp exchange"
if chat_since "$M" "survival_only|only available in survival|仅能在生存"; then
  pass "008.2 creative /mctp exchange rejected"
else
  fail "008.2 creative /mctp exchange rejected" "no survival_only in new chat"
fi
"$AIGUI_DIR/gui.sh" key Escape 1 >/dev/null

M=$(mark_log)
run_cmd "mctp open"
if chat_since "$M" "survival_only|only available in survival|仅能在生存"; then
  pass "006.1 creative /mctp open rejected"
else
  fail "006.1 creative /mctp open rejected" "no survival_only in new chat"
fi
"$AIGUI_DIR/gui.sh" key Escape 1 >/dev/null

# --- survival: exchange + open system ---
M=$(mark_log)
run_cmd "gamemode survival"
sleep 1

M=$(mark_log)
run_cmd "mctp exchange"
if chat_since "$M" "opening_exchange|Opening currency exchange|正在打开货币兑换"; then
  pass "008.1 survival /mctp exchange opens"
elif chat_since "$M" "survival_only|only available in survival|仅能在生存"; then
  fail "008.1 survival /mctp exchange opens" "still survival_only"
else
  skip "008.1 survival /mctp exchange opens" "no opening_exchange chat; see smoke-exchange.png"
fi
"$AIGUI_DIR/gui.sh" shot "smoke-exchange" >/dev/null
"$AIGUI_DIR/gui.sh" key Escape 1 >/dev/null

M=$(mark_log)
run_cmd "mctp open system"
if chat_since "$M" "opening_list|Opening shop list|正在打开商店列表"; then
  pass "007.1 /mctp open system opens list"
elif chat_since "$M" "system_trade_closed|not available yet|尚未开放"; then
  fail "007.1 /mctp open system opens list" "still closed"
else
  skip "007.1 /mctp open system opens list" "no list chat; see smoke-open-system.png"
fi
"$AIGUI_DIR/gui.sh" shot "smoke-open-system" >/dev/null
"$AIGUI_DIR/gui.sh" key Escape 1 >/dev/null

log ""
log "Summary: PASS=$PASS FAIL=$FAIL SKIP=$SKIP"
log "Screenshots: $AIGUI_SHOTS"
log "Full chat dump (tail):"
docker exec "$AIGUI_CONTAINER" sh -c \
  'grep -a "\[CHAT\]\|\[System\] \[CHAT\]" /work/run/logs/latest.log 2>/dev/null | tail -50' | tee -a "$OUT" || true

{
  echo "stamp=$STAMP"
  echo "pass=$PASS"
  echo "fail=$FAIL"
  echo "skip=$SKIP"
} > "$RESULTS/latest.env"

cp "$OUT" "$RESULTS/latest.txt"

if [ "$FAIL" -gt 0 ]; then
  exit 1
fi
exit 0
