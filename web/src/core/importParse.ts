// Parsing the user's own files — ports of content/SimpleQuestions.kt, content/QuestionSorter.kt and the mistake-bank part
// of ContentParser.kt (pure). Keep in sync with the phone.
import type { MistakeItem, Question } from "../data/types";
import { bnDigits } from "./bn";
import { merge as mergeMistake, normKey } from "./srs";

const nfc = (s: unknown) => (s == null ? "" : typeof s === "string" ? s : typeof s === "object" ? JSON.stringify(s) : String(s)).normalize("NFC").trim();
const PUNCT = "!-/:-@\\[-`{-~"; // ASCII \p{Punct}
const key = (s: string) => s.normalize("NFC").toLowerCase().replace(new RegExp(`[\\s${PUNCT}‘’“”।–—]+`, "g"), " ").trim();

// ---------------- QuestionSorter ----------------
export const OTHER = "অন্যান্য";
export const UNKNOWN_SUBJECT = "বিবিধ (ইমপোর্ট)";
const ALIASES = new Map<string, string>();
const add = (id: string, ...names: string[]) => names.forEach((n) => ALIASES.set(key(n), id));
add("bangla", "bangla", "bengali", "bn", "ban", "bangla language", "bangla literature", "bangla grammar", "বাংলা", "বাংলা ভাষা", "বাংলা সাহিত্য", "বাংলা ব্যাকরণ", "বাংলা ভাষা ও সাহিত্য");
add("english", "english", "eng", "en", "engl", "english language", "english literature", "english grammar", "ইংরেজি", "ইংরেজী", "english language literature");
add("bangladesh", "bangladesh", "bangladesh affairs", "bd affairs", "bd", "bangladesh studies", "বাংলাদেশ", "বাংলাদেশ বিষয়াবলি", "বাংলাদেশ বিষয়াবলী", "বাংলাদেশ বিষয়ক");
add("international", "international", "international affairs", "ia", "world affairs", "international relations", "আন্তর্জাতিক", "আন্তর্জাতিক বিষয়াবলি", "আন্তর্জাতিক বিষয়াবলী");
add("geography", "geography", "geo", "environment", "disaster management", "ভূগোল", "পরিবেশ", "দুর্যোগ ব্যবস্থাপনা", "ভূগোল পরিবেশ ও দুর্যোগ ব্যবস্থাপনা");
add("science", "science", "general science", "gs", "sci", "বিজ্ঞান", "সাধারণ বিজ্ঞান");
add("ict", "ict", "computer", "computer science", "it", "information technology", "কম্পিউটার", "তথ্যপ্রযুক্তি", "আইসিটি", "কম্পিউটার ও তথ্যপ্রযুক্তি");
add("math", "math", "maths", "mathematics", "arithmetic", "mathematical reasoning", "গণিত", "গাণিতিক যুক্তি", "পাটিগণিত", "বীজগণিত", "জ্যামিতি");
add("mental", "mental", "mental ability", "mental skills", "reasoning", "iq", "analytical ability", "মানসিক দক্ষতা", "মানসিক");
add("ethics", "ethics", "ethics values and good governance", "good governance", "values", "নৈতিকতা", "মূল্যবোধ", "সুশাসন", "নৈতিকতা মূল্যবোধ ও সুশাসন");
const GK = new Set(["gk", "general knowledge", "সাধারণ জ্ঞান", "general awareness"]);
const PREFIXES = [...ALIASES].filter(([k]) => k.length >= 3).sort((a, b) => b[0].length - a[0].length);

export type SubjectIds = Record<string, string>; // exact config name → id

