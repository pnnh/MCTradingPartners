#!/bin/bash
# Pause → Open to LAN → Allow Commands ON → Start LAN World (needed for /gamemode).
# Coordinates assume 1280×720 Xvfb with ~854×480 game window at ~(213,120).
. "$(dirname "$0")/common.sh"
G="$AIGUI_DIR/gui.sh"
# Leave other screens; open pause
$G key Escape 0.5 >/dev/null
$G key Escape 0.5 >/dev/null
$G key Escape 1.5 >/dev/null
# Open to LAN (right of Options row)
$G click 760 405 2.5 >/dev/null
# Allow Commands (right of Game Mode)
$G click 760 320 1.5 >/dev/null
# Start LAN World
$G click 480 545 4 >/dev/null
$G key Escape 0.5 >/dev/null
echo "Enabled LAN cheats (or attempted). Check $AIGUI_SHOTS/last.png"
