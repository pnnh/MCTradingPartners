#!/bin/bash
# Mark quickstart items that smoke.sh verified (PASS lines in results/latest.txt).
# Usage: tools/ai-gui/apply-smoke-checkboxes.sh
set -euo pipefail
. "$(dirname "$0")/common.sh"
LATEST="$AIGUI_DIR/results/latest.txt"
if [ ! -f "$LATEST" ]; then
  echo "No $LATEST — run smoke.sh first"; exit 1
fi

check_line() {
  local file=$1
  local needle=$2
  [ -f "$file" ] || return 0
  python3 - "$file" "$needle" <<'PY'
import sys
path, needle = sys.argv[1], sys.argv[2]
lines = open(path, encoding="utf-8").read().splitlines(True)
changed = False
out = []
for line in lines:
    if "[ ]" in line and needle in line and not changed:
        line = line.replace("[ ]", "[x]", 1)
        changed = True
        print(f"checked: {line.strip()}")
    out.append(line)
if changed:
    open(path, "w", encoding="utf-8", newline="\n").writelines(out)
else:
    print(f"no unchecked match for {needle!r} in {path}")
PY
}

REPO="$AIGUI_REPO"
if grep -q "PASS  008.2" "$LATEST"; then
  check_line "$REPO/specs/008-currency-exchange/quickstart.md" "创造/冒险/旁观"
fi
if grep -q "PASS  006.1" "$LATEST"; then
  check_line "$REPO/specs/006-personal-shop-trade/quickstart.md" "创造模式执行"
fi
if grep -q "PASS  008.1" "$LATEST"; then
  check_line "$REPO/specs/008-currency-exchange/quickstart.md" "/mctp exchange"
fi
if grep -q "PASS  007.1" "$LATEST"; then
  check_line "$REPO/specs/007-system-shop-trade/quickstart.md" "/mctp open system"
fi

echo "Done. Review git diff for checkbox updates."
