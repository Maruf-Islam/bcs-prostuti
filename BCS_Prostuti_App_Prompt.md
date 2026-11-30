# Claude Code Prompt — "BCS প্রস্তুতি" Android App

> Paste everything below this line into Claude Code (VS Code) from an empty folder, e.g. `~/bcs-prostuti`.

---

You are building a personal Android study app, **"বিসিএস প্রস্তুতি"**, for one user (me, Maruf) preparing for the BCS preliminary exam (200 marks, 10 subjects).

**The single most important goal: help me stick to my daily routine and finish every day's tasks.** Every feature should serve that. When a design choice is unclear, choose whatever makes the daily checklist faster to open, clearer to read and harder to ignore. **The second goal: I will keep changing this app to fit my needs**, so it must be easy and safe to update often (Section 10). I am on **Arch Linux**; my phone is Android. You will write the code, build it, and install it on my phone via `adb`. Work in phases (roadmap below). **Finish Phase 1 completely and get it running on my phone before starting Phase 2.** At the end of each phase, stop, summarise what works, and wait for me.

## 0. Ground rules

- **Stack:** Kotlin, Jetpack Compose (Material 3), Room (SQLite), WorkManager + AlarmManager for notifications, Jetpack Glance for the home-screen widget, kotlinx.serialization for JSON. minSdk 26, targetSdk latest stable. Single-module app, MVVM, no backend, fully offline.
- **Language:** all UI text in Bangla, all numbers shown in Bangla digits (০-৯). English content stays in English.
- **Create `CLAUDE.md` in the repo root first.** It must hold the data schemas, content-ingestion rules (Section 6), folder layout and build/install commands, so that any future Claude Code session can add content correctly without me re-explaining.
- **Content lives outside the code.** All syllabus/books/question data lives as JSON in `content/` and is imported into Room. The app must never need a code change to get new content.
- Write a `scripts/` folder with: `build.sh` (debug APK), `install.sh` (`adb install -r`), `push-content.sh` (validate + `adb push` content packs to the phone), `validate.py` (schema + sanity checks on every JSON file).
- If something in my requirements is ambiguous, pick the most sensible option, note it in `DECISIONS.md`, and continue.

## 1. Arch Linux setup (do this with me first)

