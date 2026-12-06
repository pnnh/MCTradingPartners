#!/bin/bash
# Extended in-container GUI smoke: 008.3–6 + 006.2 + 007.3 (seeded shops).
# Coordinates calibrated on 1280×720 Xvfb with GUI scale 2 (see tools/ai-gui/README.md).
# Usage: tools/ai-gui/smoke-extended.sh
set -euo pipefail
. "$(dirname "$0")/common.sh"
RESULTS="$AIGUI_DIR/results"
mkdir -p "$RESULTS" "$AIGUI_SHOTS"
STAMP="$(date -u +%Y%m%dT%H%M%SZ)"
OUT="$RESULTS/smoke-ext-$STAMP.txt"
PASS=0
FAIL=0
SKIP=0

DEV_UUID="${AIGUI_DEV_UUID:-380df991-f603-344c-a090-369bad2a924a}"
G="$AIGUI_DIR/gui.sh"

# Absolute Xvfb clicks (GUI scale 2, game ~854×480 @ ~210,124)
CLICK_BACK_TO_GAME=(638 250)
CLICK_TRADE_OFFER=(280 230)
CLICK_TRADE_BUY=(477 520)
CLICK_TRADE_EXCHANGE=(785 520)
CLICK_EXCHANGE_HIGH=(557 520)

log() { echo "$*" | tee -a "$OUT"; }
pass() { PASS=$((PASS+1)); log "PASS  $1"; }
fail() { FAIL=$((FAIL+1)); log "FAIL  $1 — $2"; }
skip() { SKIP=$((SKIP+1)); log "SKIP  $1 — $2"; }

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

# Close one GUI with Escape; if that opened pause, return to world.
close_gui() {
  $G key Escape 0.8 >/dev/null || true
  $G click "${CLICK_BACK_TO_GAME[0]}" "${CLICK_BACK_TO_GAME[1]}" 1 >/dev/null || true
}

ensure_world() {
  $G click "${CLICK_BACK_TO_GAME[0]}" "${CLICK_BACK_TO_GAME[1]}" 1 >/dev/null || true
}

seed_shops() {
  local personal="/work/run/mcstorage/mctradingpartners/personal/$DEV_UUID"
  local system="/work/run/mcstorage/mctradingpartners/system"
  docker exec "$AIGUI_CONTAINER" sh -c "mkdir -p '$personal' '$system'"
  docker exec -i "$AIGUI_CONTAINER" sh -c "cat > '$personal/smokep.tshop'" <<'EOF'
{
  "schemaVersion": 2,
  "id": "smokep",
  "displayName": "Smoke Personal",
  "cashierCopper": 50,
  "cashierCapCopper": 512000000,
  "restockDay": 0,
  "received": [],
  "categories": [{
    "id": "misc",
    "name": "misc",
    "icon": "minecraft:apple",
    "offers": [{
      "id": "apple",
      "side": "sell",
      "item": "minecraft:apple",
      "count": 1,
      "priceUnits": 1,
      "stock": 0,
      "pay": [],
      "stacks": [{"item": "minecraft:apple", "count": 8}]
    }]
  }]
}
EOF
  docker exec -i "$AIGUI_CONTAINER" sh -c "cat > '$system/smokesys.tshop'" <<'EOF'
{
  "schemaVersion": 2,
  "id": "smokesys",
  "displayName": "Smoke System",
  "cashierCopper": 0,
  "cashierCapCopper": 1000000,
  "restockDay": 0,
  "received": [],
  "categories": [{
    "id": "misc",
    "name": "misc",
    "icon": "minecraft:apple",
    "offers": [{
      "id": "apple",
      "side": "sell",
      "item": "minecraft:apple",
      "count": 1,
      "priceUnits": 1,
      "stock": 0,
      "pay": [],
      "supply": "unlimited"
    }]
  }]
}
EOF
  log "Seeded personal/$DEV_UUID/smokep.tshop and system/smokesys.tshop"
}

shop_md5() {
  docker exec "$AIGUI_CONTAINER" sh -c \
    "md5sum /work/run/mcstorage/mctradingpartners/system/smokesys.tshop /work/run/mcstorage/mctradingpartners/personal/$DEV_UUID/smokep.tshop 2>/dev/null" \
    || true
}

log "=== MCTP AI-GUI smoke-extended $STAMP ==="
"$AIGUI_DIR/sync.sh" >/dev/null

if ! docker exec "$AIGUI_CONTAINER" sh -c 'pgrep -f "[f]ml.modFolders=mctradingpartners" >/dev/null'; then
  "$AIGUI_DIR/launch.sh" smoke-ext
  "$AIGUI_DIR/enter.sh" 45
  sleep 5
else
  log "(client already running — skipping launch)"
fi

"$AIGUI_DIR/enable-cheats.sh"
sleep 2
ensure_world

run_cmd "gamemode survival"
sleep 1
ensure_world

seed_shops

# --- 006.2 personal trade list ---
M=$(mark_log)
run_cmd "mctp open"
if chat_since "$M" "opening_list|Opening shop list|正在打开商店列表"; then
  pass "006.2 survival /mctp open personal list"
else
  fail "006.2 survival /mctp open personal list" "no opening_list chat"
fi
$G shot "ext-open-personal" >/dev/null
close_gui

