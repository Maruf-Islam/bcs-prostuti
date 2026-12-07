// The question bank in memory — port of bank/QuestionIndex.kt + ExamFilter/Sources + Corrections.
// Loaded once from IndexedDB (~9k rows), the user's corrections (kv "corrections") applied on top, exam bodies
// precomputed. invalidate() after anything that changes questions: content sync, a correction, graduation, backup import.
import { useEffect, useState } from "react";
import { config, type ExamBody } from "./config";
import { db, kvGet, kvPut } from "./db";
import type { Question } from "./types";
import { instantString } from "../core/srs";

export const ALL = "all";
/** Doubtful questions waiting for the user's check ("Needs correction"). */
export const FIX = "fix";
export const ALL_TOPICS = "All topics";

export const Sources = {
  SEP: " · ",
  parts: (source: string) => source.split(" · ").map((s) => s.trim()).filter(Boolean),
  /** Every BCS number the question appeared in: the bcs field plus "NNতম বিসিএস" in the source. */
  bcsNumbers(bcs: number | null | undefined, source: string): number[] {
    const out = new Set<number>();
    for (const m of source.matchAll(/([০-৯0-9]+)তম বিসিএস/g)) {
      const n = Number([...m[1]].map((c) => (c >= "০" && c <= "৯" ? String(c.charCodeAt(0) - 0x09e6) : c)).join(""));
      if (!Number.isNaN(n)) out.add(n);
    }
    if (bcs != null) out.add(bcs);
    return [...out];
  },
};

export function examBodyOf(sourcePart: string): ExamBody | undefined {
  const s = sourcePart.toLowerCase();
  return config.examBodies.find((b) => b.match.some((m) => s.includes(m.toLowerCase())));
}

export function examLabel(exam: string): string {
  if (exam === ALL) return "All questions";
  if (exam === FIX) return "Needs correction";
  const b = config.examBodies.find((x) => x.id === exam);
  return b?.nameEn || b?.name || exam;
}

export interface Correction { answer: string; at: string; question?: string | null; options?: string[] | null }
export const CORRECTIONS = "corrections";

/** The user's fix applied to a question row (Corrections.fixed). */
export function fixed(q: Question, c: Correction): Question {
  const opts = c.options && c.options.length >= 2 ? c.options : q.options;
  const ans = opts.includes(c.answer) || opts.length === 0 ? c.answer : q.answer;
  return { ...q, question: c.question?.trim() ? c.question : q.question, options: opts, answer: ans, confidence: "high" };
}

export interface Entry { q: Question; bodies: Set<string>; corrected: boolean }
export const matches = (e: Entry, exam: string) =>
  exam === ALL ? true : exam === FIX ? e.q.confidence === "low" : e.bodies.has(exam);

export async function corrections(): Promise<Record<string, Correction>> {
  try { return JSON.parse((await kvGet(CORRECTIONS)) ?? "{}"); } catch { return {}; }
}

let cache: Promise<Entry[]> | null = null;
let version = 0;
const listeners = new Set<() => void>();

async function build(): Promise<Entry[]> {
  const [rows, fixes] = await Promise.all([db.questions.toArray(), corrections()]);
  const memo = new Map<string, Set<string>>();
  return rows.map(({ _file: _, ...raw }) => {
    const c = fixes[raw.id];
    const q = c ? fixed(raw, c) : raw;
    const k = `${q.bcs != null}|${q.source}`;
    let bodies = memo.get(k);
    if (!bodies) {
      bodies = new Set<string>();
      if (q.bcs != null) bodies.add("bcs");
      for (const part of Sources.parts(q.source)) { const b = examBodyOf(part); if (b) bodies.add(b.id); }
      memo.set(k, bodies);
    }
    return { q, bodies, corrected: !!c };
  });
}

export function entries(): Promise<Entry[]> {
  return (cache ??= build());
}

export function invalidateBank() {
  cache = null;
  version++;
  listeners.forEach((f) => f());
}

/** Re-renders when the bank changes. */
export function useBankVersion(): number {
  const [v, setV] = useState(version);
  useEffect(() => { const f = () => setV(version); listeners.add(f); return () => { listeners.delete(f); }; }, []);
  return v;
}

/** Question counts for several exam filters in one pass. */
export function counts(es: Entry[], exams: string[]): Record<string, number> {
  const n: Record<string, number> = Object.fromEntries(exams.map((x) => [x, 0]));
  for (const e of es) for (const x of exams) if (matches(e, x)) n[x]++;
  return n;
}

/** Search question / options / explanation (case-insensitive), first 200 hits, limited to an exam filter. */
export function search(es: Entry[], query: string, exam: string): Question[] {
  const q = query.trim().toLowerCase();
  if (q.length < 2) return [];
  const out: Question[] = [];
  for (const e of es) {
    if (!matches(e, exam)) continue;
    const x = e.q;
    if (x.question.toLowerCase().includes(q) || x.explanation.toLowerCase().includes(q) || x.options.some((o) => o.toLowerCase().includes(q))) {
      out.push(x);
      if (out.length >= 200) break;
    }
  }
  return out;
}

/** "Needs correction": the user's verified answer (and optionally fixed text/options). */
export async function setCorrection(id: string, answer: string, question?: string, options?: string[]): Promise<void> {
  const all = await corrections();
  const old = all[id];
  all[id] = { answer, at: instantString(Date.now()), question: question ?? old?.question ?? null, options: options ?? old?.options ?? null };
  await kvPut(CORRECTIONS, JSON.stringify(all));
  invalidateBank();
}
