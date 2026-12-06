#!/bin/bash
# Title → dismiss accessibility if present → Singleplayer → Create New World (default Survival).
# Usage: create-world.sh
. "$(dirname "$0")/common.sh"
G="$AIGUI_DIR/gui.sh"
# Fresh options.txt may show Accessibility Onboarding — Continue.
$G click 638 567 3 >/dev/null || true
$G click 638 323 3 >/dev/null
# Create New World on the world list / empty list path.
$G click 480 567 3 >/dev/null
# Confirm Create New World on the create screen.
$G click 480 567 45
echo "Created survival world (or attempted). Check $AIGUI_SHOTS/last.png"
