#!/usr/bin/env bash
# Install an older tagged version on the phone (code only — git history is untouched).
# Usage: scripts/rollback.sh v1.3
# If the older version has an older database schema, Android can't open the newer data: the script
# then offers a clean reinstall followed by restoring the most recent backup.
set -euo pipefail
source "$(dirname "$0")/env.sh"
require_jdk
cd "$ROOT"
TAG="${1:?কোন ট্যাগে ফিরবেন? যেমন: scripts/rollback.sh v1.3  (তালিকা: git tag)}"
git rev-parse "$TAG" >/dev/null 2>&1 || { c_err "ট্যাগ নেই: $TAG"; git tag; exit 1; }

ensure_device
step "ব্যাকআপ"
"$ROOT/scripts/backup.sh"
latest_backup=$(ls -t "$ROOT"/backups/backup-*.json 2>/dev/null | head -1 || true)

db_ver() { grep -o 'const val VERSION = [0-9]*' | grep -o '[0-9]*$'; }
now_db=$(db_ver < app/src/main/java/com/maruf/bcsprostuti/data/AppDatabase.kt)
old_db=$(git show "$TAG:app/src/main/java/com/maruf/bcsprostuti/data/AppDatabase.kt" | db_ver)

WT="$ROOT/.rollback/$TAG"
step "$TAG বিল্ড হচ্ছে"
rm -rf "$WT"; git worktree prune
git worktree add --detach "$WT" "$TAG" >/dev/null
cp "$ROOT/local.properties" "$WT/" 2>/dev/null || true
(cd "$WT" && ./gradlew --quiet assembleDebug)
OLD_APK="$WT/app/build/outputs/apk/debug/app-debug.apk"

if [ "$old_db" -lt "$now_db" ]; then
  c_warn "$TAG-এর ডেটাবেস সংস্করণ ($old_db) এখনকার ($now_db) থেকে পুরনো।"
  c_warn "সরাসরি বসালে অ্যাপ খুলবে না। পথ: অ্যাপ মুছে $TAG ইনস্টল → সর্বশেষ ব্যাকআপ রিস্টোর।"
  read -r -p "এভাবে করবেন? (yes লিখুন) " ans
  [ "$ans" = "yes" ] || { echo "বাতিল"; exit 1; }
  adb uninstall --user 0 "$PKG"
  adb_install "$OLD_APK"
  adb shell am start -W -n "$PKG/.MainActivity" >/dev/null; sleep 3
  [ -n "$latest_backup" ] && echo yes | "$ROOT/scripts/restore.sh" "$latest_backup"
else
  adb_install -r -d "$OLD_APK"
fi
git worktree remove --force "$WT" >/dev/null 2>&1 || true
c_ok "ফোনে এখন $TAG। (কোড ঠিক করে আবার update.sh চালালে নতুন সংস্করণে ফিরে আসবে)"
