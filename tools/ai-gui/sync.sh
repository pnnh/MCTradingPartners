#!/bin/bash
# Copy tracked + untracked (non-ignored) workspace files into the container /work.
# Re-run after code changes, then launch.sh again.
# Windows/Git Bash: stage a relative tar in the repo, then docker cp (avoids /e/… mangling).
set -euo pipefail
. "$(dirname "$0")/common.sh"

cd "$AIGUI_REPO"
STAGE=".mctp-ai-gui-sync.tar"
rm -f "$STAGE"
git ls-files -z --cached --others --exclude-standard \
  | tar --null -T - -cf "$STAGE"

docker cp "${AIGUI_REPO_DOCKER}/${STAGE}" "${AIGUI_CONTAINER}:/tmp/mctp-sync.tar"
docker exec "$AIGUI_CONTAINER" sh -c 'mkdir -p /work && tar -xf /tmp/mctp-sync.tar -C /work && rm -f /tmp/mctp-sync.tar && chmod +x /work/gradlew || true'
rm -f "$STAGE"
echo "Synced to ${AIGUI_CONTAINER}:/work"
