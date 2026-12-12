#!/usr/bin/env bash
# Resolve canonical project root from gradle-root and -p project-dir (fail closed).
set -euo pipefail
gradle_root="${1:-.}"
project_dir="${2:-.}"
cd "${gradle_root}/${project_dir}"
pwd