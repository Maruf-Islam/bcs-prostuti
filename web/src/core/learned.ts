// What flashcard practice has learned (pure). Per item (ref "vocab:<id>" / "memo:<id>" / "entry:<id>"):
// Easy → learned; Easy on MASTERED_DAYS different days → mastered (like a mistake graduating); Again → back to learning.
import type { Rating } from "./flashcards";

export type Status = "learning" | "learned" | "mastered";
export interface Learned { status: Status; easyDays: number[]; at: string }
export const MASTERED_DAYS = 3;

export function rate(prev: Learned | undefined, r: Rating, day: number, now: string): Learned {
  if (r === "again") return { status: "learning", easyDays: [], at: now };
  if (r === "hard") return prev ? { ...prev, at: prev.at } : { status: "learning", easyDays: [], at: now };
  const days = [...new Set([...(prev?.easyDays ?? []), day])].sort((a, b) => a - b);
  return { status: days.length >= MASTERED_DAYS ? "mastered" : "learned", easyDays: days, at: now };
}

export const isLearned = (l: Learned | undefined) => l?.status === "learned" || l?.status === "mastered";
