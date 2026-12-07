import { useEffect, useState } from "react";
import { ALL, ALL_TOPICS, entries, matches } from "../data/bank";
import { db } from "../data/db";
import { finish } from "../data/exams";
import { knobs } from "../data/settings";
import { config, subjectLabel } from "../data/config";
import { allocate, examStyle, fmtNet, fromQuestion, modeLabel, net, percent, practice, review, rng, shuffled, shuffleOptions, type QuizQuestion, type Score } from "../core/quiz";
import { isDue, LETTERS } from "../core/srs";
import { show } from "../core/bn";
import { Card, Loading, ScreenHeader } from "../ui/components";
import { Marked } from "../ui/Mcq";
import { back } from "../ui/router";
import { entries as typedEntries, GROUP, idioms, idiomEntry, typedEntry, wordEntry, words } from "../data/vocab";
import { buildMemoQuiz, short } from "../core/memo";
import { learnedMap } from "../data/learned";

/** What "Custom exam" picked: exam source, size, subject → topics (empty = all). Kept for the quiz route. */
export interface CustomSpec { exam: string; count: number; subjects: Record<string, string[]> }
const CUSTOM_KEY = "bcs.customExam";
export const saveCustomSpec = (s: CustomSpec) => sessionStorage.setItem(CUSTOM_KEY, JSON.stringify(s));

async function build(mode: string, q: URLSearchParams): Promise<QuizQuestion[]> {
  const rnd = rng(Date.now());
  if (mode === "memo") return buildMemo(q, rnd);
  if (mode === "review") {
    const k = await knobs();
    const now = Date.now();
    const due = (await db.mistakes.toArray()).filter((m) => isDue(m, now));
    return review(due, Math.max(Number(k.mistakeReviewPerDay ?? 20), 5), rnd);
  }
  const es = (await entries()).filter((e) => e.q.confidence === "high");
  if (mode === "custom") {
    let spec: CustomSpec | null = null;
    try { spec = JSON.parse(sessionStorage.getItem(CUSTOM_KEY) ?? "null"); } catch { /* none */ }
    if (!spec) return [];
    const metas = es.filter((e) => matches(e, spec!.exam) && spec!.subjects[e.q.subject] && (spec!.subjects[e.q.subject].length === 0 || spec!.subjects[e.q.subject].includes(e.q.topic)));
    const by = new Map<string, typeof metas>();
    metas.forEach((e) => by.set(e.q.subject, [...(by.get(e.q.subject) ?? []), e]));
    const marks = Object.fromEntries(Object.keys(spec.subjects).map((s) => [s, config.subjects.find((x) => x.name === s)?.marks ?? 1]));
    const plan = allocate(spec.count, marks, Object.fromEntries([...by].map(([s, l]) => [s, l.length])));
    const picked = Object.entries(plan).flatMap(([s, k]) => shuffled(by.get(s)!, rnd).slice(0, k).map((e) => e.q)).filter((x) => x.options.length >= 2);
    return shuffled(picked, rnd).map((x) => shuffleOptions(fromQuestion(x), rnd));
  }
  const exam = q.get("exam") ?? ALL, subject = q.get("subject"), topic = q.get("topic");
  const pool = es.filter((e) => matches(e, exam) && (!subject || e.q.subject === subject) && (!topic || topic === ALL_TOPICS || e.q.topic === topic));
  return practice(pool.map((e) => e.q), 30, rnd);
}

/** Vocab tab MCQs: one per word / idiom / entry of the chosen group (a real exam question when one matches). */
async function buildMemo(q: URLSearchParams, rnd: () => number): Promise<QuizQuestion[]> {
  const src = q.get("src");
  const [w, i, e] = await Promise.all([words(), idioms(), typedEntries()]);
  const pools: Record<string, string[]> = { vocab: w.map((x) => short(x.meaningBn)), idiom: i.map((x) => x.answer) };
  e.forEach((x) => (pools[x.kind] ??= []).push(x.answer));
  const g = Number(q.get("g") ?? 0);
  let items;
  if (src === "words") items = w.slice(g * GROUP, g * GROUP + GROUP).map(wordEntry);
  else if (src === "idioms") items = i.slice(g * GROUP, g * GROUP + GROUP).map(idiomEntry);
  else if (src === "learned") {
    const L = await learnedMap();
    const st = q.get("st");
    items = [...w.map(wordEntry), ...i.map(idiomEntry), ...e.map(typedEntry)]
      .filter((m) => L[m.ref] && (st ? L[m.ref].status === st : L[m.ref].status !== "learning"));
  }
  else items = e.filter((x) => !q.get("kind") || x.kind === q.get("kind")).map(typedEntry);
  const bank = (await entries()).filter((x) => x.q.confidence === "high").map((x) => x.q);
  return shuffled(buildMemoQuiz(items, bank, pools, rnd), rnd);
}

