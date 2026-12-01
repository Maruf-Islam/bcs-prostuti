#!/usr/bin/env python3
"""Build content/questions/bcs/<exam>.json from scripts/ingest/bcs/<module>.py.  Usage: build.py bcs50"""
import importlib, json, os, sys, unicodedata
HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.abspath(os.path.join(HERE, "../../.."))
sys.path.insert(0, HERE)
cfg = json.load(open(os.path.join(ROOT, "content/config.json")))
NAMES = {s["id"]: s["name"] for s in cfg["subjects"]}
L = "কখগঘ"
# one topic list per subject across all sources: English topics use the Expert book's chapter names
ALIAS = {
    "Gender (Noun & Pronoun)": "Gender", "Substitution / Single Words": "Substitution", "Clause (Kinds & Identifications)": "Clause",
    "Narration / Speech": "Narration", "Verb (in details)": "Verb", "Non-finite Verb": "Verb",
    "Vocabulary / Synonym & Antonym": "Vocabulary", "Number (Singular & Plural)": "Number",
}
n = lambda s: unicodedata.normalize("NFC", s)
def main(modname):
    m = importlib.import_module(modname)
    # Q rows: (no, subject, topic, question, options, answerLetter, ref[, explanation])
    rows = [(r[:7], "high", r[7] if len(r) > 7 else "") for r in m.Q] + [((k,) + v[:6], "low", v[6]) for k, v in getattr(m, "LOW", {}).items()]
    book = getattr(m, "BOOK", "অগ্রদূত Recent Job Solution")
    nums = [r[0][0] for r in rows]
    assert len(nums) == len(set(nums)), "duplicate question numbers"
    out = []
    for (no, subj, topic, q, opts, ans, ref), conf, expl in sorted(rows, key=lambda x: x[0][0]):
        assert len(opts) == 4 and ans in L, (no, opts, ans)
        out.append({"id": f"{modname}-{no:03d}", "subject": NAMES[subj], "topic": n(ALIAS.get(topic, topic)), "question": n(q),
                    "options": [n(o) for o in opts], "answer": n(opts[L.index(ans)]), "explanation": n(expl),
                    "source": m.EXAM, "bcs": m.BCS, "answerSource": n(ref) if ref else f"{m.EXAM} প্রশ্ন ও সমাধান ({book})",
                    "confidence": conf})
    # answers Maruf verified in the app (scripts/apply_corrections.py)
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
    os.makedirs(os.path.join(ROOT, "content/questions/bcs"), exist_ok=True)
    path = os.path.join(ROOT, f"content/questions/bcs/{modname}.json")
    json.dump({"schema": "bcs-content/1", "pack": modname, "questions": out}, open(path, "w"), ensure_ascii=False, indent=1)
    from collections import Counter
    print(len(out), "questions;", Counter(q["subject"] for q in out))
main(sys.argv[1])
# a question already in the bank is kept once, with this exam added to its source
import subprocess; subprocess.run([sys.executable, os.path.join(ROOT, "scripts/dedupe.py")], check=True)
