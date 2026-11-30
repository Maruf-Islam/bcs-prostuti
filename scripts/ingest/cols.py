#!/usr/bin/env python3
"""Render one PDF page and split it into column images for reading.
Usage: cols.py <pdf> <page> <outdir> [dpi=130] [ncols=2] [top_frac=0] [bottom_frac=1]"""
import subprocess, sys
from PIL import Image
pdf, page, out = sys.argv[1], int(sys.argv[2]), sys.argv[3]
dpi = sys.argv[4] if len(sys.argv) > 4 else "130"; n = int(sys.argv[5]) if len(sys.argv) > 5 else 2
t = float(sys.argv[6]) if len(sys.argv) > 6 else 0; b = float(sys.argv[7]) if len(sys.argv) > 7 else 1
base = f"{out}/p{page:03d}"
subprocess.run(["pdftoppm", "-r", dpi, "-png", "-f", str(page), "-l", str(page), "-singlefile", pdf, base], check=True)
im = Image.open(base + ".png"); w, h = im.size
for i in range(n):
    im.crop((int(w * i / n), int(h * t), int(w * (i + 1) / n), int(h * b))).save(f"{base}-c{i + 1}.png")
print(w, h)
