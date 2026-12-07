import { useMemo, useState } from "react";
import { useLiveQuery } from "dexie-react-hooks";
import { db } from "../data/db";
import { graduatedList, recordTap } from "../data/exams";
import { subjectLabel } from "../data/config";
import { fromMistake } from "../core/quiz";
import { isDue, status } from "../core/srs";
import { show } from "../core/bn";
import { Card, ScreenHeader, Stamp } from "../ui/components";
import { McqCard, unmarked } from "../ui/Mcq";
import { back, go } from "../ui/router";
import type { MistakeItem } from "../data/types";

/** Mistakes (from the Exams card): due-today review, weakest subjects → topics → questions (route #/mistakes/<subject>/<topic>). */
export function MistakesScreen({ subject, topic }: { subject?: string; topic?: string }) {
  const all = useLiveQuery(() => db.mistakes.toArray(), [], [] as MistakeItem[]);
  const graduated = useLiveQuery(async () => (await graduatedList()).length, [], 0);
  // the list order is fixed when the screen opens, so answering (which changes due/streak) never makes rows jump
  const [now] = useState(Date.now());
  const due = all.filter((m) => m.options.length >= 2 && isDue(m, now)).length;
  const fresh = all.filter((m) => status(m) === "New").length;
  const mastered = all.filter((m) => status(m) === "Mastered").length;

  if (subject && topic) return <TopicList all={all} subject={subject} topic={topic} />;
  const groups = subject ? group(all.filter((m) => m.subject === subject), (m) => m.topic.trim() || "Other") : group(all, (m) => m.subject);
  const max = Math.max(1, ...groups.map((g) => g[1].length));
  return (
    <>
      <ScreenHeader title={subject ? show(subjectLabel(subject)) : "Mistakes"} sub={subject ? undefined : `${all.length} questions`} onBack={back} />
      {!subject && (
        <Card>
          <h3>Due today {due} · new {fresh} · mastered {mastered}</h3>
          <div className="ok small" style={{ fontWeight: 600 }}>Moved to Exam Bank: {graduated}</div>
          <div className="muted small">Intervals: 1, 1, 3, 7, 21 days · right on 3 different days → moves to the Exam Bank. Same-day repeats count once; a later wrong answer brings it back.</div>
          <button className="btn" style={{ marginTop: 8 }} disabled={due === 0} onClick={() => go(["quiz", "review"])}>Start review</button>
        </Card>
      )}
      {all.length === 0 && <p className="muted pad">No mistakes yet — wrong answers in the question bank and exams collect here.</p>}
      {!subject && groups.length > 0 && <h3 style={{ padding: "8px 20px 0", margin: 0 }}>Weakest subjects</h3>}
      <div className="list-rows">{groups.map(([name, list]) => {
        const d = list.filter((m) => m.options.length >= 2 && isDue(m, now)).length;
        return (
          <button key={name} className="list-row" style={{ display: "block", padding: "10px 20px" }}
            onClick={() => go(subject ? ["mistakes", subject, name] : ["mistakes", name])}>
            <div className="row"><b className="grow">{show(subject ? name : subjectLabel(name))}</b><span className="bad small" style={{ fontWeight: 700 }}>{list.length} mistakes</span></div>
            <div className="progress"><div style={{ width: `${(list.length / max) * 100}%`, background: "var(--error)" }} /></div>
            {d > 0 && <div className="muted small">{d} due today</div>}
          </button>
        );
      })}</div>
    </>
  );
}

function group(list: MistakeItem[], key: (m: MistakeItem) => string): [string, MistakeItem[]][] {
  const m = new Map<string, MistakeItem[]>();
  list.forEach((x) => m.set(key(x), [...(m.get(key(x)) ?? []), x]));
  return [...m].sort((a, b) => b[1].length - a[1].length);
}

function TopicList({ all, subject, topic }: { all: MistakeItem[]; subject: string; topic: string }) {
  const [showAll, setShowAll] = useState(false);
  // the ids are fixed once; rows that graduate (deleted) simply disappear
  const ids = useMemo(() => all.filter((m) => m.subject === subject && (m.topic.trim() || "Other") === topic)
    .sort((a, b) => b.addedAt.localeCompare(a.addedAt)).map((m) => m.id), [subject, topic, all.length]);
  const byId = new Map(all.map((m) => [m.id, m]));
  return (
    <>
      <ScreenHeader title={show(`${subjectLabel(subject)} › ${topic}`)} onBack={back} />
      <div className="pad row">
        <span className="muted small grow">Tapping an option counts as a review</span>
        <button className="btn outline" onClick={() => setShowAll(!showAll)}>{showAll ? "Hide answers" : "Show all answers"}</button>
      </div>
      <div className="pad grid wide-cells" style={{ columnGap: 16 }}>
        {ids.map((id) => byId.get(id)).filter((m): m is MistakeItem => !!m).map((m) => {
          const st = status(m);
          return (
            <McqCard key={m.id} question={m.question} options={m.options} answer={m.answer} explanation={m.explanation}
              footer={[m.source, m.answerSource].filter((x) => x.trim()).join(" · ")} revealAll={showAll}
              onAnswer={(chosen) => recordTap(fromMistake(m), chosen, "Mistakes")}
              note={
                <div className="row wrap" style={{ marginTop: 6 }}>
                  <Stamp color={st === "Mastered" ? "var(--success)" : st === "New" ? "var(--primary)" : "var(--tertiary)"}>{st}</Stamp>
                  {m.wrongCount > 1 && <span className="bad small">wrong ×{m.wrongCount}</span>}
                  {showAll && m.myAnswer && m.myAnswer !== m.answer && <span className="muted small">your earlier answer: {unmarked(m.myAnswer)}</span>}
                </div>
              } />
          );
        })}
      </div>
    </>
  );
}
