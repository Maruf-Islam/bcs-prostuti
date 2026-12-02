#!/usr/bin/env python3
"""idioms_data.py → content/memo/idioms-vm.json (memo topic 'idioms'; order = book order, 20/day in the weekly routine).
item = idiom, answer = Bangla meaning, extra = English meaning + example. Usage: python3 scripts/ingest/idioms/build_idioms.py"""
import json, os, sys, unicodedata
HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.abspath(os.path.join(HERE, "../../.."))
sys.path.insert(0, HERE)
from idioms_data import IDIOMS
n = lambda s: unicodedata.normalize("NFC", s)
rows = []
for i, (no, idiom, bn, en, ex, src) in enumerate(IDIOMS, 1):
    extra = " · ".join(x for x in (en, ("Ex: " + ex) if ex else "") if x)
    rows.append({"id": f"idiom-vm-{no}", "topic": "idioms", "order": i, "item": n(idiom), "answer": n(bn), "extra": n(extra),
                 "sourcePage": n(src), "confidence": "high", "sample": False})
assert len({r["id"] for r in rows}) == len(rows), "duplicate idiom numbers"
json.dump({"schema": "bcs-content/1", "pack": "idioms-vm", "memoItems": rows},
          open(os.path.join(ROOT, "content/memo/idioms-vm.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print(len(rows), "idioms")
