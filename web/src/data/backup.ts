// Moving progress between the phone and the web with the phone's backup file ("bcs-backup/1").
// Import replaces ALL web progress with the file's progress (content rows in a phone backup are ignored — the web has
// its own content). Export writes progress only, marked progressOnly, so the phone keeps its content on restore.
import { db, metaGet, metaPut } from "./db";
import type { BackupFile } from "./types";

/** Room schema version the progress tables match (AppDatabase.VERSION on the phone). */
export const DB_VERSION = 3;
const SAFETY_KEY = "backup.beforeImport";

export async function exportBackup(appVersion: string): Promise<BackupFile> {
  return db.transaction("r", [db.tasks, db.dayPlans, db.tracks, db.vocabProgress, db.exams, db.mistakes, db.kv, db.entries], async () => ({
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
    subjects: [], chapters: [], memoItems: [], vocab: [], questions: [],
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
  await replaceProgress(b);
}

async function replaceProgress(b: BackupFile): Promise<void> {
  await db.transaction("rw", [db.tasks, db.dayPlans, db.tracks, db.vocabProgress, db.exams, db.mistakes, db.kv, db.entries], async () => {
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
