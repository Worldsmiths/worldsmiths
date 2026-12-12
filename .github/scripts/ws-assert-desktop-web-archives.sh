#!/usr/bin/env bash
# Fail closed: desktop dist zip and web-itch.zip must contain ws-ship-marker.txt;
# web zip must list index.html at archive root (see engine ci.yml snake-ship).
set -euo pipefail
project_root="${1:?project root required}"
marker="ws-ship-marker.txt"
desk_zip="$(find "${project_root}/.worldsmiths/gen/desktop/build/distributions" -name '*.zip' -print -quit)"
web_zip="${project_root}/.worldsmiths/gen/web/build/distributions/web-itch.zip"
test -n "${desk_zip}"
test -f "${web_zip}"
unzip -l "${desk_zip}" | grep -F "${marker}"
unzip -l "${web_zip}" | grep -F "${marker}"
unzip -l "${web_zip}" | grep -E '(^|[[:space:]]|/)index\.html$'