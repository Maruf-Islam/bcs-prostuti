#!/usr/bin/env python3
"""Build content/questions/petrobangla/<module>.json from scripts/ingest/petro/<module>.py.  Usage: build.py pb01_bapex_2023

Module format (Eminent "বিদ্যুৎ, জ্বালানি ও খনিজ সম্পদ মন্ত্রণালয় জব সলিউশন"):
  EXAM  = source text, must start with "পেট্রোবাংলা" so the exam-body filter finds it
  BOOK  = book name for answerSource;  PAGES = {question no: book page} optional (default first page)
  Q     = [(no, subjectKey, topic, question, [A, B, C, D(, E)], answerLetter A–E, explanation)]
  LOW   = {no: (subjectKey, topic, question, options, answerLetter, explanation, doubtNote)}
  SKIPPED = {no: reason}   (figure questions, professional/technical subject questions)
Every question carries an explanation (the user wants it shown after every tap)."""
import importlib, json, os, sys, unicodedata
HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.abspath(os.path.join(HERE, "../../.."))
sys.path.insert(0, HERE)
cfg = json.load(open(os.path.join(ROOT, "content/config.json")))
NAMES = {s["id"]: s["name"] for s in cfg["subjects"]}
L = "ABCDE"
n = lambda s: unicodedata.normalize("NFC", s)


def main(modname):
    m = importlib.import_module(modname)
    rows = [(r[:6], "high", r[6], "") for r in m.Q] + [((k,) + v[:5], "low", v[5], v[6]) for k, v in getattr(m, "LOW", {}).items()]
    nums = [r[0][0] for r in rows]
    assert len(nums) == len(set(nums)), "duplicate question numbers"
    assert not set(nums) & set(getattr(m, "SKIPPED", {})), "question both kept and skipped"
    pages = getattr(m, "PAGES", {})
    out = []
    for (no, subj, topic, q, opts, ans), conf, expl, doubt in sorted(rows, key=lambda x: x[0][0]):
        assert len(opts) in (4, 5) and ans in L[:len(opts)], (no, opts, ans)
        assert expl.strip(), f"Q{no}: explanation missing"
        page = pages.get(no, m.PAGE)
        text = expl if not doubt else f"{expl} — সন্দেহ: {doubt}"
        out.append({"id": f"{modname}-{no:03d}", "subject": NAMES[subj], "topic": n(topic), "question": n(q),
                    "options": [n(o) for o in opts], "answer": n(opts[L.index(ans)]), "explanation": n(text),
                    "source": n(m.EXAM), "bcs": None, "answerSource": n(f"{m.BOOK}, পৃ. {page}"),
                    "confidence": conf})
    uc_path = os.path.join(ROOT, "scripts/ingest/user_corrections.json")
    uc = json.load(open(uc_path)) if os.path.exists(uc_path) else {}
    for q in out:
        fix = uc.get(q["id"])
        if not fix:
            continue
        fix = {"answer": fix} if isinstance(fix, str) else fix
        opts = fix.get("options") or q["options"]
        if fix["answer"] in opts:
            q["question"] = fix.get("question") or q["question"]
            q["options"], q["answer"], q["confidence"] = opts, fix["answer"], "high"
            q["explanation"] = (q["explanation"] + " (উত্তর অ্যাপে যাচাই করে সংশোধিত)").strip()
    os.makedirs(os.path.join(ROOT, "content/questions/petrobangla"), exist_ok=True)
    path = os.path.join(ROOT, f"content/questions/petrobangla/{modname}.json")
    json.dump({"schema": "bcs-content/1", "pack": modname, "questions": out}, open(path, "w"), ensure_ascii=False, indent=1)
    from collections import Counter
    print(len(out), "questions,", sum(q["confidence"] == "low" for q in out), "low,", len(getattr(m, "SKIPPED", {})), "skipped;",
          dict(Counter(q["subject"] for q in out)))


main(sys.argv[1])
# a question already in the bank is kept once, with this exam added to its source
import subprocess; subprocess.run([sys.executable, os.path.join(ROOT, "scripts/dedupe.py")], check=True)
