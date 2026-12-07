import { describe, expect, it } from "vitest";
import { guessSubject, parseQuestions, resolveAnswer, sortSubject, sortTopic, sourceOf } from "./importParse";

const ids = { "বাংলা ভাষা ও সাহিত্য": "bangla", "English Language & Literature": "english", "বাংলাদেশ বিষয়াবলি": "bangladesh",
  "আন্তর্জাতিক বিষয়াবলি": "international", "গাণিতিক যুক্তি": "math" };

describe("own question files (mirror SimpleQuestionsTest.kt)", () => {
  it("answers as text, letter, Bangla letter, number, 'B) text'", () => {
    const o = ["কর্মধারয়", "তৎপুরুষ", "বহুব্রীহি", "দ্বিগু"];
    expect(resolveAnswer("তৎপুরুষ", undefined, o)).toBe("তৎপুরুষ");
    expect(resolveAnswer("C", undefined, o)).toBe("বহুব্রীহি");
    expect(resolveAnswer("ঘ", undefined, o)).toBe("দ্বিগু");
    expect(resolveAnswer(2, undefined, o)).toBe("তৎপুরুষ");
    expect(resolveAnswer("B) তৎপুরুষ", undefined, o)).toBe("তৎপুরুষ");
    expect(resolveAnswer(undefined, 0, o)).toBe("কর্মধারয়");
  });
  it("sources, subjects and topics", () => {
    expect(sourceOf("44th BCS", "2022")).toBe("৪৪তম বিসিএস ২০২২");
    expect(sortSubject("Eng", "x", ids)).toBe("English Language & Literature");
    expect(sortSubject("GK", "বাংলাদেশের সংবিধান কবে?", ids)).toBe("বাংলাদেশ বিষয়াবলি");
    expect(sortTopic("", "বাংলা ভাষা ও সাহিত্য", "'মহানবী' কোন সমাস?", [], ids)).toBe("সমাস");
    expect(guessSubject("What is the synonym of 'abate'?", [], ids)).toBe("English Language & Literature");
  });
  it("parses a file, merges repeats, marks unknown answers low", async () => {
    const r = await parseQuestions("mine.json", [
      { question: "'মহানবী' কোন সমাস?", options: { A: "কর্মধারয়", B: "তৎপুরুষ" }, answer: "A", exam: "44th BCS", subject: "Bangla" },
      { q: "'মহানবী' কোন সমাস?", choices: ["কর্মধারয়", "তৎপুরুষ"], answer: "কর্মধারয়", exam: "38th BCS" },
      { question: "x?", options: ["a", "b"], answer: "z" },
      { question: "no options" },
    ], ids);
    expect(r.questions).toHaveLength(2);
    expect(r.questions[0]).toMatchObject({ subject: "বাংলা ভাষা ও সাহিত্য", topic: "সমাস", source: "৪৪তম বিসিএস · ৩৮তম বিসিএস", bcs: 44, confidence: "high" });
    expect(r.questions[0].id).toMatch(/^imp-[0-9a-f]{12}$/);
    expect(r.questions[1].confidence).toBe("low");
    expect(r.problems).toHaveLength(2);
  });
});
