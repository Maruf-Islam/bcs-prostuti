#!/usr/bin/env bash
# Publish shared content + the current APK to the PUBLIC updates repo (config.json → updateRepo) so every install
# (yours and friends') can "Sync Content Now" and self-update. The private code repo stays private.
#
#   scripts/publish_public.sh                  # APK release + config.json only (default: app updates only, no book content)
#   scripts/publish_public.sh --all-content    # also mirror all shareable content/ (question banks, vocab …) — public!
#   scripts/publish_public.sh --no-apk         # manifest/config only, no release
#
# One-time setup (see CLAUDE.md "Updates & sync"):
#   gh repo create <updateRepo> --public --description "BCS Prostuti shared content and app releases" --add-readme
# Personal data is never published: content/mistakes/ and content/_work/ are excluded (scripts/build_manifest.py),
# and the phone's database (mistakes, entries, progress, own notes) is not in content/ at all.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
WITH_APK=1
ONLY="--only config.json"
for a in "$@"; do
  case "$a" in
    --no-apk) WITH_APK=0 ;;
    --all-content) ONLY="" ;;
    *) echo "unknown option $a"; exit 2 ;;
  esac
done

REPO="$(python3 -c 'import json;print(json.load(open("content/config.json")).get("updateRepo",""))')"
[[ -n "$REPO" ]] || { echo "content/config.json has no updateRepo"; exit 1; }
DIR="${UPDATES_DIR:-$ROOT/../$(basename "$REPO")}"

echo "== validate + dedupe =="
python3 scripts/validate.py >/dev/null
python3 scripts/dedupe.py --check >/dev/null || { echo "Duplicates found — run: python3 scripts/dedupe.py"; exit 1; }

echo "== clone $REPO → $DIR =="
if [[ ! -d "$DIR/.git" ]]; then
  gh repo clone "$REPO" "$DIR" || { echo "Can't clone $REPO. One-time: gh repo create $REPO --public --add-readme"; exit 1; }
fi
git -C "$DIR" pull --ff-only --quiet || true

echo "== mirror shareable content + manifest.json =="
# shellcheck disable=SC2086
python3 scripts/build_manifest.py "$DIR" $ONLY
if [[ ! -f "$DIR/README.md" ]] || ! grep -q "bcs-manifest" "$DIR/README.md"; then
  cat > "$DIR/README.md" <<'MD'
# BCS Prostuti — shared content & releases
Read by the app (Settings → Updates & Sync → "Check app update" / daily background check). New app versions are the
APKs attached to the GitHub releases; `manifest.json` (`bcs-manifest/1`) lists the shared config file with its SHA-256.
No personal data is stored here.
MD
fi
git -C "$DIR" add -A
if git -C "$DIR" diff --cached --quiet; then
  echo "content: nothing changed"
else
  git -C "$DIR" commit -q -m "Content update $(date +%Y-%m-%d)"
  git -C "$DIR" push -q
  echo "content pushed"
fi

if [[ $WITH_APK == 1 ]]; then
  V="v$(grep '^versionName=' version.properties | cut -d= -f2)"
  APK="$ROOT/release-apks/bcs-prostuti-$V.apk"
  [[ -f "$APK" ]] || { echo "No $APK — run scripts/update.sh (or scripts/release.sh) first"; exit 1; }
  NOTES="$(mktemp)"
  awk -v v="## ${V}" 'index($0, v)==1 {f=1; next} /^## /{if(f) exit} f' CHANGELOG.md > "$NOTES" || true
  [[ -s "$NOTES" ]] || echo "BCS Prostuti $V" > "$NOTES"
  if gh release view "$V" --repo "$REPO" >/dev/null 2>&1; then
    gh release upload "$V" "$APK" --repo "$REPO" --clobber
  else
    gh release create "$V" "$APK" --repo "$REPO" --title "BCS Prostuti $V" --notes-file "$NOTES"
  fi
  # latest.json: what the app reads to find a new version (a plain file has no API rate limit) — written only after
  # the APK is attached, so no phone ever sees a version it can't download yet
  python3 - "$DIR/latest.json" "$REPO" "$V" "$APK" "$NOTES" <<'PY'
import json, os, sys
out, repo, v, apk, notes = sys.argv[1:]
name = os.path.basename(apk)
json.dump({
    "tag_name": v, "name": f"BCS Prostuti {v}", "body": open(notes, encoding="utf-8").read().strip(),
    "html_url": f"https://github.com/{repo}/releases/tag/{v}",
    "assets": [{"name": name, "browser_download_url": f"https://github.com/{repo}/releases/download/{v}/{name}", "size": os.path.getsize(apk)}],
}, open(out, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
PY
  git -C "$DIR" add latest.json
  git -C "$DIR" diff --cached --quiet || { git -C "$DIR" commit -q -m "latest: $V"; git -C "$DIR" push -q; }
  rm -f "$NOTES"
  echo "release: https://github.com/$REPO/releases/tag/$V"
fi
