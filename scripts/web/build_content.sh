#!/usr/bin/env bash
# Web version content (WEB_PLAN.md): export content/ with the app's own parser → build/web-content/*.json,
# then (unless --no-upload) upload changed files to the private Supabase bucket "web-content".
#   scripts/web/build_content.sh [--no-upload] [--dry-run]
set -euo pipefail
cd "$(dirname "$0")/../.."
source scripts/env.sh

UPLOAD=1; DRY=""
for a in "$@"; do
  case "$a" in
    --no-upload) UPLOAD=0 ;;
    --dry-run) DRY="--dry-run" ;;
    *) echo "unknown flag $a"; exit 2 ;;
  esac
done

echo "== export content for the web =="
BCS_WEB_OUT=build/web-content ./gradlew -q testDebugUnitTest --tests '*WebContentExportTest*' --rerun
ls build/web-content/*.json >/dev/null

if [ "$UPLOAD" = 1 ]; then
  echo "== upload to Supabase (web-content) =="
  python3 scripts/web/upload_content.py $DRY
fi
