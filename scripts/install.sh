#!/usr/bin/env bash
# Back up the phone's data, then install the debug APK over the existing app (data is kept).
# Usage: scripts/install.sh [--skip-backup]
set -euo pipefail
source "$(dirname "$0")/env.sh"
ensure_device
[ -f "$APK" ] || { c_err "APK নেই — আগে scripts/build.sh চালান"; exit 1; }

if [ "${1:-}" != "--skip-backup" ]; then
  step "ব্যাকআপ"
  "$ROOT/scripts/backup.sh"
fi

step "ইনস্টল"
adb install -r "$APK"
c_ok "ইনস্টল হয়েছে: v$(version_name)"
