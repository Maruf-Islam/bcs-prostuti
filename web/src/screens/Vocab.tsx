import { useMemo, useState } from "react";
import { useLiveQuery } from "dexie-react-hooks";
import { entries as typedEntries, GROUP, idioms, idiomEntry, typedEntry, wordEntry, words } from "../data/vocab";
import { entryKind, ENTRY_KINDS, type MemoEntry } from "../core/memo";
import { ScreenHeader } from "../ui/components";
import { MemoCard } from "../ui/MemoCard";
import { go } from "../ui/router";
import { Flashcards } from "../ui/Flashcards";
import { useLearned } from "../data/learned";
import { isLearned, MASTERED_DAYS, type Learned } from "../core/learned";

type Section = "words" | "idioms" | "learned" | "entries";
type LearnedMap = Record<string, Learned>;

function remembered<T extends string | number>(key: string, init: T): [T, (v: T) => void] {
  const [v, setV] = useState<T>(() => {
    try { const s = localStorage.getItem(key); return s == null ? init : (typeof init === "number" ? Number(s) : s) as T; } catch { return init; }
  });
  return [v, (x: T) => { setV(x); try { localStorage.setItem(key, String(x)); } catch { /* private mode */ } }];
}

/**
 * Vocab tab: every Word Smart word and idiom as cards, flashcards + MCQ per group; "Learned" = what flashcard practice
 * marked learned/mastered. "Phone entries" (typed in the phone app) shows only when the imported backup has some.
 */
export function VocabScreen() {
  const [stored, setSection] = remembered<Section>("vocab.section", "words");
  const [hide, setHide] = useState(false);
  const [query, setQuery] = useState("");
  const w = useLiveQuery(words, [], []);
  const i = useLiveQuery(idioms, [], []);
  const e = useLiveQuery(typedEntries, [], []);
  const L = useLearned();
  const wordCards = useMemo(() => w.map(wordEntry), [w]);
  const idiomCards = useMemo(() => i.map(idiomEntry), [i]);
  const entryCards = useMemo(() => e.map(typedEntry), [e]);
  const learnedCount = Object.values(L).filter(isLearned).length;
  const counts = { words: w.length, idioms: i.length, learned: learnedCount, entries: e.length };
  const sections: Section[] = e.length ? ["words", "idioms", "learned", "entries"] : ["words", "idioms", "learned"];
  const section: Section = sections.includes(stored) ? stored : "words";
  const label = (x: Section) => (x === "words" ? "Words" : x === "idioms" ? "Idioms" : x === "learned" ? "Learned" : "Phone entries");

  return (
    <>
      <ScreenHeader title="Vocabulary" sub="Read every word and idiom, then test yourself with MCQs" />
      <div className="seg">
        {sections.map((s) => (
          <button key={s} className={section === s ? "on" : ""} onClick={() => setSection(s)}>
            {label(s)} · {counts[s]}
          </button>
        ))}
      </div>
      <div className="pad row" style={{ marginBottom: 6 }}>
        <input className="field grow" placeholder={`Search ${label(section).toLowerCase()}`} value={query} onChange={(x) => setQuery(x.target.value)} />
        <button className={`btn ${hide ? "" : "outline"}`} onClick={() => setHide(!hide)}>{hide ? "Show meanings" : "Hide meanings"}</button>
      </div>
      {section === "words" && <Grouped key="w" src="words" items={wordCards} query={query} hide={hide} L={L} />}
      {section === "idioms" && <Grouped key="i" src="idioms" items={idiomCards} query={query} hide={hide} L={L} />}
      {section === "learned" && <LearnedList items={[...wordCards, ...idiomCards, ...entryCards]} query={query} hide={hide} L={L} />}
      {section === "entries" && <Entries items={e} query={query} hide={hide} L={L} />}
    </>
  );
}

const hit = (m: MemoEntry, q: string) => {
  const s = q.trim().toLowerCase();
  return !s || m.term.toLowerCase().includes(s) || m.rows.some((r) => r.text.toLowerCase().includes(s));
};

