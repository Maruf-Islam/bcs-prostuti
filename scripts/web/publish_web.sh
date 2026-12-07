#!/usr/bin/env bash
# Web version (WEB_PLAN.md): build web/ and publish web/dist to the public GitHub Pages repo.
# The built site contains only content/config.json; book content stays in the private Supabase bucket
# (scripts/web/build_content.sh uploads it — run with --content to do that first).
#   scripts/web/publish_web.sh [--content] [--no-push]
# Env: WEB_REPO (default Maruf-Islam/bcs-prostuti-web), WEB_DIR (default ../bcs-prostuti-web next to this repo)
set -euo pipefail
cd "$(dirname "$0")/../.."
ROOT=$(pwd)
REPO=${WEB_REPO:-Maruf-Islam/bcs-prostuti-web}
DIR=${WEB_DIR:-$ROOT/../bcs-prostuti-web}
CONTENT=0; PUSH=1
for a in "$@"; do
  case "$a" in
    --content) CONTENT=1 ;;
    --no-push) PUSH=0 ;;
    *) echo "unknown flag $a"; exit 2 ;;
  esac
done

[ "$CONTENT" = 1 ] && scripts/web/build_content.sh

echo "== build web =="
(cd web && { [ -d node_modules ] || npm ci --no-audit --no-fund; } && npm test --silent && npm run build --silent)

# safety net: no content file names or question rows in the public build
if grep -rqE '"answerSource"|questions-bcs\.json' web/dist/; then
  echo "refusing to publish: book content found in web/dist"; exit 1
fi

echo "== $REPO =="
if [ ! -d "$DIR/.git" ]; then
  if ! gh repo view "$REPO" >/dev/null 2>&1; then
    gh repo create "$REPO" --public --description "BCS Prostuti — web version (sign-in for study content)"
  fi
  git clone -q "https://github.com/$REPO.git" "$DIR" 2>/dev/null || { mkdir -p "$DIR"; git -C "$DIR" init -q -b main; git -C "$DIR" remote add origin "https://github.com/$REPO.git"; }
fi
git -C "$DIR" pull -q --ff-only 2>/dev/null || true
find "$DIR" -mindepth 1 -maxdepth 1 ! -name .git -exec rm -rf {} +
cp -r web/dist/. "$DIR/"
touch "$DIR/.nojekyll"
cat > "$DIR/README.md" <<EOF
# BCS Prostuti — web

The web version of the BCS Prostuti study app: https://${REPO%%/*}.github.io/${REPO##*/}/
(lower-case owner in the address). Built files only; the study content opens after signing in with an allowed account.
EOF
git -C "$DIR" add -A
if git -C "$DIR" diff --cached --quiet; then echo "web: nothing changed"; exit 0; fi
V=$(grep -oP 'versionName=\K\S+' version.properties)
git -C "$DIR" commit -q -m "web $V"
[ "$PUSH" = 1 ] || { echo "built into $DIR (not pushed)"; exit 0; }
git -C "$DIR" push -q -u origin main
# GitHub Pages from main / (once)
gh api "repos/$REPO/pages" >/dev/null 2>&1 || gh api -X POST "repos/$REPO/pages" -f "source[branch]=main" -f "source[path]=/" >/dev/null
OWNER=$(echo "${REPO%%/*}" | tr 'A-Z' 'a-z')
echo "web: https://$OWNER.github.io/${REPO##*/}/"
