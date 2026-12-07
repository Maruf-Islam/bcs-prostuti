// Exams → "Import questions (JSON)" — like the phone's ContentImporter.importText for the user's own files:
// own MCQ lists (SimpleQuestions) → the bank as the user's rows ("imp-…", travel with the backup, shared with the library),
// mistake-bank exports → Mistakes (merged, idempotent). A question the bank already has is not added again.
import { config } from "./config";
import { db, kvGet, kvPut } from "./db";
import { entries, invalidateBank } from "./bank";
import { USER_FILE } from "./backup";
import { graduatedList } from "./exams";
import { knobs } from "./settings";
import { supabase } from "./supabase";
import type { Question } from "./types";
import { isMistakeArray, listIn, looksLikeQuestions, mergeInto, parseMistakes, parseQuestions } from "../core/importParse";
import { idFor, merge, normKey } from "../core/srs";

const subjectIds = () => Object.fromEntries(config.subjects.map((s) => [s.name, s.id]));

export async function importFile(name: string, text: string): Promise<string> {
  let root: unknown;
  try { root = JSON.parse(text); } catch (e) { return `${name}: couldn't read JSON (${(e as Error).message.slice(0, 80)})`; }
  const obj = root && typeof root === "object" && !Array.isArray(root) ? (root as Record<string, unknown>) : null;
  if (typeof obj?.schema === "string" && obj.schema.startsWith("bcs-backup")) return `${name}: this is a backup — use Settings → Import phone backup`;
  const mistakeArr = Array.isArray(root) ? (isMistakeArray(root) ? root : null)
    : obj && (["questions", "mistakes", "items"].map((k) => obj[k]).find(isMistakeArray) ?? null);
  if (mistakeArr) return importMistakes(name, mistakeArr as Record<string, unknown>[]);
  const list = Array.isArray(root) ? (looksLikeQuestions(root) ? root : null) : obj ? listIn(obj) : null;
  if (!list) return `${name}: unknown format — expected a list of questions (see "Format")`;
  return importQuestions(name, list as Record<string, unknown>[]);
}

async function importQuestions(name: string, list: Record<string, unknown>[]): Promise<string> {
  const { questions, problems } = await parseQuestions(name, list, subjectIds());
  const bank = new Map<string, Question & { _file?: string }>();
  for (const e of await entries()) bank.set(normKey(e.q.question), e.q);
  const userRows = new Map((await db.questions.where("_file").equals(USER_FILE).toArray()).map((q) => [q.id, q]));
  let added = 0, repeated = 0;
  const puts: Question[] = [];
  for (const q of questions) {
    const old = bank.get(normKey(q.question));
    if (!old) { added++; puts.push(q); continue; }
    repeated++;
    // only the user's own rows can take the new exam name (content rows are replaced at the next content update)
    const mine = userRows.get(old.id);
    if (mine) { const { _file: _, ...base } = mine; puts.push(mergeInto(base, q)); }
  }
  await db.questions.bulkPut(puts.map((q) => ({ ...q, _file: USER_FILE })));
  invalidateBank();
  const shared = await shareQuestions();
  return [`${name}: ${added} new question${added === 1 ? "" : "s"}` + (repeated ? ` · ${repeated} already in the bank` : ""),
    problems.length ? `${problems.length} problem${problems.length > 1 ? "s" : ""} — ${problems.slice(0, 3).join("; ")}` : "",
    shared ?? ""].filter(Boolean).join("\n");
}

async function importMistakes(name: string, arr: Record<string, unknown>[]): Promise<string> {
  const { items, skipped, problems } = await parseMistakes(arr, idFor);
  const graduated = new Set((await graduatedList()).map((g) => g.normKey));
  const keep = items.filter((m) => !graduated.has(m.normKey));
  await db.transaction("rw", db.mistakes, async () => {
    for (const m of keep) await db.mistakes.put(merge(await db.mistakes.where("normKey").equals(m.normKey).first(), m));
  });
  return `${name}: ${keep.length} mistakes imported` + (skipped ? ` · ${skipped} samples skipped` : "") +
    (problems.length ? ` · ${problems.length} problems` : "");
}

// ---------- community library (same table and keys as the phone's Community.shareQuestions) ----------
const SENT = "community.questions.sent";

async function questionKey(question: string, options: string[]): Promise<string> {
  const text = [normKey(question), ...options.map(normKey).sort()].join("\u0001");
  const h = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text));
  return [...new Uint8Array(h)].map((b) => b.toString(16).padStart(2, "0")).join("");
}

/** Upload my imported MCQs not shared yet (the server skips ones it already has). A line for the message, or null. */
export async function shareQuestions(): Promise<string | null> {
  if ((await knobs()).shareMine === false) return null;
  let sent: string[] = [];
  try { sent = JSON.parse((await kvGet(SENT)) ?? "[]"); } catch { /* none */ }
  const done = new Set(sent);
  const pending = (await db.questions.where("_file").equals(USER_FILE).toArray())
    .filter((q) => q.id.startsWith("imp-") && !done.has(q.id) && q.options.length >= 2 && q.options.length <= 6 && q.answer.trim());
  if (!pending.length) return null;
  try {
    const rows = await Promise.all(pending.map(async (q) => ({
      key: await questionKey(q.question, q.options), subject: q.subject, topic: q.topic, question: q.question, options: q.options,
      answer: q.answer, explanation: q.explanation, source: q.source, bcs: q.bcs ?? null, confidence: q.confidence === "low" ? "low" : "high",
    })));
    let fresh = 0;
    for (let i = 0; i < rows.length; i += 200) {
      const { data, error } = await supabase.from("questions").upsert(rows.slice(i, i + 200), { onConflict: "key", ignoreDuplicates: true }).select("key");
      if (error) throw new Error(error.message);
      fresh += data?.length ?? 0;
    }
    await kvPut(SENT, JSON.stringify([...done, ...pending.map((q) => q.id)]));
    const dup = new Set(rows.map((r) => r.key)).size - fresh;
    return `Shared with everyone: ${fresh} new` + (dup > 0 ? ` · ${dup} were already shared by someone (not stored twice)` : "");
  } catch (e) {
    return `Saved here; sharing failed (${(e as Error).message.slice(0, 60)}) — it is tried again next import`;
  }
}