/** Words / idioms in book order, 20 per page (Word Smart groups); a search looks through all of them. */
function Grouped({ src, items, query, hide, L }: { src: "words" | "idioms"; items: MemoEntry[]; query: string; hide: boolean; L: LearnedMap }) {
  const [g, setG] = remembered<number>(`vocab.group.${src}`, 0);
  const [deck, setDeck] = useState<{ title: string; items: MemoEntry[] } | null>(null);
  const pages = Math.max(1, Math.ceil(items.length / GROUP));
  const page = Math.min(g, pages - 1);
  if (!items.length) return <p className="muted pad">Nothing here yet.</p>;
  if (query.trim()) {
    const found = items.filter((m) => hit(m, query));
    return (
      <div className="cards">
        <div className="row" style={{ margin: "0 4px 6px" }}>
          <span className="muted small grow">{found.length} matches</span>
          {found.length > 0 && <button className="btn outline" onClick={() => setDeck({ title: `Search: ${query.trim()}`, items: found.slice(0, 100) })}>Cards</button>}
        </div>
        <div className="grid" style={{ columnGap: 16 }}>{found.slice(0, 100).map((m) => <MemoCard key={m.ref} m={m} hidden={hide} status={L[m.ref]?.status} />)}</div>
        {deck && <Flashcards title={deck.title} items={deck.items} onClose={() => setDeck(null)} />}
      </div>
    );
  }
  const shown = items.slice(page * GROUP, page * GROUP + GROUP);
  return (
    <>
      <div className="pager">
        <button className="btn outline" disabled={page === 0} onClick={() => setG(page - 1)} aria-label="Previous group">‹</button>
        <select className="field" value={page} onChange={(x) => setG(Number(x.target.value))}>
          {Array.from({ length: pages }, (_, k) => (
            <option key={k} value={k}>Group {k + 1} · {items[k * GROUP].term} – {items[Math.min(items.length, (k + 1) * GROUP) - 1].term}</option>
          ))}
        </select>
        <button className="btn outline" disabled={page >= pages - 1} onClick={() => setG(page + 1)} aria-label="Next group">›</button>
      </div>
      <div className="pad row" style={{ margin: "8px 0" }}>
        <span className="muted small grow">{page * GROUP + 1}–{page * GROUP + shown.length} of {items.length} · tap a card for more</span>
        <span className="small" style={{ fontWeight: 700, color: "var(--success)" }}>{shown.filter((m) => isLearned(L[m.ref])).length}/{shown.length} learned</span>
      </div>
      <div className="pad row" style={{ marginBottom: 8 }}>
        <button className="btn outline grow" onClick={() => {
          // learned ones go last-of-the-line: the deck starts with what isn't learned yet (all of them when everything is)
          const fresh = shown.filter((m) => !isLearned(L[m.ref]));
          setDeck({ title: `${src === "words" ? "Words" : "Idioms"} · Group ${page + 1}`, items: fresh.length ? fresh : shown });
        }}>Cards · {shown.some((m) => isLearned(L[m.ref])) && shown.some((m) => !isLearned(L[m.ref])) ? "not learned yet" : "this group"}</button>
        <button className="btn tonal grow" onClick={() => go(["quiz", "memo"], { src, g: String(page) })}>MCQ · this group</button>
      </div>
      <div className="cards grid">{shown.map((m) => <MemoCard key={m.ref} m={m} hidden={hide} status={L[m.ref]?.status} />)}</div>
      <div className="pad row" style={{ marginTop: 12 }}>
        <button className="btn outline" disabled={page === 0} onClick={() => { setG(page - 1); scrollTo(0, 0); }}>‹ Previous</button>
        <span className="grow" />
        <button className="btn" disabled={page >= pages - 1} onClick={() => { setG(page + 1); scrollTo(0, 0); }}>Next group ›</button>
      </div>
      {deck && <Flashcards title={deck.title} items={deck.items} onClose={() => setDeck(null)} />}
    </>
  );
}