Guide me step by step, running commands yourself where possible:
1. Install the tools: `sudo pacman -S jdk17-openjdk android-tools` and the Android SDK command-line tools (via AUR `android-sdk-cmdline-tools-latest` or a manual download into `~/Android/Sdk`). Set `ANDROID_HOME` and accept the licenses with `sdkmanager --licenses`. Install `platform-tools`, the latest `platforms;android-XX` and `build-tools`. Android Studio (AUR `android-studio`) is optional. Prefer the CLI + Gradle wrapper.
2. Phone: Settings → About phone → tap "Build number" 7 times → Developer options → enable **USB debugging**. Connect by USB, accept the RSA prompt, and verify with `adb devices`. If the device is not detected, explain the udev rule (`android-udev` package) and how to add me to the `adbusers` group.
3. Build with `./gradlew assembleDebug`, install with `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
4. Also explain wireless debugging (`adb pair` / `adb connect`) so I can install later without a cable.
5. On the phone, walk me through granting notification permission, exact-alarm permission, and **disabling battery optimisation** for the app (critical on Xiaomi/Samsung/Realme or notifications die).

## 2. Roadmap

| Phase | Scope |
|---|---|
| **1 — Core (top priority)** | Data model, daily plan engine, task checklist, carry-over + warnings, notifications, vocabulary import, basic theme |
| **2 — Content pipeline** | Syllabus from images, chapter-wise book ingestion, question-bank ingestion, `validate.py`, content-pack import in app |
| **3 — Exams** | Topic exams after memorisation tasks, grammar tests from previous BCS questions, literature-period exams, chapter exams, results history |
| **4 — 24 random MCQs/day + mistake bank** | Hourly MCQ notifications, weighted toward past mistakes, mistake-bank import from my existing web artifact, spaced repetition |
| **5 — Widget + polish** | Glance widget, progress dashboard, backup/restore, Bengali decorative design pass |
| **6 — Exam strategy** | Weekly/monthly mock tests, negative-marking analysis, marks-weighted priority, cutoff tracker |
| **7 — Memory aids** | Flashcard mode, personal mnemonics, "commonly confused" pairs, 5-minute bedtime revision |
| **8 — Current affairs** | Current-affairs notebook, "last verified" dates for facts that change |
| **9 — Habit + focus** | Study timer, streaks, weekly report, weekly rest/catch-up day, written-exam notebook |

Phases 1 and 5 (routine, notifications, widget) take priority over everything else. Phases 6–9 can be built in any order I ask for.

## 3. Daily plan — how each day is built

There are **no fixed times**. Each day is a checklist; every task has a **checkbox** that I tick when done.

### 3a. Fixed daily tasks (mandatory, every day)

**A. Vocabulary (English):** 5 new words per day, each with meaning, synonyms and antonyms. **I provide this list** (CSV/JSON in `content/vocab/`). The words are taken in order and never repeated until the list is exhausted, after which the oldest/most-missed words come back for review.

**B. মুখস্থভিত্তিক topics:** a rotating pool of these topics:
- English: One-word substitution, Idioms & Phrases
- বাংলা: সমার্থক শব্দ, বিপরীতার্থক শব্দ, বানান শুদ্ধি, বাগধারা, এককথায় প্রকাশ, সন্ধি, সমাস, কারক, বাচ্য, উক্তি, পারিভাষিক শব্দ

Every day **pick 3 topics** from this pool (round-robin, so each topic recurs regularly; topics with lower exam scores come back sooner). For each one, assign **5–10 items to memorise** (configurable), never repeating items until that topic's pool is exhausted. Each of these tasks is followed by **an exam on that topic** (MCQ, 10 questions by default, mixing today's items with earlier ones from the same topic).

**C. English grammar:** one grammar topic per day (Parts of speech, Tense, Subject-verb agreement, Preposition, Voice, Narration, Article, Right form of verb, Sentence correction, etc., taken from the syllabus file). Task: read the topic notes, then take a **test made of all previous BCS questions on that topic** (from the question bank, tagged with BCS number/year).

**D. Literature:** one **period/যুগ** per day, alternating বাংলা সাহিত্য and English literature (e.g. প্রাচীন যুগ → মধ্যযুগ → আধুনিক যুগ…; Old English → Middle English → Elizabethan…). Task: read the period's notes, then take the period exam.

### 3b. Flexible daily tasks

**E. বাংলাদেশ বিষয়াবলি:** one chapter per day, in book order.

**F. All remaining subjects** (আন্তর্জাতিক বিষয়াবলি, ভূগোল ও পরিবেশ, সাধারণ বিজ্ঞান, কম্পিউটার ও তথ্যপ্রযুক্তি, গাণিতিক যুক্তি, মানসিক দক্ষতা, নৈতিকতা মূল্যবোধ ও সুশাসন): one chapter each per day. Add a setting, "প্রতিদিন কয়টি বিষয়", so I can limit it to N subjects per day in rotation if the load is too much. Default: all.

Each subject keeps a **cursor** (its current chapter). The cursor advances **only when that chapter's task is ticked**.

### 3c. Carry-over and warning system

- At day rollover (local midnight, Asia/Dhaka), every unticked task moves into the next day under a **"বকেয়া"** section at the top, tagged with how many days old it is.
- Warning levels: 1 day = amber, 2 days = orange, 3+ days = red, plus a persistent notification.
- If mandatory tasks (3a) are still unticked by evening (default 9 PM, configurable), send a reminder notification.
- New days must not silently pile up. If the বকেয়া list exceeds a threshold (default 10 tasks), show a banner suggesting a "catch-up day", which pauses new flexible tasks for one day.
- Keep a history calendar: for each day, the percentage completed, with a streak count.

## 4. Notifications

1. **Morning (default 7 AM):** "আজকের টাস্ক: X টি (বকেয়া Y টি)". Tapping it opens today's list.
2. **Evening warning** (Section 3c).
3. **24 random MCQs per 24 hours:** one per hour. Add a **quiet-hours setting** (default 12 AM–6 AM); questions from quiet hours are queued and delivered after it ends, so the total stays 24. Tapping the notification opens a lightweight quiz sheet (Android notifications can't show 4 option buttons). Selection weights: about 50% from the mistake bank (due items first), 25% from topics with weak exam scores, 25% from any subject. A wrong answer goes into the mistake bank automatically; a correct one advances its spaced-repetition streak.
4. Everything must survive reboot (`BOOT_COMPLETED` receiver re-schedules) and Doze mode.

## 5. Data model (put the exact schemas in `CLAUDE.md`)

Entities: `Subject`, `Chapter` (subject, order, title, notes markdown, source book + page range), `MemoItem` (topic, item, meaning/answer, extra e.g. সন্ধিবিচ্ছেদ / সমাসের নাম, source page), `VocabWord` (word, meaning_bn, synonyms[], antonyms[]), `Question` (see below), `DayPlan`, `Task` (type, ref, status, createdDate, carriedDays), `ExamAttempt`, `MistakeItem`.

**Question JSON** (shared by the question bank, chapter exams and the mistake bank):
```json
{
  "id": "string",
  "subject": "বাংলা ভাষা ও সাহিত্য",
  "topic": "সমাস",
  "chapterId": "optional",
  "question": "...",
  "options": ["...", "...", "...", "..."],
  "answer": "exact text of correct option",
  "explanation": "২-৩ লাইনের বাংলা ব্যাখ্যা",
  "source": "e.g. ৪৪তম বিসিএস / বইয়ের নাম",
  "bcs": 44,
  "answerSource": "book + page where the answer is verified",
  "confidence": "high | low"
}
```

**Mistake bank compatibility:** I already have a web mistake bank (a Claude artifact). Its item format is:
`{id, subject, topic, question, options[], answer, myAnswer, explanation, source, answerSource, addedAt, streak, reviews, wrongCount, lastReviewed}`
It uses spaced-repetition intervals `[1,1,3,7,21]` days by streak, "mastered" at streak ≥ 3, and option letters ক খ গ ঘ. The app must:
- import that exact JSON format (a file I export, placed in `content/mistakes/`), merging duplicates by normalised question text (keep the max `wrongCount` and the latest review)
- use the same SRS logic, the same statuses (নতুন / রিভিশন চলছে / আয়ত্তে) and the same subject names
- export in the same format, so the two stay interchangeable.

## 6. Content ingestion rules (Phase 2 — accuracy is critical)

My sources live on my laptop: **(1) photos of each subject's syllabus/topic list, (2) one book per subject (500–600+ pages, PDF), (3) question banks.**

**Hard rules:**
1. **Never ingest a whole book at once.** Process **one chapter at a time**. First build `content/<subject>/toc.json` from the book's table of contents (with page ranges) and show it to me to confirm. Then process chapters one by one.
2. For each chapter:
   - extract the text of only that page range (`pdftotext -f -l -layout`; for scanned pages use `tesseract -l ben+eng`, after checking with me first)
   - read the extracted text **fully**
   - write `content/<subject>/ch-XX.json` (notes + memo items + questions)
   - run `validate.py`
   - append a line to `content/INGEST_LOG.md` (chapter, pages, item count, problems found).
3. **Do not invent facts.** Every item and question must come from the source text, with `answerSource` (book + page). If the OCR is unclear, or the book contradicts a well-known fact or another source, set `"confidence": "low"` and list the item in `content/REVIEW.md` for me to check. Never silently "fix" it.
4. Bangla text: keep the original spelling, and normalise Unicode (NFC) to remove broken conjuncts from OCR. Spot-check 5 random items per chapter against the PDF page before marking the chapter done.
5. Question banks: tag every question with its BCS number and year where available, and with subject/topic mapped to the syllabus. Deduplicate across sources.
6. Syllabus images: transcribe them into `content/syllabus.json` (subject → topics → subtopics, with marks), show me the result for confirmation, and use it to drive the rotation in Section 3.
7. If a context limit is near, stop at a chapter boundary and record in `INGEST_LOG.md` exactly where to resume.

**Getting content onto the phone:** content is packaged as versioned **content packs** (`pack-<subject>-<date>.json`). There are two ways in:
- (a) `scripts/push-content.sh` runs `adb push` to `/sdcard/Download/bcs-packs/`, and the app imports from there via "কনটেন্ট আপডেট". Use the Storage Access Framework to pick the folder once.
- (b) The app has a **"Claude দিয়ে যোগ করুন"** screen. It shows copyable prompt templates (for questions, memo items, vocab and mistakes) that I can paste into the Claude app with a photo; I then paste Claude's JSON reply back into a text box. The app validates it, previews it and imports it.

Imports are **idempotent** (upsert by `id`) and must never wipe my progress.

## 7. Design — minimal, but with Bengali folk-art character

- **Feel:** calm, uncluttered, plenty of whitespace, with **light Bengali folk-art touches**. Nakshi kantha-style running-stitch dashed borders on cards, a small **alpana** motif (vector, drawn in code or as an SVG/VectorDrawable) as the header ornament and empty-state art, and a subtle paisley/lotus divider. Ornament stays at the edges. Content must remain clean.
- **Palette (light):** khadi off-white background `#F7F2E8`, ink `#2B2118`, indigo/neel primary `#2E3F7F`, terracotta accent `#B5532F`, mustard highlight `#D9A33A`, success green `#3F7D4E`. Provide a matching **dark** palette with a deep indigo-charcoal background.
- **Type:** headings in **Tiro Bangla**, body in **Hind Siliguri**. Bundle both (OFL fonts) in `res/font` so they work offline.
- **Screens:** আজ (today's checklist, grouped as বকেয়া → আবশ্যিক → অন্যান্য), পরীক্ষা, ভুল প্রশ্ন ব্যাংক, অগ্রগতি (per-subject progress against marks distribution, streak calendar, exam score trends), সেটিংস.
- **Widget (Glance):** exam countdown, today's progress ring, the next 3 unticked tasks with tappable checkboxes, and a red dot if anything is বকেয়া.
- Accessibility: touch targets of at least 48dp, sufficient contrast, and support for the system font scale.

## 8. Settings

Exam date (drives the countdown and pacing), morning/evening notification times, quiet hours, items per memo task (5–10), questions per exam, subjects per day, number of memo topics per day (default 3), theme, backup/restore (a full JSON export of progress + mistakes to Downloads).

## 9. Routine-adherence features (part of Phase 1, apply everywhere)

- **Open to today.** The app always opens on the আজ screen. One tap ticks a task. The widget's checkboxes work without opening the app.
- **Daily target shown up front:** "আজ ১২টির মধ্যে ৭টি শেষ", plus a progress ring. Mandatory tasks are visually separated, and the day counts as "সম্পূর্ণ" only when all mandatory tasks are ticked.
- **Small steps:** every big task (e.g. a 40-page chapter) can be split into sub-tasks with their own checkboxes, so progress is visible even on busy days.
- **Smart nudges, not spam:** at most one reminder in the afternoon and one in the evening, and only if something is still unticked. The text says what is left: "আবশ্যিক ২টি বাকি: সমাস, বাগধারা".
- **Streak protection:** if I miss a day, the streak isn't wiped. Show "৫ দিনের মধ্যে ৪ দিন" style consistency instead, so one bad day doesn't make me give up.
- **Daily close-out:** at the end of the day, a short card shows what was done, what moves to tomorrow, and asks one question: "কাল কোনটা আগে করবেন?" My answer pins that task to the top of tomorrow's list.
- **Load balancing:** if I keep leaving tasks unfinished for 3+ days, suggest reducing the daily load (fewer subjects per day or fewer memo items) instead of letting বকেয়া pile up. Never change it without my confirmation.

## 10. Built to be updated often

I will ask Claude Code for changes regularly. Make that easy and safe:

- **Settings-driven behaviour.** Everything I might want to tune is a setting or lives in `content/config.json`, not in code. That includes topic pools, tasks per day, items per memo task, notification times and texts, the rotation order, exam lengths, warning thresholds and which features are on. Changing a routine rule should usually mean editing config, not Kotlin.
- **Feature flags.** Each phase 6–9 feature can be switched on or off in Settings → "ফিচার", so half-finished features never break the daily routine.
- **Modular code.** One package per feature (`plan`, `tasks`, `notify`, `exam`, `mistakes`, `flashcards`, `mock`, `currentaffairs`, `stats`, `widget`) with clear interfaces, so a change in one doesn't ripple through the others.
- **Never lose my data.** Every Room schema change ships with a proper migration (no destructive fallback) and a migration test. Before every update, `install.sh` first runs a backup: the app exports progress JSON on request, and the script pulls it with `adb pull` into `backups/`.
- **Versioning.** Bump `versionCode`/`versionName` on every install, keep `CHANGELOG.md` in Bangla (what changed, in one line each), and show "নতুন কী" once after an update.
- **One-command update.** `scripts/update.sh` runs these steps in order: backup, run tests, build, install over Wi-Fi (`adb connect`) or USB, then verify the app launches. After setup, an update should need only "Claude, change X" → `./scripts/update.sh`.
- **Keep `CLAUDE.md` current.** Every change that adds a setting, schema field, content type or script must update `CLAUDE.md` in the same commit.
- **Git.** Initialise a git repo, commit after every working change with a clear message, and tag every installed version, so I can roll back with one command (`scripts/rollback.sh <tag>`).
- **GitHub.** During setup, install and log in to the GitHub CLI (`sudo pacman -S github-cli`, then `gh auth login`). Create a **private** repo with `gh repo create bcs-prostuti --private --source=. --push`, and push after every working change. Add a `.gitignore` so the large books/PDFs, `backups/`, keystores and build outputs are never committed. Only the code, `content/*.json`, scripts and docs go to GitHub. My books may be copyrighted, so they stay local only.

## 11. Exam strategy (Phase 6)

- **Mock tests:** a weekly short test (every Friday, 50 marks, 30 minutes) and a monthly full test that follows the real preliminary format: 200 marks, 2 hours, subject-wise marks distribution, **−0.5 for each wrong answer**. The timer runs with the screen off, auto-submits at the end, and shows section-wise results.
- **Negative-marking analysis:** for every exam, separate "wrong" (marks lost) from "skipped" (marks left on the table). Per subject, show the accuracy of my guesses. If my guesses in a subject are right more than 50% of the time, suggest attempting more there; if less, suggest skipping more.
- **Marks-weighted priority:** priority = subject marks × (1 − my recent accuracy). The plan generator uses this so that high-mark, low-score subjects get more chapters and more MCQ slots.
- **Cutoff tracker:** a chart of my mock scores over time against a target line. The target is a setting I enter myself, since past cutoffs are estimates and vary. Show the projected score at the exam date from the recent trend.

## 12. Memory aids (Phase 7)

- **Flashcard mode** for vocabulary, idioms, সমার্থক/বিপরীতার্থক শব্দ, বাগধারা, এককথায় প্রকাশ, সন্ধি, সমাস and পারিভাষিক শব্দ. Swipe right for "পারি", left for "পারি না". It uses the same spaced-repetition logic as the mistake bank.
- **Personal mnemonics:** a "আমার টিপস" field on every item, question and flashcard, shown during revision.
- **"Commonly confused" pairs:** a `ConfusedPair` entity (item A, item B, the one fact that separates them), e.g. বসফরাস vs দার্দানেলিস, অলুক vs প্রাদি সমাস, হাওর vs বিল, Pamela vs Robinson Crusoe. Include a dedicated quiz that asks about both together. When I get a question wrong and pick a specific wrong option, suggest creating a pair from it.
- **Bedtime revision (5 minutes):** an optional evening notification opens a 10-card review of that day's memo items only.

## 13. Current affairs (Phase 8)

- **Current-affairs notebook:** a quick-add form (date, category: national, international, sports, awards, appointments, etc., the fact, and an optional source). Facts can be tagged as "MCQ-worthy".
- **Monthly MCQ set:** in `CLAUDE.md`, document a workflow where Claude Code turns a month's notes into MCQs (following the question schema) for import.
- **"Last verified" date:** every fact that can change (office holders, organisation membership, conference hosts, records) has a `lastVerified` date. Items older than 90 days show a "যাচাই করুন" badge and appear in a monthly re-check list.

## 14. Habit and focus (Phase 9)

- **Study timer:** a simple start/stop timer on each task (no forced Pomodoro), with time logged per subject. Show the weekly time by subject next to the marks weight, so I can see whether my time matches the priorities.
- **Weekly report** (every Friday, as a notification plus a screen): tasks completed, mandatory completion rate, mock score, most-missed topics, time per subject, and an auto-suggested focus for next week. Save every report to history.
- **Weekly rest/catch-up day:** a setting (default Friday) that pauses new flexible tasks and fills the day with বকেয়া, revision and the weekly test.
- **Written-exam notebook:** a separate tab for quotes, data/statistics and key points by written-exam topic, for after the preliminary. It is hidden behind a feature flag until I turn it on.

## 15. Testing

Unit tests for: the plan generator (rotation, cursor advance, carry-over, catch-up day), SRS scheduling, the MCQ weighting, mistake-bank import/merge, and day rollover across time zones/DST (Asia/Dhaka has no DST, but rollover must not depend on device clock changes). Seed a small sample `content/` set so the app is usable before real ingestion.

## 16. Upload to GitHub (mandatory, after every phase and every update)

When a phase (or any later change) is finished and working on my phone, **upload the whole project to my GitHub account (username: maruf_islam, so confirm the exact username with `gh api user --jq .login`, because GitHub usernames cannot contain "_")**:
1. If not yet done: `sudo pacman -S github-cli`, then `gh auth login` (I will complete the browser login).
2. First time: `gh repo create bcs-prostuti --private --source=. --remote=origin --push`.
3. Every time after: commit with a clear message, `git push`, tag the version (`git tag vX.Y && git push --tags`), and create a GitHub Release with the debug APK attached (`gh release create vX.Y app-debug.apk --notes-file` with that version's CHANGELOG section), so I can download and install the APK straight from GitHub on my phone.
4. Upload everything: source code, `content/*.json`, scripts, `CLAUDE.md`, `README.md` (in Bangla: what the app does, how to build, install and update), `CHANGELOG.md`, `DECISIONS.md`, `INGEST_LOG.md`. **Never upload** the books/PDFs, syllabus photos, `backups/`, keystores, `local.properties` or build outputs. Put these in `.gitignore` before the first commit.
5. At the end, print the repo URL and the release URL for me.

**Start now with Section 1 (setup) and Phase 1.**
