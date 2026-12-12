#!/usr/bin/env bash
# Lightweight contract checks for .github/actions and reusable ship workflows (no yq required).
set -euo pipefail
repo_root="$(cd "$(dirname "$0")/../.." && pwd)"
cd "${repo_root}"
fail=0

require_file() {
  local f="$1"
  if [[ ! -f "$f" ]]; then
    echo "MISSING: $f" >&2
    fail=1
  fi
}

grep_in() {
  local file="$1"
  local pattern="$2"
  if ! grep -qE "$pattern" "$file"; then
    echo "FAIL ${file}: expected /${pattern}/" >&2
    fail=1
  fi
}

echo "Checking composite actions..."
while IFS= read -r action_yml; do
  echo "  ${action_yml}"
  grep_in "${action_yml}" '^runs:'
  grep_in "${action_yml}" 'using: composite'
done < <(find .github/actions -name action.yml | sort)

grep_in '.github/actions/ws-checkout-project/action.yml' '^  engine-ref:'
grep_in '.github/actions/ws-setup-java-gradle/action.yml' 'setup-java@v'
grep_in '.github/actions/ws-setup-android-sdk/action.yml' 'setup-android@v'
grep_in '.github/actions/ws-assert-desktop-web-ship/action.yml' 'ws-assert-desktop-web-archives.sh'
grep_in '.github/actions/ws-assert-android-apk/action.yml' 'ws-assert-android-apk.sh'
grep_in '.github/actions/ws-assert-ios-robovm/action.yml' 'ws-assert-ios-robovm.sh'

echo "Checking reusable workflows..."
for wf in \
  .github/workflows/ship-desktop-web.yml \
  .github/workflows/ship-android-debug.yml \
  .github/workflows/ship-ios-unsigned.yml; do
  require_file "$wf"
  grep_in "$wf" '^on:'
  grep_in "$wf" 'workflow_call:'
  grep_in "$wf" 'project-dir:'
done

grep_in '.github/workflows/ship-desktop-web.yml' 'wsItchWebZip'
grep_in '.github/workflows/ship-android-debug.yml' 'assembleDebug'
grep_in '.github/workflows/ship-ios-unsigned.yml' 'wsRobovmInstallZip'
grep_in '.github/workflows/ship-ios-unsigned.yml' 'runs-on:'

echo "Checking ship workflows omit Butler/Maven publish..."
for wf in \
  .github/workflows/ship-desktop-web.yml \
  .github/workflows/ship-android-debug.yml \
  .github/workflows/ship-ios-unsigned.yml; do
  if grep -viE '^[[:space:]]*#' "$wf" | grep -qiE 'butler[[:space:]]+push|uses:.*butler|maven.*publish|publishToMaven|ossrh'; then
    echo "FAIL ${wf}: ship workflow must not Butler-push or Maven-publish" >&2
    fail=1
  fi
done

if [[ "${fail}" -ne 0 ]]; then
  echo "Action/workflow contract validation failed." >&2
  exit 1
fi
echo "Action/workflow contract validation passed."