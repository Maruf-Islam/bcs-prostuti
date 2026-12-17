# CLAUDE.md — বিসিএস প্রস্তুতি (BCS Prostuti) Android app

Personal, offline Android study app for one user (Maruf) preparing for the BCS preliminary (200 marks, 10 subjects).
**Goal #1: make it easy to stick to the daily routine and finish every day's tasks.** When unsure, choose whatever makes the
daily checklist faster to open, clearer to read and harder to ignore. **Goal #2: easy, safe frequent updates.**
The original full spec is `BCS_Prostuti_App_Prompt.md` (phases 1–9). Decisions taken on ambiguities: `DECISIONS.md`.

## Ground rules for every change
- **UI text in English** (since v1.20, user request): tabs Today / Exams / Notes / Progress / Settings (v1.25: Mistakes moved into Exams), headings,
  buttons, dialogs, notifications, settings, planner task titles. **Study content keeps its language**: Bangla questions,
  explanations, meanings, বিরচন items and Bangla MCQ stems stay Bangla. Numbers always 0-9 and dates "Sunday · Dec 6, 2026"
  via `core/Bn.kt` (`Bn.show()` turns Bangla digits in older stored text into 0-9; the `latinDigits` setting is ignored).
- **Never rename stored subject strings**: `question.subject` / `mistake.subject` stay the exact Bangla config `name`
  (dedupe, mistake imports, 9k rows depend on it). Screens show `SubjectNames.en(name)` / `SubjectDef.label`
  (config `subjects[].nameEn`); exam bodies show `ExamBody.label` (`nameEn`).
- **Content lives in `content/`**, never in Kotlin. Routine rules/defaults live in `content/config.json`.
- **Never lose data**: every Room schema change = bump `AppDatabase.VERSION` + add a `Migration` to `Migrations.ALL`
  + a migration test. Never `fallbackToDestructiveMigration`. Imports are upserts and never touch progress tables.
