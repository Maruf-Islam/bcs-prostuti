// Moving progress between the phone and the web with the phone's backup file ("bcs-backup/1").
// Import replaces ALL web progress with the file's progress (content rows in a phone backup are ignored — the web has
// its own content). Export writes progress only, marked progressOnly, so the phone keeps its content on restore.
import { db, metaGet, metaPut } from "./db";
import { invalidateBank } from "./bank";
import { OPENED, parseDays, unionDays } from "./activity";
import { mergeNotesKv } from "./notesKv";
import type { BackupFile, Question } from "./types";

/** Question rows the user made (mastered mistakes "grad-…", own imports "imp-…"): progress, so they travel too. */
export const USER_QUESTION = /^(grad|imp)-/;
export const USER_FILE = "user";

/** Room schema version the progress tables match (AppDatabase.VERSION on the phone). */
export const DB_VERSION = 3;
const SAFETY_KEY = "backup.beforeImport";

export async function exportBackup(appVersion: string): Promise<BackupFile> {
  return db.transaction("r", [db.tasks, db.dayPlans, db.tracks, db.vocabProgress, db.exams, db.mistakes, db.kv, db.entries, db.questions], async () => ({
    schema: "bcs-backup/1",
    exportedAt: new Date().toISOString(),
    appVersion: `web ${appVersion}`,
    dbVersion: DB_VERSION,
    progressOnly: true,
    tasks: await db.tasks.toArray(),
    dayPlans: await db.dayPlans.toArray(),
    tracks: await db.tracks.toArray(),
    vocabProgress: await db.vocabProgress.toArray(),
    exams: await db.exams.toArray(),
    mistakes: await db.mistakes.toArray(),
    kv: await db.kv.toArray(),
    entries: await db.entries.toArray(),
    subjects: [], chapters: [], memoItems: [], vocab: [],
    questions: (await db.questions.where("_file").equals(USER_FILE).toArray()).map(({ _file: _, ...q }) => q),
  }));
}

export interface BackupSummary {
  exportedAt: string; appVersion: string; tasks: number; entries: number; mistakes: number; exams: number; fromWeb: boolean;
}

export function parseBackup(text: string): BackupFile {
  let b: BackupFile;
  try { b = JSON.parse(text); } catch { throw new Error("Not a backup file (not JSON)"); }
  if (typeof b?.schema !== "string" || !b.schema.startsWith("bcs-backup")) throw new Error("Not a BCS Prostuti backup file");
  if ((b.dbVersion ?? 0) > DB_VERSION) throw new Error(`This backup is from a newer app (database v${b.dbVersion}); update the web version first`);
  return b;
}

export function summarize(b: BackupFile): BackupSummary {
  return {
    exportedAt: b.exportedAt, appVersion: b.appVersion, tasks: b.tasks?.length ?? 0, entries: b.entries?.length ?? 0,
    mistakes: b.mistakes?.length ?? 0, exams: b.exams?.length ?? 0, fromWeb: b.progressOnly === true,
  };
}

/** Replace all web progress with the backup's. The current web progress is kept once (meta) so the import can be undone. */
export async function importBackup(b: BackupFile, appVersion: string): Promise<void> {
  const before = await exportBackup(appVersion);
  await metaPut(SAFETY_KEY, JSON.stringify(before));
  // days the app was opened are merged, never replaced (the heatmap keeps both devices' days)
  const mine = parseDays(before.kv.find((k) => k.key === OPENED)?.value);
  const theirs = parseDays(b.kv?.find((k) => k.key === OPENED)?.value);
  // notes written / edited on the web are merged too (newest wins), so a phone backup can't wipe them
  const kv = mergeNotesKv(before.kv, (b.kv ?? []).filter((k) => k.key !== OPENED));
  if (mine.length || theirs.length) kv.push({ key: OPENED, value: JSON.stringify(unionDays(mine, theirs)) });
  await replaceProgress({ ...b, kv });
}

async function replaceProgress(b: BackupFile): Promise<void> {
  const userRows = ((b.questions ?? []) as Question[]).filter((q) => USER_QUESTION.test(q?.id ?? ""));
  await db.transaction("rw", [db.tasks, db.dayPlans, db.tracks, db.vocabProgress, db.exams, db.mistakes, db.kv, db.entries, db.questions], async () => {
    await db.questions.where("_file").equals(USER_FILE).delete();
    await db.questions.bulkPut(userRows.map((q) => ({ ...q, _file: USER_FILE })));
    await Promise.all([db.tasks.clear(), db.dayPlans.clear(), db.tracks.clear(), db.vocabProgress.clear(), db.exams.clear(),
      db.mistakes.clear(), db.kv.clear(), db.entries.clear()]);
    await db.tasks.bulkPut(b.tasks ?? []);
    await db.dayPlans.bulkPut(b.dayPlans ?? []);
    await db.tracks.bulkPut(b.tracks ?? []);
    await db.vocabProgress.bulkPut(b.vocabProgress ?? []);
    await db.exams.bulkPut(b.exams ?? []);
    await db.mistakes.bulkPut(b.mistakes ?? []);
    await db.kv.bulkPut(b.kv ?? []);
    await db.entries.bulkPut(b.entries ?? []);
  });
  invalidateBank(); // corrections and grad-/imp- rows may have changed
}

export async function canUndoImport(): Promise<boolean> {
  return (await metaGet(SAFETY_KEY)) != null;
}

/** Put back the progress the web had before the last import. */
export async function undoImport(): Promise<void> {
  const text = await metaGet(SAFETY_KEY);
  if (!text) throw new Error("Nothing to undo");
  await replaceProgress(JSON.parse(text));
  await db.meta.delete(SAFETY_KEY);
}
