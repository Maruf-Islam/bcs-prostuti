#!/usr/bin/env bash
# Restore a backup JSON (from backups/) into the app on the phone. REPLACES the phone's data.
# Usage: scripts/restore.sh backups/backup-....json
set -euo pipefail
source "$(dirname "$0")/env.sh"
file="${1:?ব্যাকআপ ফাইলের পাথ দিন}"
[ -f "$file" ] || { c_err "ফাইল নেই: $file"; exit 1; }
ensure_device
app_installed || { c_err "অ্যাপ ইনস্টল নেই"; exit 1; }

read -r -p "ফোনের এখনকার ডেটা মুছে $file বসানো হবে। নিশ্চিত? (yes লিখুন) " ans
[ "$ans" = "yes" ] || { echo "বাতিল"; exit 1; }

"$ROOT/scripts/backup.sh" || c_warn "আগের ডেটার ব্যাকআপ নেওয়া যায়নি"
adb push "$file" /data/local/tmp/bcs-restore.json >/dev/null
adb shell run-as "$PKG" cp /data/local/tmp/bcs-restore.json files/restore.json
adb shell rm -f /data/local/tmp/bcs-restore.json
out=$(adb shell am broadcast -f 32 -a "$PKG.action.RESTORE" -n "$PKG/.backup.BackupReceiver" 2>&1 || true)
if grep -q 'data="OK' <<<"$out"; then c_ok "রিস্টোর হয়েছে"; else c_err "রিস্টোর ব্যর্থ:"; echo "$out" >&2; exit 1; fi
