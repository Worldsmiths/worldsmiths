#!/usr/bin/env bash
# Append failed JUnit test names from Gradle test-results XML to GITHUB_STEP_SUMMARY.
# Usage: ws-summarize-failed-tests.sh [repo-root]
set -euo pipefail

root="${1:-.}"
out="${GITHUB_STEP_SUMMARY:-/dev/stdout}"

mapfile -t xmls < <(find "${root}" -path '*/build/test-results/test/*.xml' -type f 2>/dev/null | sort || true)

emit() {
  if [[ -n "${GITHUB_STEP_SUMMARY:-}" ]]; then
    tee -a "${GITHUB_STEP_SUMMARY}"
  else
    cat
  fi
}

{
  echo "### Failed unit / functional tests"
  echo ""
  echo "These come from \`./gradlew build\` (engine modules: \`ws-core\`, \`gradle-plugin\`, backends, …). Sample \`:game:test\` gates are listed in the table above."
  echo ""
} | emit

if [[ ${#xmls[@]} -eq 0 ]]; then
  echo "_No Gradle \`test-results\` XML under \`${root}\`._" | emit
  exit 0
fi

tmp="$(mktemp)"
if command -v python3 >/dev/null 2>&1; then
  python3 - "${xmls[@]}" <<'PY' >"${tmp}" || true
import sys
import xml.etree.ElementTree as ET

for path in sys.argv[1:]:
    try:
        root = ET.parse(path).getroot()
    except Exception:
        continue
    for case in root.iter("testcase"):
        if case.find("failure") is None and case.find("error") is None:
            continue
        cls = case.attrib.get("classname", "?")
        name = case.attrib.get("name", "?")
        print(f"{cls}.{name}")
PY
else
  # Fallback: scan for failure/error blocks without a full XML parse.
  for xml in "${xmls[@]}"; do
    grep -E '<failure|<error' "${xml}" >/dev/null 2>&1 || continue
    # Pull classname/name from preceding testcase opening tags that have failures in the file.
    awk '
      /<testcase / { cls=""; name=""; if (match($0, /classname="([^"]+)"/, a)) cls=a[1]; if (match($0, /name="([^"]+)"/, b)) name=b[1]; line=cls "." name }
      /<failure|<error/ { if (line != ".") print line }
    ' "${xml}" >>"${tmp}" || true
  done
fi

if [[ ! -s "${tmp}" ]]; then
  echo "_None recorded in test-results XML._" | emit
  rm -f "${tmp}"
  exit 0
fi

count="$(wc -l <"${tmp}" | tr -d ' ')"
{
  echo "Failed tests (**${count}**):"
  echo ""
  while IFS= read -r t; do
    echo "- \`${t}\`"
  done <"${tmp}"
} | emit
rm -f "${tmp}"