export function sortSubject(raw: string, question: string, ids: SubjectIds): string {
  if (!Object.keys(ids).length || raw in ids) return raw;
  const nameById = Object.fromEntries(Object.entries(ids).map(([n, id]) => [id, n]));
  const k = key(raw);
  if (nameById[k]) return nameById[k];
  const exact = Object.keys(ids).find((n) => key(n) === k);
  if (exact) return exact;
  if (GK.has(k)) return nameById[/বাংলাদেশ|bangladesh/i.test(question) ? "bangladesh" : "international"] ?? raw;
  const id = ALIASES.get(k) ?? PREFIXES.find(([p]) => k.startsWith(p + " ") || (k.startsWith(p) && p.length >= 4))?.[1];
  return (id && nameById[id]) || raw;
}

const GENERIC = new Set(["", "general", "misc", "miscellaneous", "others", "other", "mixed", "mcq", "question", "questions", "gk", "অন্যান্য", "বিবিধ", "সাধারণ", "মিশ্র", "প্রশ্ন"]);
const isGeneric = (topic: string, subject: string) => { const t = key(topic); return GENERIC.has(t) || t === key(subject); };

type Rules = [string[], string][];
const RULES: Record<string, Rules> = {
  english: [[["idiom", "phrase"], "Idioms & Phrases"], [["preposition"], "Appropriate Prepositions"], [["group verb", "phrasal verb"], "Group Verbs"],
    [["voice", "passive", "active form"], "Voice Change"], [["narration", "indirect speech", "direct speech", "reported speech"], "Narration"],
    [["spelling", "correctly spelt", "correctly spelled"], "Correct Spelling"], [["one word", "substitut"], "Substitution"],
    [["synonym", "nearest meaning", "similar meaning"], "Synonym"], [["antonym", "opposite"], "Antonym"], [["translat", "ইংরেজি অনুবাদ", "অনুবাদ"], "Translations"],
    [["tag question"], "Tag Questions"], [["right form", "correct form of verb"], "Right Form of Verbs"], [["conditional", "if i were"], "Conditional Sentence"],
    [["proverb"], "Proverbs"], [["parts of speech", "part of speech"], "Interchange of Parts of Speech"], [["article", "determiner"], "Determiners & their usages with Nouns"],
    [["tense"], "Tense"], [["poem", "poet", "novel", "drama", "play", "written by", "wrote", "author", "literature", "sonnet", "shakespeare"], "English Literature"],
    [["correct sentence", "incorrect", "error"], "Corrections"], [["meaning"], "Vocabulary"]],
  bangla: [[["সন্ধি"], "সন্ধি"], [["সমাস"], "সমাস"], [["বাগধারা", "প্রবাদ"], "বাগধারা"], [["সমার্থক", "প্রতিশব্দ"], "সমার্থক শব্দ"], [["বিপরীত"], "বিপরীতার্থক শব্দ"],
    [["পারিভাষিক", "পরিভাষা"], "পারিভাষিক শব্দ"], [["এক কথায়", "এককথায়"], "এককথায় প্রকাশ"], [["বানান"], "বানান শুদ্ধি"], [["শুদ্ধ বাক্য", "অশুদ্ধ বাক্য", "বাক্যশুদ্ধি"], "বাক্যশুদ্ধি"],
    [["প্রত্যয়"], "প্রত্যয়"], [["উপসর্গ"], "উপসর্গ"], [["কারক", "বিভক্তি"], "কারক"], [["বাচ্য", "উক্তি"], "বাচ্য ও উক্তি"], [["লিঙ্গ"], "লিঙ্গ"], [["বচন"], "বচন"],
    [["ধ্বনি", "বর্ণ"], "বর্ণ ও ধ্বনি"], [["চর্যাপদ"], "বাংলা সাহিত্য: প্রাচীন যুগ (চর্যাপদ)"], [["রবীন্দ্রনাথ"], "বাংলা সাহিত্য: রবীন্দ্রনাথ ঠাকুর"],
    [["নজরুল"], "বাংলা সাহিত্য: কাজী নজরুল ইসলাম"], [["ছদ্মনাম", "উপাধি"], "বাংলা সাহিত্য: ছদ্মনাম ও উপাধি"], [["পত্রিকা", "সাময়িক"], "বাংলা সাহিত্য: সাময়িকপত্র"],
    [["মঙ্গলকাব্য", "বৈষ্ণব", "মধ্যযুগ", "পুঁথি"], "বাংলা সাহিত্য: মধ্যযুগ"],
    [["উপন্যাস", "কাব্যগ্রন্থ", "নাটক", "রচয়িতা", "রচিত", "গল্পগ্রন্থ", "লেখক", "কবি", "গ্রন্থ"], "বাংলা সাহিত্য: আধুনিক যুগ"],
    [["অর্থ কী", "শব্দের অর্থ"], "শব্দের অর্থ"], [["পদ"], "পদ প্রকরণ"]],
  bangladesh: [[["সংবিধান", "অনুচ্ছেদ", "constitution", "সংশোধনী"], "বাংলাদেশের সংবিধান"], [["মুক্তিযুদ্ধ", "সেক্টর", "১৯৭১", "liberation war", "মুজিবনগর"], "মুক্তিযুদ্ধ"],
    [["ভাষা আন্দোলন", "১৯৫২", "শহীদ মিনার"], "ভাষা আন্দোলন"], [["জনপদ"], "প্রাচীন জনপদ"], [["নৃগোষ্ঠী", "উপজাতি", "পার্বত্য"], "পার্বত্য চট্টগ্রাম ও নৃগোষ্ঠী"],
    [["জিডিপি", "gdp", "বাজেট", "অর্থনীতি", "রপ্তানি", "রেমিট্যান্স", "মাথাপিছু"], "বাংলাদেশের অর্থনীতি"], [["গ্যাস", "খনিজ", "কয়লা", "বিদ্যুৎ"], "শক্তি ও খনিজ সম্পদ"],
    [["কৃষি", "ধান", "ফসল"], "কৃষি"], [["জনসংখ্যা", "আদমশুমারি", "জনশুমারি"], "জনসংখ্যা"], [["নদী", "river", "হাওর", "দ্বীপ"], "ভূপ্রকৃতি ও নদনদী"],
    [["সেতু", "মেট্রো", "রেল", "বন্দর", "মহাসড়ক"], "যোগাযোগ ও অবকাঠামো"], [["ক্রিকেট", "খেলা", "ফুটবল"], "খেলাধুলা"]],
  international: [[["জাতিসংঘ", "united nations", "ন্যাটো", "nato", "সার্ক", "আসিয়ান", "সংস্থা", "organization", "সদর দপ্তর"], "আন্তর্জাতিক সংগঠন"],
    [["বিশ্বব্যাংক", "world bank", "imf", "wto", "আইএমএফ"], "আন্তর্জাতিক অর্থনৈতিক প্রতিষ্ঠান"], [["চুক্তি", "treaty", "সনদ"], "আন্তর্জাতিক চুক্তি ও সনদ"],
    [["জলবায়ু", "cop", "কপ", "প্যারিস চুক্তি"], "পরিবেশ ও জলবায়ু কূটনীতি"], [["দিবস"], "আন্তর্জাতিক দিবস"], [["নোবেল", "পুরস্কার", "nobel"], "পুরস্কার ও সম্মাননা"],
    [["বিশ্বযুদ্ধ", "বিপ্লব", "world war", "যুদ্ধ"], "বিশ্ব ইতিহাস"], [["রাজধানী", "মুদ্রা", "capital", "currency", "পার্লামেন্ট", "আইনসভা"], "দেশ পরিচিতি"],
    [["অলিম্পিক", "বিশ্বকাপ", "olympic", "world cup"], "খেলাধুলা"]],
  geography: [[["দুর্যোগ", "ঘূর্ণিঝড়", "ভূমিকম্প", "বন্যা", "সুনামি", "cyclone", "earthquake"], "দুর্যোগ ব্যবস্থাপনা"], [["অক্ষাংশ", "দ্রাঘিমা", "latitude", "longitude"], "অক্ষাংশ, দ্রাঘিমা ও সময়"],
    [["বায়ুমণ্ডল", "ওজোন", "স্তর"], "বায়ুমণ্ডল"], [["প্রণালী", "খাল", "strait", "canal"], "প্রণালী ও খাল"], [["সাগর", "মহাসাগর", "ocean"], "সমুদ্র ও মহাসাগর"],
    [["পর্বত", "মালভূমি", "শৃঙ্গ", "mountain"], "ভূমিরূপ ও পর্বত"], [["দূষণ", "pollution"], "পরিবেশ ও দূষণ"], [["জলবায়ু", "বায়ুপ্রবাহ", "মৌসুমি"], "বায়ুপ্রবাহ ও জলবায়ু"]],
  science: [[["উপগ্রহ", "মহাকাশ", "গ্রহ", "satellite"], "মহাকাশ ও প্রযুক্তি"], [["এসিড", "অ্যাসিড", "ক্ষার", "মৌল", "যৌগ", "রাসায়নিক", "ধাতু", "acid", "element"], "রসায়ন"],
    [["ভিটামিন", "কোষ", "রক্ত", "উদ্ভিদ", "প্রাণী", "রোগ", "হরমোন", "vitamin", "ক্রোমোজোম"], "জীববিজ্ঞান"],
    [["আলো", "শব্দ", "তাপ", "বল", "চুম্বক", "তড়িৎ", "বিদ্যুৎ", "লেন্স", "light", "force"], "পদার্থবিজ্ঞান"]],
  ict: [[["নেটওয়ার্ক", "ইন্টারনেট", "network", "internet", "protocol", "http", "lan", "wan", "wifi", "ব্রাউজার"], "নেটওয়ার্ক ও ইন্টারনেট"],
    [["operating system", "অপারেটিং", "windows", "linux"], "অপারেটিং সিস্টেম"], [["binary", "বাইনারি", "hexadecimal", "সংখ্যা পদ্ধতি", "octal"], "সংখ্যা পদ্ধতি"],
    [["virus", "ভাইরাস", "hack", "security", "firewall", "ম্যালওয়্যার"], "কম্পিউটার নিরাপত্তা"], [["database", "ডেটাবেজ", "ডাটাবেজ", "sql"], "ডেটাবেজ"],
    [["programming", "প্রোগ্রাম", "algorithm", "অ্যালগরিদম", "compiler"], "প্রোগ্রামিং ও অ্যালগরিদম"], [["logic gate", "গেট", "boolean"], "ডিজিটাল লজিক"],
    [["ram", "rom", "memory", "মেমরি", "cpu", "প্রসেসর", "processor"], "হার্ডওয়্যার ও মেমরি"]],
  math: [[["ল.সা.গু", "গ.সা.গু", "লসাগু", "গসাগু"], "ল.সা.গু ও গ.সা.গু"], [["লাভ", "ক্ষতি"], "লাভ-ক্ষতি"], [["সুদ"], "সুদকষা"], [["শতকরা", "%"], "শতকরা"], [["গড়"], "গড়"],
    [["অনুপাত"], "অনুপাত ও সমানুপাত"], [["লগ", "log"], "লগারিদম"], [["সম্ভাব্যতা"], "সম্ভাব্যতা"], [["ত্রিভুজ", "কোণ"], "ত্রিভুজ ও কোণ"], [["বৃত্ত"], "বৃত্ত"],
    [["ক্ষেত্রফল"], "ক্ষেত্রফল"], [["সেট"], "সেট"], [["ধারা"], "ধারা"], [["ভগ্নাংশ"], "ভগ্নাংশ"], [["সমীকরণ"], "সমীকরণ"]],
  mental: [[["দিকে", "উত্তর দিকে", "দক্ষিণ দিকে", "direction"], "দিক নির্ণয়"], [["ঘড়ি", "clock"], "ঘড়ি"], [["ক্যালেন্ডার", "বার ছিল", "calendar"], "দিন, মাস ও ক্যালেন্ডার"],
    [["সম্পর্ক", "relation"], "রক্তের সম্পর্ক"], [["কোড", "code"], "কোডিং-ডিকোডিং"], [["ধারা", "series"], "সংখ্যা ধারা"]],
  ethics: [[["দুর্নীতি", "corruption"], "দুর্নীতি প্রতিরোধ"], [["সুশাসন", "governance"], "সুশাসন"], [["মূল্যবোধ", "values"], "মূল্যবোধ"], [["নৈতিক", "ethics", "দর্শন"], "নৈতিকতা ও দর্শন"]],
};

