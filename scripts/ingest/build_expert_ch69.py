#!/usr/bin/env python3
"""Rebuild content/questions/expert-job-english/ch69-bcs-35-43.json (Expert- Job English ch.69:
35th–43rd BCS preliminary English questions, printed pp. 1103–1119 = PDF pp. 1111–1127)."""
import json, os, re, subprocess, sys
HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.dirname(os.path.dirname(HERE))
sys.path.insert(0, HERE)
from fixes_expert_ch69 import FIXES, SKIP, UNDERLINED, CLEAN  # noqa: E402
from parse_mcq import topic_of, exam_source, nfc, BN  # noqa: E402

PDF = os.path.join(ROOT, "English/Expert- Job English (E-Book).pdf")
BOOK = "Expert- Job English (মো. আব্দুল আলীম)"
WORK = os.path.join(ROOT, "content/_work/expert"); os.makedirs(WORK, exist_ok=True)
parsed = subprocess.run([sys.executable, os.path.join(HERE, "parse_mcq.py"), PDF, "1111", "1127", "8", "expert-bcs", BOOK, "--cols", "1"],
                        capture_output=True, text=True, check=True)
base = json.loads(parsed.stdout)["questions"]
txt = subprocess.run([sys.executable, os.path.join(HERE, "extract_pdf.py"), PDF, "1111", "1127", "--cols", "1"], capture_output=True, text=True, check=True).stdout
pages = re.split(r"=== p(\d+) ===\n", txt); pg = {int(pages[i]): pages[i + 1].splitlines() for i in range(1, len(pages), 2)}

fixed_ids = {f"expert-bcs-{p:04d}-{n:02d}" for (p, n) in list(FIXES) + list(SKIP)}
qs = [q for q in base if q["id"] not in fixed_ids]
for (p, n), fx in FIXES.items():
    opts, letter = fx[0], fx[1]
    lines = pg[p]; i = next(k for k, x in enumerate(lines) if re.match(rf"^\s*{n}\.\s", x))
    blk = []
    for x in lines[i:i + 14]:
        if blk and (re.match(r"^\s*\d+\.\s", x) or re.match(r"^\s*\d{2}\s*(th|st|nd|rd)\s*BCS", x)):
            break
        blk.append(x)
    body = " ".join(blk)
    tag = re.search(r"\[([^\]]*BCS[^\]]*)\]", body) or re.search(r"(\d{2}\s*(?:th|st|nd|rd)\s*BCS[^\[]*)", body)
    q = fx[2] if len(fx) > 2 else re.sub(r"^\s*\d+\.\s*", "", body.split(tag.group(0))[0] if tag else blk[0])
    q = q.split("[")[0] if len(fx) <= 2 else q
    if (p, n) == (1119, 25):
        q = q + " " + blk[1]
    expl = body.split("ব্যাখ্যা:", 1)[1] if "ব্যাখ্যা:" in body else ""
    if tag:
        src, bcs = exam_source(tag.group(1))
    else:  # fall back to the nearest "NN th BCS" heading above the question
        heads = [l for l in lines[:i] if re.search(r"\d{2}\s*(th|st|nd|rd)\s*BCS", l)] or \
                [l for pp in sorted(pg) if pp < p for l in pg[pp] if re.search(r"\d{2}\s*(th|st|nd|rd)\s*BCS", l)]
        src, bcs = exam_source(heads[-1])
    qs.append({"id": f"expert-bcs-{p:04d}-{n:02d}", "subject": "English Language & Literature", "topic": topic_of(q),
               "question": nfc(q), "options": opts, "answer": opts["abcd".index(letter)], "explanation": nfc(expl),
               "source": src, "bcs": bcs, "answerSource": f"{BOOK}, পৃ. {str(p - 8).translate(BN)}", "confidence": "high"})
for q in qs:
    p, n = int(q["id"].split("-")[2]), int(q["id"].split("-")[3])
    if (p, n) in CLEAN:
        q["question"] = CLEAN[(p, n)]
    if (p, n) in UNDERLINED:
        q["question"] = f"{q['question']} [দাগ দেওয়া: {UNDERLINED[(p, n)]}]"
qs.sort(key=lambda x: x["id"])
outdir = os.path.join(ROOT, "content/questions/expert-job-english"); os.makedirs(outdir, exist_ok=True)
json.dump({"schema": "bcs-content/1", "pack": "expert-job-english-ch69", "questions": qs},
          open(os.path.join(outdir, "ch69-bcs-35-43.json"), "w"), ensure_ascii=False, indent=1)
print(f"{len(qs)} questions ({len(FIXES)} hand-fixed, {len(SKIP)} skipped → REVIEW.md)")
