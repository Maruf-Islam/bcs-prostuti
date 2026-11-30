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
    t = re.sub(r"^.{0,30}?(কমন\s*)?প্রশ্ন\s*:\s*", "", t).strip(" :-")
    nums = [int(n) for n in BCS_RE.findall(t)]
    if nums:
        names = ", ".join(str(n).translate(BN) for n in nums)
        return f"{names}তম বিসিএস" + (" (লিখিত)" if re.search(r"written|লিখিত", t, re.I) else ""), max(nums)
    return t.translate(BN), None


def nfc(s):
    s = re.sub(r"[\ufffd\ue000-\uf8ff]", "", s)  # replacement chars / symbol-font glyphs from the PDF itself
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

    EXAM_HINT = re.compile(r"\d|BCS|বিসিএস|ব্যাংক|Bank|বিঃ|ইউনিট|PSC|পিএসসি|অধিদপ্তর|অধিদফতর|মন্ত্রণালয়|পরীক্ষা|পরীÿা|নিবন্ধন|কর্মকর্তা|NSI|সহকারী|শিক্ষক|শিÿক")

    def flush():
        nonlocal cur, section
        if not cur:
            return
        lines = cur["lines"]
        # options/answer end at the first line containing "Ans:"; explanation starts at "ব্যাখ্যা:"
        ans_i = next((i for i, l in enumerate(lines) if re.search(r"Ans\s*:", l)), None)
        exp_i = next((i for i, l in enumerate(lines) if "ব্যাখ্যা:" in l), None)
        head = lines[: ans_i + 1] if ans_i is not None else lines
        expl = " ".join(lines[exp_i:]).split("ব্যাখ্যা:", 1)[1] if exp_i is not None and (ans_i is None or exp_i > ans_i) else ""
        body = " ".join(head)
        if exp_i is not None and ans_i is not None and exp_i <= ans_i and "ব্যাখ্যা:" in body:
            body, expl = body.split("ব্যাখ্যা:", 1)
        m_ans = re.search(r"Ans\s*:\s*([a-dA-D])", body)
        multi = re.search(r"Ans\s*:\s*[a-dA-D]\s*/\s*[a-dA-D]", body)
        body = re.sub(r"Ans\s*:\s*\S*", " ", body)
        # bracket groups: the last one that looks like an exam reference is the tag; others are translations
        groups = list(re.finditer(r"\[([^\[\]]*)\]|\[([^\[\]]*)$", body))
        tag = None
        BOOKREF = re.compile(r"TOEFL|BARRON|Source|Oxford|Cambridge|P-\s*\d", re.I)
        cands = [(g, (g.group(1) if g.group(1) is not None else g.group(2)) or "") for g in groups]
        cands = [(g, inner) for g, inner in cands if EXAM_HINT.search(inner)]
        exams = [c for c in cands if not BOOKREF.search(c[1])]
        if exams or cands:
            g, inner = (exams or cands)[-1]
            tag = (g, inner.strip())
        bare = re.search(r"(\d{2}\s*(?:th|st|nd|rd)\s*BCS(?:\s*\d{4})?)\s*\[\s*\]", body)
        if tag:
            body_wo = body[: tag[0].start()] + " ¦ " + body[tag[0].end():]
            tag_text = tag[1]
        elif bare:
            body_wo = body[: bare.start()] + " ¦ " + body[bare.end():]
            tag_text = bare.group(1)
        else:
            body_wo, tag_text = body, None
        body_wo = re.sub(r"\[([^\[\]]*)\]", r"(\1)", body_wo)
        opt_re = r"\bA\s+(.+?)\s+B\s+(.+?)\s+C\s+(.+?)\s+D\s+(.+?)\s*$"
        cut = body_wo.find("¦")
        m_opt = re.search(opt_re, body_wo[cut + 1:]) if cut >= 0 else None
        start = cut + 1 + m_opt.start() if m_opt else None
        if not m_opt:
            lead = re.match(r"^\s*\d+\.\s*(A\s)?", body_wo)
            off = lead.end() if lead else 0
            m_opt = re.search(opt_re, body_wo[off:])
            start = off + m_opt.start() if m_opt else None
        opts = [o.replace("¦", " ") for o in m_opt.groups()] if m_opt else None
        if opts and not tag_text:
            md = re.match(r"^(.*?)\s+[-–]\s+([\u0980-\u09ff].*)$", opts[3])
            if md and EXAM_HINT.search(md.group(2)):
                opts[3], tag_text = md.group(1), md.group(2)
        if not m_opt and cut >= 0:
            after = re.sub(r"(\s+[A-D])+\s*$", "", body_wo[cut + 1:]).replace("¦", " ").split()
            after = [w for w in after if w not in ("A", "B", "C", "D")]
            if len(after) == 4:
                opts = after
                start = cut
        qtext = body_wo[:start] if start is not None else body_wo
        qtext = re.sub(r"^\s*\d+\.\s*", "", qtext.replace("¦", " "))
        if not tag_text and section:
            tag_text = section
        ok = opts is not None and m_ans is not None and not multi
        if ok:
            opts = [nfc(o) for o in opts]
            ans = opts["abcd".index(m_ans.group(1).lower())]
            ok = len(set(opts)) == 4 and all(opts) and nfc(qtext) != "" and max(len(o) for o in opts) < 120 \
                and not re.search(r"[\[\]¦\ue000-\uf8ff]", nfc(qtext) + "".join(opts)) and len(nfc(qtext)) >= 12
        if not ok:
            problems.append(f"p{cur['page']} Q{cur['n']}: {nfc(' '.join(cur['lines']))[:200]}")
        else:
            src, bcs = exam_source(nfc(tag_text)) if tag_text else ("", None)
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
            while any(x["id"] == item["id"] for x in questions):  # numbering restarts within a page
                item["id"] += "b"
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
        if re.match(r"^\s*(Topic\s*-?\s*\d+|Tips\s*:|Attention\s*:|মাথায় রাখুন|নোট\s*:)", line):
            flush()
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
