#!/usr/bin/env python3
"""Validate every file in content/ (schemas in CLAUDE.md). Exit code 1 on any error.

Usage:
  scripts/validate.py              validate all of content/
  scripts/validate.py FILE...      validate only these files (config.json is always loaded for lookups)
  scripts/validate.py --fix-nfc    rewrite files whose text is not Unicode NFC
  scripts/validate.py --quiet      only print problems
Checks: schema/shape, required fields, unique ids across ALL files, known subjects/topics,
answer ∈ options, confidence high|low, page ranges, NFC normalisation, OCR artefacts (U+FFFD, U+25CC).
"""
import csv
import io
import json
import pathlib
import re
import sys
import unicodedata

ROOT = pathlib.Path(__file__).resolve().parent.parent
CONTENT = ROOT / "content"
SUBJECT_NAMES = [
    "বাংলা ভাষা ও সাহিত্য", "English Language & Literature", "বাংলাদেশ বিষয়াবলি", "আন্তর্জাতিক বিষয়াবলি",
    "ভূগোল, পরিবেশ ও দুর্যোগ ব্যবস্থাপনা", "সাধারণ বিজ্ঞান", "কম্পিউটার ও তথ্যপ্রযুক্তি", "গাণিতিক যুক্তি",
    "মানসিক দক্ষতা", "নৈতিকতা, মূল্যবোধ ও সুশাসন",
]
BAD_CHARS = {"�": "U+FFFD (replacement char)", "◌": "U+25CC (dotted circle — broken conjunct)"}

errors, warnings = [], []


def err(f, msg): errors.append(f"✗ {f}: {msg}")
def warn(f, msg): warnings.append(f"! {f}: {msg}")


def walk_strings(obj, path=""):
    if isinstance(obj, str):
        yield path, obj
    elif isinstance(obj, dict):
        for k, v in obj.items():
            yield from walk_strings(v, f"{path}.{k}" if path else k)
    elif isinstance(obj, list):
        for i, v in enumerate(obj):
            yield from walk_strings(v, f"{path}[{i}]")


def text_checks(f, data):
    bad_nfc = 0
    for p, s in walk_strings(data):
        if unicodedata.normalize("NFC", s) != s:
            bad_nfc += 1
        for ch, name in BAD_CHARS.items():
            if ch in s:
                err(f, f"{p}: {name}")
    if bad_nfc:
        err(f, f"{bad_nfc}টি লেখা NFC নয় (ঠিক করতে: scripts/validate.py --fix-nfc)")


def nfc_all(obj):
    if isinstance(obj, str):
        return unicodedata.normalize("NFC", obj)
    if isinstance(obj, list):
        return [nfc_all(v) for v in obj]
    if isinstance(obj, dict):
        return {k: nfc_all(v) for k, v in obj.items()}
    return obj


def need(f, obj, key, kind=str, where=""):
    v = obj.get(key)
    if v is None or (kind is str and (not isinstance(v, str) or not v.strip())):
        err(f, f"{where}: '{key}' ফাঁকা/নেই")
        return None
    if kind is not str and not isinstance(v, kind):
        err(f, f"{where}: '{key}' ভুল টাইপ ({type(v).__name__})")
        return None
    return v


