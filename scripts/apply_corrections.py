#!/usr/bin/env python3
"""Fold the answers Maruf verified in the app ("সংশোধন প্রয়োজন") back into the content files.

  scripts/backup.sh                                   # phone -> backups/backup-<time>.json
  python3 scripts/apply_corrections.py backups/backup-<time>.json

kv["corrections"] = {questionId: {answer, at}}. The ids are saved to scripts/ingest/user_corrections.json
(scripts/ingest/bcs/build.py applies them on every rebuild) and written into content/questions/**.json now:
answer = the verified option, confidence = "high", explanation gets a "উত্তর যাচাই করা হয়েছে" note.
"""
import glob, json, os, sys
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
STORE = os.path.join(ROOT, "scripts/ingest/user_corrections.json")
NOTE = "(উত্তর অ্যাপে যাচাই করে সংশোধিত)"


def load_store():
    return json.load(open(STORE, encoding="utf-8")) if os.path.exists(STORE) else {}


def apply(q, fix):
    """fix = answer text (old format) or {answer, question?, options?}."""
    if isinstance(fix, str):
        fix = {"answer": fix}
    opts = fix.get("options") or q.get("options", [])
    ans = fix["answer"]
    if opts and ans not in opts:
        return False
    if fix.get("question"):
        q["question"] = fix["question"]
    q["options"] = opts
    q["answer"] = ans
    q["confidence"] = "high"
    if NOTE not in q.get("explanation", ""):
        q["explanation"] = (q.get("explanation", "") + " " + NOTE).strip()
    return True


def main(backup):
    b = json.load(open(backup, encoding="utf-8"))
    kv = {e["key"]: e["value"] for e in b.get("kv", [])}
    got = {k: {x: v[x] for x in ("answer", "question", "options") if v.get(x)} for k, v in json.loads(kv.get("corrections", "{}")).items()}
    store = load_store(); store.update(got)
    json.dump(store, open(STORE, "w", encoding="utf-8"), ensure_ascii=False, indent=1, sort_keys=True)
    done = 0
    for f in glob.glob(os.path.join(ROOT, "content/questions/**/*.json"), recursive=True):
        d = json.load(open(f, encoding="utf-8"))
        if "questions" not in d:
            continue
        hit = False
        for q in d["questions"]:
            if q.get("id") in store and apply(q, store[q["id"]]):
                hit = True; done += 1
        if hit:
            with open(f, "w", encoding="utf-8") as fh:
                json.dump(d, fh, ensure_ascii=False, indent=1); fh.write("\n")
    print(f"{len(got)} corrections in backup, {len(store)} stored, {done} applied to content files")


if __name__ == "__main__":
    main(sys.argv[1])