const esc = (s: string) => s.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
const hit = (text: string, kw: string) => (/^[a-z ]+$/.test(kw) ? new RegExp("\\b" + esc(kw)).test(text) : text.includes(kw));

export function guessSubject(question: string, options: string[], ids: SubjectIds): string {
  if (!Object.keys(ids).length) return UNKNOWN_SUBJECT;
  const nameById = Object.fromEntries(Object.entries(ids).map(([n, id]) => [id, n]));
  for (const text of [question, options.join(" ")].map((t) => t.normalize("NFC").toLowerCase())) {
    const scores = Object.entries(RULES).map(([id, rules]) => [id, rules.reduce((a, [kws]) => a + kws.filter((k) => hit(text, k)).length, 0)] as const).filter(([, n]) => n > 0);
    const best = Math.max(0, ...scores.map(([, n]) => n));
    const top = scores.filter(([, n]) => n === best);
    if (best > 0 && top.length === 1) return nameById[top[0][0]] ?? UNKNOWN_SUBJECT;
  }
  const letters = [...question].filter((c) => /\p{L}/u.test(c));
  if (letters.length && letters.filter((c) => /[a-zA-Z]/.test(c)).length > letters.length * 0.8) return nameById["english"] ?? UNKNOWN_SUBJECT;
  if ([...question].filter((c) => /\p{Nd}/u.test(c) || "+-×÷=%/".includes(c)).length >= 3) return nameById["math"] ?? UNKNOWN_SUBJECT;
  return UNKNOWN_SUBJECT;
}

