import { describe, expect, it } from "vitest";
import { rate } from "./learned";

describe("learned from flashcards", () => {
  it("easy → learned, easy on 3 different days → mastered, again → learning", () => {
    let l = rate(undefined, "easy", 10, "t1");
    expect(l.status).toBe("learned");
    l = rate(l, "easy", 10, "t2"); // same day counts once
    expect([l.status, l.easyDays]).toEqual(["learned", [10]]);
    l = rate(rate(l, "easy", 11, "t3"), "easy", 13, "t4");
    expect(l.status).toBe("mastered");
    expect(rate(l, "hard", 14, "t5").status).toBe("mastered");
    expect(rate(l, "again", 14, "t6")).toEqual({ status: "learning", easyDays: [], at: "t6" });
    expect(rate(undefined, "hard", 1, "t").status).toBe("learning");
  });
});
