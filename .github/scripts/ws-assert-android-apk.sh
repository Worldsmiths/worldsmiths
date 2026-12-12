#!/usr/bin/env bash
set -euo pipefail
project_root="${1:?project root required}"
marker="ws-ship-marker.txt"
apk="$(find "${project_root}/.worldsmiths/gen/android/build/outputs/apk/debug" -name '*.apk' -print -quit)"
test -n "${apk}"
test -f "${apk}"
unzip -l "${apk}" | grep -F "${marker}"