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

**(superseded)** next = BCS-relevant chapters in this order: 53 Vocabulary/Synonym & Antonym (PDF 748–850),
58 Idioms & Phrases (860–936), 61 Substitution (990–1034), 60 Correct Spelling (943–989), 62 Proverbs, 40 Subject-Verb Agreement,
39 Right Form of Verbs, 41 Voice, 42 Narration, 18–19 Prepositions, 34–36 Tense … (see toc.json, status "pending").
Pipeline: `python3 scripts/ingest/parse_mcq.py "<pdf>" <pdfFirst> <pdfLast> 8 <idPrefix> "<book>" --cols 2` (most chapters are
two-column; ch.69 was one column) → fix the stderr list by hand (see scripts/ingest/fixes_expert_ch69.py) → validate → spot-check 5.
**Other books waiting:** Ovizatri ATM (182 pp, needs OCR: `sudo pacman -S tesseract-data-ben tesseract-data-eng`),
শীকর বাংলা প্রশ্নপাঠ (420 pp, phone scans, OCR + careful image checks), 148 Questions LalNil Dipaboli (5 pp Q&A, not MCQ).

| 2026-12-01 | content/questions/expert-job-english/ch*.json (44 BCS-relevant chapters) | Expert- Job English, all BCS-relevant chapters | **4907 questions** | parser rewritten (font-aware 2-col extraction, line bands, Topic/Tips stops, exam-tag choice); doubtful questions NOT imported → content/_work/expert/chNN-pending.txt (4166) | 12 random across chapters: 11 ✓, 1 crop failed (ch18); ch40 2 visual ✓ |

Per chapter: ch03 Noun: 163 ✓, 69 pending; ch04 Determiners & their usages with Nouns: 78 ✓, 40 pending; ch05 Pronoun: 165 ✓, 37 pending; ch06 Number (Noun & Pronoun): 150 ✓, 25 pending; ch07 Gender (Noun & Pronoun): 94 ✓, 50 pending; ch08 Verb (in details): 285 ✓, 125 pending; ch10 Strong and Weak Verbs / Conjugation of Verbs: 29 ✓, 10 pending; ch11 Group Verbs / Phrasal Verb: 249 ✓, 80 pending; ch12 Adjective: 93 ✓, 31 pending; ch14 Adverb: 85 ✓, 34 pending; ch15 Inversion of Verb & Adverb: 29 ✓, 10 pending; ch17 Degree (Comparison of adjective & adverb): 120 ✓, 46 pending; ch18 Preposition: 31 ✓, 234 pending; ch19 Appropriate Prepositions: 71 ✓, 570 pending; ch20 Conjunctions: 155 ✓, 38 pending; ch22 Same Word Used as Different Parts of Speech: 36 ✓, 8 pending; ch23 Morpheme (Suffix-Prefix-Root, Derivatives): 50 ✓, 8 pending; ch24 Interchange of Parts of Speech: 186 ✓, 314 pending; ch28 Phrases (Kinds & Identifications): 40 ✓, 17 pending; ch29 Clause (Kinds & Identifications): 32 ✓, 30 pending; ch30 Embedded Questions: 25 ✓, 14 pending; ch31 WH Question: 21 ✓, 5 pending; ch32 Tag Questions: 60 ✓, 19 pending; ch34 Tense (Identification & Usage): 90 ✓, 55 pending; ch35 Tense with Conjunctions: 73 ✓, 43 pending; ch36 Sequence of Tense: 36 ✓, 13 pending; ch38 Conditional Sentence: 106 ✓, 54 pending; ch39 Right Form of Verbs: 160 ✓, 60 pending; ch40 Subject-Verb Agreement: 159 ✓, 46 pending; ch41 Voice Change: 169 ✓, 101 pending; ch42 Narration / Speech: 4 ✓, 171 pending; ch46 Pin-Point Error: 0 ✓, 193 pending; ch49 Common Mistakes / Pair of Words / Confusing Words: 113 ✓, 39 pending; ch50 Corrections / Sentence Corrections: 142 ✓, 63 pending; ch53 Vocabulary / Synonym & Antonym: 0 ✓, 728 pending; ch58 Idioms & Phrases: 404 ✓, 166 pending; ch59 Foreign Phrases: 33 ✓, 103 pending; ch60 Correct Spelling: 381 ✓, 112 pending; ch61 Substitution / Single Words: 273 ✓, 107 pending; ch62 Proverbs: 93 ✓, 27 pending; ch63 Translations: 262 ✓, 106 pending; ch64 Analogy: 0 ✓, 141 pending; ch65 Letter, Paragraph, Report Writing and Email: 1 ✓, 24 pending; ch69 35th to Last BCS Preliminary Question Solution: 161 ✓, 2 pending