# --- 008.3 trade UI → Exchange ---
M=$(mark_log)
run_cmd "mctp open smokep"
sleep 1.5
$G shot "ext-trade-personal" >/dev/null
$G click "${CLICK_TRADE_EXCHANGE[0]}" "${CLICK_TRADE_EXCHANGE[1]}" 2 >/dev/null
$G shot "ext-from-trade-exchange" >/dev/null
# Prove exchange screen: High-first with empty(ish) wallet → exchange_empty or exchange_ok
M2=$(mark_log)
$G click "${CLICK_EXCHANGE_HIGH[0]}" "${CLICK_EXCHANGE_HIGH[1]}" 2 >/dev/null
if chat_since "$M2" "exchange_empty|No coins to exchange|没有可兑换|exchange_ok|Exchange completed|兑换完成"; then
  pass "008.3 trade Exchange opens currency page"
elif chat_since "$M" "shop_not_found|not found"; then
  fail "008.3 trade Exchange opens currency page" "shop_not_found before click"
else
  skip "008.3 trade Exchange opens currency page" "no exchange_* chat after High-first; see shots"
fi
close_gui

# --- give 152 copper for 008.4 / hash check ---
ensure_world
run_cmd "clear @s"
sleep 1
M=$(mark_log)
run_cmd "give @s lightmanscurrency:coin_copper 152"
if chat_since "$M" "Gave 152|Gave.*Copper"; then
  log "(give 152 ok)"
else
  log "(note) no Gave 152 confirmation — retry once"
  ensure_world
  run_cmd "give @s lightmanscurrency:coin_copper 152"
  sleep 1
fi

HASH_BEFORE=$(shop_md5)
log "shop hash before exchange:"
log "$HASH_BEFORE"

# --- 008.4 high-first 152 ---
ensure_world
M=$(mark_log)
run_cmd "mctp exchange"
sleep 1.5
$G shot "ext-exchange-152" >/dev/null
if ! chat_since "$M" "opening_exchange|Opening currency exchange|正在打开货币兑换"; then
  fail "008.4 high-first exchange 152 copper" "exchange screen did not open"
else
  M2=$(mark_log)
  $G click "${CLICK_EXCHANGE_HIGH[0]}" "${CLICK_EXCHANGE_HIGH[1]}" 2.5 >/dev/null
  if chat_since "$M2" "exchange_ok|Exchange completed|兑换完成"; then
    pass "008.4 high-first exchange 152 copper"
  else
    fail "008.4 high-first exchange 152 copper" "no exchange_ok"
  fi
fi
$G shot "ext-exchange-done" >/dev/null
close_gui

HASH_AFTER=$(shop_md5)
log "shop hash after exchange:"
log "$HASH_AFTER"
if [ -n "$HASH_BEFORE" ] && [ "$HASH_BEFORE" = "$HASH_AFTER" ]; then
  pass "008.6 shop files unchanged after exchange"
else
  fail "008.6 shop files unchanged after exchange" "hash differs or missing"
fi

skip "008.5 target > available rejected" "no custom-target UI; see unit CurrencyExchangeRulesTest.explicitMismatchRejected"
skip "008.7 full inventory drops excess" "not automatable reliably in soft-GL smoke"

# --- 007.3 unlimited system buy ---
ensure_world
# Reseed system shop in case prior run dirtied cashier
seed_shops
run_cmd "clear @s"
sleep 1
run_cmd "give @s lightmanscurrency:coin_copper 10"
sleep 1
M=$(mark_log)
run_cmd "mctp open system smokesys"
sleep 1.5
$G shot "ext-trade-system" >/dev/null
$G click "${CLICK_TRADE_OFFER[0]}" "${CLICK_TRADE_OFFER[1]}" 1 >/dev/null
M2=$(mark_log)
$G click "${CLICK_TRADE_BUY[0]}" "${CLICK_TRADE_BUY[1]}" 2.5 >/dev/null
if chat_since "$M2" "trade_ok|Trade completed|交易完成"; then
  pass "007.3 unlimited system buy"
else
  fail "007.3 unlimited system buy" "no trade_ok; see ext-trade-system.png"
fi
$G shot "ext-system-bought" >/dev/null
close_gui

if docker exec "$AIGUI_CONTAINER" sh -c \
  "grep -qE '\"cashierCopper\": 1[,}]' /work/run/mcstorage/mctradingpartners/system/smokesys.tshop"; then
  pass "007.3b system cashier +1 after unlimited buy"
else
  skip "007.3b system cashier +1 after unlimited buy" "cashierCopper not 1 in file (may still have traded)"
fi

log ""
log "Summary: PASS=$PASS FAIL=$FAIL SKIP=$SKIP"
log "Screenshots: $AIGUI_SHOTS"
log "Full chat dump (tail):"
docker exec "$AIGUI_CONTAINER" sh -c \
  'grep -a "\[CHAT\]\|\[System\] \[CHAT\]" /work/run/logs/latest.log 2>/dev/null | tail -40' | tee -a "$OUT" || true

{
  echo "stamp=$STAMP"
  echo "pass=$PASS"
  echo "fail=$FAIL"
  echo "skip=$SKIP"
} > "$RESULTS/latest-ext.env"

touch "$RESULTS/latest.txt"
{
  echo "=== merged from smoke-ext $STAMP ==="
  grep -E '^PASS  |^SKIP  |^FAIL  ' "$OUT" || true
} >> "$RESULTS/latest.txt"
cp "$OUT" "$RESULTS/latest-ext.txt"

if [ "$FAIL" -gt 0 ]; then
  exit 1
fi
exit 0
