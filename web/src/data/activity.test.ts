import { describe, expect, it } from "vitest";
import { level, parseDays, streaks, unionDays } from "./activity";

describe("activity", () => {
  it("streaks like GitHub", () => {
    const s = streaks(new Set([1, 2, 3, 7, 8, 9, 10]), 10);
    expect(s).toEqual({ current: 4, longest: 4, activeDays: 7 });
    expect(streaks(new Set([8, 9]), 10).current).toBe(2); // today not active yet: the streak still counts
    expect(streaks(new Set([7, 8]), 10).current).toBe(0);
  });
  it("levels and merging", () => {
    expect([0, 1, 2, 3, 4, 8].map(level)).toEqual([0, 1, 2, 2, 3, 4]);
    expect(unionDays([3, 1], [2, 3])).toEqual([1, 2, 3]);
    expect(parseDays("nope")).toEqual([]);
  });
});
