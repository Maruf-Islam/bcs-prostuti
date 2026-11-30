#!/usr/bin/env python3
"""Parse "N. question [exam] / A.. B.. C.. D.. Ans:x / ব্যাখ্যা: …" MCQ text (Expert- Job English layout)
into bcs-content/1 questions.

Usage: parse_mcq.py <book.pdf> <pdfFirst> <pdfLast> <printedOffset> <idPrefix> <bookName> [--cols 1|2] > out.json
Questions the parser can't read cleanly (options not found, answer letter missing) are written to stderr so
they can be fixed by hand; nothing is guessed.
"""
import json
import os
import re
import subprocess
import sys
import unicodedata

HERE = os.path.dirname(__file__)
BN = str.maketrans("0123456789", "০১২৩৪৫৬৭৮৯")
EN = str.maketrans("০১২৩৪৫৬৭৮৯", "0123456789")
SUBJECT = "English Language & Literature"

TOPIC_RULES = [
    (r"synonym|closest in meaning|similar in meaning|nearest meaning", "Synonym"),
    (r"antonym|opposite", "Antonym"),
    (r"passive|active", "Voice"),
    (r"indirect|direct speech|narration|reported", "Narration"),
    (r"idiom|proverb|phrase .* means|the phrase", "Idioms & Phrases"),
    (r"spell", "Correct Spelling"),
    (r"one word|single word|substitut", "One-word Substitution"),
    (r"analog|pair of a relationship|similar to that of", "Analogy"),
    (r"correct sentence|correct form|error|incorrect", "Sentence Correction"),
    (r"underline[d]? word (is|acts)|parts? of speech|is a/an|can be used as a (verb|noun)|determiner", "Parts of Speech"),
    (r"preposition|appropriate word|fill in|---|blank", "Sentence Completion"),
    (r"underline[d]? (word|phrase) means|means-|meaning of", "Vocabulary"),
    (r"tense|verb form|right form", "Right Form of Verb"),
]


def topic_of(q: str) -> str:
    low = q.lower()
    for pat, t in TOPIC_RULES:
        if re.search(pat, low):
            return t
    return "English Grammar"


BCS_RE = re.compile(r"\b(\d{2})\s*(?:\d?\s*(?:th|st|nd|rd))?\s*BCS", re.I)


def exam_source(tag: str):
    """'35 th BCS' -> ('৩৫তম বিসিএস', 35); several BCS -> ('১৮, ৩২, ৩৮তম বিসিএস', 38); other tags kept."""
    t = re.sub(r"\s+", " ", tag).strip()
    nums = [int(n) for n in BCS_RE.findall(t)]
    if nums:
        names = ", ".join(str(n).translate(BN) for n in nums)
        return f"{names}তম বিসিএস", max(nums)
    return t.translate(BN), None


def nfc(s):
    return unicodedata.normalize("NFC", re.sub(r"\s+", " ", s)).strip()


