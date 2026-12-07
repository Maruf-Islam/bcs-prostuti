// Recording answers — port of exam/ExamRepository.kt (finish, recordTap, applyAnswer) + mistakes/Graduation.kt.
import { bnDigits, date } from "../core/bn";
import { epochDay, fromEpochDay } from "../core/day";
import { score as scoreOf, net, modeLabel, type QuizQuestion, type Score } from "../core/quiz";
import { idFor, instantString, normKey, onAnswer, shouldGraduate, toQuestion } from "../core/srs";
import { db, kvGet } from "./db";
import { entries, invalidateBank } from "./bank";
import { USER_FILE } from "./backup";
import { knobs } from "./settings";
import type { MistakeItem } from "./types";

export const GRADUATED = "mistakes.graduated";
export interface Graduated { normKey: string; questionId: string; mistakeId: string; subject: string; at: string }

export async function graduatedList(): Promise<Graduated[]> {
  try { return JSON.parse((await kvGet(GRADUATED)) ?? "[]"); } catch { return []; }
}

async function zone(): Promise<string> {
  return ((await knobs()).timezone as string) || "Asia/Dhaka";
}

/** "<where> · <date>" for a new mistake's source, Bangla digits like the phone stores it. */
async function storedLabel(where: string): Promise<string> {
  return `${where} · ${bnDigits(date(fromEpochDay(epochDay(Date.now(), await zone()))))}`;
}

/**
 * Right on 3 different days in a row → the mistake moves to the question bank: a "grad-…" row (unless the bank has the
 * same question already), removed from mistakes, recorded in kv mistakes.graduated. Call inside a transaction that
 * includes mistakes, kv and questions. [bankKeys] = normKey → question id of the bank (read before the transaction).
 */
async function graduateIfMastered(m: MistakeItem, now: number, bankKeys: Map<string, string>): Promise<boolean> {
  if (!shouldGraduate(m)) return false;
  const key = m.normKey || normKey(m.question);
  let qid = bankKeys.get(key);
  if (!qid) {
    const row = toQuestion(m);
    await db.questions.put({ ...row, _file: USER_FILE });
    qid = row.id;
  }
  await db.mistakes.delete(m.id);
  const list = (await graduatedList()).filter((g) => g.normKey !== key);
  list.push({ normKey: key, questionId: qid, mistakeId: m.id, subject: m.subject, at: instantString(now) });
  await db.kv.put({ key: GRADUATED, value: JSON.stringify(list) });
  return true;
}

async function bankKeys(): Promise<Map<string, string>> {
  const map = new Map<string, string>();
  for (const e of await entries()) { const k = normKey(e.q.question); if (!map.has(k)) map.set(k, e.q.id); }
  return map;
}

/** Wrong → added to Mistakes (or wrongCount + 1); an existing mistake answered → SRS step. True = it graduated. */
async function applyAnswer(q: QuizQuestion, chosen: string, now: number, label: string, tz: string, keys: Map<string, string>, newId: string): Promise<boolean> {
  const right = chosen === q.answer;
  const key = normKey(q.question);
  const existing = (q.mistakeId ? await db.mistakes.get(q.mistakeId) : undefined) ?? (await db.mistakes.where("normKey").equals(key).first());
  if (existing) {
    const next = onAnswer(existing, right, now, chosen, tz);
    await db.mistakes.put(next);
    return graduateIfMastered(next, now, keys);
  }
  if (!right) {
    await db.mistakes.put({
      id: newId, subject: q.subject, topic: q.topic, question: q.question, options: q.options, answer: q.answer,
      myAnswer: chosen, explanation: q.explanation, source: q.source.trim() ? `${label} (${q.source})` : label,
      answerSource: q.answerSource, addedAt: instantString(now), streak: 0, reviews: 0, wrongCount: 1,
      lastReviewed: instantString(now), normKey: key,
    });
  }
  return false;
}

/** An option tapped outside a quiz (question bank, Mistakes list): same rules as in a quiz. */
export async function recordTap(q: QuizQuestion, chosen: string, where: string): Promise<void> {
  const [label, tz, keys] = [await storedLabel(where), await zone(), await bankKeys()];
  // idFor uses WebCrypto, which would end an IndexedDB transaction early: computed before it starts
  const newId = await idFor(normKey(q.question));
  let graduated = false;
  await db.transaction("rw", db.mistakes, db.kv, db.questions, async () => {
    graduated = await applyAnswer(q, chosen, Date.now(), label, tz, keys, newId);
  });
  if (graduated) invalidateBank();
}

/** Saves the attempt and applies every answer to the mistake bank. [onTask] ticks the task that opened it (stage 3). */
export async function finish(mode: string, questions: QuizQuestion[], chosen: Record<string, string | null>, startedAt: number): Promise<Score> {
  const s = scoreOf(questions, chosen);
  const now = Date.now();
  const [label, tz, keys] = [await storedLabel(modeLabel(mode)), await zone(), await bankKeys()];
  const today = epochDay(now, tz);
  let graduated = false;
  const ids = new Map<string, string>();
  for (const q of questions) if (chosen[q.key]) ids.set(q.key, await idFor(normKey(q.question)));
  await db.transaction("rw", [db.mistakes, db.kv, db.questions, db.exams], async () => {
    for (const q of questions) {
      const c = chosen[q.key];
      if (c) graduated = (await applyAnswer(q, c, now, label, tz, keys, ids.get(q.key)!)) || graduated;
    }
    const log = questions.map((q) => ({ key: q.key, chosen: chosen[q.key] ?? null, correct: chosen[q.key] === q.answer }));
    await db.exams.add({
      kind: mode, refId: String(today), subject: "", topic: modeLabel(mode), startedAt, finishedAt: now, total: s.total,
      correct: s.correct, wrong: s.wrong, skipped: s.skipped, score: net(s), answersJson: JSON.stringify(log),
    } as never);
  });
  if (graduated) invalidateBank();
  return s;
}
