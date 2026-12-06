#!/bin/bash
# Mark quickstart items that smoke.sh / smoke-extended.sh verified (PASS lines in results/latest.txt).
# Usage: tools/ai-gui/apply-smoke-checkboxes.sh
set -euo pipefail
. "$(dirname "$0")/common.sh"
LATEST="$AIGUI_DIR/results/latest.txt"
if [ ! -f "$LATEST" ]; then
  echo "No $LATEST — run smoke.sh / smoke-extended.sh first"; exit 1
fi

PY() {
  # Prefer real python over WindowsApps python3 stub (exit 49).
  if command -v py >/dev/null 2>&1 && py -3 -c "pass" >/dev/null 2>&1; then py -3 "$@"
  elif command -v python >/dev/null 2>&1 && python -c "pass" >/dev/null 2>&1; then python "$@"
  elif command -v python3 >/dev/null 2>&1 && python3 -c "pass" >/dev/null 2>&1; then python3 "$@"
  else echo "Need working python3/python/py"; return 127; fi
}

check_line() {
  local file=$1
  local needle=$2
  [ -f "$file" ] || return 0
  PY - "$file" "$needle" <<'PY'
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

# mark_done=1 also flips [ ]→[x]; mark_done=0 only appends the note.
annotate_line() {
  local file=$1
  local needle=$2
  local note=$3
  local mark_done=${4:-0}
  [ -f "$file" ] || return 0
  PY - "$file" "$needle" "$note" "$mark_done" <<'PY'
import sys
path, needle, note, mark_done = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4]
lines = open(path, encoding="utf-8").read().splitlines(True)
changed = False
out = []
for line in lines:
    if needle in line and note not in line and not changed:
        line = line.rstrip("\n") + " " + note + "\n"
        if mark_done == "1" and "[ ]" in line:
            line = line.replace("[ ]", "[x]", 1)
        changed = True
        print(f"annotated: {line.strip()}")
    out.append(line)
if changed:
    open(path, "w", encoding="utf-8", newline="\n").writelines(out)
else:
    print(f"no annotate match for {needle!r} in {path}")
PY
}

REPO="$AIGUI_REPO"
Q008="$REPO/specs/008-currency-exchange/quickstart.md"
Q007="$REPO/specs/007-system-shop-trade/quickstart.md"
Q006="$REPO/specs/006-personal-shop-trade/quickstart.md"

if grep -q "PASS  008.2" "$LATEST"; then
  check_line "$Q008" "创造/冒险/旁观"
fi
if grep -q "PASS  006.1" "$LATEST"; then
  check_line "$Q006" "创造模式执行"
fi
if grep -q "PASS  008.1" "$LATEST"; then
  check_line "$Q008" "/mctp exchange"
fi
if grep -q "PASS  007.1" "$LATEST"; then
  check_line "$Q007" "/mctp open system"
fi
if grep -q "PASS  006.2" "$LATEST"; then
  check_line "$Q006" "生存玩家 \`/mctp open\`"
fi
if grep -q "PASS  008.3" "$LATEST"; then
  check_line "$Q008" "点「兑换」"
fi
if grep -q "PASS  008.4" "$LATEST"; then
  check_line "$Q008" "152 铜价值"
fi
if grep -q "PASS  008.6" "$LATEST"; then
  check_line "$Q008" "商店文件内容与银行余额均未变"
fi
if grep -q "PASS  007.3" "$LATEST"; then
  check_line "$Q007" "购买无限货成功"
fi

# 008.5: unit-only (no custom-target UI); mark when SKIP notes unit or PASS unit run
if grep -qE "SKIP  008.5|PASS  008.5" "$LATEST"; then
  annotate_line "$Q008" "目标总价值大于可用" "（单元测试 CurrencyExchangeRulesTest.explicitMismatchRejected；无自定义目标 GUI）" 1
fi

# Stale / superseded notes
annotate_line "$Q006" "/mctp open system\` 被拒绝" "（007 已废止；以 007 quickstart §1 为准）" 1
annotate_line "$REPO/specs/003-remove-viscriptshop/quickstart.md" "config/mctradingpartners/shops" "（路径已迁至 mcstorage/mctradingpartners；本步过时，见 004+）" 1
annotate_line "$REPO/specs/004-server-editor-authority/quickstart.md" "普通玩家（无作弊）" "（仍需手工 runClient；AI-GUI 未覆盖编辑器保存）" 0
annotate_line "$REPO/specs/005-shop-list-crud/quickstart.md" "\`/mctp editor\` → 个人列表" "（仍需手工；列表交易侧见 006/007 冒烟）" 0

echo "Done. Review git diff for checkbox updates."