def check_config(f, c):
    if not str(c.get("schema", "")).startswith("bcs-config"):
        err(f, "schema 'bcs-config/1' হওয়া উচিত")
    subs = c.get("subjects", [])
    ids = [s.get("id") for s in subs]
    if len(ids) != len(set(ids)):
        err(f, "subjects: id দুবার আছে")
    names = [s.get("name") for s in subs]
    if names != SUBJECT_NAMES:
        err(f, "subjects: নাম ভুল ক্রম/বানান — ওয়েব ভুল প্রশ্ন ব্যাংকের নামের সাথে হুবহু মিলতে হবে")
    total = sum(int(s.get("marks", 0)) for s in subs)
    if total != 200:
        warn(f, f"মোট নম্বর {total} (২০০ হওয়া উচিত)")
    for sid in c.get("flexibleSubjects", []) + [c.get("bangladeshSubject", "")]:
        if sid not in ids:
            err(f, f"অজানা subject id '{sid}'")
    for key in ("memoTopics", "grammarTopics"):
        tids = [t.get("id") for t in c.get(key, [])]
        if len(tids) != len(set(tids)):
            err(f, f"{key}: id দুবার আছে")
    for side in ("bangla", "english"):
        pids = [t.get("id") for t in c.get("literature", {}).get(side, [])]
        if len(pids) != len(set(pids)):
            err(f, f"literature.{side}: id দুবার আছে")
    for t in c.get("grammarTopics", []) + c.get("memoTopics", []):
        book = t.get("book")
        if book and not (ROOT / book).exists():
            warn(f, f"'{t['id']}': বই পাওয়া যায়নি: {book}")
    return {
        "subject_ids": set(ids),
        "subject_names": set(names),
        "memo_topics": {t["id"] for t in c.get("memoTopics", [])},
        "grammar_topics": {t["id"] for t in c.get("grammarTopics", [])},
        "lit": {side: {t["id"] for t in c.get("literature", {}).get(side, [])} for side in ("bangla", "english")},
    }


def check_topic_id(f, where, topic_id, cfg):
    # grammar:<id> | lit:bn:<id> | lit:en:<id> | memo:<id> | toc:<stream> (weekly routine reading streams)
    parts = topic_id.split(":")
    ok = (
        (parts[0] == "toc" and len(parts) == 2 and bool(re.fullmatch(r"[a-z-]+", parts[1])))
        or
        (parts[0] == "grammar" and len(parts) == 2 and parts[1] in cfg["grammar_topics"])
        or (parts[0] == "memo" and len(parts) == 2 and parts[1] in cfg["memo_topics"])
        or (parts[0] == "lit" and len(parts) == 3 and parts[1] == "bn" and parts[2] in cfg["lit"]["bangla"])
        or (parts[0] == "lit" and len(parts) == 3 and parts[1] == "en" and parts[2] in cfg["lit"]["english"])
    )
    if not ok:
        err(f, f"{where}: topicId '{topic_id}' config.json-এ নেই")


