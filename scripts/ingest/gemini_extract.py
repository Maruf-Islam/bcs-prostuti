#!/usr/bin/env python3
"""Extract MCQs from scanned PDF pages with Gemini → a `bcs-content/1` question file.

Run with the ingest venv:  .venv-ingest/bin/python scripts/ingest/gemini_extract.py …
  "<pdf>" --first N --last M --out content/questions/<book>/<file>.json --pack <name> --source "<exam>" --book "<book>"
  [--bcs 44] [--id-prefix bcs44] [--split-halves] [--general-only] [--batch 2] [--delay 4] [--model gemini-3.8-flash]
  [--max-px 3000] [--no-log] [--exam-map map.json]
  --list-models            list the Flash models this key can use (auth check)

- GEMINI_API_KEY comes from <repo>/.env (python-dotenv). The key is never printed.
- Pages are rendered (PyMuPDF, 200 dpi, longest side capped at --max-px) to content/_work/gemini/<pack>/pages/.
  --split-halves: landscape pages (2-page spreads, e.g. Petrobangla) are cut into left/right halves; portrait pages stay whole.
- Each batch of --batch PDF pages is one Gemini call (structured JSON output). The raw answer is checkpointed to
  content/_work/gemini/<pack>/batch_<first>_<last>.json; re-running reuses every checkpoint (delete one to redo it).
- --source "auto": each question's own printed exam tag becomes its source (bcs parsed from "NNতম বিসিএস"),
  falling back to --book.
- Post-processing: NFC, option-prefix stripping (ক. / a) / (A) …), answer matched to its option (letter or loose match),
  duplicate options made distinct, ids <id-prefix>-<subject-id>-NNN (counted per subject in page order — keep the
  same --first/--last for a pack or the numbers shift), low items get "সন্দেহ: … —" at the start of explanation.
- --exam-map FILE (with --source map): {"exams":[{"pages":[225,233],"source":"পেট্রোবাংলা: …"}]} — each question's
  source comes from the book page Gemini reads off the page (field book_page); unreadable → the previous question's.
  --source heading: each exam's title box → a short exam name (format like --heading-example), carried forward to
  the following pages until the next title box (books where exams follow one another, e.g. Eminent BCIC).
  An entry with "skip": true (already transcribed exams) drops its questions; so does an unmapped page before any hit.
- Unless --no-log: low items → content/REVIEW.md, one summary row → content/INGEST_LOG.md.
Afterwards ALWAYS: scripts/validate.py --fix-nfc <out> && scripts/dedupe.py, and spot-check against the page images.
"""
import argparse
import datetime
import json
import os
import pathlib
import random
import re
import sys
import time
import unicodedata
from typing import Literal

ROOT = pathlib.Path(__file__).resolve().parents[2]
CONTENT = ROOT / "content"
WORK = CONTENT / "_work" / "gemini"
# gemini-2.5-flash is listed but returns 404 "no longer available to new users" (Dec 2026); newest Flash that works:
DEFAULT_MODEL = "gemini-3.8-flash"
BN_DIGITS = str.maketrans("0123456789", "০১২৩৪৫৬৭৮৯")
CONFIG = json.loads((CONTENT / "config.json").read_text(encoding="utf-8"))
SUBJECTS = [(s["id"], s["name"]) for s in CONFIG["subjects"]]
SUBJECT_ID = {name: sid for sid, name in SUBJECTS}


def bn(n):
    return str(n).translate(BN_DIGITS)


def nfc(obj):
    if isinstance(obj, str):
        return unicodedata.normalize("NFC", obj)
    if isinstance(obj, list):
        return [nfc(v) for v in obj]
    if isinstance(obj, dict):
        return {k: nfc(v) for k, v in obj.items()}
    return obj


# ---------------------------------------------------------------- Gemini client

def client():
    from dotenv import load_dotenv
    from google import genai

    load_dotenv(ROOT / ".env")
    key = os.environ.get("GEMINI_API_KEY", "").strip()
    if not key:
        sys.exit("GEMINI_API_KEY নেই — repo-র .env ফাইলে GEMINI_API_KEY=… লিখুন")
    from google.genai import types
    # 5 minutes per request: an overloaded model sometimes never answers (a run once hung 40+ min on one page)
    return genai.Client(api_key=key, http_options=types.HttpOptions(timeout=300_000))


