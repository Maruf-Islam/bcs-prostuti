// Notes written / edited on the web, as kept in kv (pure: no network, so backup.ts and tests can use it).
// Kept in kv "notes.written" (so they travel with Settings → Export and come back with an import; the phone stores
// the key untouched). Deleting leaves a tombstone, so an older backup can't bring a deleted note back.
export const WRITTEN = "notes.written";
/** Title / subject / hidden changes to library notes, this user only (kv "notes.web": sha → edit). */
export const WEB_EDITS = "notes.web";

export interface WrittenNote {
  id: string; title: string; subject: string; body: string; createdAt: string; updatedAt: string;
  /** Library shas of the copies shared so far (the library is insert-only: each share adds a copy). */
  shared?: string[];
  deleted?: boolean;
}
export interface NoteEdit { title?: string; subject?: string; hidden?: boolean }

export const isWritten = (id: string) => id.startsWith("n-");

export function parseWritten(v: string | null | undefined): WrittenNote[] {
  try { const a = JSON.parse(v ?? "[]"); return Array.isArray(a) ? a.filter((n) => typeof n?.id === "string") : []; } catch { return []; }
}
/** Union by id; the newer updatedAt wins (a tombstone too). */
export function mergeWritten(a: WrittenNote[], b: WrittenNote[]): WrittenNote[] {
  const m = new Map<string, WrittenNote>();
  for (const n of [...a, ...b]) { const o = m.get(n.id); if (!o || n.updatedAt >= o.updatedAt) m.set(n.id, n); }
  return [...m.values()].sort((x, y) => x.createdAt.localeCompare(y.createdAt));
}
export function parseEdits(v: string | null | undefined): Record<string, NoteEdit> {
  try { const o = JSON.parse(v ?? "{}"); return o && typeof o === "object" && !Array.isArray(o) ? o : {}; } catch { return {}; }
}
/** Per note: the backup's edit wins; notes only edited here keep theirs. */
export const mergeEdits = (mine: Record<string, NoteEdit>, theirs: Record<string, NoteEdit>) => ({ ...mine, ...theirs });

/** Backup import: keep notes written here and edits made here that the file doesn't have (kv is replaced otherwise). */
export function mergeNotesKv(before: { key: string; value: string }[], incoming: { key: string; value: string }[]) {
  const get = (l: { key: string; value: string }[], k: string) => l.find((x) => x.key === k)?.value;
  const out = incoming.filter((k) => k.key !== WRITTEN && k.key !== WEB_EDITS);
  const w = mergeWritten(parseWritten(get(before, WRITTEN)), parseWritten(get(incoming, WRITTEN)));
  if (w.length) out.push({ key: WRITTEN, value: JSON.stringify(w) });
  const e = mergeEdits(parseEdits(get(before, WEB_EDITS)), parseEdits(get(incoming, WEB_EDITS)));
  if (Object.keys(e).length) out.push({ key: WEB_EDITS, value: JSON.stringify(e) });
  return out;
}

