#!/bin/bash
# Open chat with the slash hotkey (pre-fills /), type the command body, Enter.
# Do not press Escape here — in-world Escape opens the pause menu and blocks chat.
# Callers should Escape once when closing a known GUI first.
# Usage: chat.sh "mctp exchange"
. "$(dirname "$0")/common.sh"
CMD=${1:-}
if [ -z "$CMD" ]; then
  echo "Usage: chat.sh \"command without leading slash\""; exit 1
fi
G="$AIGUI_DIR/gui.sh"
$G key slash 1 >/dev/null
$G type "$CMD" >/dev/null
$G key Return 2 >/dev/null
