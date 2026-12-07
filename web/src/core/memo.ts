// Words, idioms and typed entries as cards + their MCQs — port of weekly/MemoQuiz.kt (VocabText, IdiomText, EntryKind,
// MemoQuiz). Keep in sync with the phone.
import type { Question, VocabWord } from "../data/types";
import { shuffled, type QuizQuestion } from "./quiz";

export interface Detail { label: string; text: string }
/** One memorized item: a Word Smart word, an idiom or a typed entry. */
export interface MemoEntry {
  kind: string; term: string; answer: string; extra: string; ref: string;
  rows: Detail[]; details: Detail[]; tag: string;
}

// ---------- VocabText ----------
const POS: Record<string, string> = { v: "verb", n: "noun", adj: "adjective", adv: "adverb", prep: "preposition" };
export const posName = (pos: string) => POS[pos.trim().replace(/\.$/, "").toLowerCase()] ?? pos.trim();

/** The first [n] Bangla meanings. */
export function short(meaning: string, n = 3): string {
  const parts = meaning.split(/[,،;]/).map((s) => s.trim()).filter(Boolean);
  return parts.length <= n ? meaning.trim() : parts.slice(0, n).join(", ");
}
const examplesOf = (w: VocabWord) => (w.examples?.length ? w.examples : w.example?.trim() ? [w.example] : []);

export function vocabRows(w: VocabWord): Detail[] {
  const ex = examplesOf(w);
  return [
    w.definition?.trim() ? { label: "Meaning", text: w.definition } : null,
    w.meaningBn?.trim() ? { label: "বাংলা", text: short(w.meaningBn) } : null,
    w.synonyms?.length ? { label: "Synonyms", text: w.synonyms.slice(0, 5).join(", ") } : null,
    w.antonyms?.length ? { label: "Antonyms", text: w.antonyms.slice(0, 4).join(", ") } : null,
    ex.length ? { label: "Example", text: ex[0] } : null,
  ].filter((x): x is Detail => !!x);
}

export function vocabMore(w: VocabWord): Detail[] {
  const ex = examplesOf(w);
  return [
    w.pronunciation?.trim() ? { label: "Pronunciation", text: w.pronunciation } : null,
    w.meaningBn?.trim() && short(w.meaningBn) !== w.meaningBn.trim() ? { label: "সব বাংলা অর্থ", text: w.meaningBn } : null,
    (w.synonyms?.length ?? 0) > 5 ? { label: "All synonyms", text: w.synonyms.join(", ") } : null,
    (w.antonyms?.length ?? 0) > 4 ? { label: "All antonyms", text: w.antonyms.join(", ") } : null,
    w.notes?.length ? { label: "Word Smart notes", text: w.notes.join("\n") } : null,
    ex.length > 1 ? { label: "More examples", text: ex.slice(1).map((e) => `• ${e}`).join("\n") } : null,
    w.detail?.length ? { label: "অভিধান", text: w.detail.join("\n") } : null,
    w.source?.trim() ? { label: "Source", text: w.source } : null,
  ].filter((x): x is Detail => !!x);
}

/** "(v.) to subside · Syn: a, b · Ant: x" — the one-line extra the flashcards/MCQ explanations use. */
export function vocabExtra(w: VocabWord): string {
  const head = [w.pos?.trim() ? `(${w.pos.replace(/\.$/, "")}.)` : "", w.definition ?? ""].filter(Boolean).join(" ");
  return [head || null, w.synonyms?.length ? "Syn: " + w.synonyms.slice(0, 4).join(", ") : null,
    w.antonyms?.length ? "Ant: " + w.antonyms.slice(0, 3).join(", ") : null,
    w.example?.trim() && !w.examples?.length ? `Ex: ${w.example}` : null].filter(Boolean).join(" · ");
}

// ---------- IdiomText ----------
export function idiomRows(answer: string, extra: string): Detail[] {
  const m = /^([\s\S]*?)\s*\(([^()]*)\)\s*$/.exec(answer.trim());
  const ok = m && m[1].trim();
  const bn = ok ? m![1] : answer.trim();
  const note = ok ? m![2].trim() : "";
  const ex = extra.indexOf("Ex:");
  const head = (ex >= 0 ? extra.slice(0, ex) : extra).trim().replace(/·$/, "").trim();
  const example = ex >= 0 ? extra.slice(ex + 3).trim() : "";
  const headIsNote = !!head && ex < 0 && /[ঀ-৿]/.test(head);
  const notes = [note, headIsNote ? head : ""].filter(Boolean).join("\n");
  return [
    head && !headIsNote ? { label: "Meaning", text: head } : null,
    bn ? { label: "বাংলা", text: bn } : null,
    notes ? { label: "Note", text: notes } : null,
    example ? { label: "Example", text: example } : null,
  ].filter((x): x is Detail => !!x);
}