def main():
    pdf, first, last, offset, prefix, book = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), int(sys.argv[4]), sys.argv[5], sys.argv[6]
    cols = sys.argv[sys.argv.index("--cols") + 1] if "--cols" in sys.argv else "1"
    raw = subprocess.run([sys.executable, os.path.join(HERE, "extract_pdf.py"), pdf, str(first), str(last), "--cols", cols],
                         capture_output=True, text=True, check=True).stdout
    questions, problems = [], []
    page = first
    cur = None
    section = None

    def flush():
        nonlocal cur, section
        if not cur:
            return
        body = " ".join(cur["lines"])
        m_ans = re.search(r"Ans\s*:\s*([a-dA-D])", body)
        tag = re.search(r"\[([^\]]*(?:BCS|বিসিএস|ব্যাংক|Bank|বিঃ|ইউনিট|PSC|পিএসসি|অধিদপ্তর|মন্ত্রণালয়)[^\]]*)\]", body) \
            or re.search(r"(\d{2}\s*(?:th|st|nd|rd)\s*BCS(?:\s*\d{4})?)\s*\[\s*\]", body)
        multi = re.search(r"Ans\s*:\s*[a-dA-D]\s*/\s*[a-dA-D]", body)
        expl = ""
        if "ব্যাখ্যা:" in body:
            body, expl = body.split("ব্যাখ্যা:", 1)
        body_wo = re.sub(r"Ans\s*:\s*[a-dA-D]", " ", body)
        if tag:
            body_wo = body_wo.replace(tag.group(0), " ")
        # options: "A xxx B yyy C zzz D www" possibly with labels separated (two-line layout)
        # options start after the exam tag (a question may itself begin with "A …")
        cut = body.find(tag.group(0)) if tag and tag.group(0) in body else 0
        opt_re = r"\bA\s+(.+?)\s+B\s+(.+?)\s+C\s+(.+?)\s+D\s+(.+?)\s*$"
        start = None
        m_opt = re.search(opt_re, body_wo[cut:]) if cut > 0 else None
        if m_opt:
            start = cut + m_opt.start()
        else:
            # tag after the options, or no tag: skip the question number and a leading article "A "
            lead = re.match(r"^\s*\d+\.\s*(A\s)?", body_wo)
            off = lead.end() if lead else 0
            m_opt = re.search(opt_re, body_wo[off:])
            if m_opt:
                start = off + m_opt.start()
        opts = list(m_opt.groups()) if m_opt else None
        qtext = body_wo[:start] if m_opt else body_wo
        if not m_opt and tag:
            # labels printed after the options ("had have might would Ans:a A B C D"): accept only 4 one-word options
            after = re.sub(r"(\s+[A-D])+\s*$", "", body_wo.split(tag.group(0))[-1] if tag.group(0) in body_wo else body_wo[body_wo.find(tag.group(0)) + len(tag.group(0)):])
            raw_after = body.split(tag.group(0), 1)[1] if tag.group(0) in body else ""
            raw_after = re.sub(r"Ans\s*:.*$", "", raw_after).strip()
            words = raw_after.split()
            if len(words) == 4:
                opts = words
                qtext = body.split(tag.group(0), 1)[0]
        qtext = re.sub(r"^\s*\d+\.\s*", "", qtext)
        if not tag and section:
            tag = re.match(r"(.*)", section)
        ok = opts is not None and m_ans is not None and not multi
        if ok:
            opts = [nfc(o) for o in opts]
            ans = opts["abcd".index(m_ans.group(1).lower())]
            ok = len(set(opts)) == 4 and all(opts)
        if not ok:
            problems.append(f"p{cur['page']} Q{cur['n']}: {nfc(' '.join(cur['lines']))[:160]}")
        else:
            src, bcs = exam_source(tag.group(1)) if tag else ("", None)
            if not bcs and section:
                src, bcs = exam_source(section)
            q = nfc(qtext)
            item = {
                "id": f"{prefix}-{cur['page']:04d}-{cur['n']:02d}",
                "subject": SUBJECT,
                "topic": topic_of(q),
                "question": q,
                "options": opts,
                "answer": ans,
                "explanation": nfc(expl),
                "source": src,
                "answerSource": f"{book}, পৃ. {str(cur['page'] - offset).translate(BN)}",
                "confidence": "high",
            }
            if bcs:
                item["bcs"] = bcs
            questions.append(item)
        cur = None

    for line in raw.splitlines():
        mp = re.match(r"=== p(\d+) ===", line)
        if mp:
            page = int(mp.group(1))
            continue
        if re.search(r"Page no\.|Go to Index|01740-073569|^===00===", line):
            continue
        msec = re.match(r"^\s*(\d{2}\s*(?:th|st|nd|rd)\s*BCS)\b.*(?:Question|Preli|Exam)", line, re.I)
        if msec:
            flush()
            section = msec.group(1)
            continue
        mq = re.match(r"^\s*(\d{1,3})\.\s+\S", line)
        if mq:
            flush()
            cur = {"n": int(mq.group(1)), "page": page, "lines": [line]}
        elif cur:
            cur["lines"].append(line)
    flush()
    json.dump({"schema": "bcs-content/1", "pack": prefix, "questions": questions}, sys.stdout, ensure_ascii=False, indent=1)
    print(f"{len(questions)} questions, {len(problems)} need manual fixing", file=sys.stderr)
    for p in problems:
        print("  ✗ " + p, file=sys.stderr)


if __name__ == "__main__":
    main()
