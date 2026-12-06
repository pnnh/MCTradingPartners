#!/bin/bash
# Kill any prior client in the container, start runClient, wait for title screen, screenshot.
# Usage: launch.sh <tag> [extra Gradle args…]
# Optional: AIGUI_GAME_ARGS, AIGUI_JAVA_OPTS
. "$(dirname "$0")/common.sh"
TAG=$1; shift || true
if [ -z "${TAG:-}" ]; then
  echo "Usage: launch.sh <tag> [gradle args…]"; exit 1
fi
if pgrep -f "fml.modFolders=${AIGUI_FML_MARK}" >/dev/null 2>&1; then
  echo "Host game process is running; quit it first"; exit 1
fi
docker exec "$AIGUI_CONTAINER" sh -c "pkill -f \"[f]ml.modFolders=${AIGUI_FML_MARK}\"; true" >/dev/null 2>&1
sleep 3
docker exec "$AIGUI_CONTAINER" sh -c 'rm -f /work/run/logs/latest.log'
EXISTING_JTO="$(docker exec "$AIGUI_CONTAINER" printenv JAVA_TOOL_OPTIONS 2>/dev/null || true)"
docker exec -d \
  -e AIGUI_GAME_ARGS="${AIGUI_GAME_ARGS:-}" \
  -e JAVA_TOOL_OPTIONS="${EXISTING_JTO} ${AIGUI_JAVA_OPTS:-}" \
  "$AIGUI_CONTAINER" sh -c \
  "cd /work && ./gradlew -I tools/ai-gui/game-args.init.gradle runClient --console=plain $* > /work/gradle-$TAG.log 2>&1"
for _ in $(seq 1 120); do
  docker exec "$AIGUI_CONTAINER" sh -c 'grep -q "atlas/gui.png-atlas" /work/run/logs/latest.log 2>/dev/null' && break
  docker exec "$AIGUI_CONTAINER" sh -c "grep -q 'BUILD FAILED' /work/gradle-$TAG.log" \
    && { echo "BUILD FAILED — see /work/gradle-$TAG.log in the container"; exit 1; }
  sleep 5
done
sleep 12
"$AIGUI_DIR/gui.sh" shot "launched-$TAG"
echo "Client up (tag=$TAG). Screenshot: $AIGUI_SHOTS/launched-$TAG.png"
