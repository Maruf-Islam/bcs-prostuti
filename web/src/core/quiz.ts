// Quiz building and scoring — port of exam/Quiz.kt.
import type { MistakeItem, Question } from "../data/types";
import { normKey } from "./srs";

export interface QuizQuestion {
  key: string; subject: string; topic: string; question: string; options: string[]; answer: string;
  explanation: string; source: string; answerSource: string; mistakeId?: string;
}
export interface Score { total: number; correct: number; wrong: number; skipped: number }
/** BCS preliminary marking: +1 right, −0.5 wrong, 0 skipped. */
export const net = (s: Score) => s.correct - 0.5 * s.wrong;
export const percent = (s: Score) => (s.total === 0 ? 0 : Math.round((Math.max(net(s), 0) / s.total) * 100));
export const fmtNet = (v: number) => (Number.isInteger(v) ? String(v) : v.toFixed(1));

export const QuizMode = { WEEKLY: "weekly", REVIEW: "review", PRACTICE: "practice", CUSTOM: "custom", MEMORIZE: "memorize" } as const;
export function modeLabel(mode: string): string {
  switch (mode) {
    case "weekly": return "Weekly exam";
    case "custom": return "Custom exam";
    case "memorize": return "Weekly memorizing exam";
    case "review": return "Mistake review";
    case "memo": return "Vocabulary MCQ";
    default: return "Practice";
  }
}
/** Exam-style (answers hidden until submit) vs practice-style (feedback after each answer). */
export const examStyle = (mode: string) => mode === "weekly" || mode === "custom" || mode === "memorize";

/** Seeded random (mulberry32) so a quiz can be rebuilt in tests. */
export function rng(seed: number): () => number {
  let a = seed >>> 0;
  return () => {
    a = (a + 0x6d2b79f5) >>> 0;
    let t = a;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}
export function shuffled<T>(xs: readonly T[], rnd: () => number): T[] {
  const a = [...xs];
  for (let i = a.length - 1; i > 0; i--) { const j = Math.floor(rnd() * (i + 1)); [a[i], a[j]] = [a[j], a[i]]; }
  return a;
}

/**
 * Split [n] questions across subjects in proportion to their marks, largest remainder first. A subject with fewer
 * questions than its share gets what it has; the rest is shared among the others.
 */
export function allocate(n: number, marks: Record<string, number>, available: Record<string, number>): Record<string, number> {
  const keys = Object.keys(marks);
  const out: Record<string, number> = Object.fromEntries(keys.map((k) => [k, 0]));
  const avail = (k: string) => available[k] ?? 0;
  const w = (k: string) => Math.max(marks[k] ?? 1, 1);
  let remaining = Math.min(n, Object.values(available).reduce((a, b) => a + b, 0));
  let open = keys.filter((k) => avail(k) > 0);
  while (remaining > 0 && open.length) {
    const total = open.reduce((a, k) => a + w(k), 0);
    const exact = Object.fromEntries(open.map((k) => [k, (remaining * w(k)) / total]));
    const share: Record<string, number> = Object.fromEntries(open.map((k) => [k, Math.floor(exact[k])]));
    let left = remaining - Object.values(share).reduce((a, b) => a + b, 0);
    // stable sort like Kotlin's sortedByDescending
    for (const k of [...open].sort((a, b) => (exact[b] - share[b]) - (exact[a] - share[a]))) { if (left === 0) break; share[k]++; left--; }
    let given = 0;
    for (const k of open) { const g = Math.min(share[k], avail(k) - out[k]); out[k] += g; given += g; }
    remaining -= given;
    open = open.filter((k) => avail(k) > out[k]);
    if (given === 0) break;
  }
  return Object.fromEntries(Object.entries(out).filter(([, v]) => v > 0));
}

export const fromQuestion = (q: Question): QuizQuestion => ({
  key: `q:${q.id}`, subject: q.subject, topic: q.topic, question: q.question, options: q.options, answer: q.answer,
  explanation: q.explanation, source: q.source, answerSource: q.answerSource,
});
export const fromMistake = (m: MistakeItem): QuizQuestion => ({
  key: `m:${m.id}`, subject: m.subject, topic: m.topic, question: m.question, options: m.options, answer: m.answer,
  explanation: m.explanation, source: m.source, answerSource: m.answerSource, mistakeId: m.id,
});
export const shuffleOptions = (q: QuizQuestion, rnd: () => number): QuizQuestion => ({ ...q, options: shuffled(q.options, rnd) });

export function practice(bank: Question[], n: number, rnd: () => number): QuizQuestion[] {
  return shuffled(bank.filter((q) => q.options.length >= 2), rnd).slice(0, n).map((q) => shuffleOptions(fromQuestion(q), rnd));
}

/** Daily review: due items, most-missed first. */
export function review(due: MistakeItem[], n: number, rnd: () => number): QuizQuestion[] {
  const sorted = due.filter((m) => m.options.length >= 2)
    .sort((a, b) => b.wrongCount - a.wrongCount || (a.lastReviewed ?? "").localeCompare(b.lastReviewed ?? ""));
  return shuffled(sorted.slice(0, n), rnd).map((m) => shuffleOptions(fromMistake(m), rnd));
}

/** Weekly exam: ~70% bank (this week's subjects) + mistakes; no duplicate question texts. */
export function weekly(bank: Question[], mistakes: MistakeItem[], subjects: Set<string>, n: number, rnd: () => number): QuizQuestion[] {
  const ub = bank.filter((q) => q.options.length >= 2);
  const um = mistakes.filter((m) => m.options.length >= 2);
  const bankIn = shuffled(ub.filter((q) => subjects.has(q.subject)), rnd);
  const bankOut = shuffled(ub.filter((q) => !subjects.has(q.subject)), rnd);
  const byMissed = (xs: MistakeItem[]) => shuffled(xs, rnd).sort((a, b) => b.wrongCount - a.wrongCount);
  const mistIn = byMissed(um.filter((m) => subjects.has(m.subject)));
  const mistOut = byMissed(um.filter((m) => !subjects.has(m.subject)));
  const wantBank = mistIn.length === 0 ? n : Math.round(n * 0.7);
  const picked = new Map<string, QuizQuestion>();
  const add = (q: QuizQuestion, limit: number) => { const k = normKey(q.question); if (picked.size < limit && !picked.has(k)) picked.set(k, q); };
  bankIn.forEach((q) => add(fromQuestion(q), wantBank));
  mistIn.forEach((m) => add(fromMistake(m), n));
  bankIn.forEach((q) => add(fromQuestion(q), n));
  mistOut.forEach((m) => add(fromMistake(m), n));
  bankOut.forEach((q) => add(fromQuestion(q), n));
  return shuffled([...picked.values()], rnd).map((q) => shuffleOptions(q, rnd));
}

export function score(questions: QuizQuestion[], chosen: Record<string, string | null | undefined>): Score {
  let correct = 0, wrong = 0, skipped = 0;
  for (const q of questions) {
    const c = chosen[q.key];
    if (c == null) skipped++; else if (c === q.answer) correct++; else wrong++;
  }
  return { total: questions.length, correct, wrong, skipped };
}
