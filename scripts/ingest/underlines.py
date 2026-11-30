"""Find underlined words on PDF pages (underlines are thin filled rectangles under the text).

Usage (needs PyMuPDF: python3 -m venv .venv-ingest && .venv-ingest/bin/pip install pymupdf):
  .venv-ingest/bin/python scripts/ingest/underlines.py "<pdf>" <page>      # debug print
Library: underlined_runs(page) -> list of (line_text, [underlined word runs]) per text line.
"""
import sys
import pymupdf


def underline_rects(page):
    out = []
    for d in page.get_drawings():
        fill = d.get("fill")
        r = d["rect"]
        if fill is None or max(fill) > 0.3:  # black only (table rules are grey)
            continue
        if 0.2 <= r.height <= 1.6 and 4 <= r.width < 300:
            out.append(r)
    return out


def underlined_runs(page):
    words = page.get_text("words")  # x0,y0,x1,y1,word,block,line,wno
    rects = underline_rects(page)
    marked = set()
    for i, w in enumerate(words):
        x0, y0, x1, y1 = w[:4]
        h = y1 - y0
        for r in rects:
            # line just below the glyph bottom (descenders reach under the baseline)
            if not (y1 - 0.45 * h <= r.y0 <= y1 + 2.5):
                continue
            ov = min(x1, r.x1) - max(x0, r.x0)
            if ov >= 0.6 * (x1 - x0):
                marked.add(i)
                break
    # visual lines: same block and baseline (justified text puts every word in its own PDF "line")
    order = sorted(range(len(words)), key=lambda i: (words[i][5], round(words[i][3], 0), words[i][0]))
    lines, cur, prev = [], [], None
    for i in order:
        w = words[i]
        if prev is not None and (w[5] != prev[5] or abs(w[3] - prev[3]) > 2.0):
            lines.append(cur); cur = []
        cur.append(i); prev = w
    if cur:
        lines.append(cur)
    lines = {k: sorted(v, key=lambda i: words[i][0]) for k, v in enumerate(lines)}
    res = []
    for key, idx in lines.items():
        if not any(i in marked for i in idx):
            continue
        text = " ".join(words[i][4] for i in idx)
        runs, cur = [], []
        for i in idx:
            if i in marked:
                cur.append(words[i][4])
            elif cur:
                runs.append(" ".join(cur)); cur = []
        if cur:
            runs.append(" ".join(cur))
        res.append((text, runs))
    return res


if __name__ == "__main__":
    doc = pymupdf.open(sys.argv[1])
    for p in sys.argv[2:]:
        print(f"--- p{p}")
        for text, runs in underlined_runs(doc[int(p) - 1]):
            print(runs, "|", text)
