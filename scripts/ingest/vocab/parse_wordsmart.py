#!/usr/bin/env python3
"""Word Smart 1 + 2 (Vocabulary/*.pdf, Word exports) → content/_work/vocab/wordsmart_en.json.
The English columns (word, pronunciation, definition, example) come from the text layer by x-position. The Bangla column's
text layer is garbled (broken font mapping), so Bangla meanings are read from page images and kept in bn_meanings.py.
Each row records its book + page so the Bangla can be looked up on the image.
Run with the PyMuPDF venv: .venv-ingest/bin/python scripts/ingest/vocab/parse_wordsmart.py"""
import json, os, re
import fitz

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "../../.."))
BOOKS = [
    # file, label, column x-boundaries: word | pron | def | bangla | example ; row-start test
    ("Vocabulary/WordSmart1_Complete_850Words.pdf", "WS1", dict(word=(30, 118), pron=(118, 190), defn=(190, 288), bn=(288, 384), ex=(384, 600))),
    ("Vocabulary/Word_Smart_2_Complete.pdf", "WS2", dict(num=(30, 60), word=(60, 150), defn=(150, 284), bn=(284, 400), ex=(400, 600))),
]


def col_of(x, cols):
    for k, (a, b) in cols.items():
        if a <= x < b:
            return k
    return None


def parse(path, label, cols):
    rows = []
    doc = fitz.open(os.path.join(ROOT, path))
    for pno, page in enumerate(doc, 1):
        words = sorted(page.get_text("words"), key=lambda w: (round(w[1]), w[0]))
        # skip the page header (everything above the column header line containing "Example")
        top = max((w[1] for w in words if w[4] == "Example" and w[1] < 130), default=0) + 8
        cur = None
        for x0, y0, x1, y1, t, *_ in words:
            if y0 < top or y0 > 815:
                continue
            c = col_of(x0, cols)
            if c is None:
                continue
            start = (label == "WS1" and c == "word" and x0 < 50 and re.match(r"^[A-Z][a-z]", t)) or \
                    (label == "WS2" and c == "num" and t.isdigit())
            if start:
                cur = {"book": label, "page": pno, "y": y0, "word": [], "pron": [], "defn": [], "bn": [], "ex": []}
                rows.append(cur)
                if label == "WS2":
                    continue
            if cur is None:
                continue
            if label == "WS2" and c == "word":
                # first line = word, second line(s) = pronunciation
                (cur["word"] if abs(y0 - cur["y"]) < 4 else cur["pron"]).append(t)
            else:
                cur[c if c != "num" else "word"].append(t)
    out = []
    for r in rows:
        word = " ".join(r["word"]).strip()
        if not word:
            continue
        out.append({"word": word, "pron": " ".join(r["pron"]).replace("- ", "-"), "definition": " ".join(r["defn"]),
                    "example": " ".join(r["ex"]).replace("- ", "-") if label == "WS1" else " ".join(r["ex"]),
                    "book": r["book"], "page": r["page"]})
    return out


def main():
    allw = {}
    for path, label, cols in BOOKS:
        rows = parse(path, label, cols)
        print(label, len(rows), "rows")
        for r in rows:
            k = r["word"].lower()
            if k in allw:
                allw[k].setdefault("also", []).append(f'{r["book"]} p{r["page"]}')
                if not allw[k]["example"] and r["example"]:
                    allw[k]["example"] = r["example"]
            else:
                allw[k] = r
    merged = sorted(allw.values(), key=lambda r: r["word"].lower())
    for i, r in enumerate(merged, 1):
        r["order"] = i
    os.makedirs(os.path.join(ROOT, "content/_work/vocab"), exist_ok=True)
    json.dump(merged, open(os.path.join(ROOT, "content/_work/vocab/wordsmart_en.json"), "w"), ensure_ascii=False, indent=1)
    print(len(merged), "unique words (alphabetical)")


main()