export function sortTopic(topic: string, subject: string, question: string, options: string[], ids: SubjectIds): string {
  if (!isGeneric(topic, subject)) return topic;
  const id = ids[subject];
  if (!id) return topic.trim() || OTHER;
  for (const text of [question, options.join(" ")].map((t) => t.normalize("NFC").toLowerCase())) {
    const r = (RULES[id] ?? []).find(([kws]) => kws.some((k) => hit(text, k)));
    if (r) return r[1];
  }
  return OTHER;
}

// ---------------- SimpleQuestions ----------------
type O = Record<string, unknown>;
const Q_KEYS = ["question", "q", "text", "stem", "prompt", "প্রশ্ন"];
const OPT_KEYS = ["options", "choices", "option", "opts", "অপশন"];
const ANS_KEYS = ["answer", "correct", "correct_answer", "correctAnswer", "ans", "right", "উত্তর"];
const IDX_KEYS = ["answer_index", "answerIndex", "correct_index", "correctIndex"];
const EXP_KEYS = ["explanation", "explain", "solution", "ব্যাখ্যা", "note"];
const EXAM_KEYS = ["exam", "exam_name", "examName", "exam_title", "source", "পরীক্ষা"];
const YEAR_KEYS = ["year", "exam_year", "examYear", "সাল"];
const LETTERS = ["aকA১1", "bখB২2", "cগC৩3", "dঘD৪4", "eঙE৫5"];

