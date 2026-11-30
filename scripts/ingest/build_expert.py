#!/usr/bin/env python3
"""Build one Expert- Job English chapter into content/questions/expert-job-english/chNN-<slug>.json.

Usage: build_expert.py <chapterNo> [--cols 1|2]
Page range comes from toc.json. Only cleanly parsed questions are written; questions the parser could not
read with certainty go to content/_work/expert/chNN-pending.txt (fix by hand later, never guessed).
Updates the chapter's status in toc.json ("done" / "partial").
"""
import json, os, re, subprocess, sys

HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.dirname(os.path.dirname(HERE))
TOC = os.path.join(ROOT, "content/questions/expert-job-english/toc.json")
BOOK = "Expert- Job English (মো. আব্দুল আলীম)"


def main():
    n = int(sys.argv[1])
    cols = sys.argv[sys.argv.index("--cols") + 1] if "--cols" in sys.argv else "2"
    toc = json.load(open(TOC))
    ch = next(c for c in toc["chapters"] if c["n"] == n)
    pdf = os.path.join(ROOT, toc["file"])
    r = subprocess.run([sys.executable, os.path.join(HERE, "parse_mcq.py"), pdf, str(ch["pdfStart"]), str(ch["pdfEnd"]),
                        str(toc["pdfPageOffset"]), f"expert-ch{n:02d}", BOOK, "--cols", cols], capture_output=True, text=True, check=True)
    data = json.loads(r.stdout)
    qs = data["questions"]
    for q in qs:  # topic: chapter title is more reliable than keyword guessing inside a single-topic chapter
        q["topic"] = re.sub(r"\s*\(.*?\)", "", ch["title"]).split(" / ")[0].strip()
    slug = re.sub(r"[^a-z0-9]+", "-", ch["title"].lower()).strip("-")[:40]
    out = os.path.join(ROOT, f"content/questions/expert-job-english/ch{n:02d}-{slug}.json")
    data["pack"] = f"expert-job-english-ch{n:02d}"
    json.dump(data, open(out, "w"), ensure_ascii=False, indent=1)
    work = os.path.join(ROOT, "content/_work/expert"); os.makedirs(work, exist_ok=True)
    pending = [l for l in r.stderr.splitlines() if l.strip().startswith("✗")]
    open(os.path.join(work, f"ch{n:02d}-pending.txt"), "w").write("\n".join(pending) + "\n")
    ch["status"] = "done" if not pending else "partial"
    ch["questions"] = len(qs); ch["pending"] = len(pending)
    json.dump(toc, open(TOC, "w"), ensure_ascii=False, indent=1)
    print(f"ch{n:02d} {ch['title']}: {len(qs)} questions, {len(pending)} pending -> {os.path.relpath(out, ROOT)}")


if __name__ == "__main__":
    main()
