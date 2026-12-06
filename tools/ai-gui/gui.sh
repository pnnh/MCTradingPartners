#!/bin/bash
# Drive the game window on the 1280×720 virtual display (game ~854×480 at ~213,120).
# Usage: see case arms below. Every action except shot refreshes last.png.
. "$(dirname "$0")/common.sh"
D="docker exec -e DISPLAY=:99 $AIGUI_CONTAINER"
case "$1" in
  click) $D sh -c "xdotool mousemove $(( $2 - 6 )) $(( $3 - 6 )); sleep 0.3; xdotool mousemove $2 $3; sleep 0.3; xdotool click 1"; sleep "${4:-1.5}"; "$0" shot last;;
  rclick) $D sh -c "xdotool click 3"; sleep "${2:-1.5}"; "$0" shot last;;
  sclick) $D sh -c "xdotool mousemove $(( $2 - 6 )) $(( $3 - 6 )); sleep 0.3; xdotool mousemove $2 $3; sleep 0.3; xdotool keydown shift click 1 keyup shift"; sleep "${4:-1.5}"; "$0" shot last;;
  key)   $D xdotool key --delay 80 "$2"; sleep "${3:-1.5}"; "$0" shot last;;
  type)  $D xdotool type --delay 80 "$2"; sleep 1; "$0" shot last;;
  drag)  $D sh -c "xdotool mousemove $2 $3; sleep 0.3; xdotool mousedown 1; sleep 0.3; xdotool mousemove $(( ($2+$4)/2 )) $(( ($3+$5)/2 )); sleep 0.3; xdotool mousemove $4 $5; sleep 0.3; xdotool mouseup 1"; sleep 1; "$0" shot last;;
  shot)
    $D import -window root "/tmp/$2.png"
    DEST="$AIGUI_SHOTS/$2.png"
    if command -v cygpath >/dev/null 2>&1; then
      DEST="$(cygpath -w "$DEST")"
    fi
    docker cp "$AIGUI_CONTAINER:/tmp/$2.png" "$DEST" >/dev/null
    echo "$AIGUI_SHOTS/$2.png"
    ;;
  *) sed -n '2,12p' "$0"; exit 1;;
esac
