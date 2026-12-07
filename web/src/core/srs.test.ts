import { describe, expect, it } from "vitest";
import { allocate, net, percent, score } from "./quiz";
import { idFor, intervalDays, isDue, merge, normKey, onAnswer, originalSource, shouldGraduate, status, toQuestion } from "./srs";
import type { MistakeItem } from "../data/types";

const t0 = Date.parse("2026-12-01T04:00:00Z"); // 10:00 Dhaka
const item = (o: Partial<MistakeItem> = {}): MistakeItem => ({
  id: "m-abc123", subject: "বাংলা ভাষা ও সাহিত্য", topic: "", question: "প্রশ্ন?", options: ["a", "b"], answer: "a", myAnswer: "",
  explanation: "ব্যাখ্যা", source: "Mistake review · Dec ১, ২০২৬ (৪৪তম বিসিএস)", answerSource: "", addedAt: "", streak: 0, reviews: 0,
  wrongCount: 1, lastReviewed: null, normKey: "", ...o,
});

describe("Srs (mirrors SrsTest.kt)", () => {
  it("intervals and status", () => {
    expect([0, 1, 2, 3, 4, 5].map(intervalDays)).toEqual([1, 1, 3, 7, 21, 21]);
    expect(status(item())).toBe("New");
    expect(status(item({ streak: 3, reviews: 3, lastReviewed: "2026-12-01T04:00:00Z" }))).toBe("Mastered");
    expect(isDue(item(), t0)).toBe(true);
    expect(isDue(item({ lastReviewed: "2026-12-01T04:00:00Z" }), t0 + 3600_000)).toBe(false);
  });
  it("streak grows once per Dhaka day", () => {
    const first = onAnswer(item({ streak: 0 }), true, t0);
    expect(first.streak).toBe(1);
    const third = onAnswer(onAnswer(first, true, t0 + 2 * 3600_000), true, t0 + 4 * 3600_000);
    expect(third.streak).toBe(1);
    expect(third.reviews).toBe(3);
    // 23:30 Dhaka on Dec 1, then 00:30 Dhaka on Dec 2 = a new day in Dhaka (same day in UTC)
    const late = onAnswer(item({ streak: 1, lastReviewed: "2026-12-01T17:30:00Z" }), true, Date.parse("2026-12-01T18:30:00Z"));
    expect(late.streak).toBe(2);
    expect(onAnswer(item({ streak: 1, lastReviewed: "2026-12-01T17:30:00Z" }), true, Date.parse("2026-12-01T18:30:00Z"), undefined, "UTC").streak).toBe(1);
    const wrong = onAnswer(item({ streak: 2 }), false, t0, "b");
    expect([wrong.streak, wrong.wrongCount, wrong.myAnswer]).toEqual([0, 2, "b"]);
  });
  it("graduation row and merge", () => {
    expect(shouldGraduate(item({ streak: 3 }))).toBe(true);
    const q = toQuestion(item({ streak: 3 }));
    expect([q.id, q.topic, q.source, q.confidence]).toEqual(["grad-abc123", "অন্যান্য", "৪৪তম বিসিএস", "high"]);
    expect(originalSource("মডেল টেস্ট ৩")).toBe("মডেল টেস্ট ৩");
    const m1 = item({ streak: 3, wrongCount: 1, lastReviewed: "2026-12-05T00:00:00Z" });
    const stale = item({ streak: 0, wrongCount: 2, lastReviewed: "2026-12-01T00:00:00Z" });
    const merged = merge(m1, stale);
    expect([merged.streak, merged.wrongCount]).toEqual([3, 2]);
  });
  it("normKey and id", async () => {
    expect(normKey("'মহানবী' কোন <u>সমাস</u>?")).toBe("মহানবীকোনসমাস");
    expect(normKey("Who wrote 'Gitanjali'?")).toBe("whowrotegitanjali");
    expect(await idFor("abc")).toBe("m-a9993e364706"); // SHA-1("abc") = a9993e36 4706…
  });
});

describe("QuizBuilder.allocate + score (mirrors QuizTest.kt)", () => {
  it("splits by marks", () => {
    expect(allocate(50, { bn: 30, en: 30 }, { bn: 100, en: 100 })).toEqual({ bn: 25, en: 25 });
    const marks = { a: 30, b: 30, c: 25, d: 25, e: 20, f: 15, g: 15, h: 15, i: 15, j: 10 };
    expect(allocate(200, marks, Object.fromEntries(Object.keys(marks).map((k) => [k, 999])))).toEqual(marks);
    expect(allocate(50, { bn: 30, en: 30 }, { bn: 5, en: 100 })).toEqual({ bn: 5, en: 45 });
  });
  it("scores −0.5 per wrong", () => {
    const qs = ["a", "b", "c"].map((k) => ({ key: k, answer: "x" }) as never);
    const s = score(qs, { a: "x", b: "y" });
    expect([s.correct, s.wrong, s.skipped, net(s), percent(s)]).toEqual([1, 1, 1, 0.5, 17]);
  });
});
