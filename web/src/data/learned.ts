// Learned / mastered words and idioms (kv "vocab.learned" = {ref: Learned}) — user data, so it travels with the backup.
import { useLiveQuery } from "dexie-react-hooks";
import { db, kvGet, kvPut } from "./db";
import { knobs } from "./settings";
import { epochDay } from "../core/day";
import { rate, type Learned } from "../core/learned";
import type { Rating } from "../core/flashcards";

export const LEARNED = "vocab.learned";

export async function learnedMap(): Promise<Record<string, Learned>> {
  try { return JSON.parse((await kvGet(LEARNED)) ?? "{}"); } catch { return {}; }
}

export function useLearned(): Record<string, Learned> {
  return useLiveQuery(async () => {
    try { return JSON.parse((await db.kv.get(LEARNED))?.value ?? "{}"); } catch { return {}; }
  }, [], {} as Record<string, Learned>);
}

/** One flashcard rating → the item's status (saved right away, so a deck closed halfway still counts). */
export async function recordRating(ref: string, r: Rating): Promise<Learned> {
  const zone = ((await knobs()).timezone as string) || "Asia/Dhaka";
  const all = await learnedMap();
  const next = rate(all[ref], r, epochDay(Date.now(), zone), new Date().toISOString());
  all[ref] = next;
  await kvPut(LEARNED, JSON.stringify(all));
  return next;
}
