#!/usr/bin/env bash
# Push commits + tags and create a GitHub Release for the current version with the APK attached.
# Usage: scripts/release.sh            (needs `gh auth login` once)
set -euo pipefail
source "$(dirname "$0")/env.sh"
cd "$ROOT"
v="v$(version_name)"

if ! gh auth status >/dev/null 2>&1; then
  c_warn "GitHub CLI লগইন নেই — একবার চালান: gh auth login   (রিলিজ বাদ দেওয়া হলো)"
  exit 0
fi
if ! git remote get-url origin >/dev/null 2>&1; then
  step "প্রথমবার: প্রাইভেট রিপো তৈরি"
  gh repo create bcs-prostuti --private --source=. --remote=origin --push
fi

git push origin HEAD
git rev-parse "$v" >/dev/null 2>&1 || git tag "$v"
git push origin "$v"

mkdir -p "$ROOT/release-apks"
named="$ROOT/release-apks/bcs-prostuti-$v.apk"
cp "$APK" "$named"
notes=$(mktemp)
python3 - "$v" > "$notes" <<'EOF'
import sys, pathlib
v = sys.argv[1]
lines = pathlib.Path("CHANGELOG.md").read_text(encoding="utf-8").splitlines()
start = next(i for i, l in enumerate(lines) if l.startswith(f"## {v} ") or l.strip() == f"## {v}")
body = []
for l in lines[start + 1:]:
    if l.startswith("## "):
        break
    body.append(l)
print("\n".join(body).strip())
print("\n---\nফোনে ইনস্টল: নিচের APK ডাউনলোড করে খুলুন (Unknown sources অনুমতি লাগবে)।")
EOF

if gh release view "$v" >/dev/null 2>&1; then
  gh release upload "$v" "$named" --clobber
else
  gh release create "$v" "$named" --title "বিসিএস প্রস্তুতি $v" --notes-file "$notes"
fi
rm -f "$notes"
c_ok "রিপো:   $(gh repo view --json url -q .url)"
c_ok "রিলিজ: $(gh release view "$v" --json url -q .url)"
