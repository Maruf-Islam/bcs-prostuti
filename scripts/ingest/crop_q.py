#!/usr/bin/env python3
"""Crop the area of question N on a PDF page to a PNG for visual spot-checks.
Usage: crop_q.py <pdf> <page> <qno> <out.png> [height_pts=95]"""
import re, subprocess, sys
from PIL import Image
pdf, page, q, out = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), sys.argv[4]
hpts = float(sys.argv[5]) if len(sys.argv) > 5 else 95
bbox = subprocess.run(["pdftotext", "-f", str(page), "-l", str(page), "-bbox", pdf, "-"], capture_output=True, text=True).stdout
W, H = map(float, re.search(r'<page width="([\d.]+)" height="([\d.]+)"', bbox).groups())
m = [(float(a), float(b)) for a, b in re.findall(r'<word xMin="([\d.]+)" yMin="([\d.]+)"[^>]*>%d\.</word>' % q, bbox)]
x, y = m[0]
subprocess.run(["pdftoppm", "-r", "90", "-png", "-f", str(page), "-l", str(page), "-singlefile", pdf, out[:-4]], check=True)
im = Image.open(out); w, h = im.size; sx, sy = w / W, h / H
left = 0 if x < W / 2 else int(w / 2) - 10
right = int(w / 2) + 10 if x < W / 2 and x + 200 < W / 2 else w
im.crop((left, int((y - 4) * sy), right, int((y + hpts) * sy))).save(out)
