// Study activity per day for the Progress heatmap (GitHub-style). A day is "active" (green) when the app was opened
// (phone or web — both append to kv "activity.opened", which travels with the backup and is merged, never lost) or
// anything was done: a task ticked, an exam finished, an entry typed, a mistake reviewed.
import { db, kvGet, kvPut } from "./db";
import { epochDay } from "../core/day";
import { parse } from "../core/srs";

export const OPENED = "activity.opened";

export function parseDays(v: string | null | undefined): number[] {
  try { const a = JSON.parse(v ?? "[]"); return Array.isArray(a) ? a.filter((x) => Number.isInteger(x)) : []; } catch { return []; }
}
export const unionDays = (a: number[], b: number[]) => [...new Set([...a, ...b])].sort((x, y) => x - y);

export async function recordOpen(zone = "Asia/Dhaka"): Promise<void> {
  const today = epochDay(Date.now(), zone);
  const days = parseDays(await kvGet(OPENED));
  if (!days.includes(today)) await kvPut(OPENED, JSON.stringify(unionDays(days, [today])));
}

/** day → how many things happened (opening the app counts 1). */
export async function dayCounts(zone = "Asia/Dhaka"): Promise<Map<number, number>> {
  const n = new Map<number, number>();
  const add = (d: number | null | undefined, k = 1) => { if (d != null && Number.isFinite(d)) n.set(d, (n.get(d) ?? 0) + k); };
  parseDays(await kvGet(OPENED)).forEach((d) => add(d));
  (await db.tasks.toArray()).forEach((t) => { if (t.parentId == null && t.status === "DONE") add(t.doneDay); });
  (await db.exams.toArray()).forEach((a) => { if (a.finishedAt) add(epochDay(a.finishedAt, zone), 2); });
  (await db.entries.toArray()).forEach((e) => add(e.day));
  (await db.mistakes.toArray()).forEach((m) => { const t = parse(m.lastReviewed); if (t != null && m.reviews > 0) add(epochDay(t, zone)); });
  try {
    const learned = JSON.parse((await kvGet("vocab.learned")) ?? "{}") as Record<string, { easyDays?: number[] }>;
    Object.values(learned).forEach((l) => l.easyDays?.forEach((d) => add(d)));
  } catch { /* none */ }
  return n;
}

/** 0 = nothing, 1 = opened, 2–4 = more and more done. */
export const level = (count: number) => (count <= 0 ? 0 : count === 1 ? 1 : count <= 3 ? 2 : count <= 7 ? 3 : 4);

export interface Streaks { current: number; longest: number; activeDays: number }
/** Current streak = consecutive active days ending today (or yesterday, while today is still open); longest ever. */
export function streaks(active: Set<number>, today: number): Streaks {
  let current = 0;
  let d = active.has(today) ? today : today - 1;
  while (active.has(d)) { current++; d--; }
  let longest = 0, run = 0, prev = Number.NaN;
  for (const x of [...active].sort((a, b) => a - b)) { run = x === prev + 1 ? run + 1 : 1; longest = Math.max(longest, run); prev = x; }
  return { current, longest, activeDays: active.size };
}