const field = (o: O, keys: string[]) => { for (const k of keys) if (o[k] != null) return o[k]; return undefined; };
const isObj = (x: unknown): x is O => !!x && typeof x === "object" && !Array.isArray(x);

export function looksLikeQuestions(arr: unknown): arr is O[] {
  const f = Array.isArray(arr) ? arr[0] : null;
  return isObj(f) && Q_KEYS.some((k) => k in f) && OPT_KEYS.some((k) => k in f) && !("myAnswer" in f) && !("wrongCount" in f);
}
export const isMistakeArray = (arr: unknown): arr is O[] => Array.isArray(arr) && isObj(arr[0]) && ("myAnswer" in arr[0] || "wrongCount" in arr[0]);
export function listIn(obj: O): O[] | null {
  for (const k of ["questions", "mcqs", "mcq", "items", "data"]) if (looksLikeQuestions(obj[k])) return obj[k] as O[];
  return null;
}

function options(e: unknown): string[] {
  let raw: string[] = [];
  if (Array.isArray(e)) raw = e.map((el) => (isObj(el) ? nfc(field(el, ["text", "option", "label", "value"])) : nfc(el)));
  else if (isObj(e)) raw = Object.keys(e).sort().map((k) => nfc(e[k]));
  return raw.map((s) => s.replace(/^\s*(?:\(?[A-Ea-eক-ঙ]\)|[A-Ea-eক-ঙ][.):])\s+/, "").trim()).filter(Boolean);
}
const letterIndex = (s: string) => { const i = LETTERS.findIndex((l) => s.length === 1 && l.includes(s)); return i >= 0 ? i : null; };