def list_models():
    c = client()
    n = 0
    for m in c.models.list():
        name = m.name or ""
        if "flash" not in name.lower():
            continue
        actions = ",".join(getattr(m, "supported_actions", None) or [])
        if actions and "generateContent" not in actions:
            continue
        print(f"{name.removeprefix('models/'):40} {m.display_name or ''}")
        n += 1
    print(f"\n{n}টি Flash মডেল — চাবি কাজ করছে।")


# ---------------------------------------------------------------- response schema

def schema_models():
    from pydantic import BaseModel, Field

    SubjectName = Literal[tuple(name for _, name in SUBJECTS)]  # type: ignore[valid-type]

    class Question(BaseModel):
        page: int = Field(description="PDF page number printed in the image label, e.g. 'PDF page 12'")
        number: str = Field(description="question number as printed, '' if none")
        book_page: str = Field(description="the book's own page number printed on this page/half (header or footer), '' if not visible")
        exam_heading: str = Field(description="short Bangla exam name from an exam title box printed ABOVE this question on these pages, '' if none")
        exam_tag: str = Field(description="exam name printed next to this question (e.g. '৪৪তম বিসিএস', 'ঢা.বি. ২০১৯'), '' if none")
        question: str
        options: list[str] = Field(description="option texts in printed order, WITHOUT the letter labels")
        answer: str = Field(description="the correct option text copied exactly from options; '' if the source gives no answer")
        explanation: str = Field(description="2-3 line Bangla explanation")
        subject: SubjectName  # type: ignore[valid-type]
        topic: str
        confidence: Literal["high", "low"]
        doubt: str = Field(description="short Bangla note on why it is low; '' when high")

    class Skipped(BaseModel):
        page: int
        number: str
        reason: str

    class Extraction(BaseModel):
        questions: list[Question]
        skipped: list[Skipped]

    return Extraction


def existing_topics():
    topics = {name: {} for _, name in SUBJECTS}
    for f in sorted((CONTENT / "questions").rglob("*.json")):
        try:
            d = json.loads(f.read_text(encoding="utf-8"))
        except (json.JSONDecodeError, UnicodeDecodeError):
            continue
        for q in d.get("questions", []) if isinstance(d, dict) else []:
            if q.get("subject") in topics and q.get("topic"):
                topics[q["subject"]][q["topic"]] = topics[q["subject"]].get(q["topic"], 0) + 1
    return {s: sorted(t, key=lambda k: -t[k]) for s, t in topics.items()}