- Every change that adds a setting, schema field, content type or script **updates this file in the same commit**.
- Add one line (English since v1.20 — it is shown in the app's "What's new") under `## অপ্রকাশিত` in `CHANGELOG.md`,
  commit, then run `scripts/update.sh`. Shared content/APK for friends: `scripts/publish_public.sh` (see "Updates & sync").
- Phases 6–9 features hide behind feature flags (`config.json → features` + `settings.features`).
- Commit messages: clear, in English or Bangla. Never commit books/PDFs/photos, `backups/`, keystores, `local.properties`.
- Kotlin gotcha: never write a slash followed by a star (e.g. a glob like `content/` + `*.json`) inside a `/* … */`
  comment. Kotlin nests block comments, so the rest of the file silently becomes a comment (once it hid
  the whole `dependencies {}` block of `app/build.gradle.kts`). Use `//` comments for paths and globs.

## Build / install / update (Arch Linux)
| Command | What it does |
|---|---|
| `scripts/build.sh` | validate content + `./gradlew assembleDebug` |
| `scripts/test.sh` | `validate.py` + `./gradlew testDebugUnitTest` |
| `scripts/install.sh` | backup from phone → `adb install -r` |
| `scripts/update.sh` | **the one command**: backup → tests → bump version + CHANGELOG → build → install (USB or saved Wi-Fi) → verify launch → commit + tag `vX.Y` → GitHub push + Release with APK → `publish_public.sh` (friends' phones self-update) → `web/publish_web.sh --content` (website + its private content). Flags: `--major`, `--no-bump`, `--no-push`, `--no-publish`, `--no-web` |
| `scripts/backup.sh` | phone → `backups/backup-<time>-v<ver>.json` (via adb broadcast + `run-as`) |
| `scripts/restore.sh FILE` | push a backup JSON back into the app (replaces data; asks first) |
| `scripts/rollback.sh vX.Y` | build an older tag in a worktree and install it (handles DB downgrade via reinstall + restore) |
| `scripts/release.sh` | push + tag + `gh release create` with `release-apks/bcs-prostuti-vX.Y.apk` |
| `scripts/push-content.sh [group…]` | validate, merge `content/<group>/*.json` into `build/packs/pack-<group>-<date>.json`, `adb push` to `/sdcard/Download/bcs-packs/` |
| `scripts/validate.py [FILE…] [--fix-nfc]` | schema + sanity checks of all content (exit 1 on error) |
| `scripts/wifi.sh pair IP:PORT CODE` / `connect IP:PORT` | wireless debugging; the address is saved in `scripts/.adb-wifi` |
| `scripts/apply_corrections.py BACKUP` | fold the answers verified in the app ("সংশোধন প্রয়োজন") into `content/questions/**` + `scripts/ingest/user_corrections.json` (build.py re-applies) |
| `scripts/bump_version.py` | used by update.sh (versionCode+1, versionName X.Y+1, CHANGELOG section) |
| `python3 scripts/vocab/wordsmart_hub.py NOTE/word_smart_bangla_vocabulary_hub.html` | Word Smart I hub HTML (`const DATA = [...]`) → `content/vocab/wordsmart.json` (833 words, hub order, `"replace": true`) |
| `scripts/community/supabase.sql` | one-time setup of the community library (paste into the Supabase SQL editor; see "Community library") |
| `scripts/web/build_content.sh [--no-upload] [--dry-run]` | web version content: export with the app's parser → upload changed files to the private Supabase bucket (see "Web version") |
| `scripts/web/publish_web.sh [--content] [--no-push]` | web version: test + build `web/` → public repo `Maruf-Islam/bcs-prostuti-web` (GitHub Pages, https://maruf-islam.github.io/bcs-prostuti-web/); `--content` uploads content first. Run by `update.sh` (skip: `--no-web`) |
| `scripts/publish_public.sh [--all-content] [--no-apk]` | public updates repo clone (`../bcs-prostuti-updates`, env `UPDATES_DIR`): manifest with **config.json only** by default (user decision 2026-12-07: no book-derived content in public; `--all-content` mirrors everything shareable) → GitHub release with `release-apks/bcs-prostuti-vX.Y.apk` → `latest.json` (what AppUpdater reads; no API rate limit) |
| `.venv-ingest/bin/python scripts/ingest/gemini_extract.py "<pdf>" --first N --last M --out … --pack … --source "…" --book "…"` | scanned PDF pages → Gemini → `bcs-content/1` questions (see "Scanned PDF ingestion" below). `--list-models` = auth check |

- JDK: scripts use `/usr/lib/jvm/java-21-openjdk` (system default is 27 — too new for AGP). Don't run bare `./gradlew`
  without `source scripts/env.sh` first.
- SDK: `~/Android/Sdk` (cmdline-tools/latest, platforms;android-37.0, build-tools;37.0.0, platform-tools).
- Versions: Gradle 9.9.3, AGP 9.5.3 (built-in Kotlin), Kotlin 2.4.21, KSP 2.3.14, Compose BOM 2026.11.01, Room 2.8.5,
  WorkManager 2.12.0. compileSdk/targetSdk 37, minSdk 26. Versions in `gradle/libs.versions.toml`.
- Laptop has ~8 GB RAM: `gradle.properties` caps the daemon at 2 GB and compiles Kotlin in-process.
- Package / applicationId: `com.maruf.bcsprostuti`. Version in `version.properties` (never edit by hand).
- GitHub: private repo `bcs-prostuti`; confirm the login with `gh api user --jq .login`.

## Folder layout
```
app/src/main/java/com/maruf/bcsprostuti/
  BcsApp.kt, AppContainer.kt (manual DI + routineTick), MainActivity.kt (always opens on আজ)
  core/      Bn (Bangla digits/dates), DayClock (day in Asia/Dhaka, never moves backwards)
  data/      Entities, Daos, AppDatabase (+ Migrations), Converters
  content/   AppConfig (config.json model), ConfigRepository, ContentParser (pure), ContentImporter (Room upserts)
  settings/  Knobs (all tunables) + KnobsResolver, SettingsRepository, SettingsScreen/VM, Setup (permission checklist)
  plan/      PlanEngine (PURE day generator), PlanRepository (rollover, tick, split, catch-up, close-out, load balance)
  tasks/     TodayScreen/VM, TaskDetailScreen/VM
  notify/    Notifier, AlarmScheduler (exact alarms), Reminders (texts), Receivers (alarm, boot, SafetyNetWorker)
  stats/     Stats (consistency, streak with 1-day grace), ProgressScreen/VM
  backup/    BackupManager (JSON dump/restore), BackupReceiver (adb-only, DUMP permission)
  exam/      (Phase 3)   mistakes/ (Phase 4)   widget/ (Phase 5)   ui/ (theme, ornaments, AppRoot, WhatsNew)
  notes/     HTML notes   sync/ (updates repo, APK updater, workers)   community/ (shared notes + quotes library)
app/schemas/          exported Room schemas (commit them!)
content/              config.json, vocab/, memo/, <subject-id>/toc.json + ch-XX.json, questions/, mistakes/,
                      INGEST_LOG.md, REVIEW.md   (folders starting with "_" e.g. content/_work/ are ignored)
scripts/              see table above
backups/              phone backups (gitignored)
```
Book/source folders in the repo root (`Bangla/`, `English/`, …, `Question Bank/`, `NOTE/`, `Topic of each chapters.pdf`) are
**local only** (gitignored, possibly copyrighted).

## Look & feel (v1.20): "Poster Riso" (light) / "Dark Blue" (dark) — `ui/theme/Theme.kt`, `ui/components/Ornaments.kt`
Settings → Theme: System / Poster Light (`"light"`) / Dark Blue (`"dark"`). Tokens (Material scheme + `BcsColors`):
Poster: background #F4EFE2 (+ halftone `Modifier.dotCanvas`), cards #FCFAF3, surface #EAE2CF, highlight #FFF3B0, ink #14213D /
#3B4764, outline #14213D / #C6BEA9, primary crimson #B81D24, primaryContainer gold #E8A825, secondary navy #1B4965, tertiary
#D95D18, success #1B6B3A (#DFF3E6), error #A61920 (#FBE2E3). Dark Blue: background #0D1526, cards #152238, surface #1B2C47,
high #1F3557, text #F4F7FB / #B8C7E0, outline #5B8DEF / #2C436B, primary sky #4DA3FF, gold #F5C451, secondary coral #FF6B6B,
tertiary amber #FF9F43, success #5CE096 (#133827), error #FF6B6B (#3E1920).
Components: `PosterCard` (1.5 dp ink border, radius 10, hard zero-blur offset shadow `Modifier.hardShadow`; `StitchCard` is
an alias), `Stamp` (radius-6 bold pill with thin border: counts, dates, tags, small buttons). Type: Hind Siliguri everywhere
(bold display titles; its Latin is a clean sans and Bangla never clips).
Lists of memorized items: no per-row pencil — one **Edit / Done** toggle (`EditToggle`) per screen/sheet; in edit mode rows
highlight and a tap opens the dialog; long-press always does (`MemoItemView(editing, onEdit)`).

## Weekly-stack routine (default since v1.17) — `weekly/`
`settings.routineId = "weekly-stack"` (config default). Started from the আজ start card ("আজ থেকে" / "শনিবার থেকে", sets
`routineStart`); mode string `weekly` in kv `plan.mode`. Plan + checklist: `REDESIGN_PLAN.md`.
- **Calendar** (`Week.kt`, pure): week = Saturday→Friday. Sat–Wed STUDY ("স্ট্যাকিং দিন" 1–5), Thu REVISION, Fri FRIDAY.
- **Tracks** (`WeeklyEngine`, pure; one open task per track, assigned at most once per day via `lastAssignedDay`):
  `w:vocab` 5 Word Smart words/day (content/vocab/wordsmart.json = the Word Smart I hub, 833 words in the hub's order,
  groups of 20; cursor moves at assignment),
  `w:idiom` 20/day (memo topic `idioms`, content/memo/idioms-vm.json), `w:in:<kind>` typed entries (prep 10, ows 10 + 3 of the
  v1.36: daily `EntryKind.DAILY` = prep 10 · one-word 10 · সমার্থক 10 · বিপরীত 25 · পারিভাষিক 15, plus ONE extra of the day from `EntryKind.EXTRAS`
  (বাগধারা 10 · এক কথায় 15 · শব্দের উৎস 1 "দেশ : শব্দ" · Analogy 10 · Literary Terms 3 · শব্দজোড় 10 · শুদ্ধি 10) via `EntryKind.extraFor(studyIndex, Week.number)`,
  rotation continues across weeks; "বদলান" swaps the extra. Vocab 5, idioms 15/day. Idioms typed by hand: kv `edits.idioms.added` → memo rows
  `idiom-user-NNNN` (topic idioms, sortOrder 100000+) re-created before planning (`UserEdits.applyAddedIdioms`); duplicates skipped via `IdiomPool.key`.
  Counter chips on আজ are buttons → `WSheet.Learned` (everything memorized of that kind),
  reading `w:rd:<stream>` (v1.35: ONE subject per week, order `Reading.WEEK_ORDER`, 12-week cycle; one W_READ task per study day,
  title "<subject>: Day N/5", subtitle = that day's sub-indexes with start pages, `task.ref` = their chapter ids comma-separated).
  Rows come from content/toc/<stream>.json, built from `table_of_contents.md` (only `wk-*` ids are used; each row's notes = "day=N",
  start page only — no end pages; a sub-index longer than a day is split into "অংশ a/b" rows without a page). Progress = sum of the
  streams' cursors (cursor moves on tick, per stream): subject = (progress / 5) % 12, day = progress % 5 + 1;
  Thu `w:revision` (W_REVISION, ref = weekStart), Fri `w:exam` (W_EXAM, ref = weekStart, opens 18:00).
- **অসমাপ্ত queue**: open mandatory parents with createdDay < today (`PlanRepository.backlog`). While non-empty, today's tasks
  are shown locked; ticking a backlog task runs `assignWeekly` again (top-up) so its track gets today's task. Saturday is
  locked until Friday's exam is done.
- **Typed entries**: Room table `entry` (DB v2; kind, term, answer, note, day, weekStart = Saturday of the task's day,
  taskId). Input sheet requires ≥1 entry to finish (confirm if below the daily target). Backed up. Field labels/placeholders
  come from `EntryKindDef` (termLabel/answerLabel/noteLabel + hints). **Appropriate Prepositions**: term = the phrase with
  its preposition ("Abide by"), answer = অর্থ/meaning, note = example sentence (shown as "উদাহরণ: …"); its MCQ blanks the
  preposition in the example (`MemoQuiz.prepositionQuestion`; old entries with answer = a bare preposition still work).
  "একসাথে পেস্ট": `EntryParser` — one item per line, `term | answer | note` (or ` - ` / tab).
- **Editing items** (✏️ in the input sheet and the stack drawer, `EditItemDialog`): refs in `MemoEntry.ref`
  (`vocab:<id>@<taskId>`, `memo:<id>@<taskId>`, `entry:<id>`). Typed entries are updated in place; Word Smart words
  (word, meaning_bn, synonyms, antonyms) and idioms (item, answer, extra) go through `weekly/UserEdits`: kv
  `edits.vocab` / `edits.memo` (id → fields, backed up) + the content row; `ContentImporter` re-applies them after every
  vocab/memo upsert. Delete: typed entry → row deleted; word/idiom → removed from that day's task (`task.items`/subtitle).
- **Today screen**: header (day, date, Notes stamp, bell), stamps (phase, exam countdown, streak, counters), progress bar,
  **week strip** Sat–Fri with status dots (done / partial / missed / today; `WeeklyUi.week`) — tap a day → `DayPreview` (that
  day's tasks, or the planned routine for a future day) with "Back to Today"; the month label opens a calendar to jump to any
  date. One-line **stack strip** ("Weekly Stack (Day 2/5) · View all → · ?" — `?` = cycle info sheet) replaces the old
  explainer card; the phase card shows only for Thursday's hub / the Friday exam.
- **Flashcards** (`weekly/Flashcards.kt`): `FlashcardSession` (pure: Again → 3 cards later, Hard → end once, Easy → done) +
  `FlashcardDialog` (back = `MemoEntry.rows` when present — words/idioms — else answer + extra). Opened from task cards ("Cards"), the stack drawer and every Revision Hub group (beside MCQ).
- **Bedtime recall**: settings `bedtimeRecall` (default on) / `bedtimeTime` ("22:30"); alarm `BEDTIME` → notification
  (only if `WeeklyRepository.bedtimeDeck()` is non-empty: today's misses first, then today's words/idioms/entries, 10 cards)
  → tap opens the deck on Today (`AppContainer.openRecall`).
- **আমার লেখা** (`weekly/MyEntriesScreen.kt`, route `my-entries`; button on আজ beside "মুখস্থ" and in the Revision Hub):
  every typed entry of every week, newest first, grouped by week, search + kind filter, ✏️ edit/delete any time.
  The Revision Hub items have ✏️ too.
- Items render on one line as **term** : meaning, extra (`MemoItemView`). **Vocab = a card** (v1.25, `VocabCard`, used when
  `MemoEntry.rows` is non-empty): word + part of speech (`MemoEntry.tag`), then one labelled row each — Meaning (English
  definition), বাংলা (first 3 Bangla meanings), Synonyms (5), Antonyms (4), Example (1) — from `VocabText.rows`. A tap opens
  `VocabText.more` (only what the rows don't show: pronunciation, all Bangla meanings, all synonyms/antonyms, Word Smart
  notes, more examples, অভিধান, source) in a bordered panel under a divider, and the open card gets an ink border.
  `MemoEntry.answer`/`extra` (= `VocabText.short` / `VocabText.extra`) are still what flashcards and MCQs use.
  **Idioms use the same card** (v1.26, `IdiomText.rows`): answer "বাংলা। (note)" + extra "English · Ex: example" →
  Meaning / বাংলা / Note (trailing bracket of the answer, or a Bangla-only extra) / Example; nothing to expand.
  `covered = true` hides the meaning (vocab: every row value) behind a bar until tapped ("Hide meanings").
- **Stack drawer / Revision Hub = day pages** (`DayPager` in WeeklySheets.kt): day tabs "Day 1 · Sat · 5" + HorizontalPager,
  opens on the task's day; "Hide meanings" chip, "Cards · <day>" (flashcards of that page) and "Cards (all)". The hub
  shows the same tabs inside each subject → kind card (plain pages, `lazyPages = false`). The Today strip has no "?":
  "Weekly Stack · Day N of 5" + 5 segments, tap = cycle info sheet; the drawer has a "How the weekly stack works" link.
- **Replacing a vocab list** (`weekly/VocabReplace.kt`): a vocab pack with `"replace": true` deletes the list's words not in
  the file (+ their vocab_progress and `edits.vocab`); if a non-archived `W_VOCAB` task used a removed word, every such task
  gets the same number of words again from word 1 of the new list in day order and `w:vocab.cursor` = words handed out.
  A backup restore re-runs the bundled import so an old backup can't bring the old list back.
- **Memorizing exam** (`QuizMode.MEMORIZE`, exam-style, −0.5/wrong): `WeeklyRepository.buildExam` → `MemoQuiz.build`: one
  MCQ per item memorized that week; a matching bank question (same subject, kind's bank topics, term contained) else a
  generated one (distractors from the same kind; বানান শুদ্ধি uses spelling look-alikes). Wrong answers → mistake bank.
- **Thursday Revision Hub** (`revision/{week}`): week items grouped subject → kind, each group with "MCQ" practice.
- **"প্রশ্ন" button**: memorizing tasks → practice for the stack; reading tasks → bank topics matched to the chapter title.
- **5 daily recall prompts**: `WeeklyRepository.dailyPrompts` (kv `weekly.prompts.<day>`, due first then most-missed;
  answered in `weekly.prompts.done.<day>`); alarms PROMPT1–5 at 09:00/11:30/14:30/17:30/20:30 (channel `recall`); tap opens
  the prompts drawer (`AppContainer.openPrompts`); bell badge on আজ.
- Content batches (ahead of the user's pace): see INGEST_LOG "RESUME HERE (Weekly content)".

## Routine mode (active since v1.1) — `content/routine/batch-precision-v4.json`
The **Batch Precision রুটিন, সংস্করণ ৪** (BCS Daily, 51st BCS prelims, 16 weeks × 7 days) is the default routine
(`settings.routineId`). `config.json → routineStart` is **null**: nobody starts automatically — the "প্রতিদিনের রুটিন"
card on আজ ("আজ থেকে শুরু" / "কাল থেকে") sets Day 1 for *this install* (stored as a settings override), so every
friend's install starts at its own Day 1. **Once started it cannot be stopped or re-dated in the UI** (user rule);
only Settings → "অগ্রগতি রিসেট" (confirm dialog) clears progress and shows the start card again. Until then the
planner is in *waiting* mode (only review / weekly-exam tasks). While a routine is active the rotation (A–F) is OFF;
each day has five slots, each its own track `r:<slot>`:
`main` (Prelims Blueprint pages), `math` (গণিত / মানসিক), `bangla` (বাংলা বিরচন), `vocab` (VocabVision, 5 words),
`extra` (optional). A slot's cursor moves to the next routine day only when ticked (one open task per track, like
everything else), so a lagging slot doesn't block the others. Empty slots (no Extra on Day 7) are stepped over.
Switching modes archives the old mode's open tasks (`TaskStatus.ARCHIVED`). **The routine never ends**: the cursor
is absolute, day = `cursor % 112`, and from round 2 the subtitle says "রাউন্ড N" (don't call it a 112-day plan in UI).
- Source: `Batch Precision রুটিন — সংস্করণ ৪ - BCS_Daily_Routine_v4.pdf` (local only). Its Bangla text layer is broken
  (browser-printed), so `scripts/routine/trans.py` holds the Bangla text read from page images and
  `scripts/routine/gen.py` merges it with page numbers / vocab / Extra from the text layer → regenerate with
  `python3 scripts/routine/gen.py`.
- Pages 24–49 of that PDF are the *Prelims Blueprint* index (chapter → page) — use them for toc.json files later.
- **Weekly exam**: every `weeklyExamDay` (5 = Friday) a mandatory `EXAM` task (track `exam:weekly`); it opens the quiz
  built from the last 7 days' subjects (routine week subjects / rotation chapters): ~70% question bank + ~30% mistake
  bank, −0.5 per wrong answer, results in `exam_attempt`, wrong answers go to the mistake bank.
- **Mistake review**: when items are due, an optional `REVIEW` task "Mistake review: N" (cap `mistakeReviewPerDay`, `mandatory = false`). It never stacks across days: `PlanRepository.ensureToday()` archives any open `REVIEW` task with `createdDay < today` (`TaskDao.archiveOpenBefore`), `WeeklyUi.allDone` checks `mandatoryComplete && backlog.isEmpty()`, and `Reminders` ignores optional tasks for overdue alerts.
- **ভুল প্রশ্ন screen** (since v1.25 opened from the "Mistakes" card at the top of Exams, route `mistakes`, back arrow): subjects sorted by mistake count → topics → questions; shows non-stacking today's optional review (`Srs.todayReviewRemaining`, capped at `mistakeReviewPerDay`, 0 once done today) instead of an accumulating "due today" backlog.
- **Graduation** (`mistakes/Graduation.kt`, since v1.17): `Srs.onAnswer(…, zone)` grows the streak only on a correct
  answer on a LATER calendar day (knobs timezone) than `lastReviewed`. At streak ≥ 3 with ≥ 2 options
  (`Srs.shouldGraduate`) the mistake is upserted into `question` as `grad-<id>` (`Srs.toQuestion`; skipped if the bank
  already has the same `normKey`) and deleted from `mistake`; kv `mistakes.graduated` = list {normKey, questionId,
  mistakeId, subject, at} → "আয়ত্তে (পরীক্ষায় যুক্ত): Nটি". Bundled/imported mistake exports skip graduated normKeys;
  a content import that brings the same question drops the `grad-` copy (`dedupeAgainst`). Mastered mistakes from before
  are swept once per app start. A later wrong tap re-adds it to ভুল প্রশ্ন with streak 0.
- **Question bank search**: top level of প্রশ্নব্যাংক — debounced (300 ms) `ContentDao.searchQuestions` (LIKE on question /
  options / explanation, 200 max) on IO, limited to the chosen exam filter.
- **QuestionIndex** (`bank/QuestionIndex.kt`, `AppContainer.questionIndex`): cached question metadata with exam bodies
  precomputed (loaded once on IO); used by পরীক্ষা (5 bank counts in one pass, `flowOn(IO)`), প্রশ্নব্যাংক, custom exam
  and `ExamRepository`. **Call `invalidate()` after anything that changes `question` rows** — wired into ContentImporter
  (`onContentChanged`), Corrections (`onChange`), Graduation, BackupManager (`onRestored`).
- **Custom exam** (পরীক্ষা → নিজের পছন্দের পরীক্ষা, `exam/CustomExamScreen.kt`, mode `custom`): exam source
  (বিসিএস / পেট্রোবাংলা / বিসিআইসি / সব), typed question count, subjects + optional topics. `QuizBuilder.allocate`
  splits the count by each subject's BCS marks (largest remainder; a subject short of questions gives its share to
  the others); random high-confidence questions; exam-style, −0.5 per wrong.
- **Question bank** (পরীক্ষা → প্রশ্নব্যাংক, `bank/QuestionBank.kt`): exam body → subject → topic → questions.
  Every MCQ (bank + ভুল প্রশ্ন list) is a `McqCard`: answers hidden by default ("সব উত্তর দেখুন" toggles all),
  options are buttons — a tap shows right/wrong, the correct option and the explanation. Taps go through
  `ExamRepository.recordTap` (same rules as a quiz: wrong → mistake bank; a mistake answered → SRS step).
- **সংশোধন প্রয়োজন** (`bank/Corrections.kt`): low-confidence questions show an orange banner (book's answer + doubt
  note); tapping an option saves it as the answer; "প্রশ্ন/অপশন সম্পাদনা" edits question text, options and the
  right one (no / two right options, misprinted word): kv["corrections"] {id: {answer, at, question?, options?}}
  → `Corrections.fixed()` rewrites the row (confidence 'high' → joins quizzes). `ContentImporter` re-applies corrections after every question upsert.
  Exam hub button "সংশোধন প্রয়োজন" (`ExamFilter.FIX`) lists them. Fold into content: `scripts/apply_corrections.py`.
- **Quotes** (`quotes/`): kv `quotes`; a random one on the start splash.

## How a day is built in rotation mode (Section 3 of the spec)
`PlanEngine.plan(PlanInput) -> PlanOutput` is pure; `PlanRepository.ensureToday()` runs it once per day (idempotent).
- **Tracks**: each task occupies a track: `vocab`, `memo:<topicId>`, `grammar`, `lit:bn`/`lit:en`, `subject:<id>`.
  **A track with an open task gets no new task** — the unticked one is carried over as বকেয়া. So days never pile up,
  and the max open list is ~14 tasks.
- A. Vocab (mandatory): next `vocabPerDay` words in (listId, sortOrder) order; cursor in track `vocab` (or `vocab:sample`).
  When exhausted, tops up with review words (most-missed, then least-recently shown — `vocab_progress`).
- B. Memo (mandatory): `memoTopicsPerDay` topics minus open memo tasks; picks least-recently-assigned
  (+ bonus for exam score < `weakScoreThreshold`, Phase 3). Items: next `memoItemsPerTask`, wrap only after the pool is
  exhausted. Sample items are used only while a topic has no real items (separate cursor `memo:<id>:sample`).
  Sub-tasks: "মুখস্থ করুন", "পরীক্ষা: নিজেকে যাচাই".
- C. Grammar (mandatory): `grammarTopics[cursor % n]`. D. Literature (mandatory): alternates বাংলা/English by which side
  was assigned less recently. Sub-tasks: "নোট পড়ুন" + exam.
- E. `bangladeshSubject`: one chapter/day. F. `flexibleSubjects`: `subjectsPerDay` (0 = all) in rotation (`flex-rotation`
  cursor); open ones count toward the limit. No chapters known yet → generic "অধ্যায় N".
- **Cursor advances only on tick** for GRAMMAR / LITERATURE / CHAPTER (`PlanEngine.cursorAfterStatusChange`; unticking
  reverts it if nothing moved past). Vocab/memo cursors advance at assignment (the task keeps its item ids).
- Chapters with a page range longer than `splitPagesOver` get page sub-tasks of `chunkPages`. Any task without sub-tasks
  can be split by the user ("ছোট ধাপে ভাগ করুন"). Parent is done ⇔ all sub-tasks done.
- **Rollover**: exact alarm at 00:00:30 in `knobs.timezone` (Asia/Dhaka) + on app open/boot/worker. Finalizes earlier
  days' `DayPlan` snapshot, refreshes `carriedDays`, generates today. Missed days are not back-filled (shown as missed).
  `plan.lastPlannedDay` guards against the device clock going backwards.
- Day list (`TaskDao.observeDay`): parents with `createdDay <= day AND (OPEN OR doneDay >= day)`. Groups on আজ:
  আগে করুন (pinned by close-out) → বকেয়া (createdDay < today) → আবশ্যিক → অন্যান্য.
- Warnings: age 1 amber, 2 orange, ≥ `overdueRedDays` (3) red + persistent notification. Catch-up banner when open
  বকেয়া ≥ `backlogThreshold`: deletes today's *untouched* flexible tasks and marks `DayPlan.catchUp`.
- "সম্পূর্ণ" = all mandatory tasks on that day's list ticked (or, if none, all tasks).
- Streak: one missed day doesn't break it; two in a row do. Consistency: "শেষ ৭ দিনের মধ্যে ৫ দিন".
- Load balancing: last `loadBalanceDays` finished days all had unticked tasks → banner suggests fewer subjects/items.
  **Never changed without the user tapping "কমান".**
- Close-out card after `eveningTime` (or when all done): "কাল কোনটা আগে করবেন?" → `task.pinnedDay = today+1`.

## Notifications
Channels `routine`, `recall`, `overdue` and `updates` (new app version, see "Updates & sync"). Alarms (`AlarmScheduler`, `setExactAndAllowWhileIdle`, `USE_EXACT_ALARM`):
ROLLOVER 00:00:30, MORNING `morningTime`, AFTERNOON `afternoonTime` (if `afternoonNudge`), EVENING `eveningTime`.
Morning always (if anything open); afternoon/evening only if something is unticked, text names what's left.
Re-armed after every fire, on boot/package-replaced/time-change (`BootReceiver`) and by `SafetyNetWorker` (every 3 h).
Texts are templates in `config.json → texts` (`{total}`, `{overdue}`, `{left}`, `{names}`, `{count}`, `{days}`).
Phase 4 adds the 24 hourly MCQs (quiet hours `quietStart`–`quietEnd`, already in settings).

## HTML study notes (`notes/`, v1.20, no Room migration)
- Files: `filesDir/notes/user/<id>.html` (imported on this phone, id `u-<sha256 prefix>`; shared with everyone through the
  community library unless sharing is off — see below), `filesDir/notes/community/c-<sha12>.html` (added by other users) and
  `filesDir/notes/shared/<id>.html` (bundled `content/notes/**/*.html` — BundleContentTask copies .html too — or synced;
  id `s-<path slug>`). Metadata: kv `notes.index` = JSON list `{id, title, subject, tags[], fileName, source user|shared,
  addedAt, lastOpenedAt, hidden, key, shareKey, keepPrivate}` (`key` = duplicate fingerprint, `shareKey` = library id).
  Importing a file whose fingerprint (or id) is already here — mine, shared or community — is refused ("already exists"). Title from `<title>` (else `<h1>`), editable with the subject (10 subjects or "General").
  User notes can be deleted; shared notes only hidden/restored (a sync would bring them back).
- **Notes tab** (bottom bar, v1.25, `NotesHub` in NotesScreen.kt, route `notes`): two tabs — Study Notes (`NotesScreen`,
  `onBack = null`) and Quotes (`QuotesScreen`, `onBack = null`; the old `quotes` route is gone). The Exams screen no longer
  has Notes/Quotes cards; "Import questions (JSON)" is a slim line at the foot of its Question Bank card.
- `NotesScreen` (search, subject chips, "+ Import" HTML via OpenDocument, Edit toggle → rename/subject/delete|hide);
  entry points: the Notes tab and the "Notes" stamp on Today (switches to the tab). Routes `notes`, `note/{id}`.
- `NoteViewerScreen`: WebView in `AndroidView`; JS + DOM storage on, file/content access off, zoom on; loaded with
  `loadDataWithBaseURL("https://<id>.local.bcsnotes/", …)` — **one origin per note** so localStorage never mixes between
  notes; external http(s) links open the browser; CDN sub-resources load when online. Reset (clears kv state + the origin's
  web storage), Reload, Browser (FileProvider copy in cache/shared).
- **State bridge**: `NoteHtml.BRIDGE_JS` is injected at the top of `<head>` → `window.notebookAppApi = {getAppState(),
  setAppState(obj), notifyAppReady()}` (all return Promises — notes `await` them and call `setAppState(s).catch(…)`) backed by `@JavascriptInterface BcsNoteBridge` → kv `note.state.<noteId>` (user data,
  in backups). NotebookLM/Gemini interactive notes then remember answers, flipped cards, open sections, language, theme.

## Updates & sync (v1.20, `sync/`) — free, no server
- Public repo `config.json → updateRepo` (default `Maruf-Islam/bcs-prostuti-updates`; the code repo stays private).
  One-time: `gh repo create Maruf-Islam/bcs-prostuti-updates --public --description "BCS Prostuti shared content and app releases" --add-readme`.
- `manifest.json` (`bcs-manifest/1`): `{schema, updatedAt, files:[{path, sha256, size, title?, subject?}]}`, paths relative to
  `content/` (written by `scripts/build_manifest.py`, run by `scripts/publish_public.sh`).
- **Shared** (synced): config.json, routines, question banks (+ merged.json), vocab/memo/toc packs, quotes packs, HTML notes,
  APK releases. **Private, never overwritten or uploaded**: mistake table, typed entries, note state (answers inside a note),
  tasks/day plans/tracks/vocab progress/exam attempts, corrections, settings overrides. Notes and quotes the user adds go to
  the community library (below) while `shareMine` is on (since v1.22, user request — DECISIONS #51). Rule in code:
  `SyncPlan.isShareable` (json/csv/html, no `mistakes/`, no `_`/`.` folders, no `..`) — same in build_manifest.py.
- `ContentSync.syncNow()`: GET raw manifest → `SyncPlan.changed` vs kv `sync.hashes` → download each file, verify SHA-256,
  JSON/CSV → `ContentImporter.importText` (caches invalidated there), HTML → `NoteStore.putShared`; kv `sync.hashes` saved
  after every file, `sync.lastAt` at the end. Settings → "Updates & Sync" card ("Sync Content Now", daily background
  `SyncWorker` on unmetered network when setting `autoSync`).
- `AppUpdater`: GitHub `releases/latest` of updateRepo (no token) → newer tag than `BuildConfig.VERSION_NAME`
  (`SyncPlan.isNewer`) → banner in Settings + badge on the Settings tab → "Download & Update" (cache/updates, FileProvider
  `${applicationId}.files`, `REQUEST_INSTALL_PACKAGES`) or "Release page". APKs must keep the same signing key.
- **Update notification** (v1.25): `AppUpdater.check(notify = true)` posts once per tag (kv `update.notified`) on channel
  `updates` (`Notifier.showUpdate`): "Version vX.Y is out … Download it from GitHub: <release page>"; tap = release page in
  the browser, actions "Download APK" (direct asset URL) and "Open app" (`MainActivity.EXTRA_OPEN_SETTINGS` → Settings tab).
  Checked by `CommunityWorker` every 6 h (any network), `SyncWorker` daily, and on app open if the last check is > 6 h old
  (`checkIfStale`) — all only while `autoSync` is on. The manual "Check app update" button doesn't notify.
- Manifest permissions: INTERNET, ACCESS_NETWORK_STATE, REQUEST_INSTALL_PACKAGES; FileProvider paths `res/xml/file_paths.xml`.

## Community library (v1.22, `community/`) — notes, quotes and imported MCQs everyone adds
- Backend: a free **Supabase** project; `config.json → community {url, key}` (project URL + public anon/publishable key;
  empty = feature hidden/off). One-time setup: `scripts/community/supabase.sql` in the SQL editor. Tables `notes(sha PK, title,
  subject, html, size, created_at)` and `quotes(norm PK, text, meaning, author, topic, created_at)`, row-level security:
  the public key can only SELECT and INSERT (owner deletes spam in the dashboard). Duplicate insert → HTTP 409.
- Fingerprints (`CommunityKeys`, same formula in the SQL trigger): note = SHA-256 of the HTML minus ASCII whitespace
  (server computes it, never trusts the phone); quote = NFC + lowercase text minus spaces/quotes/punctuation (`।`, `…`, dashes).
- `Community` (AppContainer.community): `shareNote(id)` after the import dialog's Save (per-note "Share with everyone"
  switch → `keepPrivate`), `checkQuote(text)` before saving a new/changed quote (local duplicate → "This quote already
  exists"; in the library → theirs is added here instead), `shareQuote(q)`, `syncNow()` = upload pending (user notes
  without shareKey, quotes not `shared`) + download missing notes (`putCommunity`, source "community") and quotes
  (`mergeCommunity`, origin "community"; deleted ones remembered in kv `quotes.dismissed`). kv `community.lastAt`.
- **Imported MCQs** (table `questions`, `scripts/community/supabase_questions.sql`, also appended to supabase.sql):
  key = `CommunityKeys.questionKey` (SHA-256 of Srs.normKey(question) + sorted normKey(options)); upload = questions with
  id `imp-…` not in kv `community.questions.sent`, bulk POST `on_conflict=key` + `resolution=ignore-duplicates` (the
  same MCQ from two people is stored once; the import message says how many were already shared). Download = rows with
  `created_at >= kv community.questions.at − 10 min` → `ContentImporter.importQuestions` (same rules as an own file:
  a question already in the bank only gets its exam added to `source`); downloaded ids are marked sent.
- When: right after adding (Exams → Import questions also shares), on opening Notes / Quotes, Settings → "Sync Content Now", `SyncWorker` (daily) and
  `CommunityWorker` (every 6 h, any network, if autoSync). Settings switch "Share notes & quotes I add" = `shareMine`.

## Web version (`web/`, since 2026-12-07 — plan + stage checklist: `WEB_PLAN.md`)
Full browser version of the app (decisions in WEB_PLAN.md): Vite + React + TypeScript + Dexie (IndexedDB), full-width layout (lists flow into columns ≥ 900px via `.grid` / `.list-rows`; notes fill the window), hash routes
(`#/exams`, `#/bank/bcs?subject=…`), same Poster/Dark Blue tokens (`web/src/ui/theme.css`), bottom bar like the phone.
- **Public site, private content**: the built site (GitHub Pages, public) contains only `content/config.json`. Questions,
  vocab, idioms/memo items and chapters are downloaded after sign-in (Supabase Auth, email + password) from the PRIVATE
  bucket `web-content`; the storage policy allows emails in `public.web_allowed` (`scripts/web/supabase_web.sql`).
- **Content export**: `scripts/web/build_content.sh [--no-upload] [--dry-run]` → `WebContentExportTest` (runs only with
  env `BCS_WEB_OUT`) parses `content/` with the app's own `ContentParser` (same ids/subjects/topics as a phone; merged
  duplicates removed; no routine, no `mistakes/`) → `build/web-content/{questions-<group>,vocab,memo,chapters}.json` →
  `scripts/web/upload_content.py` writes `manifest.json` (`bcs-web-content/1`, sha256 per file) and uploads changed
  files with `SUPABASE_SECRET_KEY` from `.env` (never printed/committed). The site downloads only changed files, checks
  each sha256, keeps question rows tagged with their file (`_file`).
- **Progress = the phone's tables** (same names/fields as Room, `web/src/data/types.ts`); moved with the backup file:
  web Settings → "Import phone backup" (replaces web progress, content rows ignored, one-step undo) / "Export for phone"
  (`progressOnly: true`, empty content arrays). Phone side: `BackupFile.keepsContent` → restore keeps the content tables
  and merges kv (`BackupFile.mergeKv`: backup wins, phone-only keys like `notes.index` stay); every restore first writes
  a safety copy (`writeInternal`). Web settings use the same kv `settings.overrides`. Device-only web state = Dexie `meta`.
- **Live**: https://maruf-islam.github.io/bcs-prostuti-web/ (repo `Maruf-Islam/bcs-prostuti-web`, built files only, Pages
  from `main` /). Friends: Supabase → Table Editor → `web_allowed` → insert their lower-case email; they sign up on the site.
  The secret key in `.env` must be on a line `SUPABASE_SECRET_KEY=sb_secret_…`.
- **Stale cache**: GitHub Pages sends `max-age=600`, so a reload right after a deploy can show the old site. Every build
  writes `version.json` (`{build, version}`, Vite plugin `versionFile`); `ui/update.ts` fetches it with `no-store` on
  start (newer → `location.replace(?v=<build>)`) and when the tab is shown again (newer → "Reload" bar, never mid-quiz).
- Dev: `cd web && npm install && npm run dev` → `http://localhost:5173/?dev` (no sign-in; serves `build/web-content`
  via a serve-only Vite plugin, never in `vite build`). `npm test` (Vitest) · `npm run build` (tsc + vite).
- Ported logic lives in `web/src/core|data|…` with `*.test.ts` mirroring the Kotlin tests; keep both in sync when a rule
  changes (e.g. Srs, Week, MemoQuiz).
- **Exams on the web** (stages 1–2): `data/bank.ts` = in-memory QuestionIndex (corrections from kv `corrections` applied
  at read time, exam bodies precomputed, `invalidateBank()` after content sync / correction / graduation / import);
  `data/exams.ts` = recordTap / finish / graduation (same mistake ids: `idFor(normKey)` — parity checked against a real
  backup, all 135 mistakes identical). Screens: Exams hub (Mistakes card, Custom exam, Question Bank buttons, score
  trend, past exams), `#/bank/<exam>/<subject>/<topic>` (search, BCS-number chips, tap-to-answer, Needs-correction fix +
  edit), `#/quiz/<practice|review|custom>`, `#/custom`, `#/mistakes/<subject>/<topic>`.
- **User question rows** (`grad-…` mastered mistakes, `imp-…` own imports) are progress: Dexie `_file = "user"`, exported
  in the web backup's `questions`; the phone's progress-only restore upserts them (never clears content).
- **Web scope** (user decision 2026-12-07): reading + practice, no daily tasks. Bottom bar Vocab · Exams · Notes ·
  Progress · Settings (opens on Vocab). Vocab (`data/vocab.ts`, `core/memo.ts` = port of VocabText/IdiomText/EntryKind/
  MemoQuiz): Word Smart words, idioms, typed entries as cards with kv `edits.vocab`/`edits.memo` applied, 20 per group,
  `#/quiz/memo?src=words|idioms|entries&g=N|kind=K`. Flashcards (`core/flashcards.ts` = FlashcardSession port, `ui/Flashcards.tsx`: back = the card rows; keys Space / 1 / 2 / 3) per group, search result and entry kind. **Learned** (web only, user request): every flashcard rating is saved in kv `vocab.learned` (`{ref: {status, easyDays[], at}}`, `core/learned.ts`): Easy → learned ✓, Easy on 3 different days → mastered ★, Again → learning; travels with the backup (the phone ignores it). Vocab tabs: Words · Idioms · Learned (· Phone entries only when the backup has typed entries); group shows "x/20 learned", "Cards · not learned yet"; `#/quiz/memo?src=learned&st=`; easy days count on the heatmap. Notes (`data/notes.ts`): community `notes`/`quotes` tables (read with
  the signed-in session), HTML cached in Dexie `noteHtml`, shown in a sandboxed iframe (`allow-scripts`, no same-origin)
  with a postMessage bridge = `notebookAppApi` (Promises) + in-memory localStorage; `#section` links scroll inside the note and other relative links are ignored (a srcdoc frame resolves them against the SITE URL and loaded the whole site — sign-in page — into the note; `main.tsx` also refuses to render the app when framed); state in kv `note.state.<phone note id>`
  (`notes.index` shareKey → id, else `c-<sha12>`). Quotes = kv `quotes` + library ones not in it.
- **Imports on the web**: Exams → "+ Import questions (JSON)" (`data/importer.ts`, `core/importParse.ts` = ports of
  SimpleQuestions + QuestionSorter + the mistake-export parser): own MCQs → Dexie `_file "user"` rows `imp-<sha1(normKey)>`
  (a question already in the bank is not added; only user rows take the new exam name), shared to the community
  `questions` table like the phone (same key, kv `community.questions.sent`, honours `shareMine`); mistake exports →
  Mistakes (merged). Notes → "+ Import HTML" (title from <title>/<h1>, subject, "Share with everyone" = insert into
  community `notes`, phone gets it too; off or offline → Dexie `localNotes`, this browser only, id `w-<sha12>`, deletable).
  Duplicate notes (CommunityKeys.noteKey) are refused.
- **Writing / editing notes on the web** (user request 2026-12-08): Notes → "+ New note" (`screens/NoteEditor.tsx`, route
  `#/note-edit/<id|new>`): title, subject, contentEditable rich text (B/I/U, H2/H3, lists, Mark, quote, link, line;
  `cleanHtml` keeps only plain formatting tags on paste and save). Stored in kv `notes.written` = list `{id "n-…", title,
  subject, body, createdAt, updatedAt, shared?[library shas], deleted?}` (delete = tombstone) — travels with the web
  backup; `importBackup` merges it (newest `updatedAt` wins, `data/notesKv.ts` = pure part). Shown via `renderWritten`
  (standalone page; viewer has an Edit button). "Share with everyone" inserts the rendered page into community `notes`
  (insert-only: each share adds a copy; my shared copies are not listed twice). Edit / Done toggle on the list: rename /
  subject for every note — written ones and private imports (Dexie `localNotes`) change in place, library notes only for
  this user via kv `notes.web` (sha → {title, subject, hidden}, merged on import, backup wins per note); delete (mine),
  hide / restore (library, "Hidden" chip).
- **Activity / heatmap**: kv `activity.opened` = sorted JSON list of epoch days the app was opened; phone appends in
  `MainActivity.onResume` (`core/Activity.kt`), web on start/visibility. Restores and web imports **union** the lists
  (`BackupFile.mergeKv`, web `importBackup`). Web Progress = GitHub heatmap (Sat–Fri rows, 53 weeks; count = opened 1 +
  tasks done + exams ×2 + entries + mistake reviews), current streak (today or yesterday back), longest, totals.

## Settings (`settings/Knobs.kt`)
Defaults = `config.json → settings`; the user's in-app changes are stored as **overrides** (only changed keys) in
`kv["settings.overrides"]`, so editing a default in config.json changes it unless the user overrode that key.
| key | default | meaning |
|---|---|---|
| examDate | null | "YYYY-MM-DD", countdown on আজ |
| timezone | Asia/Dhaka | day boundary |
| morningTime / afternoonTime / eveningTime | 07:00 / 15:00 / 21:00 | "HH:mm" |
| afternoonNudge | true | |
| quietStart / quietEnd | 00:00 / 06:00 | Phase 4 MCQ quiet hours |
| vocabPerDay | 5 | |
| memoTopicsPerDay | 3 | |
| memoItemsPerTask | 7 | clamped 5–10 |
| examQuestions | 10 | Phase 3 |
| subjectsPerDay | 0 | 0 = all flexible subjects |
| splitPagesOver / chunkPages | 15 / 10 | page sub-tasks |
| backlogThreshold | 10 | catch-up banner |
| loadBalanceDays | 3 | |
| overdueRedDays | 3 | red + persistent notification |
| weakScoreThreshold | 0.6 | Phase 3 rotation bonus |
| theme | system | system/light/dark |
| latinDigits | true | numbers as 0-9 (false = ০-৯) |
| routineId | batch-precision-v4 | "" = rotation mode |
| routineStart | 2026-12-01 | routine Day 1 (changing it restarts the routine) |
| weeklyExam / weeklyExamDay / weeklyExamQuestions | true / 5 (Fri) / 25 | Friday exam |
| mistakeReviewPerDay | 20 | daily review cap |
| features | {mock, flashcards, currentAffairs, studyTimer, weeklyReport, restDay, writtenNotebook: false} | flags (unbuilt ones are hidden) |
| bedtimeRecall / bedtimeTime | true / "22:30" | 3-minute bedtime recall notification |
| autoSync | true | daily background content sync + update check (unmetered); community sync every 6 h |
| shareMine | true | upload the notes, quotes and imported MCQs I add to the community library |

## Database (Room, `bcs.db`, version 3) — exact schemas
CONTENT tables (upserted from content/, may be overwritten):
- `subject(id PK, name, shortName, marks, sortOrder, kind)` — synced from config.json.
- `chapter(id PK, subjectId, sortOrder, title, notes(markdown), sourceBook?, pageStart?, pageEnd?, topicId?)`
  `topicId` null = book chapter (rotation). Topic notes use `grammar:<id>`, `lit:bn:<id>`, `lit:en:<id>`, `memo:<id>`.
- `memo_item(id PK, topicId, sortOrder, item, answer, extra?, sourcePage?, confidence, sample)`
- `vocab_word(id PK, listId, sortOrder, word, meaningBn, synonyms[json], antonyms[json], sample)`
- `question(id PK, subject(exact name), topic, chapterId?, question, options[json], answer, explanation, source, bcs?, answerSource, confidence)`

PROGRESS tables (user data — only the app writes them):
- `day_plan(day PK epochDay, generatedAt, catchUp, finalized, total, done, mandatoryTotal, mandatoryDone, complete)`
- `task(id PK auto, parentId?, type VOCAB|MEMO|GRAMMAR|LITERATURE|CHAPTER|SUB, trackKey, ref, items[json], title,
  subtitle, mandatory, status OPEN|DONE, createdDay, doneDay?, doneAt?, carriedDays, pinnedDay?, cursorValue?, sortOrder)`
- `track_state(trackKey PK, cursor, lastAssignedDay?, cycle)`
- `vocab_progress(wordId PK, shownCount, missCount, lastShownDay?)`
- `exam_attempt(id PK auto, kind, refId, subject, topic, startedAt, finishedAt?, total, correct, wrong, skipped, score, answersJson)` (Phase 3)
- `mistake(id PK, subject, topic, question, options[json], answer, myAnswer, explanation, source, answerSource, addedAt,
  streak, reviews, wrongCount, lastReviewed?, normKey)` (Phase 4; same fields as the web mistake bank)
- `kv(key PK, value)` — settings overrides, imported config, lastPlannedDay, closeOutDay, whatsnew, content stamp…
- `entry(id PK auto, kind, term, answer, note, day, weekStart, taskId?, createdAt)` (v2, weekly routine typed items)
- `vocab_word` v2 adds `definition, example, pronunciation, source` (Word Smart); v3 adds `pos` (v/n/adj),
  `notes`, `examples`, `detail` (JSON lists: Word Smart notes, example sentences, dictionary lines)
- Migration tests: `MigrationTest` (Robolectric + MigrationTestHelper; schemas are added to the debug assets for it)

### Schema changes (checklist)
1. Change the entity; bump `AppDatabase.VERSION` to N.
2. Add `Migration(N-1, N)` to `Migrations.ALL` (plain SQL `ALTER TABLE … ADD COLUMN … DEFAULT …` / `CREATE TABLE …`).
3. Build once so KSP exports `app/schemas/.../N.json`; commit it.
4. Add a migration test. First time: add `testImplementation("androidx.room:room-testing")` + Robolectric
   (`org.robolectric:robolectric`, `androidx.test:core`), `android.testOptions.unitTests.isIncludeAndroidResources = true`,
   add `app/schemas` to test assets, and write `MigrationTestHelper` test: create DB at N-1 with sample rows, run
   `runMigrationsAndValidate(N, true, *Migrations.ALL)`, assert rows survive.
5. `MigrationGuardTest` fails if a version has no migration path.
6. Update BackupManager if a table was added, and the schema list above.

## Content formats (all UTF-8, Unicode NFC — `validate.py --fix-nfc` fixes)
Every content JSON is an envelope: `{"schema":"bcs-content/1","pack":"<name>", <sections>}` with any of:
```jsonc
"chapters":  [{"id":"bangladesh-ch-03","subject":"bangladesh" /* id or exact name */,"order":3,"title":"…",
               "notes":"markdown","sourceBook":"…","pageStart":101,"pageEnd":140,"topicId":null}],
"memoItems": [{"id":"bn-samas-0001","topic":"bn-samas","order":1,"item":"সিংহাসন","answer":"সিংহ চিহ্নিত আসন",
               "extra":"মধ্যপদলোপী কর্মধারয়","sourcePage":"বই, পৃ. ১২৩","confidence":"high","sample":false}],
"vocab":     [{"word":"Abate","meaning_bn":"হ্রাস পাওয়া","synonyms":["subside"],"antonyms":["intensify"],"order":1}],
"questions": [{"id":"bcs44-bn-012","subject":"বাংলা ভাষা ও সাহিত্য","topic":"সমাস","chapterId":null,
               "question":"…","options":["…","…","…","…"],"answer":"exact option text",
               "explanation":"২-৩ লাইনের বাংলা ব্যাখ্যা","source":"৪৪তম বিসিএস","bcs":44,
               "answerSource":"বই + পৃষ্ঠা","confidence":"high"}]
```
- Vocab JSON items may also carry `pos`, `definition`, `pronunciation`, `source`, `example` and the lists `notes`,
  `examples`, `detail`. A pack-level `"replace": true` = the file is the whole list (see "Replacing a vocab list").
- **Vocab CSV** (`content/vocab/*.csv`): header `word,meaning_bn,synonyms,antonyms`; lists separated by `;` or `|`.
  listId = file name. Words are taken in file order; **append new words at the end** (don't insert in the middle).
  Vocab id defaults to `v-<slug(word)>`.
- Memo `topic` must be a `config.json → memoTopics[].id`. Subjects in questions use the **exact** names:
  বাংলা ভাষা ও সাহিত্য · English Language & Literature · বাংলাদেশ বিষয়াবলি · আন্তর্জাতিক বিষয়াবলি ·
  ভূগোল, পরিবেশ ও দুর্যোগ ব্যবস্থাপনা · সাধারণ বিজ্ঞান · কম্পিউটার ও তথ্যপ্রযুক্তি · গাণিতিক যুক্তি · মানসিক দক্ষতা ·
  নৈতিকতা, মূল্যবোধ ও সুশাসন
- IDs are **stable forever** (upsert key). Suggested: `<subjectId>-ch-XX`, `<topicId>-NNNN`, `bcs<NN>-<subj>-<NNN>`.
- **Underlined words**: `<u>…</u>` inside `question` / `options` / `answer` (the answer must stay identical to its
  option). The app shows them underlined + coloured (`ui/components/Mcq.kt → MarkedText`); `Srs.normKey` ignores
  the tags. Expert PDF: `.venv-ingest/bin/python scripts/ingest/expert_underlines.py` (PyMuPDF venv, gitignored;
  detector `scripts/ingest/underlines.py`, idempotent). Transcribed scans: write the tags by hand.
- **Repeated questions are stored once** (user rule): `scripts/dedupe.py` (run automatically by `scripts/ingest/*/build.py`;
  `test.sh`/`build.sh`/`update.sh`/`push-content.sh` refuse to go on while duplicates exist) keeps one copy of every
  question with the same text + option set, joins all its exams into `source` with " · " ("৪৪তম বিসিএস · ৩৮তম বিসিএস"),
  keeps the longest explanation, and marks it low if the books' answers differ. Removed copies are kept in full in
  `content/questions/merged.json` (`"mergedQuestions":[{id, into, …question}]`, so re-running after a rebuild is stable);
  the app deletes those ids and moves a user's correction to `into`. `bank/Sources` + `ExamFilter` match every part of
  `source` (exam buttons, BCS-number chips, custom exam). Primary copy: bcs > petrobangla > bcic > ovizatri > expert.
- Petrobangla (Eminent জব সলিউশন): `scripts/ingest/petro/<module>.py` → `petro/build.py` → `content/questions/petrobangla/`.
  Options A–E (5th "কোনোটিই নয়" allowed), `bcs` null, `source` starts with "পেট্রোবাংলা: ", **every question needs an
  explanation** (user wants it after every tap); accounting/engineering (post-specific) questions are skipped.
- Question-bank transcription: questions with no correct option, two answers, misprints or watermark-hidden options are
  imported as LOW (with a note) for the user to fix in the app; only figure-dependent questions are skipped.
- `sample: true` = seed content (not from a book); ignored once real items exist for that topic/list.
- **Import auto-sort** (`content/QuestionSorter.kt`, applied in `ContentParser` when config subjects are known): variant
  subject names (English/Eng/ইংরেজি, Bangla/বাংলা, Math/গণিত, ICT, GK → বাংলাদেশ or আন্তর্জাতিক by the question text …) →
  the exact config name; a blank/generic topic ("", General, বিবিধ, অন্যান্য, the subject name) → the first keyword rule that
  hits the question (then its options), else "অন্যান্য". Real topics are never changed. Add rules there, using bank topic names.
- **Own question files** (পরীক্ষা → "প্রশ্ন ইমপোর্ট (JSON)", several files at once; also Settings → ইমপোর্ট): `content/SimpleQuestions.kt`
  — a bare array or `{"questions":[…]}` without schema/ids: question|q, options|choices (array or {"A":…}), answer (text,
  letter A–E/ক–ঙ, "B) text", 1-based number; answer_index 0-based), exam + year → source ("44th BCS" → "৪৪তম বিসিএস", bcs
  parsed), explanation, optional subject/topic (no subject → `QuestionSorter.guessSubject`, fallback "বিবিধ (ইমপোর্ট)").
  id = `imp-<sha1(normKey)>`. `ContentImporter.importOwnQuestions`: a question already in the bank (same normKey) is not
  added — its exam is appended to `source`; answer not found → LOW. Mistake-bank exports (myAnswer/wrongCount) still import as mistakes.
- `config.json` (`bcs-config/1`): raise `"version"` when changing it. Subject ids: bangla, english, bangladesh,
  international, geography, science, ict, math, mental, ethics.
- Backup file (`bcs-backup/1`): all tables as arrays (see `BackupManager.BackupFile`).
- Routine (`bcs-routine/1`): `{id, name, source, books, weeks:[{week, title, subjects:[subjectId], days:[{day, absDay,
  live?, selfTest?, main:{text,pages}, math:{text,pages}, bangla:{text,pages}, vocab:{text,words[],pages}, extra?:{text,pages}}]}]}`.
  Stored in `kv["routine.<id>"]` on import.
- Mistake bank: `content/mistakes/*.json` = the web app's export as-is (`{app, version, exportedAt, questions:[…]}`, no
  ids needed). Import merges by `Srs.normKey(question)` (max wrongCount, latest review wins — idempotent) and skips
  placeholders whose source starts with "নমুনা প্রশ্ন". The app's export (ভুল প্রশ্ন → এক্সপোর্ট) has the same shape.
- `config.json → examBodies`: `{id, name, match[]}`; a question's `source` is matched (first hit wins — keep
  "model" first) to group by where it appeared (বিসিএস, পেট্রোবাংলা, বিসিআইসি, সাব-রেজিস্ট্রার, ব্যাংক …).
- Web mistake-bank export (Phase 4): array of `{id, subject, topic, question, options[], answer, myAnswer, explanation,
  source, answerSource, addedAt, streak, reviews, wrongCount, lastReviewed}`; SRS intervals `[1,1,3,7,21]` days by
  streak, mastered at streak ≥ 3, statuses নতুন / রিভিশন চলছে / আয়ত্তে, option letters ক খ গ ঘ.

How content reaches the phone: (1) everything in `content/` is bundled into the APK (`bundleContent` Gradle task) and
imported once after every install/update; (2) `scripts/push-content.sh` + Settings → কনটেন্ট → ফাইল থেকে ইমপোর্ট;
(Phase 2: SAF folder import + "Claude দিয়ে যোগ করুন" paste screen).

## Question bank ingestion (in progress — user uploads resources one by one)
Goal: every MCQ from Maruf's books into `content/questions/<book-slug>/<chapter>.json` with the **subject + topic** it
belongs to and the **exam it appeared in** in `source` (e.g. "পেট্রোবাংলা সহকারী ব্যবস্থাপক ২০১৮", "৪৪তম বিসিএস"),
`bcs` = BCS number when it's a BCS question, `answerSource` = "<book>, পৃ. N", `explanation` from the book if given.
Resources (local, gitignored):
- `Bangla/Ovizatri ATM Ek Tana Mukhosto - exambd.net - (2).pdf` — 182 pp, scanned (needs OCR), clean typeset, exam
  tags in [brackets], answer column on the right (A–D / ক–ঘ), plus "University MCQ Solution" sections.
- `Bangla/শীকর বাংলা প্রশ্নপাঠ.pdf` — 420 pp, phone-camera scans (CamScanner), skewed; "উত্তর: ক", "ব্যাখ্যা:".
- `Bangla/148-Question-from-LalNil-Dipaboli.pdf` — 5 pp Word export, one-line Q→A (not MCQ), text layer garbled.
- `English/Expert- Job English (E-Book).pdf` — 1129 pp, text layer OK but Bangla is **Bijoy/SutonnyMJ ANSI**
  (e.g. `Kztwet` = কু.বি., `Xvtwet` = ঢা.বি.); two columns; "Ans:a"; many university-admission questions.
Tools: **`scripts/ingest/gemini_extract.py` (mandatory for scans, see "Scanned PDF ingestion")**; older: `scripts/ocr.sh "<pdf>" <first> <last>` → `content/_work/ocr/<slug>/p-NNN.txt` (+png for checking).
Log every chunk in `content/INGEST_LOG.md` with RESUME HERE markers.
- `Question Bank/` (scans, exam-wise full papers with answers): `BCS QB P1` (50th BCS …), `41-48 BCS` (starts with 48th
  বিশেষ), `40-10 BCS` (Professor's Job Solution), `BCIC QB`, Petrobangla (Eminent job solution, 2-page spreads).
  Each question → its subject (exact name) + topic; `source` = exam name ("৫০তম বিসিএস", "পেট্রোবাংলা … ২০২৩"), `bcs` = number.
  **Special BCS exams: only general-subject questions; skip the special/professional-topic ones (user rule).**

## Scanned PDF ingestion — Gemini (since 2026-12-06)
**Hard rule: for ALL future scanned-PDF ingestion, ALWAYS run `scripts/ingest/gemini_extract.py` →
`scripts/validate.py --fix-nfc <out>` → `scripts/dedupe.py` instead of reading PDF page images directly in Claude.**
Claude only *checks* the output (spot-check against the rendered page PNGs, fix, move doubtful items to low).
- Key: `GEMINI_API_KEY` in repo-root `.env` (gitignored; new `AQ.` auth-key format). Never print, log or commit it.
  Only the official `google-genai` SDK (`genai.Client(api_key=…)`, sends `x-goog-api-key`), never `google-generativeai`.
  Venv `.venv-ingest` (gitignored): `pymupdf google-genai pydantic python-dotenv`.
- Flags: `[--bcs N] [--id-prefix P] [--split-halves] [--general-only] [--batch 2] [--delay 4] [--model gemini-3.8-flash]
  [--max-px 3000] [--no-log]`. `--source auto` = each question's printed exam tag (`bcs` parsed from "NNতম বিসিএস").
  `--split-halves` cuts only landscape pages (2-page spreads, Petrobangla) into L/R halves. `--general-only` skips
  accounting/engineering/special-post questions. `--no-log` leaves `content/REVIEW.md` + `content/INGEST_LOG.md` alone.
- `--source map --exam-map FILE` (book-wide sources): Gemini reads each page's printed book page number (`book_page`) and
  the map `{"exams":[{"pages":[first,last],"source":"…"}]}` names the exam; `"skip": true` entries (exams already done)
  drop their questions; answerSource becomes "<book>, পৃ. <book page> (পিডিএফ পৃ. N)". Petrobangla: `scripts/ingest/petro/exam_map.json`
  (from the book's সূচিপত্র, PDF pp. 2–8).
- Work files: `content/_work/gemini/<pack>/pages/p-NNN[-L|-R].png` (200 dpi) and one checkpoint per call
  `batch_<first>_<last>.json` (raw model JSON). Re-running reuses checkpoints (no API call); delete one to redo it.
- Output: ids `<id-prefix>-<subject-id>-NNN` (numbered per subject in page order — keep the same page range for a
  pack, or ids shift), `answerSource` "<book>, পিডিএফ পৃ. N", topics hinted from existing `content/questions/**`,
  low items get "সন্দেহ: … —" at the start of `explanation` and a row in REVIEW.md. Answer-key text leaking into
  options ("উ. ক") and option labels are stripped; an answer that matches no option → low.
- Model: `gemini-2.5-flash` returns 404 for new keys (Dec 2026); `gemini-3.8-flash` was more accurate than 3.5-flash.
- **Known weakness (smoke test, 50th BCS pp. 3–4: 33 Qs, 32/33 answers + 33/33 subjects matched the hand
  transcription):** Gemini standardises Bangla spelling despite the prompt (শারিরীক→শারীরিক, ধারনা→ধারণা, উচু→উঁচু)
  and misreads small vowel signs (চৈতন→চেতন, পরম+এশ→পরম+অশ) — these can change an answer while staying "high". So
  spelling questions (বানান, সন্ধি, বর্ণ) must be compared with the page image, plus the usual 5 random spot-checks.

## Content ingestion rules (Phase 2 — accuracy is critical)
1. **Never ingest a whole book at once.** First build `content/<subject-id>/toc.json` (chapters with page ranges, no notes)
   from the book's table of contents and **show it to Maruf to confirm**. Then process one chapter at a time.
2. Per chapter: `pdftotext -f <first> -l <last> -layout book.pdf -` (scanned pages: `scripts/ingest/gemini_extract.py`,
   see "Scanned PDF ingestion" above) → read the
   text **fully** → write `content/<subject-id>/ch-XX.json` (chapter notes + memoItems + questions) → `scripts/validate.py`
   → append a line to `content/INGEST_LOG.md` (chapter, pages, item counts, problems).
3. **Do not invent facts.** Every item/question must come from the source text with `answerSource`/`sourcePage`
   (book + page). OCR unclear, or the book contradicts a well-known fact or another source → `"confidence":"low"` and
   list it in `content/REVIEW.md`. Never silently "fix" it.
4. Keep the original Bangla spelling; NFC-normalise; spot-check 5 random items per chapter against the PDF page before
   marking a chapter done in INGEST_LOG.md.
5. Question banks: tag `bcs` number + year where available, map subject/topic to the syllabus, de-duplicate across sources
   (normalised question text).
6. Syllabus: transcribe into `content/syllabus.json` (subject → topics → subtopics, marks), confirm with Maruf.
   (`Topic of each chapters.pdf` in the repo root is a likely source.)
7. Near a context limit: stop at a chapter boundary and record in INGEST_LOG.md exactly where to resume.
8. Current-affairs MCQ workflow (Phase 8): turn a month's notes into `questions` in the schema above, with `lastVerified`.

## Testing
`./gradlew testDebugUnitTest` (via `scripts/test.sh`): PlanEngineTest (rotation, cursor-on-tick, carry-over, catch-up,
subjects/day, vocab/memo no-repeat, sample vs real, page split), DayClockTest (Dhaka day, device TZ change, DST,
clock going backwards), StatsTest, ContentTest (CSV, NFC, bad questions, bundled config = mistake-bank names & 200
marks, bundled content valid, settings merge/diff), MigrationGuardTest. Add tests with every feature.

## Phase status
- [x] Phase 1 — core routine (v1.0)
- [x] v1.1 — Batch Precision routine mode, Friday weekly exam, mistake bank (import/review/export, SRS), quiz engine,
  progress curve, 51st BCS marks (30/30/25/25/20/15/15/15/15/10) — parts of phases 3, 4, 5 pulled forward
- [ ] 2 content pipeline · [ ] 3 exams · [ ] 4 hourly MCQs + mistake bank · [ ] 5 widget + polish
- [ ] 6 exam strategy · [ ] 7 memory aids · [ ] 8 current affairs · [ ] 9 habit + focus