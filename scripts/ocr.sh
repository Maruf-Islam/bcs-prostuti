#!/usr/bin/env bash
# OCR a page range of a scanned PDF (Bangla + English) for content ingestion.
# Usage: scripts/ocr.sh "<book.pdf>" <first> <last> [dpi]
# Output: content/_work/ocr/<book-slug>/p-<NNN>.txt  (+ .png kept for side-by-side checking)
# content/_work/ is git-ignored and never bundled. Needs: sudo pacman -S tesseract-data-ben tesseract-data-eng
set -euo pipefail
source "$(dirname "$0")/env.sh"
pdf="${1:?PDF path}"; first="${2:?first page}"; last="${3:?last page}"; dpi="${4:-300}"
tesseract --list-langs 2>/dev/null | grep -qx ben || { c_err "Bangla OCR নেই। চালান: sudo pacman -S --needed tesseract-data-ben tesseract-data-eng"; exit 1; }
slug=$(basename "$pdf" .pdf | tr ' ' '-' | tr -cd '[:alnum:]\-ঀ-৿' | cut -c1-60)
out="$ROOT/content/_work/ocr/${slug:-book}"
mkdir -p "$out"
for ((p = first; p <= last; p++)); do
  n=$(printf "%03d" "$p")
  [ -s "$out/p-$n.txt" ] && continue
  pdftoppm -r "$dpi" -gray -png -f "$p" -l "$p" -singlefile "$pdf" "$out/p-$n"
  tesseract "$out/p-$n.png" "$out/p-$n" -l ben+eng --psm 4 >/dev/null 2>&1
  printf '.'
done
echo
c_ok "OCR: $out (পৃষ্ঠা $first–$last)"
