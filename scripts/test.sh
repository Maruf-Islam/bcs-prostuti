#!/usr/bin/env bash
# Content validation + unit tests. Usage: scripts/test.sh
set -euo pipefail
source "$(dirname "$0")/env.sh"
require_jdk
cd "$ROOT"
python3 scripts/validate.py
python3 scripts/dedupe.py --check >/dev/null || { echo "একই প্রশ্ন একাধিকবার আছে — চালান: python3 scripts/dedupe.py"; exit 1; }
./gradlew testDebugUnitTest
c_ok "সব টেস্ট পাস"