export function resolveAnswer(raw: unknown, idx: unknown, opts: string[]): string | null {
  if (typeof idx === "number" && Number.isInteger(idx)) return opts[idx] ?? null;
  if (raw == null || typeof raw === "object") return null;
  if (typeof raw === "number") return Number.isInteger(raw) ? opts[raw === 0 ? 0 : raw - 1] ?? null : null;
  const s = nfc(raw);
  if (!s) return null;
  const exact = opts.find((o) => o === s);
  if (exact) return exact;
  const li = letterIndex(s.replace(/^[(). :]+|[(). :]+$/g, ""));
  if (li != null) return opts[li] ?? null;
  const m = /^\(?([A-Ea-eক-ঙ])[.):]\s*(.+)$/.exec(s);
  if (m) {
    const t = opts.find((o) => o.toLowerCase() === m[2].trim().toLowerCase());
    if (t) return t;
    const i = letterIndex(m[1]);
    if (i != null) return opts[i] ?? null;
  }
  const loose = (x: string) => x.toLowerCase().replace(/[\s.,;:!?'"‘’“”()।-]+/g, "");
  return opts.find((o) => loose(o) === loose(s)) ?? null;
}

/** "44th BCS" / "৪৪ তম বিসিএস" → "৪৪তম বিসিএস"; year appended unless already there; digits Bangla. */
export function sourceOf(exam: string, year: string): string {
  let e = exam.replace(/(\d+)\s*(?:st|nd|rd|th)\s*BCS/gi, "$1তম বিসিএস").replace(/BCS\s*(\d+)/gi, "$1তম বিসিএস").replace(/([০-৯0-9]+)\s+তম/g, "$1তম");
  const y = year.trim();
  if (y && !bnDigits(e).includes(bnDigits(y))) e = `${e} ${y}`.trim();
  return bnDigits(e.trim());
}
export function bcsOf(source: string): number | null {
  const m = /([০-৯0-9]+)তম বিসিএস/.exec(source);
  if (!m) return null;
  const n = Number([...m[1]].map((c) => (c >= "০" && c <= "৯" ? String(c.charCodeAt(0) - 0x09e6) : c)).join(""));
  return Number.isNaN(n) ? null : n;
}

export async function importId(question: string): Promise<string> {
  const h = new Uint8Array(await crypto.subtle.digest("SHA-1", new TextEncoder().encode(normKey(question))));
  return "imp-" + [...h.slice(0, 6)].map((b) => b.toString(16).padStart(2, "0")).join("");
}

export function mergeInto(base: Question, other: Question): Question {
  const parts = [...new Set([...base.source.split(" · "), ...other.source.split(" · ")].map((s) => s.trim()).filter(Boolean))];
  return {
    ...base, source: parts.join(" · "), bcs: base.bcs ?? other.bcs,
    explanation: other.explanation.length > base.explanation.length && base.confidence === "high" ? other.explanation : base.explanation,
  };
}

export async function parseQuestions(fileName: string, arr: O[], ids: SubjectIds): Promise<{ questions: Question[]; problems: string[] }> {
  const problems: string[] = [];
  const byKey = new Map<string, Question>();
  const base = fileName.split("/").pop() ?? fileName;
  for (const [i, el] of arr.entries()) {
    if (!isObj(el)) { problems.push(`#${i + 1}: not an object`); continue; }
    const question = nfc(field(el, Q_KEYS));
    const opts = options(field(el, OPT_KEYS));
    if (!question || opts.length < 2) { problems.push(`#${i + 1}: no question or fewer than 2 options`); continue; }
    const answer = resolveAnswer(field(el, ANS_KEYS), field(el, IDX_KEYS), opts);
    let explanation = nfc(field(el, EXP_KEYS));
    const src = sourceOf(nfc(field(el, EXAM_KEYS)), nfc(field(el, YEAR_KEYS))) || `Import: ${base.replace(/\.[^.]*$/, "")}`;
    const rawSubject = nfc(el.subject ?? el.sub ?? el["বিষয়"]);
    const subject = rawSubject ? sortSubject(rawSubject, question, ids) : guessSubject(question, opts, ids);
    const topic = sortTopic(nfc(el.topic ?? el.chapter ?? el["টপিক"]), subject, question, opts, ids);
    if (answer == null) {
      problems.push(`#${i + 1}: answer matches no option — imported as low`);
      explanation = `সন্দেহ: ফাইলের উত্তর (${nfc(field(el, ANS_KEYS))}) অপশনের সাথে মেলেনি — আপাতত প্রথম অপশন, অ্যাপে ঠিক করুন` + (explanation ? ` — ${explanation}` : "");
    }
    const q: Question = {
      id: nfc(el.id) || (await importId(question)), subject, topic, chapterId: null, question, options: opts, answer: answer ?? opts[0],
      explanation, source: src, bcs: bcsOf(src), answerSource: nfc(el.answerSource ?? el.reference) || `Own import (${base})`,
      confidence: answer == null ? "low" : "high",
    };
    const k = normKey(question);
    const old = byKey.get(k);
    byKey.set(k, old ? mergeInto(old, q) : q);
  }
  return { questions: [...byKey.values()], problems };
}

// ---------------- mistake-bank export ----------------
export async function parseMistakes(arr: O[], idFor: (k: string) => Promise<string>): Promise<{ items: MistakeItem[]; skipped: number; problems: string[] }> {
  const problems: string[] = [];
  let skipped = 0;
  const byKey = new Map<string, MistakeItem>();
  for (const [i, m] of arr.entries()) {
    if (!isObj(m) || !nfc(m.question) || !nfc(m.answer)) { problems.push(`mistake #${i + 1}: empty question/answer`); continue; }
    if (nfc(m.source).startsWith("নমুনা প্রশ্ন")) { skipped++; continue; }
    const k = normKey(nfc(m.question));
    const opts = (Array.isArray(m.options) ? m.options : []).map(nfc);
    const answer = nfc(m.answer);
    if (opts.length && !opts.includes(answer)) problems.push(`mistake #${i + 1}: answer is not one of the options`);
    const item: MistakeItem = {
      id: nfc(m.id) || (await idFor(k)), subject: nfc(m.subject), topic: nfc(m.topic), question: nfc(m.question), options: opts, answer,
      myAnswer: nfc(m.myAnswer), explanation: nfc(m.explanation), source: nfc(m.source), answerSource: nfc(m.answerSource),
      addedAt: nfc(m.addedAt), streak: Math.max(0, Number(m.streak) || 0), reviews: Math.max(0, Number(m.reviews) || 0),
      wrongCount: Math.max(1, Number(m.wrongCount) || 1), lastReviewed: nfc(m.lastReviewed) || null, normKey: k,
    };
    byKey.set(k, mergeMistake(byKey.get(k), item));
  }
  return { items: [...byKey.values()], skipped, problems };
}