/** The user's typed entries (prepositions, one-word substitutions, Bangla বিরচন) — they come from the phone backup. */
function Entries({ items, query, hide, L }: { items: import("../data/types").EntryItem[]; query: string; hide: boolean; L: LearnedMap }) {
  const [kind, setKind] = remembered<string>("vocab.kind", "");
  const [deck, setDeck] = useState(false);
  const kinds = ENTRY_KINDS.filter((d) => items.some((e) => e.kind === d.kind));
  const list = items.filter((e) => !kind || e.kind === kind).map(typedEntry).filter((m) => hit(m, query));
  return (
    <>
      <p className="muted small pad" style={{ margin: "0 0 6px" }}>Typed in the phone app's daily tasks (prepositions, one-word substitutions, Bangla বিরচন); they arrive with the phone backup.</p>
      <div className="chips">
        <button className={`chip ${!kind ? "on" : ""}`} onClick={() => setKind("")}>All · {items.length}</button>
        {kinds.map((d) => <button key={d.kind} className={`chip ${kind === d.kind ? "on" : ""}`} onClick={() => setKind(d.kind)}>{d.name} · {items.filter((e) => e.kind === d.kind).length}</button>)}
      </div>
      <div className="pad row" style={{ marginBottom: 8 }}>
        <span className="muted small grow">{list.length} entries{kind ? ` · ${entryKind(kind).name}` : ""}</span>
        <button className="btn outline" disabled={list.length === 0} onClick={() => setDeck(true)}>Cards</button>
        <button className="btn tonal" disabled={list.length === 0} onClick={() => go(["quiz", "memo"], { src: "entries", kind })}>MCQ · {kind ? "this kind" : "all"}</button>
      </div>
      <div className="cards grid">{list.map((m) => <MemoCard key={m.ref} m={m} hidden={hide} status={L[m.ref]?.status} />)}</div>
      {deck && <Flashcards title={kind ? entryKind(kind).name : "My entries"} items={list} onClose={() => setDeck(false)} />}
    </>
  );
}

/** Everything flashcard practice marked learned (Easy) or mastered (Easy on 3 different days), newest first. */
function LearnedList({ items, query, hide, L }: { items: MemoEntry[]; query: string; hide: boolean; L: LearnedMap }) {
  const [st, setSt] = remembered<string>("vocab.learnedFilter", "");
  const [deck, setDeck] = useState(false);
  const all = items.filter((m) => isLearned(L[m.ref])).sort((a, b) => (L[b.ref].at ?? "").localeCompare(L[a.ref].at ?? ""));
  const n = (x: string) => all.filter((m) => L[m.ref].status === x).length;
  const list = all.filter((m) => (!st || L[m.ref].status === st) && hit(m, query));
  if (!all.length) return (
    <div className="pad">
      <p>Nothing learned yet.</p>
      <p className="muted small">Open <b>Words</b> or <b>Idioms</b>, tap <b>Cards · this group</b> and rate a card <b>Easy</b> — it is saved here as
        <b> learned ✓</b>. Easy on {MASTERED_DAYS} different days makes it <b>mastered ★</b>; "Again" puts it back to learning. Your learned words
        travel with the backup (Settings → Phone ⇄ web).</p>
    </div>
  );
  return (
    <>
      <div className="chips">
        <button className={`chip ${!st ? "on" : ""}`} onClick={() => setSt("")}>All · {all.length}</button>
        <button className={`chip ${st === "learned" ? "on" : ""}`} onClick={() => setSt("learned")}>✓ Learned · {n("learned")}</button>
        <button className={`chip ${st === "mastered" ? "on" : ""}`} onClick={() => setSt("mastered")}>★ Mastered · {n("mastered")}</button>
      </div>
      <div className="pad row" style={{ marginBottom: 8 }}>
        <span className="muted small grow">{list.length} cards · revise them so they become mastered</span>
        <button className="btn outline" disabled={!list.length} onClick={() => setDeck(true)}>Cards</button>
        <button className="btn tonal" disabled={!list.length} onClick={() => go(["quiz", "memo"], { src: "learned", st })}>MCQ</button>
      </div>
      <div className="cards grid">{list.map((m) => <MemoCard key={m.ref} m={m} hidden={hide} status={L[m.ref].status} />)}</div>
      {deck && <Flashcards title={st === "mastered" ? "Mastered" : st === "learned" ? "Learned" : "Learned & mastered"} items={list} onClose={() => setDeck(false)} />}
    </>
  );
}
