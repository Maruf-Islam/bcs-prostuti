#!/usr/bin/env python3
"""Extract text from a PDF page range with Bijoy (…MJ font) spans converted to Unicode.

Usage: extract_pdf.py <book.pdf> <first> <last> [--cols 2]
Prints one block per page: "=== p<N> ===" then lines in reading order (left column, then right column).
Uses `pdftohtml -xml` (poppler) for font-tagged spans; only spans whose font family contains "MJ" are converted.
"""
import os
import re
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET

sys.path.insert(0, os.path.dirname(__file__))
from bijoy import convert  # noqa: E402


def page_lines(xml_path, cols):
    root = ET.parse(xml_path).getroot()
    # pdftohtml declares each font once, on the first page that uses it -> collect them globally.
    fonts = {f.get("id"): f.get("family", "") for f in root.iter("fontspec")}
    out = []
    for page in root.findall("page"):
        n = int(page.get("number"))
        width = float(page.get("width"))
        spans = []
        for t in page.findall("text"):
            txt = "".join(t.itertext())
            if not txt.strip():
                continue
            fam = fonts.get(t.get("font"), "")
            if "MJ" in fam:
                txt = convert(txt)
            left, top, w = float(t.get("left")), float(t.get("top")), float(t.get("width"))
            col = 0 if cols == 1 or left < width / 2 - 10 else 1
            spans.append((col, top, left, txt))
        lines = []
        for col in range(cols):
            cs = sorted((s for s in spans if s[0] == col), key=lambda s: (s[1], s[2]))
            cur, cur_top = [], None
            for _, top, left, txt in cs:
                if cur_top is not None and abs(top - cur_top) > 6:
                    lines.append(" ".join(x[1] for x in sorted(cur)).strip())
                    cur = []
                cur.append((left, txt.strip()))
                cur_top = top if cur_top is None or abs(top - cur_top) > 6 else cur_top
            if cur:
                lines.append(" ".join(x[1] for x in sorted(cur)).strip())
        out.append((n, [re.sub(r"\s+", " ", l) for l in lines if l]))
    return out


def main():
    pdf, first, last = sys.argv[1], int(sys.argv[2]), int(sys.argv[3])
    cols = int(sys.argv[sys.argv.index("--cols") + 1]) if "--cols" in sys.argv else 2
    with tempfile.TemporaryDirectory() as d:
        base = os.path.join(d, "x")
        subprocess.run(["pdftohtml", "-xml", "-i", "-q", "-f", str(first), "-l", str(last), pdf, base], check=True)
        for n, lines in page_lines(base + ".xml", cols):
            print(f"=== p{n} ===")
            print("\n".join(lines))


if __name__ == "__main__":
    main()
