#!/bin/bash
# Headless unit tests inside the GUI-capable image (no Xvfb required).
# Usage: tools/ai-gui/run-unit.sh
set -euo pipefail
. "$(dirname "$0")/common.sh"
docker info >/dev/null 2>&1 || { echo "Docker is not running"; exit 1; }
docker image inspect "$AIGUI_IMAGE" >/dev/null 2>&1 || docker build -t "$AIGUI_IMAGE" "$AIGUI_REPO_DOCKER"
NAME="${AIGUI_CONTAINER}-unit"
docker rm -f "$NAME" >/dev/null 2>&1 || true
docker run -d --name "$NAME" \
  -v "${AIGUI_GRADLE_VOL}:/root/.gradle" \
  -w /work "$AIGUI_IMAGE" sleep infinity >/dev/null
# Temporary sync into this one-shot container
AIGUI_CONTAINER="$NAME" "$AIGUI_DIR/sync.sh"
set +e
docker exec -e GRADLE_USER_HOME=/root/.gradle "$NAME" ./gradlew --no-daemon test
CODE=$?
docker rm -f "$NAME" >/dev/null 2>&1 || true
exit $CODE
