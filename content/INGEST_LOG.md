# INGEST_LOG — কনটেন্ট যোগের খাতা

One line per processed chapter or file (newest last). Format:
`YYYY-MM-DD | content/<file> | source book, pp. X–Y | chapters/memo/questions counts | problems | spot-check ✓/✗`

If a session stops mid-way, write **RESUME HERE:** with the exact next chapter and page.

| Date | File | Source | Counts | Problems | Spot-check |
|---|---|---|---|---|---|
| 2026-11-30 | content/vocab/sample-vocab.json | নমুনা (Claude, not from a book) | vocab 15 | — | n/a |
| 2026-11-30 | content/memo/sample-memo.json | নমুনা (Claude, not from a book) | memo 64 (13 topics) | — | n/a |
| 2026-11-30 | content/routine/batch-precision-v4.json | Batch Precision রুটিন সংস্করণ ৪ (PDF pp. 4–23) | 112 days, 480 vocab words | Bangla text layer broken → Bangla read from page images (scripts/routine/trans.py); W4D4 main pages fixed by hand | every page's numbers cross-checked ✓ |
| 2026-11-30 | content/mistakes/wrongmcq-2026-11-30.json | web mistake bank export | 121 (119 imported; 2 "নমুনা" placeholders skipped; 5 written Qs without options) | — | validate ✓ |
| 2026-11-30 | content/questions/expert-job-english/toc.json | Expert- Job English, index pp. V–VIII | 70 chapters (44 BCS-relevant per author) | index is a scan; read from images | — |
| 2026-11-30 | content/questions/expert-job-english/ch69-bcs-35-43.json | Expert- Job English ch.69, pp. 1103–1119 (PDF 1111–1127) | 161 questions, 35th–43rd BCS English | 19 options split over 2 lines → hand-fixed; 2 skipped → REVIEW.md; underlined words added as "[দাগ দেওয়া: …]" (13); some explanations have minor Bangla glyph glitches from the PDF itself | 5/5 ✓ (1112-15, 1114-13, 1120-05, 1120-09, 1126-05) |

**RESUME HERE (Expert- Job English):** next = BCS-relevant chapters in this order: 53 Vocabulary/Synonym & Antonym (PDF 748–850),
58 Idioms & Phrases (860–936), 61 Substitution (990–1034), 60 Correct Spelling (943–989), 62 Proverbs, 40 Subject-Verb Agreement,
39 Right Form of Verbs, 41 Voice, 42 Narration, 18–19 Prepositions, 34–36 Tense … (see toc.json, status "pending").
Pipeline: `python3 scripts/ingest/parse_mcq.py "<pdf>" <pdfFirst> <pdfLast> 8 <idPrefix> "<book>" --cols 2` (most chapters are
two-column; ch.69 was one column) → fix the stderr list by hand (see scripts/ingest/fixes_expert_ch69.py) → validate → spot-check 5.
**Other books waiting:** Ovizatri ATM (182 pp, needs OCR: `sudo pacman -S tesseract-data-ben tesseract-data-eng`),
শীকর বাংলা প্রশ্নপাঠ (420 pp, phone scans, OCR + careful image checks), 148 Questions LalNil Dipaboli (5 pp Q&A, not MCQ).
