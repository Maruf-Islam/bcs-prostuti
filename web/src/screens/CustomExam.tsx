import { useEffect, useMemo, useState } from "react";
import { ALL, counts, entries, examLabel, matches, type Entry } from "../data/bank";
import { config } from "../data/config";
import { allocate } from "../core/quiz";
import { show } from "../core/bn";
import { Card, Loading, ScreenHeader } from "../ui/components";
import { back, go } from "../ui/router";
import { saveCustomSpec } from "./Quiz";

const EXAMS = ["bcs", "petrobangla", "bcic", ALL];

/** Custom exam: exam source, typed count, subjects (+ optional topics); split by each subject's BCS marks. */
export function CustomExamScreen() {
  const [all, setAll] = useState<Entry[] | null>(null);
  useEffect(() => { entries().then((es) => setAll(es.filter((e) => e.q.confidence === "high"))); }, []);
  const [exam, setExam] = useState("bcs");
  const [countText, setCountText] = useState("50");
  const [picked, setPicked] = useState<Record<string, string[]>>({});
  const [open, setOpen] = useState<string | null>(null);
  const chip = useMemo(() => (all ? counts(all, EXAMS) : {}), [all]);
  const bySubject = useMemo(() => {
    const m = new Map<string, Map<string, number>>();
    (all ?? []).filter((e) => matches(e, exam)).forEach((e) => {
      const t = m.get(e.q.subject) ?? new Map<string, number>();
      t.set(e.q.topic, (t.get(e.q.topic) ?? 0) + 1); m.set(e.q.subject, t);
    });
    return m;
  }, [all, exam]);
  if (!all) return <><ScreenHeader title="Custom exam" onBack={back} /><Loading /></>;

  const total = (s: string) => [...(bySubject.get(s)?.values() ?? [])].reduce((a, b) => a + b, 0);
  const count = Math.min(Math.max(Number(countText) || 0, 0), 500);
  const available = Object.fromEntries(Object.entries(picked).map(([s, ts]) =>
    [s, ts.length === 0 ? total(s) : ts.reduce((a, t) => a + (bySubject.get(s)?.get(t) ?? 0), 0)]));
  const plan = allocate(count, Object.fromEntries(Object.keys(picked).map((s) => [s, config.subjects.find((x) => x.name === s)?.marks ?? 1])), available);
  const planned = Object.values(plan).reduce((a, b) => a + b, 0);
  const subjects = config.subjects.filter((s) => bySubject.has(s.name));
  const toggle = (s: string) => setPicked((p) => { const n = { ...p }; if (n[s]) delete n[s]; else n[s] = []; return n; });

  return (
    <>
      <ScreenHeader title="Custom exam" onBack={back} />
      <div className="pad">
        <h3 style={{ margin: "4px 0" }}>Questions from which exams?</h3>
        <div className="row wrap">
          {EXAMS.map((id) => <button key={id} className={`chip ${exam === id ? "on" : ""}`} onClick={() => setExam(id)}>{examLabel(id)} ({chip[id] ?? 0})</button>)}
        </div>
        <div className="row" style={{ margin: "12px 0" }}>
          <h3 className="grow" style={{ margin: 0 }}>Questions</h3>
          <input className="field" style={{ width: 110 }} inputMode="numeric" value={countText} onChange={(e) => setCountText(e.target.value.replace(/\D/g, "").slice(0, 3))} />
        </div>
        <div className="row">
          <h3 className="grow" style={{ margin: 0 }}>Subjects (split by BCS marks)</h3>
          <button className="btn text" onClick={() => setPicked(Object.keys(picked).length === subjects.length ? {} : Object.fromEntries(subjects.map((s) => [s.name, picked[s.name] ?? []])))}>
            {Object.keys(picked).length === subjects.length && subjects.length ? "None" : "All"}
          </button>
        </div>
      </div>
      <div className="grid">{subjects.map((s) => {
        const on = !!picked[s.name];
        const topics = [...(bySubject.get(s.name) ?? new Map())].sort((a, b) => b[1] - a[1]);
        return (
          <Card key={s.id}>
            <div className="row">
              <input type="checkbox" checked={on} onChange={() => toggle(s.name)} aria-label={s.nameEn ?? s.name} style={{ width: 20, height: 20 }} />
              <div className="grow" onClick={() => toggle(s.name)} style={{ cursor: "pointer" }}>
                <div style={{ fontWeight: 600 }}>{s.nameEn || s.name}</div>
                <div className="muted small">{s.marks} marks · {total(s.name)} questions{plan[s.name] ? ` · ${plan[s.name]} in this exam` : ""}</div>
              </div>
              {on && <button className="btn text" onClick={() => setOpen(open === s.name ? null : s.name)}>{picked[s.name].length ? `${picked[s.name].length} topics ▾` : "All topics ▾"}</button>}
            </div>
            {on && open === s.name && (
              <div className="row wrap" style={{ marginTop: 8 }}>
                {topics.map(([t, n]) => {
                  const sel = picked[s.name].includes(t);
                  return <button key={t} className={`chip ${sel ? "on" : ""}`} onClick={() => setPicked({ ...picked, [s.name]: sel ? picked[s.name].filter((x) => x !== t) : [...picked[s.name], t] })}>{show(t)} ({n})</button>;
                })}
              </div>
            )}
          </Card>
        );
      })}</div>
      <div className="pad" style={{ marginTop: 12 }}>
        <p>{Object.keys(picked).length === 0 ? "Pick at least one subject" : `${planned} questions · −0.5 per wrong${planned < count ? " (no more questions in this selection)" : ""}`}</p>
        <button className="btn block" disabled={planned === 0} onClick={() => { saveCustomSpec({ exam, count, subjects: picked }); go(["quiz", "custom"]); }}>Start exam</button>
      </div>
    </>
  );
}
