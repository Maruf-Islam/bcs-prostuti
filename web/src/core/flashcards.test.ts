import { describe, expect, it } from "vitest";
import { FlashcardSession } from "./flashcards";

describe("FlashcardSession (mirrors Flashcards.kt)", () => {
  it("again = 3 cards later, hard = end once, easy = done", () => {
    const s = new FlashcardSession(["a", "b", "c", "d", "e"]);
    s.rate("again"); // a → after b, c, d
    expect([s.current, s.remaining]).toEqual(["b", 5]);
    s.rate("easy"); s.rate("easy"); s.rate("easy"); // b c d
    expect(s.current).toBe("a");
    s.rate("hard"); // a → end
    expect(s.current).toBe("e");
    s.rate("easy");
    expect(s.current).toBe("a");
    s.rate("hard"); // second hard: done
    expect([s.current, s.done, s.again, s.total]).toEqual([undefined, 5, 1, 5]);
  });
  it("again near the end goes last", () => {
    const s = new FlashcardSession(["a", "b"]);
    s.rate("again");
    expect(s.current).toBe("b");
  });
});
