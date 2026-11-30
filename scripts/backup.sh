#!/usr/bin/env bash
# Ask the app on the phone to export its full JSON backup, then pull it into backups/.
# Usage: scripts/backup.sh            (no-op with a message if the app isn't installed yet)
set -euo pipefail
source "$(dirname "$0")/env.sh"
ensure_device
mkdir -p "$ROOT/backups"

if ! app_installed; then
  c_warn "অ্যাপ এখনো ইনস্টল হয়নি — ব্যাকআপের কিছু নেই।"
  exit 0
fi

out=$(adb shell am broadcast -f 32 -a "$PKG.action.BACKUP" -n "$PKG/.backup.BackupReceiver" 2>&1 || true)
if ! grep -q 'data="OK' <<<"$out"; then
  c_err "ফোনে ব্যাকআপ তৈরি হয়নি:"
  echo "$out" >&2
  exit 1
fi

ts=$(date +%Y%m%d-%H%M%S)
# Name the file after the version that is installed on the phone right now.
installed=$(adb shell dumpsys package "$PKG" | sed -n 's/.*versionName=\([^ ]*\).*/\1/p' | head -1 | tr -d '\r')
dest="$ROOT/backups/backup-$ts-v${installed:-unknown}.json"
adb exec-out run-as "$PKG" cat files/backups/latest.json > "$dest"

if ! python3 -c "import json,sys; d=json.load(open(sys.argv[1])); assert d['schema'].startswith('bcs-backup'); print(len(d.get('tasks',[])), 'tasks')" "$dest" >/dev/null; then
  c_err "ব্যাকআপ ফাইল ঠিক নেই: $dest"
  exit 1
fi
c_ok "ব্যাকআপ: $dest ($(du -h "$dest" | cut -f1))"
