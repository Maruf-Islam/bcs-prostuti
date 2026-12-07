// IndexedDB (Dexie). Content stores are a cache of the private content files (re-downloadable); progress stores hold
// the user's data with the same table/field names as the phone, so backups round-trip without conversion.
import Dexie, { type EntityTable } from "dexie";
import type {
  Chapter, DayPlan, EntryItem, ExamAttempt, KvEntry, MemoItem, MistakeItem, Question, TaskEntity, TrackState,
  VocabProgress, VocabWord,
} from "./types";

export interface LocalNote { sha: string; title: string; subject: string; html: string; addedAt: string }

/** Device-only bookkeeping (content hashes, last sync) — never exported in a backup. */
export interface Meta { key: string; value: string }

export class BcsDb extends Dexie {
  /** _file = the content file a row came from, or "user" (grad-/imp- rows, backed up as progress). */
  questions!: EntityTable<Question & { _file?: string }, "id">;
  vocab!: EntityTable<VocabWord, "id">;
  memo!: EntityTable<MemoItem, "id">;
  chapters!: EntityTable<Chapter, "id">;
  meta!: EntityTable<Meta, "key">;
  /** Downloaded HTML of community notes (cache; re-downloadable). */
  noteHtml!: EntityTable<{ sha: string; html: string }, "sha">;
  /** Notes imported on the web and kept private (not in the library): this browser only. */
  localNotes!: EntityTable<LocalNote, "sha">;

  tasks!: EntityTable<TaskEntity, "id">;
  dayPlans!: EntityTable<DayPlan, "day">;
  tracks!: EntityTable<TrackState, "trackKey">;
  vocabProgress!: EntityTable<VocabProgress, "wordId">;
  exams!: EntityTable<ExamAttempt, "id">;
  mistakes!: EntityTable<MistakeItem, "id">;
  kv!: EntityTable<KvEntry, "key">;
  entries!: EntityTable<EntryItem, "id">;

  constructor(name = "bcs") {
    super(name);
    // Dexie schema = primary key + indexes only; every other field is stored as-is.
    this.version(1).stores({
      questions: "id, subject, topic, _file",
      vocab: "id, listId",
      memo: "id, topicId",
      chapters: "id, subjectId, topicId",
      meta: "key",
      tasks: "++id, createdDay, status, parentId, trackKey",
      dayPlans: "day",
      tracks: "trackKey",
      vocabProgress: "wordId",
      exams: "++id, kind",
      mistakes: "id, normKey",
      kv: "key",
      entries: "++id, weekStart, kind",
    });
    this.version(2).stores({ noteHtml: "sha" });
    this.version(3).stores({ localNotes: "sha" });
  }
}

export const db = new BcsDb();

export async function kvGet(key: string): Promise<string | null> {
  return (await db.kv.get(key))?.value ?? null;
}
export async function kvPut(key: string, value: string): Promise<void> {
  await db.kv.put({ key, value });
}
export async function metaGet(key: string): Promise<string | null> {
  return (await db.meta.get(key))?.value ?? null;
}
export async function metaPut(key: string, value: string): Promise<void> {
  await db.meta.put({ key, value });
}
