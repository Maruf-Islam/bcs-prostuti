import { describe, expect, it } from "vitest";
import { epochDay, fromEpochDay, guardedDay, isoDate, parseIsoDate, toEpochDay } from "./day";
import { dateWithDay, show, task } from "./bn";

describe("day clock (Asia/Dhaka)", () => {
  it("flips at Dhaka midnight, not UTC", () => {
    // 2026-12-06T18:30Z = 00:30 on Dec 7 in Dhaka (UTC+6)
    expect(isoDate(epochDay(Date.UTC(2026, 11, 6, 18, 30)))).toBe("2026-12-07");
    expect(isoDate(epochDay(Date.UTC(2026, 11, 6, 17, 59)))).toBe("2026-12-06");
  });
  it("matches java.time epoch days and weekdays", () => {
    expect(toEpochDay(1970, 1, 1)).toBe(0);
    expect(toEpochDay(2026, 12, 7)).toBe(20794);
    expect(fromEpochDay(20794).dow).toBe(1); // Monday
    expect(parseIsoDate("2026-12-05")).toBe(20792);
    expect(dateWithDay(fromEpochDay(20793))).toBe("Sunday · Dec 6, 2026");
  });
  it("never moves backwards", () => {
    expect(guardedDay(10, 12)).toBe(12);
    expect(guardedDay(13, 12)).toBe(13);
  });
});

describe("Bn", () => {
  it("shows Latin digits and English legacy titles", () => {
    expect(show("৪৪তম বিসিএস")).toBe("44তম বিসিএস");
    expect(task("৫টি নতুন শব্দ")).toBe("5 new words");
  });
});
