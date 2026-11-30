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