def system_prompt(a):
    hints = "\n".join(f"- {s}: " + " | ".join(t) for s, t in existing_topics().items() if t)
    general = (
        "\n- SKIP (list in `skipped`) professional / post-specific questions: accounting, finance-accounting, engineering, "
        "technical subjects of a special post or special BCS. Keep only the 10 general BCS preliminary subjects."
        if a.general_only else ""
    )
    return f"""You transcribe multiple-choice questions (MCQs) from scanned Bangladeshi job-exam question banks into JSON
for a study app. Accuracy matters more than anything: the user studies from what you write.

Source book: {a.book}. Exam: {a.source if a.source not in ('auto', 'map', 'heading') else '(printed in the page headings / next to each question)'}.
Every image is labelled with its PDF page number; put that number in `page`.

TRANSCRIPTION RULES
- Transcribe ONLY questions that are printed in the images. Never invent, complete or merge questions.
- Copy the question and options exactly as printed (original Bangla spelling, English case and punctuation).
  Remove only the option labels (ক/খ/গ/ঘ, a/b/c/d, A–E, (১) …) and the question number.
- Words underlined in the scan (usually English words in "find the error / meaning of the underlined word" questions):
  wrap them in <u>…</u> in question / options; the `answer` must then be exactly the same string as its option.
- `answer` = the option the SOURCE marks correct (answer key, "উত্তর: ক", "Ans: b", tick, bold, margin box),
  copied exactly from `options`. Use the source's answer even if you think it is wrong (then set low + doubt).
- SPELLING IS SACRED: reproduce every word letter by letter as PRINTED, including the book's spelling mistakes and
  non-standard spellings (e.g. keep শারিরীক, ধারনা, গবেষনা, উচু, সম্প্রসারন, ইলেক্ট্রিক exactly so). Never "fix",
  modernise or standardise spelling, hasanta, chandrabindu or conjuncts. Look closely at vowel signs (া ি ী ে ৈ ো ৌ)
  and at similar letters (এ/অ, ন/ণ, স/শ/ষ, ৪/8) — a wrong vowel sign changes the answer. In `explanation` you may use
  standard spelling.
- Pages often have TWO COLUMNS: read the left column top to bottom, then the right column. A question that starts at the
  bottom of the left column usually continues at the top of the right column of the same page.
- `explanation`: 2-3 short lines in Bangla. If the book prints a ব্যাখ্যা/explanation, condense it faithfully.
  Otherwise write a brief, factual Bangla explanation of why the answer is right. No guessing; no current-affairs claims
  you are unsure of.
- `subject`: exactly one of the 10 names in the schema. `topic`: reuse one of the existing topics below whenever one
  fits (same spelling); create a new short topic only if none fits.
- `exam_heading`: when an exam's title box (organisation, post, exam date) is printed on these pages ABOVE the question,
  write a short Bangla exam name for every question under it: organisation short name + post + year, e.g.
  "{a.heading_example}". Questions with no title box above them on these pages: ''.
- `book_page`: the book's own page number printed on that page or half (usually in a corner of the header/footer).
- `exam_tag`: an exam name printed beside an individual question (e.g. [৪৪তম বিসিএস], [জবি ক ২০১৮]), else ''.

CONFIDENCE
Set "low" and write a short Bangla `doubt` when: the scan is unclear / words are hidden by a watermark or cut off; the
answer is not printed (answer ''); two options look correct; no option is correct; there is a misprint; the source's
answer contradicts a well-known fact; or the question is time-sensitive ("বর্তমান…") with an old answer. Otherwise "high".

SKIP (list in `skipped` with a reason, do not put in `questions`)
- questions that need a figure, diagram, table image or graph to be answered;
- written / non-MCQ questions; fragments at the top of the first image that continue a question from an earlier page.
  A question cut off at the bottom of the LAST image: transcribe what is visible, set low, doubt "পরের পৃষ্ঠায় চলে গেছে".{general}

EXISTING TOPICS (subject: topics, most used first)
{hints}
"""


# ---------------------------------------------------------------- rendering

def render(a, pages):
    """Return {pdf_page: [png paths]} — renders only images that don't exist yet."""
    import pymupdf

    out = WORK / a.pack / "pages"
    out.mkdir(parents=True, exist_ok=True)
    doc = pymupdf.open(a.pdf)
    if pages[-1] > doc.page_count:
        sys.exit(f"PDF-এ {doc.page_count} পৃষ্ঠা, --last {pages[-1]} বেশি")
    result = {}
    for p in pages:
        page = doc[p - 1]
        r = page.rect
        spread = a.split_halves and r.width > r.height
        names = [out / f"p-{p:03d}-L.png", out / f"p-{p:03d}-R.png"] if spread else [out / f"p-{p:03d}.png"]
        if not all(n.exists() for n in names):
            zoom = min(a.dpi / 72, a.max_px / (max(r.width / 2, r.height) if spread else max(r.width, r.height)))
            mat = pymupdf.Matrix(zoom, zoom)
            if spread:
                ov = r.width * 0.01  # 1% overlap so nothing at the gutter is lost
                halves = [pymupdf.Rect(r.x0, r.y0, r.x0 + r.width / 2 + ov, r.y1),
                          pymupdf.Rect(r.x0 + r.width / 2 - ov, r.y0, r.x1, r.y1)]
                for n, clip in zip(names, halves):
                    page.get_pixmap(matrix=mat, clip=clip).save(n)
            else:
                page.get_pixmap(matrix=mat).save(names[0])
        result[p] = names
    return result


# ---------------------------------------------------------------- calling Gemini

