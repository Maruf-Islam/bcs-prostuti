# Web version of BCS Prostuti — plan

Decisions (Maruf, 2026-12-07):
- **Full web version** of the app (same study flow in a browser: laptop, iPhone, any phone).
- **Progress moves by backup file**, no login sync: phone Settings → Export backup → web "Import"; web "Export" → phone
  Settings → Restore. Whole replace each way — the device you used last is the source of truth.
- **Public app, book content behind sign-in**: the web app is on GitHub Pages (public URL, contains only config.json);
  questions, vocab, idioms, routine/TOC (book-derived) download only after signing in with an allowed account
  (Supabase Auth + allowlist). Keeps the 2026-12-07 rule "no book-derived content in public repos".
- **First version = everything**: Today + weekly routine, question bank + practice + custom exam, mistakes + SRS,
  notes + quotes. Built in stages below; each stage is usable on its own.

## Architecture
- Source in this (private) repo under `web/`: **Vite + React + TypeScript**, IndexedDB via **Dexie**,
  `@supabase/supabase-js`, PWA (offline after first load), **Vitest** for the ported logic.
- Built `web/dist/` is pushed to a new public repo `Maruf-Islam/bcs-prostuti-web` (GitHub Pages) by
  `scripts/publish_web.sh` (called from `update.sh`, like `publish_public.sh`).
- **Content** (`scripts/web/build_content.py`): `content/` → `build/web-content/{questions,vocab,memo,toc,routine,notes}.json`
  + `manifest.json` (sha256) → uploaded to Supabase Storage, private bucket `web-content`, with the secret key
  `SUPABASE_SECRET_KEY` from `.env` (never committed). The site downloads changed files only, caches them in IndexedDB.
- **Access** (`scripts/web/supabase_web.sql`): table `web_allowed(email)` (owner adds friends in the dashboard);
  storage read policy = signed-in user whose email is in `web_allowed`. Email + password sign-in.
- **Local data** = the same tables and field names as Room/`bcs-backup/1` (tasks, dayPlans, tracks, vocabProgress,
  exams, mistakes, kv, entries), so backups round-trip without conversion.
- **Logic ports** (pure TS, each with tests mirroring the Kotlin tests): Bn, DayClock (Asia/Dhaka day), Week,
  WeeklyEngine, Srs + Graduation, MemoQuiz, VocabText/IdiomText, QuizBuilder (allocate), ExamFilter/Sources,
  Corrections, Flashcards session. Only the **weekly-stack** routine (the default) — no Batch Precision / rotation.
- Look: same Poster Riso / Dark Blue tokens, Hind Siliguri, PosterCard/Stamp, bottom bar
  Today · Exams · Notes · Progress · Settings.

## Android changes needed
- `BackupManager.restore`: a backup with **no content rows** (a web export, `"progressOnly": true`) must keep the
  content tables (today a restore clears them). Plus an automatic safety backup before any restore.

## Stages
Scope change (Maruf, 2026-12-07): the web is for **reading and practice** — all vocab, idioms, notes, MCQs — plus a
GitHub-style progress heatmap. **No daily routine/tasks on the web** (they stay on the phone).
0. **Foundations** — `web/` scaffold, theme, bottom bar, Supabase SQL + content upload script, sign-in screen,
   content download/cache, Dexie DB, backup import/export (+ the Android restore change).
1. **Question bank** — exam → subject → topic, search, McqCard, practice quiz, custom exam, Needs-correction fixes.
2. **Mistakes** — wrong taps/answers → mistake table, due-today review quiz, SRS + graduation, subject/topic view.
3. **Vocab** — bottom bar Vocab · Exams · Notes · Progress · Settings (opens on Vocab): every Word Smart word, every
   idiom and the user's typed entries as cards (phone edits applied), groups of 20, search, hide meanings, MCQ + flashcards per group.
4. **Notes + quotes** — community HTML notes in a sandboxed frame (state = kv `note.state.<phone id>`), quotes
   (the user's + the library) with revision.
5. **Progress** — heatmap (green = opened the app on phone or web, or studied), current/longest streak, totals.
   Phone records opened days in kv `activity.opened`; backups merge them.
Done later the same day: own-question JSON import (+ mistake-bank export import), HTML note import.
Later, if wanted: mistake-bank export, downloading community MCQs, adding quotes on the web, PWA install.

## Owner setup (once)
1. Supabase → SQL Editor → run `scripts/web/supabase_web.sql`.
2. Supabase → Authentication → Providers → Email: on; "Confirm email" off (access is gated by `web_allowed` anyway).
3. Supabase → Project Settings → API Keys → copy the **secret** key into `.env` as `SUPABASE_SECRET_KEY=…`.
4. Add allowed emails: Table Editor → `web_allowed` → Insert row.
5. Public repo `Maruf-Islam/bcs-prostuti-web` + Pages: created by `scripts/web/publish_web.sh` (done 2026-12-07).

## Status
- [x] 0 foundations (live: https://maruf-islam.github.io/bcs-prostuti-web/) · [x] 1 question bank · [x] 2 mistakes ·
  [x] 3 vocab · [x] 4 notes + quotes · [x] 5 progress heatmap
