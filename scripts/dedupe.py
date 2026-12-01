#!/usr/bin/env python3
"""Keep every repeated question ONCE in the question bank, with all the exams it appeared in (user rule, 2026-12-02).

Same question = same question text and the same set of options (ignoring <u> tags, spaces, punctuation, quote style,
Bangla/Latin digits, case and option order). The kept copy ("primary") gets
  - source  = every exam joined by " · "  (e.g. "৪৪তম বিসিএস · ৩৮তম বিসিএস"; the app matches each part on its own)
  - bcs     = its own BCS number, else the highest BCS number of the copies
  - explanation = the longest one among the copies (unless the primary is doubtful, then its own note stays)
If the copies disagree on the answer, the primary becomes confidence "low" with the books' answers in the explanation.
The removed copies are kept in full in content/questions/merged.json ("mergedQuestions": [{id, into, question, …}]) so that
(1) the app deletes them from the phone and moves a fix the user made on a copy to the primary, and
(2) re-running after an exam's build.py rewrote its file (copies back, primary's source reset) gives the same result.

Primary = first by folder priority (bcs, petrobangla, bcic, ovizatri-atm, expert-job-english, others), then id.
Usage: scripts/dedupe.py [--check]   (--check: exit 1 if anything would change; nothing is written)"""
import glob, json, os, re, sys, unicodedata
from collections import defaultdict

ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
QDIR = os.path.join(ROOT, "content/questions")
MERGED = os.path.join(QDIR, "merged.json")
SEP = " · "
PRIORITY = ["bcs", "petrobangla", "bcic", "ovizatri-atm", "expert-job-english"]
BN = str.maketrans("০১২৩৪৫৬৭৮৯", "0123456789")
PUNCT = re.compile(r"[\s‌‍'\"‘’“”`.,;:!?()\[\]{}\-–—_/|।৷…]+")
BCS_NO = re.compile(r"([০-৯0-9]+)তম বিসিএস")
DOUBT = " — সন্দেহ: বইভেদে উত্তর ভিন্ন: "


def norm(s):
    s = unicodedata.normalize("NFC", s)
    return PUNCT.sub("", re.sub(r"</?u>", "", s).translate(BN).lower())


def key(q):
    return norm(q["question"]), tuple(sorted(norm(o) for o in q.get("options", [])))


def parts(source):
    return [p.strip() for p in source.split(SEP) if p.strip()]


def join_sources(items):
    out = []
    for p in items:
        if p not in out:
            out.append(p)
    # "৪২তম বিসিএস" is redundant next to "৪২তম বিসিএস (বিশেষ)"
    return SEP.join(p for p in out if not any(o != p and o.startswith(p) for o in out))


def rank(path, qid):
    folder = os.path.relpath(path, QDIR).split(os.sep)[0]
    return (PRIORITY.index(folder) if folder in PRIORITY else len(PRIORITY), qid)


def main():
    check = "--check" in sys.argv
    files = {}
    for f in sorted(glob.glob(os.path.join(QDIR, "**/*.json"), recursive=True)):
        if os.path.abspath(f) == MERGED or "/_" in os.path.relpath(f, ROOT):
            continue
        d = json.load(open(f, encoding="utf-8"))
        if d.get("questions"):
            files[f] = d
    old = json.load(open(MERGED, encoding="utf-8"))["mergedQuestions"] if os.path.exists(MERGED) else []

    in_files = {q["id"] for d in files.values() for q in d["questions"]}
    groups = defaultdict(list)
    for f, d in files.items():
        for q in d["questions"]:
            if q.get("options"):
                groups[key(q)].append((f, q))
    # copies removed earlier (kept in full in merged.json) count again, so a rebuilt exam file gives the same result
    for m in old:
        if m["id"] not in in_files and m.get("question"):
            q = {k: v for k, v in m.items() if k != "into"}
            groups[key(q)].append((None, q))

    merged, drop = {}, defaultdict(set)   # dup id -> record (the full removed question + into); file -> ids to remove
    primaries = {}                         # primary id -> (file, q, copies)
    for copies in groups.values():
        real = sorted([c for c in copies if c[0]], key=lambda c: rank(c[0], c[1]["id"]))
        if not real or len(copies) < 2:
            continue
        pf, pq = real[0]
        rest = real[1:] + [c for c in copies if not c[0]]
        primaries[pq["id"]] = (pf, pq, rest)
        for f, q in rest:
            merged[q["id"]] = {**q, "into": pq["id"]}
            if f:
                drop[f].add(q["id"])

    changed = 0
    for pid, (pf, pq, copies) in primaries.items():
        before = json.dumps(pq, ensure_ascii=False, sort_keys=True)
        srcs = parts(pq["source"]) + [p for _, q in copies for p in parts(q["source"])]
        pq["source"] = join_sources(srcs)
        if pq.get("bcs") is None:
            nums = [int(n.translate(BN)) for n in BCS_NO.findall(pq["source"])]
            if nums:
                pq["bcs"] = max(nums)
        if pq.get("confidence") != "low":
            best = max([pq] + [q for _, q in copies], key=lambda q: len(q.get("explanation", "")))
            pq["explanation"] = best.get("explanation", "")
        answers = {}
        for f, q in [(pf, pq)] + copies:
            answers.setdefault(norm(q["answer"]), (q["answer"], q.get("answerSource") or q["source"]))
        if len(answers) > 1 and DOUBT not in pq.get("explanation", ""):
            pq["confidence"] = "low"
            pq["explanation"] = (pq.get("explanation", "") + DOUBT +
                                 "; ".join(f"{src}: '{a}'" for a, src in answers.values()) + " — যাচাই করে সঠিক অপশনে চাপ দিন।").lstrip(" —")
        changed += before != json.dumps(pq, ensure_ascii=False, sort_keys=True)

    removed = 0
    for f, ids in drop.items():
        d = files[f]
        n = len(d["questions"])
        d["questions"] = [q for q in d["questions"] if q["id"] not in ids]
        removed += n - len(d["questions"])
    record = sorted(merged.values(), key=lambda m: m["id"])
    record_changed = record != sorted(old, key=lambda m: m["id"])
    print(f"{len(primaries)} questions kept once, {removed} copies removed now, {len(record)} merged in total"
          f"{'' if not changed else f', {changed} kept questions updated'}")
    if check:
        sys.exit(1 if (removed or changed or record_changed) else 0)
    touched = set(drop) | {pf for pf, _, _ in primaries.values()}
    for f in touched:
        json.dump(files[f], open(f, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    if record_changed or not os.path.exists(MERGED):
        json.dump({"schema": "bcs-content/1", "pack": "merged-questions",
                   "_comment": "Repeated questions kept once (scripts/dedupe.py); the app deletes these ids.",
                   "mergedQuestions": record}, open(MERGED, "w", encoding="utf-8"), ensure_ascii=False, indent=1)


main()
