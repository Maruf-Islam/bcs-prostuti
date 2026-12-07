// Numbers and dates for the (English) UI — port of core/Bn.kt. Digits always 0-9; Bangla words stay.

export function latinDigits(s: string): string {
  let out = "";
  for (const c of s) {
    const code = c.charCodeAt(0);
    out += code >= 0x09e6 && code <= 0x09ef ? String.fromCharCode(48 + code - 0x09e6) : c;
  }
  return out;
}

/** Display form of any stored/content text. */
export const show = latinDigits;

const LEGACY: [RegExp, string][] = [
  [/([0-9০-৯]+)টি নতুন শব্দ/g, "$1 new words"],
  [/বই থেকে পড়ে নিজে লিখে রাখুন/g, "Read from the book and write them down"],
  [/^বাংলা বিরচন: /g, "Bangla: "],
  [/অধ্যায় ([0-9০-৯]+)\/([0-9০-৯]+)/g, "Chapter $1/$2"],
  [/বৃহস্পতিবার রিভিশন হাব/g, "Thursday Revision Hub"],
  [/এই সপ্তাহের সব মুখস্থ — বিষয় ও টপিক ধরে, সাথে মিলিয়ে MCQ/g, "All of this week's items by subject and topic, with matching MCQs"],
  [/সাপ্তাহিক মুখস্থ পরীক্ষা/g, "Weekly memorizing exam"],
  [/ভুল প্রশ্ন রিভিশন: /g, "Mistake review: "],
  [/আগের ভুলগুলো আবার — ঠিক হলে পরের রিভিশন পিছিয়ে যায়/g, "Earlier mistakes again — a right answer pushes the next review back"],
  [/ · পৃ\. /g, " · p. "],
  [/([0-9০-৯]+)টি/g, "$1"],
];

/** Display form of a stored task title/subtitle (titles written before v1.20 were Bangla). */
export function task(s: string): string {
  return latinDigits(LEGACY.reduce((acc, [re, to]) => acc.replace(re, to), s));
}

export const MONTHS = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
const MONTHS_FULL = ["January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"];
const WEEKDAYS = ["Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"];
const WEEKDAYS_SHORT = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];

/** A calendar date; dow 1 = Monday … 7 = Sunday (java.time.DayOfWeek). */
export interface LocalDate { year: number; month: number; day: number; dow: number }

export const weekday = (dow: number) => WEEKDAYS[dow - 1];
export const weekdayShort = (dow: number) => WEEKDAYS_SHORT[dow - 1];
/** "Dec 6, 2026" */
export const date = (d: LocalDate) => `${MONTHS[d.month - 1]} ${d.day}, ${d.year}`;
/** "Dec 6" */
export const dateShort = (d: LocalDate) => `${MONTHS[d.month - 1]} ${d.day}`;
/** "Sunday · Dec 6, 2026" */
export const dateWithDay = (d: LocalDate) => `${weekday(d.dow)} · ${date(d)}`;
export const monthYear = (d: LocalDate) => `${MONTHS_FULL[d.month - 1]} ${d.year}`;

const BN_DIGITS = "০১২৩৪৫৬৭৮৯";
/** Stored text keeps Bangla digits like the phone's DB ("Question bank · Dec ৭, ২০২৬"); screens show it via [show]. */
export function bnDigits(s: string): string {
  return s.replace(/[0-9]/g, (d) => BN_DIGITS[Number(d)]);
}