// ---------- EntryKind ----------
export interface EntryKindDef { kind: string; name: string; termLabel: string; answerLabel: string; ask: string; bankTopics: string[]; notePrefix?: string }
export const ENTRY_KINDS: EntryKindDef[] = [
  { kind: "prep", name: "Appropriate Prepositions", termLabel: "Appropriate Preposition", answerLabel: "Meaning", ask: "'%s' এর অর্থ কী?", bankTopics: ["Appropriate Prepositions", "Preposition", "Group Verbs"], notePrefix: "Ex: " },
  { kind: "ows", name: "One-Word Substitution", termLabel: "Description", answerLabel: "One word", ask: "One word for: %s", bankTopics: ["Substitution"] },
  { kind: "bn_synonym", name: "Synonyms · সমার্থক শব্দ", termLabel: "Word", answerLabel: "Synonym", ask: "'%s' শব্দের সমার্থক কোনটি?", bankTopics: ["সমার্থক শব্দ"] },
  { kind: "bn_antonym", name: "Antonyms · বিপরীত শব্দ", termLabel: "Word", answerLabel: "Antonym", ask: "'%s' শব্দের বিপরীত শব্দ কোনটি?", bankTopics: ["বিপরীতার্থক শব্দ"] },
  { kind: "bn_paribhashik", name: "Technical terms · পারিভাষিক শব্দ", termLabel: "English term", answerLabel: "Bangla term / meaning", ask: "'%s' এর পারিভাষিক শব্দ কোনটি?", bankTopics: ["পারিভাষিক শব্দ"] },
  { kind: "bn_bagdhara", name: "Idioms & proverbs · বাগধারা", termLabel: "Idiom", answerLabel: "Meaning", ask: "'%s' বাগধারাটির অর্থ কী?", bankTopics: ["বাগধারা"] },
  { kind: "bn_ekkothay", name: "One-word expression · এক কথায় প্রকাশ", termLabel: "Phrase", answerLabel: "In one word", ask: "এক কথায় প্রকাশ করুন: '%s'", bankTopics: ["এককথায় প্রকাশ"] },
  { kind: "bn_shobdojor", name: "Word pairs · শব্দজোড়", termLabel: "Word", answerLabel: "Meaning / pair", ask: "'%s' শব্দের সঠিক অর্থ/জোড় কোনটি?", bankTopics: ["সমার্থক শব্দ", "শব্দের অর্থ"] },
  { kind: "bn_shuddhi", name: "Corrections · বাক্য ও বানান শুদ্ধি", termLabel: "Incorrect", answerLabel: "Correct", ask: "শুদ্ধ রূপ কোনটি? (অশুদ্ধ: '%s')", bankTopics: ["বানান শুদ্ধি", "বাক্যশুদ্ধি"] },
];
export const entryKind = (k: string): EntryKindDef =>
  ENTRY_KINDS.find((d) => d.kind === k) ?? { kind: k, name: k, termLabel: "Term", answerLabel: "Answer", ask: "'%s'?", bankTopics: [] };

// ---------- MemoQuiz ----------
export const ENGLISH = "English Language & Literature";
export const BANGLA = "বাংলা ভাষা ও সাহিত্য";
const PREPOSITIONS = ["at", "by", "for", "from", "in", "into", "of", "on", "to", "with", "about", "against", "upon", "over", "among", "off", "up",
  "after", "between", "through", "towards", "under", "without", "within", "across", "along", "behind", "beside", "below",
  "above", "during", "except", "out", "down", "around", "onto", "beyond"];

export const subjectOf = (kind: string) => (["vocab", "idiom", "prep", "ows"].includes(kind) ? ENGLISH : BANGLA);
export const topicOf = (kind: string) => kind === "vocab" ? "Vocabulary" : kind === "idiom" ? "Idioms & Phrases" : entryKind(kind).bankTopics[0] ?? entryKind(kind).name;
export const groupOf = (kind: string) => kind === "vocab" ? "English Vocabulary" : kind === "idiom" ? "Idioms & Phrases" : entryKind(kind).name;
const bankTopics = (kind: string) => new Set(kind === "vocab" ? ["Vocabulary", "Synonym", "Antonym"] : kind === "idiom" ? ["Idioms & Phrases"] : entryKind(kind).bankTopics);