**RESUME HERE (Expert- Job English):** pending questions need format-specific parsing, biggest first:
ch53 Vocabulary (synonym/antonym tables, 0 parsed), ch19/18 Prepositions, ch24 Interchange, ch46 Pin-Point Error (underlined
segments A–D in the sentence), ch42 Narration, ch64 Analogy (A:B pairs). Re-run `python3 scripts/ingest/build_expert.py <n>`
after improving `parse_mcq.py`; never import guesses.

| 2026-12-01 | content/questions/ovizatri-atm/paribhashik-p152-157.json | অভিযাত্রী ATM এক টানা মুখস্থ, PDF pp. 28–30 (printed ১৫২, ১৫৬, ১৫৭) | 47 MCQ (BCS 8, PSC/others 7, bank 24, university 8) | OCR (tesseract ben+eng) far too noisy for answers/options → every question transcribed from the page image; 1 low (Semantics, book key vs common answer), 1 skipped (Gratuity B&C) → REVIEW.md | all 47 read from images ✓ |

**RESUME HERE (Ovizatri ATM):** the PDF is a set of "এক টানা মুখস্থ" topics, each = A–Z list + previous-exam MCQs:
পারিভাষিক শব্দ PDF 1–30 (list 2–26, BCS written 27, MCQ 28–30 ✓ done), বাগধারা from PDF 31 (list; MCQ pages at its end), further topics
after that (see first line of content/_work/ocr/<slug>/p-NNN.txt). Method: find MCQ pages → read each page IMAGE (OCR text only as
a typing aid) → scripts/ingest/ovizatri/<pages>.py → validate. Lists (term → meaning) can later become memo items for the
পারিভাষিক শব্দ / বাগধারা memo topics — also from images, not raw OCR.