def check_content(f, d, cfg, seen):
    if not str(d.get("schema", "")).startswith("bcs-content"):
        err(f, "schema 'bcs-content/1' হওয়া উচিত")
        return
    counts = {}
    for i, ch in enumerate(d.get("chapters", [])):
        w = f"chapters[{i}]"
        cid = need(f, ch, "id", where=w)
        need(f, ch, "title", where=w)
        s = need(f, ch, "subject", where=w)
        if s and s not in cfg["subject_ids"] and s not in cfg["subject_names"]:
            err(f, f"{w}: অজানা subject '{s}'")
        ps, pe = ch.get("pageStart"), ch.get("pageEnd")
        if (ps is None) != (pe is None) or (ps is not None and pe < ps):
            err(f, f"{w}: pageStart/pageEnd ঠিক নেই")
        if ch.get("topicId"):
            check_topic_id(f, w, ch["topicId"], cfg)
        if cid:
            seen.setdefault(("chapter", cid), []).append(f)
    for i, m in enumerate(d.get("memoItems", [])):
        w = f"memoItems[{i}]"
        mid = need(f, m, "id", where=w)
        need(f, m, "item", where=w)
        need(f, m, "answer", where=w)
        t = need(f, m, "topic", where=w)
        if t and t not in cfg["memo_topics"]:
            err(f, f"{w}: topic '{t}' config.json-এর memoTopics-এ নেই")
        if m.get("confidence", "high") not in ("high", "low"):
            err(f, f"{w}: confidence high/low হতে হবে")
        if not m.get("sample") and not m.get("sourcePage"):
            warn(f, f"{w}: sourcePage নেই (বই + পৃষ্ঠা দিন)")
        if mid:
            seen.setdefault(("memo", mid), []).append(f)
    for i, v in enumerate(d.get("vocab", [])):
        w = f"vocab[{i}]"
        need(f, v, "word", where=w)
        need(f, v, "meaning_bn", where=w)
        for k in ("synonyms", "antonyms", "notes", "examples", "detail"):
            if not isinstance(v.get(k, []), list):
                err(f, f"{w}: {k} একটি তালিকা হওয়া উচিত")
    for i, q in enumerate(d.get("questions", [])):
        w = f"questions[{i}]"
        qid = need(f, q, "id", where=w)
        need(f, q, "question", where=w)
        ans = need(f, q, "answer", where=w)
        s = need(f, q, "subject", where=w)
        if s and s not in cfg["subject_names"]:
            err(f, f"{w}: subject হুবহু নাম হতে হবে (পেয়েছি '{s}')")
        opts = q.get("options", [])
        if opts and len(opts) not in (4, 5):
            warn(f, f"{w}: {len(opts)}টি অপশন (সাধারণত ৪টি, পেট্রোবাংলায় ৫টি)")
        if opts and ans and ans not in opts:
            err(f, f"{w}: answer অপশনের কোনোটার সাথে হুবহু মেলে না")
        if len(set(opts)) != len(opts):
            err(f, f"{w}: একই অপশন দুবার")
        if q.get("confidence", "high") not in ("high", "low"):
            err(f, f"{w}: confidence high/low হতে হবে")
        if not q.get("answerSource"):
            warn(f, f"{w}: answerSource নেই")
        if q.get("bcs") is not None and not isinstance(q["bcs"], int):
            err(f, f"{w}: bcs একটি সংখ্যা হওয়া উচিত")
        if qid:
            seen.setdefault(("question", qid), []).append(f)
    for k in ("chapters", "memoItems", "vocab", "questions"):
        if d.get(k):
            counts[k] = len(d[k])
    return counts


def check_routine(f, d, cfg):
    if not d.get("id") or not d.get("name"):
        err(f, "routine: id/name নেই")
    n = 0
    for w in d.get("weeks", []):
        for sid in w.get("subjects", []):
            if sid not in cfg["subject_ids"]:
                err(f, f"সপ্তাহ {w.get('week')}: অজানা subject '{sid}'")
        for day in w.get("days", []):
            n += 1
            if day.get("absDay") != n:
                err(f, f"সপ্তাহ {w.get('week')} Day {day.get('day')}: absDay {day.get('absDay')} (হওয়া উচিত {n})")
            if not (day.get("main") or {}).get("text"):
                err(f, f"সপ্তাহ {w.get('week')} Day {day.get('day')}: main ফাঁকা")
            v = day.get("vocab") or {}
            if v.get("words") and len(v["words"]) != 5:
                warn(f, f"সপ্তাহ {w.get('week')} Day {day.get('day')}: {len(v['words'])}টি শব্দ")
    return {"routineDays": n}


def check_mistakes(f, items, cfg):
    keys = {}
    for i, m in enumerate(items):
        w = f"mistake #{i + 1}"
        if not m.get("question") or not m.get("answer"):
            err(f, f"{w}: question/answer ফাঁকা")
        if m.get("subject") not in cfg["subject_names"]:
            err(f, f"{w}: subject হুবহু নাম হতে হবে (পেয়েছি '{m.get('subject')}')")
        opts = m.get("options", [])
        if opts and m.get("answer") not in opts:
            err(f, f"{w}: answer অপশনের সাথে মেলে না")
        if opts and m.get("myAnswer") and m["myAnswer"] not in opts:
            warn(f, f"{w}: myAnswer অপশনের সাথে মেলে না")
        k = "".join(ch for ch in unicodedata.normalize("NFC", m.get("question", "")).lower() if ch.isalnum() or unicodedata.category(ch).startswith("M"))
        keys.setdefault(k, []).append(i + 1)
    for k, idx in keys.items():
        if len(idx) > 1:
            warn(f, f"একই প্রশ্ন একাধিকবার: #{', #'.join(map(str, idx))} (ইমপোর্টে মিলিয়ে নেওয়া হবে)")
    return {"mistakes": len(items)}


