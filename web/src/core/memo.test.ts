import { describe, expect, it } from "vitest";
import { buildMemoQuiz, idiomRows, prepositionQuestion, short, spellingVariants, vocabMore, vocabRows, type MemoEntry } from "./memo";
import { rng } from "./quiz";
import type { VocabWord } from "../data/types";

const w: VocabWord = { id: "ws-abate", listId: "wordsmart", sortOrder: 1, word: "Abate", meaningBn: "কমানো, ঝিমান, দূর করা, ক্ষীণ করা, বাতিল করা",
  synonyms: ["subside", "lessen", "ease", "decrease", "diminish", "wane"], antonyms: ["increase", "grow"], sample: false,
  definition: "to subside; to reduce", example: "", pronunciation: "", source: "", pos: "v", notes: ["George spilled coffee…"],
  examples: ["The storm abated.", "Her anger abated."], detail: [] };
const item = (o: Partial<MemoEntry>): MemoEntry => ({ kind: "vocab", term: "", answer: "", extra: "", ref: "", rows: [], details: [], tag: "", ...o });

describe("cards (mirror VocabReplaceTest.kt)", () => {
  it("vocab rows and the rest", () => {
    expect(short(w.meaningBn)).toBe("কমানো, ঝিমান, দূর করা");
    expect(vocabRows(w).map((r) => r.label)).toEqual(["Meaning", "বাংলা", "Synonyms", "Antonyms", "Example"]);
    const more = Object.fromEntries(vocabMore(w).map((d) => [d.label, d.text]));
    expect(more["সব বাংলা অর্থ"]).toBe(w.meaningBn);
    expect("All synonyms" in more && !("All antonyms" in more)).toBe(true);
    expect(more["More examples"]).toBe("• Her anger abated.");
  });
  it("idiom rows", () => {
    const r = idiomRows("খুঁজে পাওয়া কঠিন এমন কিছু। (Needle – সুঁই, Haystack – খড়ের গাদা)",
      "Extremely difficult to find out · Ex: Finding a perfect life partner is like looking for a needle in a haystack.");
    expect(r.map((x) => x.label)).toEqual(["Meaning", "বাংলা", "Note", "Example"]);
    expect(r[2].text).toBe("Needle – সুঁই, Haystack – খড়ের গাদা");
    expect(idiomRows("সর্বনিম্ন বা সবচেয়ে কম তাপমাত্রা।", "-273.15 °C বা -459.67 °F (শূন্য দিলে কিন্তু ভুল হবে)").map((x) => x.label)).toEqual(["বাংলা", "Note"]);
    expect(idiomRows("(আনাড়ী)", "")[0].text).toBe("(আনাড়ী)");
  });
});

describe("MemoQuiz", () => {
  it("blanks the preposition in the example", () => {
    expect(prepositionQuestion(item({ kind: "prep", term: "Abide by", answer: "মেনে চলা", extra: "We must abide by the rules." })))
      .toEqual(["Fill in the blank with the appropriate preposition: We must abide ___ the rules.", "by"]);
  });
  it("spelling look-alikes", () => { expect(spellingVariants("কিরণ")).toContain("কীরণ"); });
  it("generates one question per item, prefers a matching bank question", () => {
    const items = ["Abate", "Aberration", "Abhor", "Abject"].map((t, i) => item({ term: t, answer: `অর্থ${i}` }));
    const bank = [{ id: "b1", subject: "English Language & Literature", topic: "Vocabulary", question: "The synonym of 'Abhor' is —",
      options: ["hate", "love", "like", "want"], answer: "hate", explanation: "", source: "", answerSource: "", confidence: "high" }];
    const qs = buildMemoQuiz(items, bank, { vocab: items.map((x) => x.answer) }, rng(1));
    expect(qs).toHaveLength(4);
    expect(qs.filter((q) => q.key === "q:b1")).toHaveLength(1);
    const g = qs.find((q) => q.question === "What does 'Abate' mean?")!;
    expect(g.options).toContain("অর্থ0");
    expect(new Set(g.options).size).toBe(4);
  });
});
