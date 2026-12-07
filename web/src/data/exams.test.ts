import "fake-indexeddb/auto";
import { beforeEach, describe, expect, it } from "vitest";
import { db } from "./db";
import { finish, graduatedList, recordTap } from "./exams";
import { invalidateBank } from "./bank";
import type { QuizQuestion } from "../core/quiz";

const q: QuizQuestion = { key: "q:bcs44-bn-001", subject: "বাংলা ভাষা ও সাহিত্য", topic: "সমাস", question: "'মহানবী' কোন সমাস?",
  options: ["কর্মধারয়", "তৎপুরুষ"], answer: "কর্মধারয়", explanation: "", source: "৪৪তম বিসিএস", answerSource: "" };

describe("answers → mistakes", () => {
  beforeEach(async () => { await db.delete(); await db.open(); invalidateBank(); });

  it("a wrong tap adds a mistake once; a quiz saves an attempt", async () => {
    await recordTap(q, "তৎপুরুষ", "Question bank");
    await recordTap(q, "তৎপুরুষ", "Question bank");
    const ms = await db.mistakes.toArray();
    expect(ms).toHaveLength(1);
    expect(ms[0].wrongCount).toBe(2);
    expect(ms[0].source).toMatch(/^Question bank · .+ \(৪৪তম বিসিএস\)$/);
    expect(ms[0].id).toMatch(/^m-[0-9a-f]{12}$/);
    const s = await finish("practice", [q], { [q.key]: "কর্মধারয়" }, Date.now() - 1000);
    expect(s.correct).toBe(1);
    expect(await db.exams.count()).toBe(1);
  });

  it("graduates after the third right day", async () => {
    await recordTap(q, "তৎপুরুষ", "Question bank");
    const m = (await db.mistakes.toArray())[0];
    await db.mistakes.put({ ...m, streak: 2, lastReviewed: "2026-01-01T00:00:00Z" });
    await recordTap(q, "কর্মধারয়", "Mistakes");
    expect(await db.mistakes.count()).toBe(0);
    const g = await graduatedList();
    expect(g).toHaveLength(1);
    expect((await db.questions.get(g[0].questionId))?._file).toBe("user");
  });
});
