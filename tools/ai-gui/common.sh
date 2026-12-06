# Shared vars for tools/ai-gui/*.sh — override with env if needed.
AIGUI_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
if git -C "$AIGUI_DIR/../.." rev-parse --show-toplevel >/dev/null 2>&1; then
  AIGUI_REPO="$(git -C "$AIGUI_DIR/../.." rev-parse --show-toplevel)"
else
  AIGUI_REPO="$(cd "$AIGUI_DIR/../.." && pwd)"
fi
if command -v cygpath >/dev/null 2>&1; then
  AIGUI_REPO_DOCKER="$(cygpath -m "$AIGUI_REPO")"
else
  AIGUI_REPO_DOCKER="$AIGUI_REPO"
fi
AIGUI_CONTAINER="${AIGUI_CONTAINER:-mctp-gui}"
AIGUI_IMAGE="${AIGUI_IMAGE:-mctp-gui-test}"
# Repo-local shots dir avoids Git Bash rewriting /tmp → E:\tmp for docker cp.
AIGUI_SHOTS="${AIGUI_SHOTS:-$AIGUI_REPO/tools/ai-gui/results/shots}"
AIGUI_CACHE="${AIGUI_CACHE:-${XDG_CACHE_HOME:-$HOME/.cache}/mctp-ai-gui}"
AIGUI_GRADLE_VOL="${AIGUI_GRADLE_VOL:-mctp-gradle}"
AIGUI_RUN_VOL="${AIGUI_RUN_VOL:-mctp-run}"
AIGUI_FML_MARK="${AIGUI_FML_MARK:-mctradingpartners}"
export MSYS_NO_PATHCONV=1
export MSYS2_ARG_CONV_EXCL='*'
mkdir -p "$AIGUI_SHOTS"
aigui_x() { docker exec -e DISPLAY=:99 "$AIGUI_CONTAINER" "$@"; }
aigui_sh() { docker exec "$AIGUI_CONTAINER" sh -c "$1"; }
