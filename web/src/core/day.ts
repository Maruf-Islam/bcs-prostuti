// "What day is it" — port of core/DayClock.kt. Days are epoch days (LocalDate.toEpochDay) in the configured zone
// (Asia/Dhaka), never the browser's zone, so the day flips at Dhaka midnight wherever the laptop is.
import type { LocalDate } from "./bn";

const DAY_MS = 86_400_000;

/** Epoch day of [millis] in [zone]. */
export function epochDay(millis: number, zone = "Asia/Dhaka"): number {
  const parts = new Intl.DateTimeFormat("en-CA", { timeZone: zone, year: "numeric", month: "2-digit", day: "2-digit" })
    .formatToParts(new Date(millis));
  const get = (t: string) => Number(parts.find((p) => p.type === t)!.value);
  return Math.floor(Date.UTC(get("year"), get("month") - 1, get("day")) / DAY_MS);
}

/** Calendar date of an epoch day (dow 1 = Monday … 7 = Sunday). */
export function fromEpochDay(day: number): LocalDate {
  const d = new Date(day * DAY_MS);
  const js = d.getUTCDay(); // 0 = Sunday
  return { year: d.getUTCFullYear(), month: d.getUTCMonth() + 1, day: d.getUTCDate(), dow: js === 0 ? 7 : js };
}

export function toEpochDay(year: number, month: number, day: number): number {
  return Math.floor(Date.UTC(year, month - 1, day) / DAY_MS);
}

export const dayOfWeek = (day: number) => fromEpochDay(day).dow;

/** "2026-12-07" */
export function isoDate(day: number): string {
  const d = fromEpochDay(day);
  return `${d.year}-${String(d.month).padStart(2, "0")}-${String(d.day).padStart(2, "0")}`;
}

export function parseIsoDate(s: string): number | null {
  const m = /^(\d{4})-(\d{2})-(\d{2})/.exec(s.trim());
  return m ? toEpochDay(Number(m[1]), Number(m[2]), Number(m[3])) : null;
}

/** Days only move forward: a clock that jumped back stays on the last planned day. */
export const guardedDay = (computed: number, lastPlanned: number | null) =>
  lastPlanned != null && computed < lastPlanned ? lastPlanned : computed;