def call_gemini(c, a, sys_prompt, images, Extraction):
    from google.genai import errors, types

    parts = []
    for page, path in images:
        side = {"L": " (left half)", "R": " (right half)"}.get(path.stem[-1], "")
        parts.append(types.Part.from_text(text=f"PDF page {page}{side}:"))
        parts.append(types.Part.from_bytes(data=path.read_bytes(), mime_type="image/png"))
    parts.append(types.Part.from_text(text="Transcribe every MCQ in these images following the rules."))
    cfg = types.GenerateContentConfig(
        system_instruction=sys_prompt,
        response_mime_type="application/json",
        response_schema=Extraction,
        # no temperature override: Google advises keeping Gemini 3's default (low values can make it loop)
        media_resolution=types.MediaResolution.MEDIA_RESOLUTION_HIGH,  # small Bangla vowel signs need it
        max_output_tokens=65536,
    )
    for attempt in range(8):
        try:
            resp = c.models.generate_content(model=a.model, contents=[types.Content(role="user", parts=parts)], config=cfg)
        except Exception as e:
            if not isinstance(e, errors.APIError):
                # network timeout / dropped connection: retry like a 503
                if attempt == 7 or not any(w in type(e).__name__.lower() + str(e).lower() for w in ("timeout", "timed out", "connect", "remoteprotocol", "readerror")):
                    raise
                wait = min(180, a.delay * 2 ** attempt + random.uniform(0, 3))
                print(f"    {type(e).__name__}: {wait:.0f} সেকেন্ড পরে আবার চেষ্টা ({attempt + 1}/7)", flush=True)
                time.sleep(wait)
                continue
            code = getattr(e, "code", None)
            if code == 404:
                sys.exit(f"মডেল '{a.model}' এই চাবিতে পাওয়া যাচ্ছে না — --list-models দেখে --model দিন")
            retry = code in (429, 500, 502, 503, 504) or "RESOURCE_EXHAUSTED" in str(e) or "rate" in str(e).lower()
            if not retry or attempt == 7:
                raise
            wait = min(180, a.delay * 2 ** attempt + random.uniform(0, 3))
            print(f"    Gemini {code}: {wait:.0f} সেকেন্ড পরে আবার চেষ্টা ({attempt + 1}/7)", flush=True)
            time.sleep(wait)
            continue
        finish = str(resp.candidates[0].finish_reason) if resp.candidates else "NONE"
        data = resp.parsed.model_dump() if resp.parsed is not None else None
        if data is None:
            try:
                data = Extraction.model_validate_json(resp.text or "").model_dump()
            except Exception:
                data = None
        if data is not None:
            usage = resp.usage_metadata
            return data, {"finish": finish, "in": getattr(usage, "prompt_token_count", None),
                          "out": getattr(usage, "candidates_token_count", None)}
        if "MAX_TOKENS" in finish:
            sys.exit("উত্তর max_output_tokens-এ কেটে গেছে — --batch 1 দিয়ে আবার চালান")
        wait = a.delay * 2 ** attempt
        print(f"    JSON পড়া গেল না (finish={finish}); {wait:.0f} সেকেন্ড পরে আবার", flush=True)
        time.sleep(wait)
    sys.exit("Gemini বারবার ব্যর্থ — পরে আবার চালান (checkpoint থেকে চলবে)")


