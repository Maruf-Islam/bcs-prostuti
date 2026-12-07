import { useEffect, useMemo, useState } from "react";
import { config, subjectLabel } from "../data/config";
import { ALL_TOPICS, entries, examLabel, matches, search, setCorrection, Sources, useBankVersion, type Entry } from "../data/bank";
import { recordTap } from "../data/exams";
import { fromQuestion } from "../core/quiz";
import { show } from "../core/bn";
import { Loading, ScreenHeader } from "../ui/components";
import { McqCard } from "../ui/Mcq";
import { back, go } from "../ui/router";
import type { Question } from "../data/types";

/** Question bank: exam → subject → topic → questions (route #/bank/<exam>/<subject>/<topic>). */
export function BankScreen({ exam, subject, topic }: { exam: string; subject?: string; topic?: string }) {
  const v = useBankVersion();
  const [all, setAll] = useState<Entry[] | null>(null);
  useEffect(() => { entries().then(setAll); }, [v]);
  const title = [examLabel(exam), subject && subjectLabel(subject), topic && topic !== ALL_TOPICS ? topic : null].filter(Boolean).join(" › ");
  if (!all) return <><ScreenHeader title={show(title)} onBack={back} /><Loading /></>;
  const inExam = all.filter((e) => matches(e, exam));
  if (!subject) return <Subjects exam={exam} title={title} list={inExam} all={all} />;
  const inSubject = inExam.filter((e) => e.q.subject === subject);
  if (!topic) return <Topics exam={exam} subject={subject} title={title} list={inSubject} />;
  const qs = (topic === ALL_TOPICS ? inSubject : inSubject.filter((e) => e.q.topic === topic));
  return <Questions exam={exam} subject={subject} topic={topic} title={title} list={qs} />;
}

function Subjects({ exam, title, list, all }: { exam: string; title: string; list: Entry[]; all: Entry[] }) {
  const [query, setQuery] = useState("");
  const [found, setFound] = useState<Question[] | null>(null);
  useEffect(() => {
    const t = setTimeout(() => setFound(query.trim().length >= 2 ? search(all, query, exam) : null), 300);
    return () => clearTimeout(t);
  }, [query, all, exam]);
  const groups = useMemo(() => {
    const n = new Map<string, number>();
    list.forEach((e) => n.set(e.q.subject, (n.get(e.q.subject) ?? 0) + 1));
    const known = config.subjects.map((s) => [s.name, n.get(s.name) ?? 0] as const).filter(([, c]) => c > 0);
    const other = [...n].filter(([s]) => !config.subjects.some((x) => x.name === s));
    return [...known, ...other];
  }, [list]);
  return (
    <>
      <ScreenHeader title={show(title)} onBack={back} />
      <div className="pad"><input className="field" placeholder="Search all questions (Bangla or English)" value={query} onChange={(e) => setQuery(e.target.value)} /></div>
      {found ? (
        <div className="pad">
          <div className="muted small" style={{ margin: "6px 4px" }}>{found.length >= 200 ? "First 200 matches" : `${found.length} matches`}</div>
          <div className="grid wide-cells" style={{ columnGap: 16 }}>{found.map((q) => <BankMcq key={q.id} q={q} header={`${subjectLabel(q.subject)} · ${q.source}`} />)}</div>
        </div>
      ) : groups.length === 0 ? <p className="muted pad">No questions here yet.</p> : <div className="list-rows">{groups.map(([name, n]) => (
        <button key={name} className="list-row" onClick={() => go(["bank", exam, name])}>
          <span className="grow">{show(subjectLabel(name))}</span><span className="n">{n}</span>
        </button>
      ))}</div>}
    </>
  );
}

function Topics({ exam, subject, title, list }: { exam: string; subject: string; title: string; list: Entry[] }) {
  const groups = useMemo(() => {
    const n = new Map<string, number>();
    list.forEach((e) => { const t = e.q.topic.trim() || "অন্যান্য"; n.set(t, (n.get(t) ?? 0) + 1); });
    return [[ALL_TOPICS, list.length] as const, ...[...n].sort((a, b) => b[1] - a[1])];
  }, [list]);
  return (
    <>
      <ScreenHeader title={show(title)} onBack={back} />
      <div className="list-rows">{groups.map(([name, n]) => (
        <button key={name} className="list-row" onClick={() => go(["bank", exam, subject, name])}>
          <span className="grow">{show(name)}</span><span className="n">{n}</span>
        </button>
      ))}</div>
    </>
  );
}

function Questions({ exam, subject, topic, title, list }: { exam: string; subject: string; topic: string; title: string; list: Entry[] }) {
  const [bcs, setBcs] = useState<number | null>(null);
  const [showAll, setShowAll] = useState(false);
  const [tally, setTally] = useState({ r: 0, w: 0 });
  const sorted = useMemo(() => list.slice().sort((a, b) =>
    (Math.max(b.q.bcs ?? 0, ...Sources.bcsNumbers(null, b.q.source)) - Math.max(a.q.bcs ?? 0, ...Sources.bcsNumbers(null, a.q.source))) || a.q.id.localeCompare(b.q.id)), [list]);
  const numbers = useMemo(() => [...new Set(sorted.flatMap((e) => Sources.bcsNumbers(e.q.bcs, e.q.source)))].sort((a, b) => b - a), [sorted]);
  const shown = sorted.filter((e) => bcs == null || Sources.bcsNumbers(e.q.bcs, e.q.source).includes(bcs));
  return (
    <>
      <ScreenHeader title={show(title)} onBack={back} />
      <div className="pad">
        <div style={{ fontWeight: 600 }}>{shown.length} questions</div>
        <div className="muted small">{tally.r + tally.w === 0 ? "Tap an option to check your answer" : `Right ${tally.r} · wrong ${tally.w} (wrong ones go to Mistakes)`}</div>
        <div className="row wrap" style={{ marginTop: 8 }}>
          <button className="btn tonal" disabled={!shown.length} onClick={() => go(["quiz", "practice"], { exam, subject, topic })}>Practise this topic</button>
          <button className="btn outline" onClick={() => setShowAll(!showAll)}>{showAll ? "Hide answers" : "Show all answers"}</button>
        </div>
      </div>
      {numbers.length > 1 && (
        <div className="chips">
          <button className={`chip ${bcs == null ? "on" : ""}`} onClick={() => setBcs(null)}>All</button>
          {numbers.map((n) => <button key={n} className={`chip ${bcs === n ? "on" : ""}`} onClick={() => setBcs(n)}>{n}th</button>)}
        </div>
      )}
      <div className="pad grid wide-cells" style={{ columnGap: 16 }}>
        {shown.map((e) => (
          <BankMcq key={e.q.id} q={e.q} corrected={e.corrected} revealAll={showAll} header={e.q.source}
            onTally={(right) => setTally((t) => (right ? { ...t, r: t.r + 1 } : { ...t, w: t.w + 1 }))} />
        ))}
      </div>
    </>
  );
}

function BankMcq({ q, header, corrected, revealAll, onTally }: { q: Question; header: string; corrected?: boolean; revealAll?: boolean; onTally?: (right: boolean) => void }) {
  return (
    <McqCard question={q.question} options={q.options} answer={q.answer} explanation={q.explanation} header={header}
      footer={q.answerSource} revealAll={revealAll} needsCorrection={q.confidence === "low"} corrected={corrected}
      onCorrect={(a) => setCorrection(q.id, a)} onEdit={(nq, no, na) => setCorrection(q.id, na, nq, no)}
      onAnswer={(chosen, right) => { onTally?.(right); recordTap(fromQuestion(q), chosen, "Question bank"); }} />
  );
}
