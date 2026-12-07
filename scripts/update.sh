#!/usr/bin/env bash
# One-command update: backup → tests → version bump → build → install (Wi-Fi or USB) → verify launch
#                     → commit + tag → GitHub push + release.
# Usage:
#   scripts/update.sh              normal update (bumps 1.4 -> 1.5)
#   scripts/update.sh --major      bumps 1.4 -> 2.0 (e.g. when a phase is finished)
#   scripts/update.sh --no-bump    re-release the current version (first install)
#   scripts/update.sh --no-push    skip GitHub (private repo release + public app-update publish)
#   scripts/update.sh --no-publish skip only the public app-update publish (friends' phones won't see this version)
#   scripts/update.sh --no-web     skip the web version (site + its private content; scripts/web/publish_web.sh --content)
# Before running: commit your code change, and write one line under "## অপ্রকাশিত" in CHANGELOG.md.
set -euo pipefail
source "$(dirname "$0")/env.sh"
require_jdk
cd "$ROOT"

BUMP="minor"; PUSH=1; PUBLISH=1; WEB=1
for a in "$@"; do
  case "$a" in
    --major) BUMP="major" ;;
    --no-bump) BUMP="none" ;;
    --no-push) PUSH=0 ;;
    --no-publish) PUBLISH=0 ;;
    --no-web) WEB=0 ;;
    *) c_err "অজানা অপশন: $a"; exit 1 ;;
  esac
done

if [ -n "$(git status --porcelain --untracked-files=normal -- . ':!CHANGELOG.md' ':!version.properties')" ]; then
  c_err "কমিট না করা পরিবর্তন আছে। আগে কমিট করুন (যেন প্রতিটি ট্যাগ ঠিক কোডের সাথে মেলে):"
  git status --short
  exit 1
fi
[ "$BUMP" = "none" ] || python3 scripts/bump_version.py --check

step "১/৭ ফোন খোঁজা"
ensure_device

step "২/৭ ব্যাকআপ"
"$ROOT/scripts/backup.sh"

step "৩/৭ টেস্ট"
python3 scripts/validate.py --quiet
python3 scripts/dedupe.py --check >/dev/null || { echo "একই প্রশ্ন একাধিকবার আছে — চালান: python3 scripts/dedupe.py"; exit 1; }
./gradlew --quiet testDebugUnitTest

step "৪/৭ সংস্করণ"
restore_version() { git checkout -- version.properties CHANGELOG.md 2>/dev/null || true; }
if [ "$BUMP" != "none" ]; then
  trap 'c_err "ব্যর্থ — সংস্করণ আগের মতো করা হলো"; restore_version' ERR
  if [ "$BUMP" = "major" ]; then python3 scripts/bump_version.py --major; else python3 scripts/bump_version.py; fi
fi
V="v$(version_name)"
echo "$V (code $(version_code))"

step "৫/৭ বিল্ড"
./gradlew assembleDebug

step "৬/৭ ইনস্টল"
adb_install -r "$APK"

step "৭/৭ চালু হচ্ছে কিনা"
adb shell am force-stop "$PKG"
adb shell am start -W -n "$PKG/.MainActivity" >/dev/null
sleep 3
if ! adb shell pidof "$PKG" >/dev/null; then
  c_err "অ্যাপ চালু হয়নি! শেষ লগ:"
  adb logcat -d -t 200 | grep -E "AndroidRuntime|$PKG" | tail -40 || true
  exit 1
fi
c_ok "অ্যাপ চলছে: $V"
trap - ERR

git add version.properties CHANGELOG.md
git diff --cached --quiet || git commit -q -m "রিলিজ $V"
git rev-parse "$V" >/dev/null 2>&1 || git tag "$V"
c_ok "কমিট ও ট্যাগ: $V"

if [ "$PUSH" = 1 ]; then
  step "GitHub"
  "$ROOT/scripts/release.sh"
  if [ "$PUBLISH" = 1 ]; then
    step "Public app update (friends)"
    "$ROOT/scripts/publish_public.sh" || c_err "publish_public.sh failed — run it again by hand"
  fi
  if [ "$WEB" = 1 ] && [ -d "$ROOT/web" ]; then
    step "Web version (site + private content)"
    "$ROOT/scripts/web/publish_web.sh" --content || c_err "publish_web.sh failed — run scripts/web/publish_web.sh --content by hand"
  fi
fi
