#!/bin/bash
# Build (or reuse) the GUI image, start a long-lived container with Xvfb, sync the repo into /work.
# Usage: tools/ai-gui/setup.sh
set -euo pipefail
. "$(dirname "$0")/common.sh"

docker info >/dev/null 2>&1 || { echo "Docker is not running"; exit 1; }
if pgrep -f "fml.modFolders=${AIGUI_FML_MARK}" >/dev/null 2>&1; then
  echo "A host game process matching fml.modFolders=${AIGUI_FML_MARK} is running; quit it first."
  exit 1
fi

# Prefer repo-root Dockerfile so unit-test and GUI share one image recipe.
if ! docker image inspect "$AIGUI_IMAGE" >/dev/null 2>&1; then
  docker build -t "$AIGUI_IMAGE" "$AIGUI_REPO_DOCKER"
fi

ARCH="$(docker run --rm "$AIGUI_IMAGE" uname -m)"
JTO=""
if [ "$ARCH" = "aarch64" ]; then
  LW=3.3.3
  if [ ! -f "$AIGUI_CACHE/lwjgl-natives/liblwjgl.so" ]; then
    mkdir -p "$AIGUI_CACHE/jars" "$AIGUI_CACHE/lwjgl-natives"
    for m in lwjgl lwjgl-glfw lwjgl-jemalloc lwjgl-openal lwjgl-opengl lwjgl-stb lwjgl-tinyfd; do
      curl -fsSL -o "$AIGUI_CACHE/jars/$m.jar" \
        "https://repo1.maven.org/maven2/org/lwjgl/$m/$LW/$m-$LW-natives-linux-arm64.jar"
      unzip -oqj "$AIGUI_CACHE/jars/$m.jar" '*.so' -d "$AIGUI_CACHE/lwjgl-natives"
    done
  fi
  JTO="-Dorg.lwjgl.librarypath=/natives"
fi

docker rm -f "$AIGUI_CONTAINER" >/dev/null 2>&1 || true
docker run -d --name "$AIGUI_CONTAINER" --shm-size=1g \
  -v "${AIGUI_GRADLE_VOL}:/root/.gradle" -v "${AIGUI_RUN_VOL}:/work/run" \
  -e JAVA_TOOL_OPTIONS="$JTO" "$AIGUI_IMAGE" sleep infinity >/dev/null
[ -n "$JTO" ] && docker cp "$AIGUI_CACHE/lwjgl-natives/." "$AIGUI_CONTAINER:/natives"
docker exec -d "$AIGUI_CONTAINER" Xvfb :99 -screen 0 1280x720x24
"$AIGUI_DIR/sync.sh"
echo "Container $AIGUI_CONTAINER ready. Next: tools/ai-gui/launch.sh <tag>"
