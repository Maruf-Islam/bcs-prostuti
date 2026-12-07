// Same shapes and field names as the Android Room entities / "bcs-backup/1" (data/Entities.kt), so backups round-trip.

export interface Question {
  id: string; subject: string; topic: string; chapterId?: string | null; question: string; options: string[];
  answer: string; explanation: string; source: string; bcs?: number | null; answerSource: string; confidence: string;
}
export interface VocabWord {
  id: string; listId: string; sortOrder: number; word: string; meaningBn: string; synonyms: string[]; antonyms: string[];
  sample: boolean; definition: string; example: string; pronunciation: string; source: string; pos: string;
  notes: string[]; examples: string[]; detail: string[];
}
export interface MemoItem {
  id: string; topicId: string; sortOrder: number; item: string; answer: string; extra?: string | null;
  sourcePage?: string | null; confidence: string; sample: boolean;
}
export interface Chapter {
  id: string; subjectId: string; sortOrder: number; title: string; notes: string; sourceBook?: string | null;
  pageStart?: number | null; pageEnd?: number | null; topicId?: string | null;
}

// ---------- progress (user data) ----------
export const TaskStatus = { OPEN: "OPEN", DONE: "DONE", ARCHIVED: "ARCHIVED" } as const;
export interface TaskEntity {
  id: number; parentId?: number | null; type: string; trackKey: string; ref: string; items: string[]; title: string;
  subtitle: string; mandatory: boolean; status: string; createdDay: number; doneDay?: number | null; doneAt?: number | null;
  carriedDays: number; pinnedDay?: number | null; cursorValue?: number | null; sortOrder: number;
}
export interface DayPlan {
  day: number; generatedAt: number; catchUp: boolean; finalized: boolean; total: number; done: number;
  mandatoryTotal: number; mandatoryDone: number; complete: boolean;
}
export interface TrackState { trackKey: string; cursor: number; lastAssignedDay?: number | null; cycle: number }
export interface VocabProgress { wordId: string; shownCount: number; missCount: number; lastShownDay?: number | null }
export interface ExamAttempt {
  id: number; kind: string; refId: string; subject: string; topic: string; startedAt: number; finishedAt?: number | null;
  total: number; correct: number; wrong: number; skipped: number; score: number; answersJson: string;
}
export interface MistakeItem {
  id: string; subject: string; topic: string; question: string; options: string[]; answer: string; myAnswer: string;
  explanation: string; source: string; answerSource: string; addedAt: string; streak: number; reviews: number;
  wrongCount: number; lastReviewed?: string | null; normKey: string;
}
export interface KvEntry { key: string; value: string }
export interface EntryItem {
  id: number; kind: string; term: string; answer: string; note: string; day: number; weekStart: number;
  taskId?: number | null; createdAt: number;
}

/** "bcs-backup/1" — the phone's Settings → Backup file. The web writes only the progress part. */
export interface BackupFile {
  schema: string; exportedAt: string; appVersion: string; dbVersion: number;
  tasks: TaskEntity[]; dayPlans: DayPlan[]; tracks: TrackState[]; vocabProgress: VocabProgress[]; exams: ExamAttempt[];
  mistakes: MistakeItem[]; kv: KvEntry[]; entries: EntryItem[];
  subjects?: unknown[]; chapters?: unknown[]; memoItems?: unknown[]; vocab?: unknown[]; questions?: unknown[];
  /** Written by the web: no content rows — the phone keeps its own content when restoring this. */
  progressOnly?: boolean;
}
