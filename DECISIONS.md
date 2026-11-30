# সিদ্ধান্তের খাতা (DECISIONS.md)

Where the spec was ambiguous, this is what was chosen and why. Change any of these by asking Claude.

| # | Date | Decision | Why |
|---|---|---|---|
| 1 | 2026-11-30 | **One open task per track.** An unticked task is carried over as বকেয়া and takes that track's slot; no second task is created for the same vocab list / memo topic / grammar / literature / subject until it is ticked. | "Cursor advances only when ticked" + "new days must not silently pile up". The list is capped at about 14 tasks, and যা বাকি তাই আগে. |
| 2 | 2026-11-30 | Memo topics per day = 3 minus open memo tasks. | Same reason as #1: unfinished topics count toward the daily 3. |
| 3 | 2026-11-30 | Flexible subjects: open (বকেয়া) ones count toward "প্রতিদিন কয়টি বিষয়". বাংলাদেশ বিষয়াবলি is separate and comes every day. | Spec lists E (Bangladesh, daily) separately from F (limited). |
| 4 | 2026-11-30 | If the phone was off/unopened for several days, missed days are **not** back-filled with tasks; they show as missed in the calendar. | Prevents a wall of tasks after a break. |
| 5 | 2026-11-30 | Day boundary uses `Asia/Dhaka` from settings, not the phone's time zone; a clock that goes backwards never re-plans an earlier day. | "Rollover must not depend on device clock changes." |
| 6 | 2026-11-30 | Streak: one missed day is forgiven (not counted, not reset); two missed days in a row reset it. The main number shown is consistency ("শেষ ৭ দিনের মধ্যে ৫ দিন"). | Streak protection, Section 9. |
| 7 | 2026-11-30 | Catch-up day = removes today's untouched optional chapter tasks (they come back tomorrow). Triggered only by the user from the banner. | "Pauses new flexible tasks for one day." |
| 8 | 2026-11-30 | Load-balancing suggestion: when each of the last 3 finished days had something unticked. Suggests fewer subjects/day (−2 if more than 3, else −1) and memo items −2 (min 5). Applied only on "কমান". | Section 9: never change without confirmation. |
| 9 | 2026-11-30 | Phase 1 "exam" sub-tasks are manual ticks; memo tasks have a "উত্তর লুকান" self-test. Real MCQ exams come in Phase 3. | No question bank is ingested yet. |
| 10 | 2026-11-30 | Grammar topic list = the Kabir Sir English PDFs in `English/kabir Sir English/` (+ Tense), excluding Synonym/Antonym (vocab) and Phrase & Idioms (memo topic). Editable in config.json. | Uses the material actually on the laptop; syllabus confirmation is Phase 2. |
| 11 | 2026-11-30 | Literature "periods" are finer than প্রাচীন/মধ্য/আধুনিক (16 Bangla, 12 English) so the rotation doesn't repeat every 8 days. Names only, no dates (dates vary by source). Confirm against the syllabus in Phase 2. | Avoid inventing facts; keep rotation useful. |
| 12 | 2026-11-30 | Marks: 35/35/30/20/10/15/15/15/15/10 (=200), with the exact subject names of the web mistake bank. **Verify against the syllabus images in Phase 2.** | Standard 200-mark preliminary distribution. |
| 13 | 2026-11-30 | Sample content (15 words, 64 memo items) written by Claude from general knowledge, marked `"sample": true` and shown with a "নমুনা" note. It is ignored automatically once real content exists. | Spec: seed a small sample so the app is usable before ingestion. |
| 14 | 2026-11-30 | JDK 21 instead of 17. | JRE 21 was already installed; AGP 9 supports 17+. |
| 15 | 2026-11-30 | `USE_EXACT_ALARM` (auto-granted on Android 13+) instead of asking for the exact-alarm permission. | Personal sideloaded app, so there is no Play policy issue. One permission screen fewer. |
| 16 | 2026-11-30 | Repo root = `~/BCS` (books stay there, gitignored) instead of a separate `~/bcs-prostuti`. | Books are already here; ingestion scripts can read them directly. |
| 17 | 2026-11-30 | Settings are stored as overrides on top of config.json defaults (only changed keys). | Lets config.json defaults change later without wiping the user's choices. |
| 18 | 2026-11-30 | adb backup uses an exported receiver protected by `android.permission.DUMP` (only the adb shell has it) plus `run-as` to pull the file. | Works without storage permissions; other apps can't trigger it. |
| 19 | 2026-11-30 | Room migration test infrastructure (Robolectric + MigrationTestHelper) is added with the first real migration; until then `MigrationGuardTest` checks every version has a migration. | Keeps the build light on an 8 GB laptop; v1 has nothing to migrate. |
| 20 | 2026-11-30 | Week in the calendar starts on Saturday. | Bangladesh convention. |
| 21 | 2026-11-30 | `update.sh` refuses to run with uncommitted code changes and needs a CHANGELOG line under "অপ্রকাশিত". | Every tag = exact code; "নতুন কী" is never empty. |
| 22 | 2026-11-30 | Marks updated to the 51st BCS split from the routine PDF: বাংলা ৩০, English ৩০, বাংলাদেশ ২৫, আন্তর্জাতিক ২৫, গাণিতিক যুক্তি ২০, বিজ্ঞান ১৫, ICT ১৫, মানসিক দক্ষতা ১৫, নৈতিকতা ১৫, ভূগোল ১০. | The routine (BCS Daily, 51st BCS) states it; replaces #12. |
| 23 | 2026-11-30 | Routine restarted as a second round with Day 1 = Tue 1 Dec 2026 (user's choice), not the batch calendar. Each of the 5 slots advances only when ticked. | User chose "Restart from Day 1 tomorrow". Own pace per slot, consistent with "cursor advances only when ticked". |
| 24 | 2026-11-30 | Weekly exam on **Friday** (user: "each friday night"), independent of routine Day 7 (which falls on Monday in the restart). Day 7 stays a self-test + revision day. | Both requests kept without moving the start date. |
| 25 | 2026-11-30 | While the routine is active the generic rotation (memo topics, grammar, literature, subject chapters) is off; open rotation tasks are archived at the switch. | The routine already covers those; running both would double the load. |
| 26 | 2026-11-30 | Live classes are shown as a note ("রেকর্ডিং থাকলে দেখে নিন"), not as tasks. | The batch's live classes are over; the restart has no live dates. |
| 27 | 2026-11-30 | Weekly exam = ~70% question bank (this week's subjects) + ~30% mistake bank, −0.5 per wrong, skipped = 0. With no questions yet it falls back to the mistake bank, or a manual tick. | Question bank is still being ingested. |
| 28 | 2026-11-30 | Mistake export entries with source "নমুনা প্রশ্ন (দেখে মুছে দিন)" are not imported (2 items). Written questions (no options, 5 items) are kept but excluded from MCQ quizzes. | They are the web app's placeholders. |
| 29 | 2026-11-30 | A daily optional "ভুল প্রশ্ন রিভিশন" task replaces the Phase 4 hourly MCQ notifications for now. | Spaced repetition needs a daily nudge; hourly notifications come with Phase 4. |
| 30 | 2026-12-01 | Expert- Job English: university-admission questions (ঢাবি, জাবি, IBA …) are included too, tagged with their source so they can be filtered (examBodies → "বিশ্ববিদ্যালয় ভর্তি"). Only the 44 chapters the author marks as BCS-relevant were processed. | User didn't answer; including is reversible, dropping isn't. |
| 31 | 2026-12-01 | Questions the parser can't read with certainty are not imported; they wait in content/_work/expert/chNN-pending.txt. Topic = chapter title. | "Do not invent facts" beats completeness. |
| 32 | 2026-12-01 | Routine no longer auto-starts: config `routineStart: null`; a "রুটিন শুরু করুন" card on আজ sets Day 1 (today / tomorrow). While waiting, only review/exam tasks appear. | User: "start Day 1 later"; friends get Day 1 on their own install. |
| 33 | 2026-12-01 | `content/mistakes/` is no longer bundled into the APK (personal data). The owner's mistakes stay in the phone DB (and backups). | Sharing the APK with friends must not ship Maruf's mistakes. |
| 34 | 2026-12-01 | Quotes are stored in kv["quotes"] (JSON list) — user data, backed up, no schema change. Shareable quotes can go in content/quotes/*.json (`bcs-quotes/1`), which only adds missing ids. | Avoids a Room migration for a small list. |
| 35 | 2026-12-01 | Question bank browsing groups by exam body via `config.examBodies` (first match on `source`; BCS also by `bcs` number) → subject → topic. | Same mechanism for any future exam (ব্যাংক, শিক্ষক নিবন্ধন …). |
| 36 | 2026-12-01 | Special BCS exams (e.g. 48th বিশেষ — dental/health): import only the general-subject questions; **skip the special-topic (professional) questions**. | User instruction. |
| 37 | 2026-12-01 | Routine is endless: after Day 112 it starts again at Day 1 ("রাউন্ড ২" …), no fallback to rotation. Once started there is no stop / change-date control; only "অগ্রগতি রিসেট". | User: "it continues … he can't stop". |
| 38 | 2026-12-01 | Custom exam splits questions by BCS marks (largest remainder), even with one topic per subject; a subject without enough questions gives its unused share to the others. Low-confidence questions excluded. | User's example: 50 questions, Bangla + English → by proportion. |
| 39 | 2026-12-01 | Bangla glyph clipping (১, conjuncts): text styles use includeFontPadding + LineHeightStyle.Trim.None and +3–4 sp line height. | Hind Siliguri glyphs exceed the ascent. |
