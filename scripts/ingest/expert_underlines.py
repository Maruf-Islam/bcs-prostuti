"""Add <u>…</u> marks to Expert questions whose words are underlined in the PDF (idempotent).

  .venv-ingest/bin/python scripts/ingest/expert_underlines.py [--dry]
The PDF page comes from the id (expert-chNN-PPPP-NN); the question may run onto the next page.
A run is marked only where it lines up with the question text together with its neighbouring words.
"""
import difflib, glob, json, re, sys, unicodedata
sys.path.insert(0, __file__.rsplit("/", 1)[0])
import pymupdf
from underlines import underlined_runs

PDF = "English/Expert- Job English (E-Book).pdf"
# checked by eye on the page image: underline the detector can't place (no matching context on the line)
MANUAL = {"expert-ch14-0223-90": "little."}


def norm(t):
    t = unicodedata.normalize("NFC", t).lower()
    t = t.replace("’", "'").replace("‘", "'").replace("“", '"').replace("”", '"')
    return re.sub(r"^[^\w]+|[^\w]+$", "", t)


def tokens(text):
    return [(m.start(), m.end(), norm(m.group())) for m in re.finditer(r"\S+", text)]


def mark(question, lines, says=False):
    """lines: [(line_text, [runs])] -> question with <u> tags, or None.
    says = the question itself mentions underlining -> less context needed."""
    qt_all = tokens(question)
    keep = [i for i, t in enumerate(qt_all) if t[2]]  # lone punctuation doesn't take part in matching
    qn = [qt_all[i][2] for i in keep]
    hit = set()
    for text, runs in lines:
        lw = [w for w in (norm(x) for x in text.split()) if w]
        # which line words are underlined (runs are in order)
        flags = [False] * len(lw)
        pos = 0
        for run in runs:
            rw = [w for w in (norm(x) for x in run.split()) if w]
            for s in range(pos, len(lw) - len(rw) + 1):
                if lw[s:s + len(rw)] == rw:
                    for k in range(s, s + len(rw)):
                        flags[k] = True
                    pos = s + len(rw)
                    break
        sm = difflib.SequenceMatcher(None, lw, qn, autojunk=False)
        for a, b, size in sm.get_matching_blocks():
            if size == 0:
                continue
            blk = range(a, a + size)
            und = [k for k in blk if flags[k] and lw[k]]
            if not und:
                continue
            plain = size - len(und)
            # need context: at least 2 non-underlined matched words, or the whole block is a 3+ word line
            if plain >= 2 or (size >= 3 and size == len([w for w in lw if w])) or (says and plain >= 1):
                for k in und:
                    hit.add(keep[b + (k - a)])
    if not hit:
        return None
    out, last = [], 0
    for i, (s, e, _) in enumerate(qt_all):
        if i in hit:
            out.append(question[last:s]); out.append("<u>" + question[s:e] + "</u>"); last = e
    out.append(question[last:])
    res = "".join(out)
    return re.sub(r"</u>(\s+)<u>", r"\1", res)


def main():
    dry = "--dry" in sys.argv
    doc = pymupdf.open(PDF)
    cache = {}
    def page(p):
        if p not in cache:
            cache[p] = underlined_runs(doc[p - 1]) if 1 <= p <= len(doc) else []
        return cache[p]
    total = 0; mention = 0; mention_hit = 0; missing = []
    for f in sorted(glob.glob("content/questions/expert-job-english/ch*.json")):
        d = json.load(open(f, encoding="utf-8"))
        changed = False
        for q in d.get("questions", []):
            m = re.match(r"expert-ch\w+-(\d{4})-", q["id"])
            says = re.search(r"underline|bold|italic", q["question"], re.I)
            mention += bool(says)
            if "<u>" in q["question"] or any("<u>" in o for o in q["options"]):
                mention_hit += bool(says); continue
            if not m:
                continue
            p = int(m.group(1))
            lines = page(p) + page(p + 1)
            new = mark(q["question"], lines, bool(says))
            if q["id"] in MANUAL:
                w = MANUAL[q["id"]]; new = q["question"].replace(w, f"<u>{w}</u>", 1)
            # options: only when the question asks about underlined words (elsewhere the page's explanations
            # repeat option sentences with their own underlines)
            opts = [mark(o, lines) if says and len(o.split()) >= 3 else None for o in q["options"]]
            marks = {re.sub(r"\W", "", w).lower() for o in opts if o for w in re.findall(r"<u>(.*?)</u>", o)}
            if len(marks) == 1 and sum(1 for o in opts if o) >= 2:
                w = marks.pop()
                for k, o in enumerate(q["options"]):
                    if not opts[k]:
                        opts[k] = re.sub(rf"\b({w})\b", r"<u>\1</u>", o, count=1, flags=re.I) if re.search(rf"\b{w}\b", o, re.I) else None
            if new or any(opts):
                total += 1; mention_hit += bool(says)
                if new: q["question"] = new
                for k, o in enumerate(opts):
                    if o:
                        if q["answer"] == q["options"][k]: q["answer"] = o
                        q["options"][k] = o
                if dry: print(q["id"], "|", q["question"], "|", " / ".join(q["options"]), "|", q["answer"])
                changed = True
            elif says:
                missing.append(f"{q['id']} | {q['question']}")
        if changed and not dry:
            with open(f, "w", encoding="utf-8") as fh:
                json.dump(d, fh, ensure_ascii=False, indent=1); fh.write("\n")
    print(f"marked {total}; questions mentioning underline: {mention}, marked {mention_hit}", file=sys.stderr)
    for x in missing: print("NO MARK:", x, file=sys.stderr)


if __name__ == "__main__":
    main()
