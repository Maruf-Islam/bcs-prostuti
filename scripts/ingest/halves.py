#!/usr/bin/env python3
"""Render one PDF page and cut it into horizontal bands (for single-column pages).
Usage: halves.py <pdf> <page> <outdir> [dpi=160] [bands=2] [top=0] [bottom=1] [left=0] [right=1]"""
import subprocess, sys
from PIL import Image
pdf, page, out = sys.argv[1], int(sys.argv[2]), sys.argv[3]
a = sys.argv[4:] + [None] * 6
dpi = a[0] or "160"; n = int(a[1] or 2); t = float(a[2] or 0); b = float(a[3] or 1); l = float(a[4] or 0); r = float(a[5] or 1)
base = f"{out}/h{page:03d}"
subprocess.run(["pdftoppm", "-r", dpi, "-png", "-f", str(page), "-l", str(page), "-singlefile", pdf, base], check=True)
im = Image.open(base + ".png"); w, h = im.size
for i in range(n):
    y0 = h * (t + (b - t) * i / n); y1 = h * (t + (b - t) * (i + 1) / n)
    im.crop((int(w * l), int(y0), int(w * r), int(y1))).save(f"{base}-b{i + 1}.png")
print(w, h)
