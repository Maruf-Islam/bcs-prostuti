#!/usr/bin/env bash
# Build the debug APK. Usage: scripts/build.sh
set -euo pipefail
source "$(dirname "$0")/env.sh"
require_jdk
cd "$ROOT"
python3 scripts/validate.py --quiet
./gradlew assembleDebug
c_ok "APK তৈরি: $APK  (v$(version_name), code $(version_code))"
