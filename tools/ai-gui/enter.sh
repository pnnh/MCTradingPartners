#!/bin/bash
# From the title screen, enter the first existing world.
# Usage: enter.sh [wait-seconds, default 40]
# First run with no worlds: use create-world.sh instead.
. "$(dirname "$0")/common.sh"
G="$AIGUI_DIR/gui.sh"
$G click 638 323 3 >/dev/null
$G click 600 255 1 >/dev/null
$G click 480 515 "${1:-40}"
echo "Entered world (or attempted)."