export function norm(s: string): string {
  return s.replace(/<\/?u>/g, "").normalize("NFC").toLowerCase().replace(/[\s!-/:-@[-`{-~‘’“”।—–]+/g, " ").trim();
}

export function prepositionOf(term: string): string | null {
  const t = term.trim();
  const last = t.split(/\s+/).pop()?.toLowerCase().replace(/^[.,;]+|[.,;]+$/g, "");
  return last && PREPOSITIONS.includes(last) && t.includes(" ") ? last : null;
}

const esc = (s: string) => s.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
export function prepositionQuestion(item: MemoEntry): [string, string] | null {
  const old = item.answer.trim().toLowerCase();
  if (PREPOSITIONS.includes(old)) return [`Choose the appropriate preposition: ${item.term.trim()} ___`, old];
  const prep = prepositionOf(item.term);
  if (!prep) return null;
  const head = item.term.trim().split(/\s+/).slice(0, -1).join(" ");
  const stem = head.split(" ").pop()!.slice(0, 4);
  const m = new RegExp(`\\b(${esc(stem)}\\w*)\\s+${esc(prep)}\\b`, "i").exec(item.extra);
  if (m) return [`Fill in the blank with the appropriate preposition: ${item.extra.slice(0, m.index)}${m[1]} ___${item.extra.slice(m.index + m[0].length)}`, prep];
  return [`Choose the appropriate preposition: ${head} ___`, prep];
}

export function match(item: MemoEntry, bank: Question[], used: Set<string>): Question | undefined {
  const t = norm(item.term);
  if (t.length < 3) return undefined;
  const topics = bankTopics(item.kind), subject = subjectOf(item.kind), needle = ` ${t} `;
  return bank.find((q) => !used.has(q.id) && q.subject === subject && topics.has(q.topic) && q.options.length >= 2 &&
    (` ${norm(q.question)} `.includes(needle) || q.options.some((o) => ` ${norm(o)} `.includes(needle))));
}

export function stem(item: MemoEntry): string {
  if (item.kind === "vocab") return `What does '${item.term}' mean?`;
  if (item.kind === "idiom") return `'${item.term}' — meaning?`;
  return entryKind(item.kind).ask.replace("%s", item.term);
}

export function spellingVariants(word: string): string[] {
  const swaps: [string, string][] = [["ি", "ী"], ["ী", "ি"], ["ু", "ূ"], ["ূ", "ু"], ["ন", "ণ"], ["ণ", "ন"], ["শ", "ষ"], ["ষ", "শ"], ["স", "শ"], ["জ", "য"], ["য", "জ"], ["ত্ত", "ত্ব"], ["ত্ব", "ত্ত"]];
  const out = new Set<string>();
  for (const [a, b] of swaps) for (let i = word.indexOf(a); i >= 0; i = word.indexOf(a, i + 1)) out.add(word.slice(0, i) + b + word.slice(i + a.length));
  out.delete(word);
  return [...out];
}

function hash(s: string): number { let h = 0; for (const c of s) h = (Math.imul(31, h) + c.charCodeAt(0)) | 0; return h; }

export function generated(item: MemoEntry, pool: string[], rnd: () => number): QuizQuestion | null {
  const prepQ = item.kind === "prep" ? prepositionQuestion(item) : null;
  const right = prepQ?.[1] ?? item.answer.trim();
  if (!right) return null;
  let candidates: string[];
  if (prepQ) candidates = shuffled(PREPOSITIONS, rnd);
  else if (item.kind === "bn_shuddhi") {
    const one = shuffled(spellingVariants(right), rnd);
    candidates = [item.term, ...one, ...shuffled(one.flatMap(spellingVariants), rnd), ...shuffled(pool, rnd)];
  } else candidates = shuffled(pool, rnd);
  const seen = new Set([norm(right)]);
  const wrong: string[] = [];
  for (const c of candidates.map((x) => x.trim())) {
    if (!c || seen.has(norm(c))) continue;
    seen.add(norm(c)); wrong.push(c);
    if (wrong.length === 3) break;
  }
  if (wrong.length < 3) return null;
  return {
    key: `g:${item.kind}:${hash(norm(item.term))}`, subject: subjectOf(item.kind), topic: topicOf(item.kind),
    question: prepQ?.[0] ?? stem(item), options: shuffled([...wrong, right], rnd), answer: right,
    explanation: [`${item.term} → ${item.answer}`, item.extra].filter((x) => x.trim()).join(" · "),
    source: `My memorized items (${groupOf(item.kind)})`, answerSource: "",
  };
}

/** One MCQ per item: a matching real exam question when there is one, else a generated one. [pools]: kind → answers. */
export function buildMemoQuiz(items: MemoEntry[], bank: Question[], pools: Record<string, string[]>, rnd: () => number, preferBank = true): QuizQuestion[] {
  const used = new Set<string>();
  const out = new Map<string, QuizQuestion>();
  for (const item of items) {
    const b = preferBank ? match(item, bank, used) : undefined;
    if (b) {
      used.add(b.id);
      const k = `q:${b.id}`;
      if (!out.has(k)) out.set(k, { key: k, subject: b.subject, topic: b.topic, question: b.question, options: shuffled(b.options, rnd), answer: b.answer, explanation: b.explanation, source: b.source, answerSource: b.answerSource });
      continue;
    }
    const sameSubject = Object.entries(pools).filter(([k]) => subjectOf(k) === subjectOf(item.kind) && k !== item.kind).flatMap(([, v]) => v);
    const own = pools[item.kind] ?? [];
    const g = generated(item, [...own, ...(own.length < 6 ? sameSubject : [])], rnd);
    if (g && !out.has(g.key)) out.set(g.key, g);
  }
  return [...out.values()];
}