## Question Bank PDFs (scans → read from page images → `scripts/ingest/bcs/<exam>.py` → `build.py <exam>`)
| exam | source pages | file | questions | notes |
|---|---|---|---|---|
| ৫০তম বিসিএস | BCS QB P1 pp. 1–13 (অগ্রদূত) | bcs/bcs50.json | 197 (Q80 skipped; 3 low) | |
| ৪৯তম বিসিএস (বিশেষ) | BCS QB P1 pp. 14–25 (উত্তরণ) | bcs/bcs49.json | 98 (Q18, Q69 'Blank' skipped; 3 low) | 100-mark general part only; pp. 26–30 = Bangla subject paper Q101–200 → skipped (DECISIONS #36) |
| ৪৮তম বিসিএস (বিশেষ) | 41-48 pp. 8–13 (অগ্রদূত) | bcs/bcs48.json | 99 (Q27 needs a figure; 2 low) | প্রশ্নপত্র-১ only; pp. 1–7, 14–19 = মেডিকেল/ডেন্টাল প্রশ্নপত্র-২ → skipped |
| ২৬তম বিসিএস | 40-10 pp. 209–228 (Professor's; 200-mark, 2-hour paper of 31.12.2004) | bcs/bcs26.json | 200 (14 low) | |
| ২৭তম বিসিএস | 40-10 pp. 197–208 (Professor's; 100-mark, 18.11.2005; p. 201 = ad) | bcs/bcs27.json | 100 (4 low) | |
| ২৮তম বিসিএস | 40-10 pp. 185–196 (Professor's; 100-mark, 28.11.2008) | bcs/bcs28.json | 100 (11 low; Q97 prints one option twice) | |
| ২৯তম বিসিএস | 40-10 pp. 174–184 (Professor's; 100-mark, 14.08.2009) | bcs/bcs29.json | 100 (6 low) | |
| ৩০তম বিসিএস | 40-10 pp. 165–173 (Professor's; 100-mark, 30.07.2010) | bcs/bcs30.json | 100 (6 low) | |
| ৩১তম বিসিএস | 40-10 pp. 155–164 (Professor's; 100-mark, 27.05.2011; p. 163 = ad) | bcs/bcs31.json | 100 (6 low; Q88 prints one option twice) | |
| ৩২তম বিসিএস (বিশেষ) | 40-10 pp. 146–154 (Professor's; মুক্তিযোদ্ধা/মহিলা/উপজাতি, 03.03.2012, 100 general questions) | bcs/bcs32.json | 100 (1 low) | all general → all included |
| ৩৩তম বিসিএস | 40-10 pp. 137–145 (Professor's; 100-mark, 1-hour paper of 01.06.2012) | bcs/bcs33.json | 100 (4 low) | |
| ৩৪তম বিসিএস | 40-10 pp. 127–136 (Professor's; 100-mark, 1-hour paper of 24.05.2013) | bcs/bcs34.json | 99 (skipped 100 figure, no answer; 5 low) | |
| ৩৫তম বিসিএস | 40-10 pp. 107–126 (Professor's) | bcs/bcs35.json | 197 (skipped 178, 184, 185 figures; 7 low) | |
| ৩৬তম বিসিএস | 40-10 pp. 88–106 (Professor's) | bcs/bcs36.json | 185 (Q10–20 missing: book p. 66 not in the PDF; skipped 170, 183, 184, 190 figures; 12 low) | find Q10–20 in another source |
| ৩৭তম বিসিএস | 40-10 pp. 64–87 (Professor's) | bcs/bcs37.json | 199 (skipped 186 figure; 9 low) | |
| ৩৮তম বিসিএস | 40-10 pp. 40–63 (Professor's) | bcs/bcs38.json | 197 (skipped 181, 182, 188 figures; 9 low) | |
| ৩৯তম বিসিএস (বিশেষ) | 40-10 pp. 26–35 (Professor's) | bcs/bcs39.json | 100 (general part; Q101–200 medical → skipped; 7 low) | |
| ৪০তম বিসিএস | 40-10 pp. 1–24 (Professor's Job Solution; answer box in margin) | bcs/bcs40.json | 192 (skipped 33, 79, 81, 161, 164 answer not in options; 180, 184, 186 figures; 8 low) | |
| ৪২তম বিসিএস (বিশেষ) | 41-48 pp. 157–171 (রিসেন্ট পাবলিকেশন্স) | bcs/bcs42.json | 95 (skipped 13, 19, 53, 60 watermark-hidden options, 85 figure; 8 low) | general 100 only; ad pages 168 |
| ৪১তম বিসিএস | 41-48 pp. 126–155 (রিসেন্ট পাবলিকেশন্স) | bcs/bcs41.json | 196 (skipped 65 wrong key, 70 options illegible, 88 figure, 171 answer not in options; 7 low) | |
| ৪৩তম বিসিএস | 41-48 pp. 68–124 (Matrix BCS Series; each subject numbered from 1 → ids run on 1–200) | bcs/bcs43.json | 196 (skipped ভূগোল Q3, মানসিক Q5, Q11, Q14; 8 low) | ad pages 69, 77, 113 |
| ৪৪তম বিসিএস | 41-48 pp. 44–67 (A 2 Z Publication, 2 book pages per PDF page) | bcs/bcs44.json | 193 (skipped 11, 35, 186, 190, 194, 195, 197; 4 low) | Q72, Q117: book prints one option twice (labelled) |
| ৪৫তম বিসিএস | 41-48 pp. 33–43 (অগ্রদূত) | bcs/bcs45.json | 193 (skipped 178, 179, 181, 183, 185–187 — figures/garbled; 9 low) | |
| ৪৬তম বিসিএস | 41-48 pp. 20–32 (অগ্রদূত) | bcs/bcs46.json | 192 (skipped 9, 22, 25, 26, 28, 30, 45 — figures / answer not in options; book has no Q200; 6 low) | |

## Petrobangla (Eminent "বিদ্যুৎ, জ্বালানি ও খনিজ সম্পদ মন্ত্রণালয় জব সলিউশন" — `ilide.info-petrobangla-…pdf`)
PDF = selected book pages only. PDF→book: PDF 9–15 = book 3–9 (portrait), PDF 16–61 = spreads 10–101, 62–67 = 150–161, 68 = 175, 69–79 = 176–197,
80 = 225, 81–93 = 226–253, 94 = 254, 95–96 = 256–259, 97 = 263, 98–110 = 264–285 + 296–313 (gaps 286–295), 111–123 = 326–351, 124–127 = 506–513, 128+ = 557–688 (power sector/viva/reference).
Render: scratchpad pg.py (pdfimages; landscape → L/R halves ×1.25). Answer = "ব্যাখ্যা (উত্তর: X)" under each question. `scripts/ingest/petro/<module>.py` → `petro/build.py`.
| exam | book pages | file | questions | notes |
|---|---|---|---|---|
| বাপেক্স সহকারী ব্যবস্থাপক (সাধারণ) ২০২৩ | 3–12 | petrobangla/pb01_bapex_am_2023.json | 60 (6 low) | Q54–60 = book's সাম্প্রতিক set (answers as of 27.01.2023) |
| পশ্চিমাঞ্চল গ্যাস কম্পিউটার অপারেটর ২০২৩ (১৫.১২.২০২৩) | 13–23 | petrobangla/pb02_pgcl_co_2023.json | 80 (4 low) | p. 13 scan blurry (Q3, Q4); Q68 = 43rd BCS question (merged) |
| বাখরাবাদ গ্যাস সহকারী ব্যবস্থাপক (সা.) ২০২১ (১৬.১০.২০২১) | 24–31 | petrobangla/pb03_bgdcl_am_2021.json | 30 (2 low) | Part II written (Q31+) skipped |
| তিতাস গ্যাস সহকারী ব্যবস্থাপক (সা.) ২০২১ (০৮.১০.২০২১) | 32–41 | petrobangla/pb04_titas_am_2021.json | 60 (3 low) | Q51 = BAPEX 2023 Q41 (merged) |
| জিটিসিএল সহকারী ব্যবস্থাপক (জেনারেল) ২০২১ (২৬.১১.২০২১) | 42–49 | petrobangla/pb05_gtcl_am_2021.json | 40 (2 low) | 5 options; Part II written skipped |
| সিলেট গ্যাস ফিল্ডস সহকারী ব্যবস্থাপক (জেনারেল) ২০২১ (০১.১০.২০২১) | 50–55 | petrobangla/pb06_sgfl_am_2021.json | 20 (1 low) | Part II written skipped |
| পশ্চিমাঞ্চল গ্যাস সহকারী ব্যবস্থাপক (প্রশাসন) ২০২১ (১৮.০৯.২০২১) | 56–67 | petrobangla/pb07_pgcl_am_2021.json | 80 (0 low) | Q58 answer letter not printed (New Zealand, Sept 2021) |
| বাংলাদেশ গ্যাস ফিল্ডস সহকারী ব্যবস্থাপক (সা.) ২০২১ (০৩.১২.২০২১) | 68–76 | petrobangla/pb08_bgfcl_am_2021.json | 60 (4 low) | p. 68 blurry; several printed duplicate options |
| কর্ণফুলী গ্যাস সহকারী ব্যবস্থাপক (সা.) ২০২১ (০৪.১২.২০২১) | 77–85 | petrobangla/pb09_kgdcl_am_2021.json | 50 (1 low) | Part II written skipped; Q46 answer letter not printed |
| সুন্দরবন গ্যাস কো-অর্ডিনেটর অফিসার ২০২০ (২৭.১১.২০২০) | 86–90 | petrobangla/pb10_sgcl_co_2020.json | 40 (3 low) | Part II written skipped |
| জিটিসিএল সহকারী ব্যবস্থাপক (জেনারেল) ২০১৮ (২০.০৪.২০১৮) | 91–98 | petrobangla/pb11_gtcl_am_2018.json | 50 (2 low) | Q7 = সুন্দরবন ২০২০ Q7 (merged) |
| বাখরাবাদ গ্যাস সহকারী ব্যবস্থাপক (জেনারেল) ২০১৭ (৩০.০৩.২০১৭) | 99–101 of 99–107 | petrobangla/pb12_bgdcl_am_2017.json | 27 (2 low) | pp. 102–107 not in PDF → Q28+ skipped |
| বাংলাদেশ গ্যাস ফিল্ডস সহকারী ব্যবস্থাপক (সা.) ২০১১ | 150–155 of 148–155 | petrobangla/pb18_bgfcl_am_2011.json | 45 (4 low) | Q1–15 on missing pp. 148–149 → skipped; #13–17 (pp. 102–147) not in PDF |
| পেট্রোবাংলা সহকারী ব্যবস্থাপক (জেনারেল) ২০১১ (০৫.০৮.২০১১) | 156–161 | petrobangla/pb19_petrobangla_am_2011.json | 44 (7 low) | Q39, 41, 42, 44: no answer letter printed |
| **Finance posts (অর্থ/হিসাব): only the general part; accounting/finance/marketing ('Subjective') skipped** | | | | |
| বাখরাবাদ গ্যাস সহকারী ব্যবস্থাপক (হিসাব) ২০২১ (১৬.১০.২০২১) | 175–182 | petrobangla/pb21_bgdcl_fin_2021.json | 9 (0 low) | Q10–30 subjective skipped; Part II written skipped |
| তিতাস গ্যাস সহকারী ব্যবস্থাপক (হিসাব) ২০২১ (১০.০৯.২০২১) | 193–196 of 183–196 | petrobangla/pb22_titas_fin_2021.json | 20 (2 low) | Q1–40 accounting/management skipped |

Re-read 2026-12-01: all non-figure skips (answer not in options, Blank/Note keys, hidden options) are now LOW questions; only figure questions remain in SKIPPED. Watch out: Bangla ৪ looks like Latin 8 in these scans (two "wrong" answers were misreads).

**RESUME HERE (Question Bank):** BCS 38th–26th DONE, 25th–10th DROPPED (user). Petrobangla (see table below): #1–5 DONE. User 2026-12-02: skip pages missing from the PDF, take every other question (partial exams + Part B power sector too). #6–12 DONE (v1.14 has up to #9). #13–17 not in PDF (pp. 102–149). #18–19 DONE (Part A সাধারণ finished; v1.15). Finance: #20 not in PDF, #21 DONE. #22 DONE. NOW: #23 কর্ণফুলী অর্থ ২০২১ (197–205, PDF 79R–) — find the general part; then #24 সিলেট (206–210) … #28. PDF p → book 10+2(p−16) for PDF 16–61 … (Part A list in the book's সূচিপত্র, PDF pp. 2–4). Then BCIC QB.
Whole pages at 150 dpi (scripts/ingest/halves.py … 150 1 0.03 0.97 0.03 0.97) read fine; key = 'উত্তর' margin box (header strips: pdftoppm -r 45, top 13%). Then `40-10 BCS …` (342 pp), `BCIC QB` (67 pp), Petrobangla (172 pp, 2-page spreads).


## Weekly routine content (Dec 2026 redesign — see REDESIGN_PLAN.md)
**RESUME HERE (Weekly content):** vocab = Word Smart I+II merged alphabetical (`scripts/ingest/vocab/parse_wordsmart.py` →
`content/_work/vocab/wordsmart_en.json`; Bangla meanings typed from page images into `bn_meanings.py`; `build_vocab.py` exports
the prefix that has Bangla). Done through **amenity (84 words)**; next = **Amiable (WS1 p3)**.
Idioms = `Idioms/` Routine 1–8 (Vocabulary Mastery Batch 29; skip spelling sections) → `scripts/ingest/idioms/idioms_data.py`
→ `build_idioms.py` → content/memo/idioms-vm.json. Done: Routine 1 + 2 = idioms **1–100** (108 items incl. VS/Syn);
next = **Routine 3** (idioms 101–).
| part | source | file | items |
|---|---|---|---|
| reading streams | Topic of each chapters.pdf (8 pp) | content/toc/*.json | 12 streams, 225 chapters |
| vocabulary | Word Smart I p1–3, II p2 | content/vocab/wordsmart.json | 84 |
| idioms | Routine 1 pp 24–40, Routine 2 pp 15–31 | content/memo/idioms-vm.json | 108 |

## Gemini extraction (scripts/ingest/gemini_extract.py)
| date | pdf | pages | file | questions | low | skipped | model |
|---|---|---|---|---|---|---|---|
| 2026-12-07 | ilide.info-petrobangla-jobsolution-eminent-pr_c45e293300583d3bb3e7a7eab0dc1875.pdf | 79–138 | content/questions/petrobangla/pbg_b.json | 754 | 48 | 139 (79/1: professional/post-specific subject (Accounting/Finance); 79/2: professional/post-specific subject (Accounting/Finance); 79/3: professional/post-specific subject (Accounting/Finance); 79/4: professional/post-specific subject (Accounting/Finance); 81/10: পৃষ্ঠার শুরুতে পূর্ববর্তী পৃষ্ঠার ১০ নম্বর প্রশ্নের ব্যাখ্যার অবশিষ্টাংশ রয়েছে।; 89/61: professional / post-specific question (Accounting); 89/62: professional / post-specific question (Finance); 90/63: professional / post-specific question (Accounting)) | gemini-3.8-flash |

**Petrobangla part B (2026-12-07):** PDF 79–138 → `content/questions/petrobangla/pbg_b.json` (754 extracted → 722 after dedupe,
34 repeats merged into existing questions' `source`; every question has an explanation). Spot-check by Claude: all 39
বানান/সন্ধি/সমাস/বর্ণ items reviewed, p.134 Q2 and p.130 Q1 compared with the page image; 5 random items verified
(science-031, math-032, bangla-109, science-054, math-003 recomputed). Fixed: 12 options "কোনোহি নয়" → "কোনোটিই নয়" (misread);
bangla-152 (unreadable scan) and bangla-056 (two right options) moved to low.
**RESUME HERE (Petrobangla):** PDF pages 139–172 still to extract (Gemini 503 overload on 2026-12-07). Use a NEW pack/prefix so
ids don't collide: `gemini_extract.py "<petro pdf>" --first 139 --last 172 --out content/questions/petrobangla/pbg_c.json
--pack petro-c --source map --exam-map scripts/ingest/petro/exam_map.json --book "Eminent পেট্রোবাংলা জব সলিউশন" --id-prefix pbgc
--split-halves --general-only`. Then BCIC QB (see above), Ovizatri, শীকর.

**RESUME HERE (Petrobangla + BCIC, 2026-12-08 00:05):** Gemini free tier = 20 requests/day per model FAMILY
(3.7-flash counts as 3.8-flash; 3.5-flash counts as 3.6-flash); resets ~14:00 Bangladesh time. Lite models tested on BCIC
pp. 1–2 and rejected (garbled Bangla, a wrong answer). Script now has a 5-min request timeout (a run hung 40 min).
- Petrobangla PDF 139–172: checkpoints 139–160 in `_work/gemini/petro-c` (gemini-3.5-flash) → rerun the same command with
  `--first 139 --last 172 --out content/questions/petrobangla/pbg_c.json --pack petro-c --id-prefix pbgc --model gemini-3.5-flash`.
- BCIC QB (67 pp): checkpoint 001_004 in `_work/gemini/bcic-g` → `"Question Bank/BCIC QB www.exambd.net.pdf" --first 1 --last 67
  --out content/questions/bcic/bcic_g.json --pack bcic-g --source heading --book "Eminent IBA জব সলিউশন (বিসিআইসি)"
  --id-prefix bcicg --general-only --batch 4 --model gemini-3.8-flash` (16 requests left).
