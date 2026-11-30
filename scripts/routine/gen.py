import re, subprocess, json, sys
sys.path.insert(0, sys.argv[1] if len(sys.argv) > 1 else __import__("os").path.dirname(__file__))
from trans import W
PDF = "/home/sparta/BCS/Batch Precision রুটিন — সংস্করণ ৪ - BCS_Daily_Routine_v4.pdf"
BN = str.maketrans("0123456789", "০১২৩৪৫৬৭৮৯")
EN = str.maketrans("০১২৩৪৫৬৭৮৯", "0123456789")
txt = re.sub(r"[-]", "", subprocess.run(["pdftotext", "-f", "4", "-l", "23", PDF, "-"], capture_output=True, text=True).stdout)
parts = re.split(r"\n\s*D ay ([০-৯]+)\s*\n", txt)
blocks, week, prev = {}, 0, 99
for i in range(1, len(parts), 2):
    n = int(parts[i].translate(EN))
    if n <= prev: week += 1
    prev = n
    blocks[(week, n)] = re.sub(r"\s*\n\s*", " ", parts[i + 1])

def clean_pages(p):
    p = re.sub(r"\s+", "", p).replace(",", ", ")
    def collapse(m):
        a, b = m.group(1), m.group(2)
        return a if a == b else f"{a}–{b}"
    p = re.sub(r"([০-৯]+)–([০-৯]+)", collapse, p)
    return p

REF = re.compile(r"(Blueprnt |VocabVson )?প\. ([০-৯–, \-]+?)\)")
out_weeks = []
problems = []
for w in range(1, 17):
    title, subjects, days = W[w]
    dl = []
    for d in range(1, 8):
        t = days[d]; flat = blocks[(w, d)]
        mi = flat.find(" / ")
        vi = flat.find("Englsh Vocab")
        ei = flat.find("Extra —")
        refs = [(m.start(), m.group(1) or "", clean_pages(m.group(2))) for m in REF.finditer(flat)]
        end_bn = vi if vi >= 0 else (ei if ei >= 0 else len(flat))
        main_p = [p for pos, k, p in refs if pos < mi and k == ""]
        math_p = [p for pos, k, p in refs if mi <= pos < end_bn and k == ""]
        bn_p = [p for pos, k, p in refs if mi <= pos < end_bn and k == "Blueprnt "]
        voc_p = [p for pos, k, p in refs if k == "VocabVson "]
        ex_p = [p for pos, k, p in refs if ei >= 0 and pos > ei and k == "Blueprnt "]
        day = {"day": d, "absDay": (w - 1) * 7 + d}
        if t.get("live"): day["live"] = t["live"]
        if d == 7: day["selfTest"] = True
        day["main"] = {"text": t["main"], "pages": t.get("mainPages") or ", ".join(main_p)}
        day["math"] = {"text": t["math"], "pages": t.get("mathPages") or ", ".join(math_p)}
        day["bangla"] = {"text": t["bangla"], "pages": ", ".join(bn_p)}
        m = re.search(r"Englsh Vocab — (.*?)(?=Extra —|$)", flat)
        if "vocab" in t:
            day["vocab"] = {"text": t["vocab"], "words": [], "pages": ""}
        elif m:
            v = re.sub(r"\s+", " ", m.group(1))
            ref, _, words = v.partition(":")
            words = re.sub(r"\(.*$", "", words)
            wl = [x.strip() for x in words.split(",") if x.strip()]
            if len(wl) != 5: problems.append(f"W{w}D{d}: {len(wl)} words")
            day["vocab"] = {"text": ref.strip(), "words": wl, "pages": ", ".join(voc_p)}
        else:
            problems.append(f"W{w}D{d}: no vocab")
        mx = re.search(r"Extra — (.*?)(?=\(Blueprnt|$)", flat)
        if "extra" in t:
            day["extra"] = {"text": t["extra"], "pages": ", ".join(ex_p)}
        elif mx:
            et = mx.group(1).strip()
            for a, b in (("Idoms", "Idioms"), ("Prepostons", "Prepositions"), ("Ttles", "Titles"), ("Epthets", "Epithets")):
                et = et.replace(a, b)
            if et.endswith("—"): et += " রিভিশন"
            day["extra"] = {"text": et, "pages": ", ".join(ex_p)}
        if not (main_p or t.get("mainPages")) and d != 7 and "রিভিশন" not in t["main"]: problems.append(f"W{w}D{d}: no main pages")
        if not bn_p and d != 7: problems.append(f"W{w}D{d}: no bangla pages")
        if not math_p and "রিভিশন/অনুশীলন" not in t["math"]: problems.append(f"W{w}D{d}: no math pages")
        dl.append(day)
    out_weeks.append({"week": w, "title": title, "subjects": subjects, "days": dl})

doc = {
    "schema": "bcs-routine/1",
    "id": "batch-precision-v4",
    "name": "Batch Precision রুটিন — সংস্করণ ৪",
    "source": "BCS Daily · Batch Precision · ৫১তম বিসিএস প্রিলিমিনারি · ৪ মাসের দিনভিত্তিক রুটিন, সংস্করণ ৪ (২৪ আগস্ট ২০২৬)",
    "books": {"main": "Prelims Blueprint", "vocab": "VocabVision"},
    "weeks": out_weeks,
}
json.dump(doc, open("/home/sparta/BCS/content/routine/batch-precision-v4.json", "w"), ensure_ascii=False, indent=1)
print("problems:", problems)
for w in (1, 12, 16):
    for d in out_weeks[w - 1]["days"][:7:3]:
        print(w, d["day"], d["main"]["pages"], "|", d["math"]["pages"], "|", d["bangla"]["pages"], "|", d.get("vocab", {}).get("words"), "|", d.get("extra"))