def check_vocab_csv(f, text):
    rows = list(csv.reader(io.StringIO(text.lstrip("﻿"))))
    if not rows:
        return {}
    header = [h.strip().lower() for h in rows[0]]
    if "word" not in header or not ({"meaning_bn", "meaning"} & set(header)):
        err(f, "CSV হেডার লাগবে: word,meaning_bn,synonyms,antonyms")
        return {}
    iw = header.index("word")
    im = header.index("meaning_bn") if "meaning_bn" in header else header.index("meaning")
    n = 0
    for r, row in enumerate(rows[1:], start=2):
        if not any(c.strip() for c in row):
            continue
        if len(row) <= max(iw, im) or not row[iw].strip() or not row[im].strip():
            err(f, f"সারি {r}: word/meaning_bn ফাঁকা")
        n += 1
    for line_no, line in enumerate(text.splitlines(), 1):
        if unicodedata.normalize("NFC", line) != line:
            err(f, f"সারি {line_no}: NFC নয়")
            break
    return {"vocab": n}


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    quiet = "--quiet" in sys.argv
    fix = "--fix-nfc" in sys.argv
    cfg_file = CONTENT / "config.json"
    cfg_data = json.loads(cfg_file.read_text(encoding="utf-8"))
    cfg = check_config("config.json", cfg_data)
    text_checks("config.json", cfg_data)

    files = [pathlib.Path(a).resolve() for a in args] if args else sorted(
        p for p in CONTENT.rglob("*") if p.suffix in (".json", ".csv") and p.name != "config.json" and "_work" not in p.parts
    )
    seen = {}
    total = {}
    for p in files:
        rel = p.relative_to(ROOT) if p.is_relative_to(ROOT) else p
        text = p.read_text(encoding="utf-8")
        if p.suffix == ".csv":
            c = check_vocab_csv(rel, text)
        else:
            try:
                d = json.loads(text)
            except json.JSONDecodeError as e:
                err(rel, f"JSON ভুল: {e}")
                continue
            if fix:
                fixed = nfc_all(d)
                if fixed != d:
                    p.write_text(json.dumps(fixed, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
                    print(f"NFC ঠিক করা হলো: {rel}")
                    d = fixed
            text_checks(rel, d)
            schema = str(d.get("schema", "")) if isinstance(d, dict) else ""
            mist = d if isinstance(d, list) else next((d[k] for k in ("questions", "mistakes", "items")
                                                         if isinstance(d, dict) and isinstance(d.get(k), list) and d[k]
                                                         and isinstance(d[k][0], dict) and "myAnswer" in d[k][0]), None)
            if schema.startswith("bcs-toc"):
                c = {"tocChapters": len(d.get("chapters", []))}
            elif schema.startswith("bcs-routine"):
                c = check_routine(rel, d, cfg)
            elif mist is not None:
                c = check_mistakes(rel, mist, cfg)
            else:
                c = check_content(rel, d, cfg, seen) or {}
        for k, v in c.items():
            total[k] = total.get(k, 0) + v
        if not quiet:
            print(f"  {rel}: " + (", ".join(f"{k} {v}" for k, v in c.items()) or "ফাঁকা"))

    for (kind, cid), where in seen.items():
        if len(where) > 1:
            err(where[0], f"{kind} id '{cid}' একাধিক জায়গায়: {', '.join(map(str, where))}")

    for w in warnings:
        if not quiet:
            print(w)
    for e in errors:
        print(e)
    if not quiet or errors:
        print(f"\n{len(files)}টি ফাইল · {total} · {len(errors)}টি ভুল · {len(warnings)}টি সতর্কতা")
    sys.exit(1 if errors else 0)


if __name__ == "__main__":
    main()
