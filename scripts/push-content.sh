#!/usr/bin/env bash
# Validate content/, bundle it into versioned packs and adb-push them to the phone's Download/bcs-packs/.
# The app imports them from Settings → কনটেন্ট (Phase 2 adds folder import; Phase 1 imports one file at a time).
# Usage: scripts/push-content.sh [subject-folder ...]    e.g. scripts/push-content.sh bangladesh vocab
set -euo pipefail
source "$(dirname "$0")/env.sh"
cd "$ROOT"
python3 scripts/validate.py --quiet
python3 scripts/dedupe.py --check >/dev/null || { echo "একই প্রশ্ন একাধিকবার আছে — চালান: python3 scripts/dedupe.py"; exit 1; }
rm -rf build/packs && mkdir -p build/packs
python3 - "$@" <<'EOF'
import datetime, json, pathlib, sys
root = pathlib.Path("content")
today = datetime.date.today().isoformat()
wanted = set(sys.argv[1:])
groups = {}
for p in sorted(root.rglob("*.json")):
    if p.name == "config.json" or "_work" in p.parts:
        continue
    group = p.parent.name if p.parent != root else "misc"
    if wanted and group not in wanted:
        continue
    groups.setdefault(group, []).append(p)
for group, files in groups.items():
    pack = {"schema": "bcs-content/1", "pack": f"pack-{group}-{today}", "chapters": [], "memoItems": [], "vocab": [], "questions": []}
    for f in files:
        d = json.loads(f.read_text(encoding="utf-8"))
        for k in ("chapters", "memoItems", "vocab", "questions"):
            pack[k] += d.get(k, [])
    out = pathlib.Path("build/packs") / f"pack-{group}-{today}.json"
    out.write_text(json.dumps({k: v for k, v in pack.items() if v}, ensure_ascii=False), encoding="utf-8")
    print(f"  {out.name}: " + ", ".join(f"{k} {len(v)}" for k, v in pack.items() if isinstance(v, list) and v))
if not wanted or "config" in wanted:
    (pathlib.Path("build/packs") / "config.json").write_text((root / "config.json").read_text(encoding="utf-8"), encoding="utf-8")
EOF
# vocab CSVs go as-is (the app reads CSV)
find content/vocab -name '*.csv' -exec cp {} build/packs/ \; 2>/dev/null || true

ensure_device
adb shell mkdir -p /sdcard/Download/bcs-packs
adb push build/packs/. /sdcard/Download/bcs-packs/ >/dev/null
c_ok "ফোনে পাঠানো হয়েছে: Download/bcs-packs/ ($(ls build/packs | wc -l)টি ফাইল)"
echo "ফোনে: সেটিংস → কনটেন্ট → ফাইল থেকে ইমপোর্ট → Download/bcs-packs থেকে ফাইল বাছুন।"
