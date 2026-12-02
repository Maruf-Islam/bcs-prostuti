# Weekly-stack redesign (Dec 2026) — working plan & resume checklist

User spec (2026-12-02): calm academic workspace; Sat–Wed stacking days, Thursday revision, Fri night–Sat memorizing exam.
Decisions: app picks the 3 Bangla topics (rotation, swappable) · Saturday's tasks unlock only after the weekly exam ·
build app first, transcribe vocab/idioms in batches ahead of pace · Android only.

## Model
- New routine id `weekly-stack` (default `settings.routineId`); mode string `weekly@<start>`; started from the আজ start card.
- Day phase (pure `plan/Week.kt`): Sat–Wed = STUDY (index 0–4), Thu = REVISION, Fri = FRIDAY (day: clear backlog; exam
  task opens at `examOpenTime` 18:00). Week = Saturday-start; "this week" = Sat…Fri containing the day.
- Tracks (one open task each, carry-over = অসমাপ্ত queue): `w:vocab` (5/day), `w:idiom` (20/day), `w:prep` (10, manual),
  `w:ows` (10, manual), `w:bn:<cat>` (3 of 7 categories/day, manual), reading `w:read:<stream>` (1 TOC chapter/slot, cursor
  on tick), `w:revision` (Thu), `w:exam` (Fri night). Rollover assigns a track only if it has no open task and
  `lastAssignedDay != today`; after a backlog task is ticked, `topUpToday()` assigns the missing tracks for today.
- Lock: while any open parent with createdDay < today exists, today's tasks are shown locked (must clear backlog first).
  Saturday: the Friday exam task is backlog → Saturday locked until the exam is done.
- Bangla categories (count/day): synonym 10, antonym 20, paribhashik 10, bagdhara 10, ekkothay 10, shobdojor 10,
  shuddhi 10. Rotation over 15 slots/week so all 7 appear; swap button.
- Reading groups (rotate per study day, cursor `w:group`): 1 bn-grammar(M)+bn-lit(N) · 2 geography(M)+ethics(N)+science ·
  3 bangladesh(M)+international(N) · 4 ict(M)+en-lit(N). Daily: math/mental alternating (M), en-grammar (N).
- Manual entries: Room table `entry` (DB v2): kind, term, answer, note, day, taskId, weekStart. Completing a manual task
  asks for entries first (target count shown).
- Memorizing exam: one MCQ per item learned this week (vocab, idioms, entries); prefer a bank question (BCS/Petrobangla/
  BCIC…) containing the term, else generated (distractors from same kind). −0.5/wrong. Wrong → mistake bank.
- Thursday Revision Hub: this week's items grouped subject → kind, each group with matching MCQs.
- 5 daily wrong-question prompts: notifications at 5 times; tap → recall card; status-bar badge.
- Counters: vocab/idioms/prep/ows/Bangla entries memorized, chapters read, streak.
- Theme: paper/neutral palette, crisp cards, drawers (bottom sheets) for input/stack/questions.

## Checklist
- [ ] content: toc (Topic of each chapters.pdf) → `content/toc/*.json`
- [ ] content: vocab Word Smart 1+2 merged alphabetical (English from text layer, Bangla from images) — batch 1
- [ ] content: idioms from Idioms/ — batch 1 (weeks 1–2)
- [ ] DB v2 (entry table, vocab_word definition/example/pronunciation) + migration + test + backup
- [ ] Week.kt + WeeklyEngine (pure) + tests
- [ ] PlanRepository weekly mode, top-up, lock, exam/revision tasks
- [ ] Memorizing exam builder + Revision Hub data
- [ ] UI: theme, Today dashboard, task cards, input sheet, stack drawer, Questions button, Revision Hub, exam card
- [ ] Notifications: 5 wrong-question prompts + recall screen
- [ ] CLAUDE.md / DECISIONS / CHANGELOG, tests, release
