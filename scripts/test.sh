#!/usr/bin/env bash
# Content validation + unit tests. Usage: scripts/test.sh
set -euo pipefail
source "$(dirname "$0")/env.sh"
require_jdk
cd "$ROOT"
python3 scripts/validate.py
./gradlew testDebugUnitTest
c_ok "সব টেস্ট পাস"
