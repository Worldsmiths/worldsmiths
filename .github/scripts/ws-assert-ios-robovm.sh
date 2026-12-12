#!/usr/bin/env bash
set -euo pipefail
project_root="${1:?project root required}"
marker="ws-ship-marker.txt"
install_dir="${project_root}/.worldsmiths/gen/ios/build/robovm"
zip="${project_root}/.worldsmiths/gen/ios/build/distributions/ios-robovm-install.zip"
test -d "${install_dir}"
found="$(find "${install_dir}" -name "${marker}" -print -quit)"
test -n "${found}"
test -f "${zip}"
unzip -l "${zip}" | grep -F "${marker}"