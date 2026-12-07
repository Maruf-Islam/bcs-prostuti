import { describe, expect, it } from "vitest";
import { examBodyOf, fixed, Sources } from "./bank";
import type { Question } from "./types";

const q: Question = { id: "x", subject: "s", topic: "t", question: "q?", options: ["a", "b", "c"], answer: "a", explanation: "",
  source: "৪৪তম বিসিএস · ৩৮তম বিসিএস", bcs: 44, answerSource: "", confidence: "low" };

describe("bank helpers", () => {
  it("finds every BCS number", () => {
    expect(Sources.bcsNumbers(q.bcs, q.source).sort()).toEqual([38, 44]);
  });
  it("matches exam bodies from config", () => {
    expect(examBodyOf("৪৪তম বিসিএস")?.id).toBe("bcs");
    expect(examBodyOf("পেট্রোবাংলা: সহকারী ব্যবস্থাপক ২০১৮")?.id).toBe("petrobangla");
  });
  it("applies a correction like Corrections.fixed", () => {
    expect(fixed(q, { answer: "b", at: "" })).toMatchObject({ answer: "b", confidence: "high" });
    expect(fixed(q, { answer: "z", at: "", options: ["y", "z"] })).toMatchObject({ options: ["y", "z"], answer: "z" });
    expect(fixed(q, { answer: "zz", at: "" }).answer).toBe("a"); // not an option: keep the book's
  });
});
