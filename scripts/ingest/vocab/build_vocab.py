#!/usr/bin/env python3
"""content/_work/vocab/wordsmart_en.json (parse_wordsmart.py) + bn_meanings.py → content/vocab/wordsmart.json.
Exports the alphabetical prefix of words whose Bangla meaning is known (the routine serves 5/day in this order), so new
batches only append at the end. Usage: python3 scripts/ingest/vocab/build_vocab.py"""
import json, os, sys, unicodedata
HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.abspath(os.path.join(HERE, "../../.."))
sys.path.insert(0, HERE)
from bn_meanings import BN
n = lambda s: unicodedata.normalize("NFC", s)
words = json.load(open(os.path.join(ROOT, "content/_work/vocab/wordsmart_en.json")))
out = []
for r in words:
    bn = BN.get(r["word"].lower())
    if not bn:
        break
    w = r["word"]
    out.append({"id": "ws-" + w.lower().replace(" ", "-"), "word": w[0].upper() + w[1:], "meaning_bn": n(bn), "synonyms": [], "antonyms": [],
                "order": r["order"], "definition": r["definition"], "example": r["example"], "pronunciation": r["pron"],
                "source": "Word Smart " + ("I" if r["book"] == "WS1" else "II") + f", p. {r['page']}"})
json.dump({"schema": "bcs-content/1", "pack": "vocab-wordsmart", "vocab": out},
          open(os.path.join(ROOT, "content/vocab/wordsmart.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
nxt = words[len(out)] if len(out) < len(words) else None
print(len(out), "words exported; next needed:", nxt and (nxt["word"], nxt["book"], nxt["page"]))
