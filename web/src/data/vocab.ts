// What the Vocab tab reads: Word Smart words, idioms and the typed entries (from the phone backup), with the user's
// edits from the phone (kv edits.vocab / edits.memo — weekly/ItemEdits.kt) applied on top.
import { db, kvGet } from "./db";
import type { EntryItem, MemoItem, VocabWord } from "./types";
import { entryKind, idiomRows, short, vocabExtra, vocabMore, vocabRows, posName, type MemoEntry } from "../core/memo";

interface VocabEdit { word: string; meaningBn: string; synonyms?: string[]; antonyms?: string[] }
interface MemoEdit { item: string; answer: string; extra?: string }

async function edits<T>(key: string): Promise<Record<string, T>> {
  try { return JSON.parse((await kvGet(key)) ?? "{}"); } catch { return {}; }
}

/** The main word list in book order (sample words only when there is no real list). */
export async function words(): Promise<VocabWord[]> {
  const all = await db.vocab.toArray();
  const real = all.filter((w) => !w.sample);
  const list = (real.length ? real : all).sort((a, b) => a.listId.localeCompare(b.listId) || a.sortOrder - b.sortOrder);
  const e = await edits<VocabEdit>("edits.vocab");
  return list.map((w) => {
    const x = e[w.id];
    return x ? { ...w, word: x.word || w.word, meaningBn: x.meaningBn || w.meaningBn, synonyms: x.synonyms ?? [], antonyms: x.antonyms ?? [] } : w;
  });
}

export async function idioms(): Promise<MemoItem[]> {
  const all = (await db.memo.where("topicId").equals("idioms").toArray());
  const real = all.filter((m) => !m.sample);
  const e = await edits<MemoEdit>("edits.memo");
  return (real.length ? real : all).sort((a, b) => a.sortOrder - b.sortOrder).map((m) => {
    const x = e[m.id];
    return x ? { ...m, item: x.item || m.item, answer: x.answer || m.answer, extra: x.extra || null } : m;
  });
}

export async function entries(): Promise<EntryItem[]> {
  return (await db.entries.toArray()).sort((a, b) => b.createdAt - a.createdAt);
}

export const wordEntry = (w: VocabWord): MemoEntry => ({
  kind: "vocab", term: w.word, answer: short(w.meaningBn), extra: vocabExtra(w), ref: `vocab:${w.id}`,
  rows: vocabRows(w), details: vocabMore(w), tag: w.pos?.trim() ? posName(w.pos) : "",
});
export const idiomEntry = (m: MemoItem): MemoEntry => ({
  kind: "idiom", term: m.item, answer: m.answer, extra: m.extra ?? "", ref: `memo:${m.id}`,
  rows: idiomRows(m.answer, m.extra ?? ""), details: [], tag: "",
});
export function typedEntry(e: EntryItem): MemoEntry {
  const d = entryKind(e.kind);
  return {
    kind: e.kind, term: e.term, answer: e.answer, extra: e.note, ref: `entry:${e.id}`,
    rows: [{ label: d.answerLabel, text: e.answer }, ...(e.note.trim() ? [{ label: e.kind === "prep" ? "Example" : "Note", text: e.note }] : [])],
    details: [], tag: "",
  };
}

export const GROUP = 20;
