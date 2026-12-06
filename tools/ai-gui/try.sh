#!/bin/bash
# launch + enter + open chat screenshot + dump [CHAT] lines.
# Usage: try.sh <tag> [Gradle args…]
. "$(dirname "$0")/common.sh"
TAG=$1
if [ -z "${TAG:-}" ]; then
  echo "Usage: try.sh <tag> [gradle args…]"; exit 1
fi
"$AIGUI_DIR/launch.sh" "$@" >/dev/null
"$AIGUI_DIR/enter.sh" 38 >/dev/null
"$AIGUI_DIR/gui.sh" key t 1.5 >/dev/null
cp "$AIGUI_SHOTS/last.png" "$AIGUI_SHOTS/$TAG-chat.png"
"$AIGUI_DIR/gui.sh" key Escape 1 >/dev/null
echo "== $TAG"
docker exec "$AIGUI_CONTAINER" sh -c \
  'grep -a "\[CHAT\]\|mctradingpartners\|MCTP" /work/run/logs/latest.log 2>/dev/null | cut -c1-420' || true
echo "-- (chat / mctp lines)"
