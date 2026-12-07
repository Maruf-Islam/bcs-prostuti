// Mistake-bank rules — port of mistakes/Srs.kt (same as the original web mistake bank).
import type { MistakeItem, Question } from "../data/types";
import { epochDay } from "./day";

export const INTERVALS = [1, 1, 3, 7, 21];
export const MASTERED_STREAK = 3;
export const LETTERS = ["A", "B", "C", "D", "E", "F"];
const DAY_MS = 86_400_000;

export function status(m: MistakeItem): "New" | "Learning" | "Mastered" {
  if (m.reviews === 0 && m.lastReviewed == null) return "New";
  if (m.streak >= MASTERED_STREAK) return "Mastered";
  return "Learning";
}

export const intervalDays = (streak: number) => INTERVALS[Math.min(Math.max(streak, 0), INTERVALS.length - 1)];

export function parse(iso: string | null | undefined): number | null {
  if (!iso) return null;
  const t = Date.parse(iso);
  return Number.isNaN(t) ? null : t;
}

/** Never reviewed = due now. */
export function dueAt(m: MistakeItem): number | null {
  const last = parse(m.lastReviewed);
  return last == null ? null : last + intervalDays(m.streak) * DAY_MS;
}

export function isDue(m: MistakeItem, now: number): boolean {
  const d = dueAt(m);
  return d == null || d <= now;
}

/** Java's Instant.toString for a millisecond instant (no ".000" when the millis are 0). */
export function instantString(ms: number): string {
  return new Date(ms).toISOString().replace(".000Z", "Z");
}

/**
 * One answer to a mistake. Right: the streak grows only if the last review was on an EARLIER calendar day in [zone];
 * reviews/lastReviewed always update. Wrong: streak 0, wrongCount + 1.
 */
export function onAnswer(m: MistakeItem, correct: boolean, now: number, myAnswer?: string, zone = "Asia/Dhaka"): MistakeItem {
  if (correct) {
    const last = parse(m.lastReviewed);
    const newDay = last == null || epochDay(last, zone) < epochDay(now, zone);
    return { ...m, streak: newDay ? m.streak + 1 : m.streak, reviews: m.reviews + 1, lastReviewed: instantString(now) };
  }
  return { ...m, streak: 0, reviews: m.reviews + 1, wrongCount: m.wrongCount + 1, lastReviewed: instantString(now), myAnswer: myAnswer ?? m.myAnswer };
}

export const shouldGraduate = (m: MistakeItem) =>
  m.streak >= MASTERED_STREAK && m.options.length >= 2 && m.options.includes(m.answer);

/** "<where> · <date> (<original source>)" → "<original source>". */
export function originalSource(source: string): string {
  const m = /^[^()]* · [^()]*\((.+)\)$/.exec(source.trim());
  return m ? m[1].trim() : source.trim();
}

export function toQuestion(m: MistakeItem): Question {
  return {
    id: "grad-" + m.id.replace(/^m-/, ""), subject: m.subject, topic: m.topic.trim() ? m.topic : "অন্যান্য", chapterId: null,
    question: m.question, options: m.options, answer: m.answer, explanation: m.explanation,
    source: originalSource(m.source) || "Mastered from Mistakes", bcs: null, answerSource: m.answerSource, confidence: "high",
  };
}

/** Normalised question text for finding duplicates (NFC, lower-case, letters/marks/digits only). */
export function normKey(question: string): string {
  return question.replaceAll("<u>", "").replaceAll("</u>", "").normalize("NFC").toLowerCase().replace(/[^\p{L}\p{M}\p{N}]+/gu, "");
}

/** "m-" + first 6 bytes of SHA-1(normKey) as hex. */
export async function idFor(key: string): Promise<string> {
  const h = new Uint8Array(await crypto.subtle.digest("SHA-1", new TextEncoder().encode(key)));
  return "m-" + [...h.slice(0, 6)].map((b) => b.toString(16).padStart(2, "0")).join("");
}

/** Merge an incoming copy into an existing one (max wrongCount, newest review wins) — idempotent. */
export function merge(existing: MistakeItem | undefined, incoming: MistakeItem): MistakeItem {
  if (!existing) return incoming;
  const incomingNewer = (parse(incoming.lastReviewed) ?? 0) > (parse(existing.lastReviewed) ?? 0);
  const base = incomingNewer ? { ...incoming, id: existing.id } : existing;
  const added = [existing.addedAt, incoming.addedAt].filter((x) => x.trim()).sort()[0] ?? "";
  return {
    ...base,
    wrongCount: Math.max(existing.wrongCount, incoming.wrongCount),
    explanation: base.explanation || existing.explanation || incoming.explanation,
    answerSource: base.answerSource || existing.answerSource || incoming.answerSource,
    addedAt: added,
    normKey: existing.normKey || incoming.normKey,
  };
}