def extract(a, page_images):
    work = WORK / a.pack
    pages = sorted(page_images)
    batches = [pages[i:i + a.batch] for i in range(0, len(pages), a.batch)]
    c = Extraction = sys_prompt = None
    raw = []
    for b in batches:
        ck = work / f"batch_{b[0]:03d}_{b[-1]:03d}.json"
        if ck.exists():
            data = json.loads(ck.read_text(encoding="utf-8"))
            print(f"  পৃ. {b[0]}–{b[-1]}: checkpoint ({len(data['questions'])}টি প্রশ্ন)")
            raw.append(data)
            continue
        if c is None:
            c, Extraction, sys_prompt = client(), schema_models(), system_prompt(a)
        elif a.delay:
            time.sleep(a.delay)
        images = [(p, path) for p in b for path in page_images[p]]
        t0 = time.time()
        data, meta = call_gemini(c, a, sys_prompt, images, Extraction)
        data = nfc(data)
        data["meta"] = {"model": a.model, "pages": [b[0], b[-1]], "at": datetime.datetime.now().isoformat(timespec="seconds"),
                        "seconds": round(time.time() - t0, 1), **meta}
        ck.write_text(json.dumps(data, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
        print(f"  পৃ. {b[0]}–{b[-1]}: {len(data['questions'])}টি প্রশ্ন, {len(data['skipped'])}টি বাদ "
              f"({data['meta']['seconds']} s, tokens {meta['in']}→{meta['out']})", flush=True)
        raw.append(data)
    return raw


# ---------------------------------------------------------------- post-processing

PREFIX = re.compile(r"^\s*(?:\(\s*[A-Ea-eক-ঙ১-৫1-5]\s*\)|[A-Ea-eক-ঙ১-৫1-5]\s*[.)।:]|\[\s*[A-Ea-eক-ঙ]\s*\])\s*")
LETTERS = ["কa", "খb", "গc", "ঘd", "ঙe"]
TAGS = re.compile(r"</?u>")


def loose(s):
    return re.sub(r"[\s.,;:!?'\"‘’“”()।-]+", "", TAGS.sub("", s)).lower()


def strip_prefixes(opts):
    """Strip option labels only when EVERY option carries one (so a real option like 'a.m.' is never cut)."""
    if opts and all(PREFIX.match(o) for o in opts):
        return [PREFIX.sub("", o, count=1).strip() for o in opts], True
    return [o.strip() for o in opts], False


KEY = re.compile(r"\s*(?:উ\s*[.:]|উত্তর\s*[.:]?|Ans(?:wer)?\s*[.:]?)\s*\(?([A-Ea-eক-ঙ])\)?\s*$")


def drop_answer_key(opts):
    """The printed answer key ('উ. ক', 'Ans: b') sometimes leaks in as an extra option or the end of the last one."""
    out, key = [], None
    for o in opts:
        m = KEY.search(o)
        if m:
            key = m.group(1)
            o = o[:m.start()].strip()
        if o:
            out.append(o)
    return out, key


def fix_answer(ans, opts):
    """Return (answer, problem). The answer must be one of opts exactly."""
    ans = ans.strip()
    if not ans:
        return "", "বইয়ে উত্তর পাওয়া যায়নি"
    if ans in opts:
        return ans, None
    cand = PREFIX.sub("", ans, count=1).strip()
    if cand in opts:
        return cand, None
    letter = re.fullmatch(r"\(?\s*([A-Ea-eক-ঙ])\s*\)?[.)]?", ans)
    if letter:
        ch = letter.group(1).lower()
        for i, pair in enumerate(LETTERS):
            if ch in pair and i < len(opts):
                return opts[i], None
    for target in (ans, cand):
        hits = [o for o in opts if loose(o) == loose(target)]
        if len(hits) == 1:
            return hits[0], None
    return ans, "উত্তর অপশনের সাথে মেলেনি"


BN2EN = str.maketrans("০১২৩৪৫৬৭৮৯", "0123456789")


def map_source(a, q):
    """--exam-map: book page printed on the scan → exam name; unreadable page → the previous question's exam."""
    m = re.search(r"\d+", (q.get("book_page") or "").translate(BN2EN))
    if m:
        n = int(m.group())
        for e in a.exam_map:
            if e["pages"][0] <= n <= e["pages"][1]:
                a.last_mapped = None if e.get("skip") else e["source"]
                return a.last_mapped
    return getattr(a, "last_mapped", None)  # None = an exam marked "skip" (or nothing mapped yet)


def answer_source(a, q):
    m = re.search(r"\d+", (q.get("book_page") or "").translate(BN2EN))
    if a.source == "map" and m:
        return f"{a.book}, পৃ. {bn(m.group())} (পিডিএফ পৃ. {bn(q.get('page', '?'))})"
    return f"{a.book}, পিডিএফ পৃ. {bn(q.get('page', '?'))}"


def postprocess(a, raw):
    items, skipped = [], []
    for data in raw:
        for q in data["questions"]:
            items.append(q)
        skipped += data.get("skipped", [])
    items.sort(key=lambda q: q.get("page", 0))  # stable: keeps the model's order within a page
    counters, out, lows = {}, [], []
    for q in items:
        q = nfc(q)
        problems = []
        if q.get("doubt", "").strip() and q.get("confidence") == "low":
            problems.append(q["doubt"].strip().rstrip("।"))
        opts, key = drop_answer_key(q.get("options", []))
        if key and not q.get("answer", "").strip():
            q["answer"] = key
        opts, _ = strip_prefixes(opts)
        opts = [o for o in opts if o]
        if len(opts) < 2:
            skipped.append({"page": q.get("page"), "number": q.get("number", ""), "reason": "অপশন নেই (MCQ নয়)"})
            continue
        seen = {}
        for i, o in enumerate(opts):
            if o in seen:
                seen[o] += 1
                opts[i] = f"{o} ({bn(seen[o])})"
                problems.append("একই অপশন একাধিকবার ছাপা")
            else:
                seen[o] = 1
        ans, prob = fix_answer(q.get("answer", ""), opts)
        if prob:
            problems.append(prob)
            if ans and ans not in opts:  # keep the book's text visible in the note, answer must be an option
                problems[-1] += f" (বইয়ের উত্তর: {ans})"
            ans = opts[0]
            problems[-1] += " — আপাতত প্রথম অপশন বসানো, অ্যাপে ঠিক করুন"
        subject = q["subject"] if q.get("subject") in SUBJECT_ID else None
        if subject is None:
            problems.append(f"বিষয় চেনা যায়নি ({q.get('subject')})")
            subject = SUBJECTS[0][1]
        sid = SUBJECT_ID[subject]
        counters[sid] = counters.get(sid, 0) + 1
        qid = f"{a.id_prefix}-{sid}-{counters[sid]:03d}"
        tag = q.get("exam_tag", "").strip()
        if a.source == "heading":
            h = (q.get("exam_heading") or "").strip()
            if h:
                a.last_heading = h
            source, bcs = getattr(a, "last_heading", None) or a.book, a.bcs
        elif a.source == "map":
            source, bcs = map_source(a, q), a.bcs
            if source is None:
                skipped.append({"page": q.get("page"), "number": q.get("number", ""), "reason": "exam-map: বাদ দেওয়া পরীক্ষা / অজানা পৃষ্ঠা"})
                counters[sid] -= 1
                continue
        elif a.source == "auto":
            source = tag or a.book
            m = re.search(r"([০-৯0-9]+)\s*তম\s*বিসিএস", tag)
            bcs = int(m.group(1).translate(str.maketrans("০১২৩৪৫৬৭৮৯", "0123456789"))) if m else a.bcs
        else:
            source, bcs = a.source, a.bcs
        low = q.get("confidence") == "low" or bool(problems)
        expl = q.get("explanation", "").strip()
        if low:
            note = "; ".join(dict.fromkeys(problems)) or "যাচাই প্রয়োজন"
            expl = f"সন্দেহ: {note} — {expl}" if expl else f"সন্দেহ: {note}"
        rec = {
            "id": qid, "subject": subject, "topic": q.get("topic", "").strip() or "বিবিধ", "chapterId": None,
            "question": q["question"].strip(), "options": opts, "answer": ans, "explanation": expl,
            "source": source, "bcs": bcs, "answerSource": answer_source(a, q),
            "confidence": "low" if low else "high",
        }
        out.append(nfc(rec))
        if low:
            lows.append((rec, q.get("page"), note))
    return out, lows, skipped


# ---------------------------------------------------------------- logs

def log_review(a, out_path, lows):
    if not lows:
        return
    review = CONTENT / "REVIEW.md"
    text = review.read_text(encoding="utf-8")
    rel = out_path.relative_to(CONTENT) if out_path.is_relative_to(CONTENT) else out_path
    rows = [f"| ☐ | {rel} | {r['id']} | {r['source']}: {note}। low। (Gemini) | "
            f"{a.book} পিডিএফ পৃ. {bn(page)} |"
            for r, page, note in lows if f"| {r['id']} |" not in text]
    if rows:
        review.write_text(text.rstrip("\n") + "\n" + "\n".join(rows) + "\n", encoding="utf-8")


def log_ingest(a, out_path, out, lows, skipped):
    log = CONTENT / "INGEST_LOG.md"
    text = log.read_text(encoding="utf-8")
    head = "## Gemini extraction (scripts/ingest/gemini_extract.py)"
    if head not in text:
        text = text.rstrip("\n") + f"\n\n{head}\n| date | pdf | pages | file | questions | low | skipped | model |\n|---|---|---|---|---|---|---|---|\n"
    rel = out_path.relative_to(ROOT) if out_path.is_relative_to(ROOT) else out_path
    reasons = "; ".join(f"{s.get('page')}/{s.get('number') or '?'}: {s.get('reason')}" for s in skipped[:8])
    row = (f"| {datetime.date.today()} | {pathlib.Path(a.pdf).name} | {a.first}–{a.last} | {rel} | {len(out)} | {len(lows)} | "
           f"{len(skipped)}{' (' + reasons + ')' if reasons else ''} | {a.model} |")
    same = f" | {a.first}–{a.last} | {rel} | "
    lines = [ln for ln in text.rstrip("\n").split("\n") if same not in ln]  # a re-run replaces its own row
    i = lines.index(head) + 1
    while i < len(lines) and not lines[i].startswith("|"):
        i += 1
    while i < len(lines) and lines[i].startswith("|"):  # end of the Gemini table, wherever the section sits
        i += 1
    lines.insert(i, row)
    log.write_text("\n".join(lines) + "\n", encoding="utf-8")


# ---------------------------------------------------------------- main

def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("pdf", nargs="?")
    ap.add_argument("--first", type=int)
    ap.add_argument("--last", type=int)
    ap.add_argument("--out")
    ap.add_argument("--pack")
    ap.add_argument("--source", help='exam name for every question, or "auto" = the tag printed beside each question')
    ap.add_argument("--book")
    ap.add_argument("--bcs", type=int)
    ap.add_argument("--id-prefix")
    ap.add_argument("--split-halves", action="store_true")
    ap.add_argument("--general-only", action="store_true")
    ap.add_argument("--batch", type=int, default=2)
    ap.add_argument("--delay", type=float, default=4)
    ap.add_argument("--model", default=DEFAULT_MODEL)
    ap.add_argument("--dpi", type=int, default=200)
    ap.add_argument("--max-px", type=int, default=3000)
    ap.add_argument("--list-models", action="store_true")
    ap.add_argument("--no-log", action="store_true", help="don't touch content/REVIEW.md or content/INGEST_LOG.md")
    ap.add_argument("--heading-example", default="বিসিআইসি সহকারী ব্যবস্থাপক (প্রশাসন) ২০২২",
                    help="--source heading: example of the short exam name Gemini writes from each exam's title box")
    ap.add_argument("--exam-map", help='JSON {"exams":[{"pages":[first,last],"source":"…"}]} (book pages), use with --source map')
    a = ap.parse_args()
    a.exam_map = json.loads(pathlib.Path(a.exam_map).read_text(encoding="utf-8"))["exams"] if a.exam_map else []
    if a.source == "map" and not a.exam_map:
        ap.error("--source map দরকার --exam-map")

    if a.list_models:
        list_models()
        return
    missing = [k for k in ("pdf", "first", "last", "out", "pack", "source", "book") if getattr(a, k) in (None, "")]
    if missing:
        ap.error("দরকার: " + ", ".join("--" + m if m != "pdf" else "<pdf>" for m in missing))
    if not re.fullmatch(r"[A-Za-z0-9_.-]+", a.pack):
        ap.error("--pack: শুধু a-z 0-9 _ . -")
    if not 1 <= a.first <= a.last or a.batch < 1:
        ap.error("--first/--last/--batch ঠিক নেই")
    a.id_prefix = a.id_prefix or a.pack

    pages = list(range(a.first, a.last + 1))
    print(f"{pathlib.Path(a.pdf).name}: পৃ. {a.first}–{a.last} → {a.out}  (model {a.model}, batch {a.batch})")
    page_images = render(a, pages)
    raw = extract(a, page_images)
    out, lows, skipped = postprocess(a, raw)

    out_path = pathlib.Path(a.out)
    out_path = (out_path if out_path.is_absolute() else pathlib.Path.cwd() / out_path).resolve()
    out_path.parent.mkdir(parents=True, exist_ok=True)
    doc = {"schema": "bcs-content/1", "pack": a.pack, "questions": out}
    out_path.write_text(json.dumps(doc, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    if not a.no_log:
        log_review(a, out_path, lows)
        log_ingest(a, out_path, out, lows, skipped)

    by_subject = {}
    for q in out:
        by_subject[q["subject"]] = by_subject.get(q["subject"], 0) + 1
    print(f"\n{len(out)}টি প্রশ্ন ({len(out) - len(lows)} high, {len(lows)} low), {len(skipped)}টি বাদ → {out_path}")
    for s, n in by_subject.items():
        print(f"  {s}: {n}")
    for s in skipped:
        print(f"  বাদ: পৃ. {s.get('page')} প্রশ্ন {s.get('number') or '?'} — {s.get('reason')}")
    print("এরপর: scripts/validate.py --fix-nfc <out> && scripts/dedupe.py (আর পৃষ্ঠার ছবির সাথে কয়েকটি মিলিয়ে দেখুন)")


if __name__ == "__main__":
    main()