export function QuizScreen({ mode, query }: { mode: string; query: URLSearchParams }) {
  const [qs, setQs] = useState<QuizQuestion[] | null>(null);
  const [i, setI] = useState(0);
  const [chosen, setChosen] = useState<Record<string, string | null>>({});
  const [revealed, setRevealed] = useState(false);
  const [result, setResult] = useState<Score | null>(null);
  const [confirm, setConfirm] = useState(false);
  const [startedAt] = useState(Date.now());
  const exam = examStyle(mode);
  useEffect(() => { build(mode, query).then(setQs); }, [mode, query.toString()]);

  if (!qs) return <><ScreenHeader title={modeLabel(mode)} onBack={back} /><Loading /></>;
  if (result) return <Result title={modeLabel(mode)} qs={qs} chosen={chosen} s={result} />;
  if (!qs.length) return (
    <>
      <ScreenHeader title={modeLabel(mode)} onBack={back} />
      <Card><h3>No questions</h3><p className="muted">{mode === "review" ? "No mistakes are due today." : "No questions for this selection yet."}</p></Card>
    </>
  );

  const q = qs[i];
  const pick = chosen[q.key];
  async function submit() {
    setConfirm(false);
    setResult(await finish(mode, qs!, chosen, startedAt));
  }
  function next() { if (i >= qs!.length - 1) submit(); else { setI(i + 1); setRevealed(false); } }

  return (
    <>
      <ScreenHeader title={modeLabel(mode)} onBack={back} trailing={exam ? <Timer since={startedAt} /> : undefined} />
      <div className="pad">
        <div className="progress"><div style={{ width: `${((i + 1) / qs.length) * 100}%` }} /></div>
        <div className="muted small">Question {i + 1}/{qs.length}{exam ? ` · answered ${Object.values(chosen).filter(Boolean).length}` : ""}</div>
      </div>
      <Card>
        <div className="mcq-head">{show(`${subjectLabel(q.subject)} · ${q.topic}`)}</div>
        <div className="mcq-q" style={{ fontSize: 18 }}><Marked text={q.question} /></div>
        {q.source && <div className="muted small">{show(q.source)}</div>}
      </Card>
      <div className="pad">
        <div className="opts">{q.options.map((opt, k) => {
          const cls = revealed && opt === q.answer ? "right" : revealed && pick === opt ? "wrong" : pick === opt ? "picked" : "";
          return (
            <button key={k} className={`opt ${cls}`} disabled={revealed}
              onClick={() => { setChosen({ ...chosen, [q.key]: opt }); if (!exam) setRevealed(true); }}>
              <span className="letter">{LETTERS[k] ?? k + 1}.</span><span className="grow"><Marked text={opt} /></span>
            </button>
          );
        })}</div>
        {revealed && (
          <div style={{ marginTop: 10 }}>
            <b className={pick === q.answer ? "ok" : "bad"}>{pick === q.answer ? "Correct!" : <Marked text={`Right answer: ${q.answer}`} />}</b>
            {q.explanation && <div><Marked text={q.explanation} /></div>}
            {q.answerSource && <div className="muted small">{show(`Source: ${q.answerSource}`)}</div>}
          </div>
        )}
        <div className="row" style={{ marginTop: 16 }}>
          {exam ? (
            <>
              <button className="btn outline" disabled={i === 0} onClick={() => setI(i - 1)}>Previous</button>
              <span className="grow" />
              {i < qs.length - 1 && <button className="btn" onClick={() => setI(i + 1)}>{pick ? "Next" : "Skip"}</button>}
              <button className="btn outline" onClick={() => setConfirm(true)}>Submit</button>
            </>
          ) : (
            <>
              <span className="grow" />
              {!revealed ? <button className="btn outline" onClick={next}>Don't know / next</button>
                : <button className="btn" onClick={next}>{i >= qs.length - 1 ? "Finish" : "Next question"}</button>}
            </>
          )}
        </div>
      </div>
      {confirm && (
        <div className="overlay" onClick={() => setConfirm(false)}>
          <div className="dialog" onClick={(e) => e.stopPropagation()}>
            <h3>Submit?</h3>
            {(() => { const n = qs.filter((x) => !chosen[x.key]).length; return <p>{n > 0 ? `${n} unanswered — they count as skipped (no penalty).` : "All questions answered."}</p>; })()}
            <div className="row" style={{ justifyContent: "flex-end" }}>
              <button className="btn outline" onClick={() => setConfirm(false)}>Keep going</button>
              <button className="btn" onClick={submit}>Submit</button>
            </div>
          </div>
        </div>
      )}
    </>
  );
}

function Timer({ since }: { since: number }) {
  const [now, setNow] = useState(Date.now());
  useEffect(() => { const t = setInterval(() => setNow(Date.now()), 1000); return () => clearInterval(t); }, []);
  const s = Math.max(0, Math.floor((now - since) / 1000));
  return <b style={{ paddingRight: 12 }}>{Math.floor(s / 60)}:{String(s % 60).padStart(2, "0")}</b>;
}

function Result({ title, qs, chosen, s }: { title: string; qs: QuizQuestion[]; chosen: Record<string, string | null>; s: Score }) {
  const wrong = qs.filter((q) => chosen[q.key] && chosen[q.key] !== q.answer);
  return (
    <>
      <ScreenHeader title={title} onBack={back} />
      <Card>
        <h2>Result</h2>
        <div className="big">{fmtNet(net(s))} / {s.total} <span className="muted" style={{ fontSize: 18 }}>({percent(s)}%)</span></div>
        <div>Right {s.correct} · wrong {s.wrong} (−{fmtNet(s.wrong * 0.5)}) · skipped {s.skipped}</div>
        {s.wrong > 0 && <div className="muted small">Wrong answers were added to Mistakes.</div>}
        <div className="row" style={{ justifyContent: "flex-end" }}><button className="btn" onClick={back}>OK</button></div>
      </Card>
      {wrong.length > 0 && <h3 style={{ padding: "8px 20px 0", margin: 0 }}>What went wrong</h3>}
      <div className="grid wide-cells">{wrong.map((q) => (
        <Card key={q.key}>
          <div className="mcq-q"><Marked text={q.question} /></div>
          <div className="bad"><Marked text={`Your answer: ${chosen[q.key]}`} /></div>
          <div className="ok"><Marked text={`Right: ${q.answer}`} /></div>
          {q.explanation && <div className="small"><Marked text={q.explanation} /></div>}
        </Card>
      ))}</div>
    </>
  );
}
