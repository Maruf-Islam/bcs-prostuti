import { useEffect, useRef, useState } from "react";
import { importFile } from "../data/importer";
import { useLiveQuery } from "dexie-react-hooks";
import { db } from "../data/db";
import { ALL, FIX, counts, entries, examLabel, useBankVersion } from "../data/bank";
import { isDue } from "../core/srs";
import { date, show } from "../core/bn";
import { fromEpochDay, epochDay } from "../core/day";
import { fmtNet, modeLabel } from "../core/quiz";
import { Card, ScreenHeader } from "../ui/components";
import { go } from "../ui/router";
import type { ExamAttempt } from "../data/types";

const BANKS = [ALL, "bcs", "petrobangla", "bcic", FIX];

export function ExamsScreen() {
  const v = useBankVersion();
  const [banks, setBanks] = useState<Record<string, number> | null>(null);
  useEffect(() => { entries().then((es) => setBanks(counts(es, BANKS))); }, [v]);
  const mistakes = useLiveQuery(async () => {
    const all = await db.mistakes.toArray();
    const now = Date.now();
    return { n: all.length, due: all.filter((m) => m.options.length >= 2 && isDue(m, now)).length };
  }, [], { n: 0, due: 0 });
  const attempts = useLiveQuery(() => db.exams.orderBy("id").toArray(), [], [] as ExamAttempt[]);
  const finished = attempts.filter((a) => a.finishedAt != null);

  return (
    <>
      <ScreenHeader title="Exams" sub="Question bank, mistakes, custom and weekly exams" />
      <div className="grid">
      <Card>
        <div className="row">
          <div className="grow">
            <h2>Mistakes</h2>
            <div className="small" style={{ color: mistakes.due > 0 ? "var(--error)" : "var(--ink2)" }}>
              {mistakes.n === 0 ? "Wrong answers are collected here for review" : `${mistakes.n} questions · ${mistakes.due} due today`}
            </div>
          </div>
          <button className={`btn ${mistakes.due > 0 ? "" : "outline"}`} onClick={() => go(["mistakes"])}>{mistakes.due > 0 ? "Review" : "Open"}</button>
        </div>
      </Card>
      <Card>
        <div className="row">
          <div className="grow">
            <h2>Custom exam</h2>
            <div className="muted small">Pick the number of questions, subjects and topics</div>
          </div>
          <button className="btn" onClick={() => go(["custom"])}>Start</button>
        </div>
      </Card>
      <Card>
        <h2>Question Bank</h2>
        <div className="muted small">Exam → subject → topic, with answers and explanations</div>
        <div className="bank-btns">
          {BANKS.filter((b) => b !== FIX || (banks?.[FIX] ?? 0) > 0).map((b) => (
            <button key={b} className="btn tonal" onClick={() => go(["bank", b])}>
              {examLabel(b)}<small>{banks ? banks[b] : "…"}</small>
            </button>
          ))}
        </div>
        <ImportRow />
      </Card>
      </div>
      {finished.length > 1 && (
        <Card>
          <h3 style={{ color: "var(--primary)" }}>Score trend</h3>
          <Trend points={finished.slice(-20).map((a) => (a.total ? Math.max(0, (a.score / a.total) * 100) : 0))} />
        </Card>
      )}
      {finished.length > 0 && (
        <>
          <h3 style={{ padding: "16px 24px 4px", margin: 0, fontSize: 20 }}>Past exams</h3>
          {finished.slice().reverse().slice(0, 30).map((a) => (
            <div key={a.id} style={{ padding: "6px 24px" }}>
              <div style={{ fontWeight: 600 }}>{modeLabel(a.kind)} · {date(fromEpochDay(epochDay(a.startedAt)))}</div>
              <div className="muted small">{fmtNet(a.score)}/{a.total} · right {a.correct} · wrong {a.wrong} · skipped {a.skipped}</div>
            </div>
          ))}
        </>
      )}
    </>
  );
}

const FORMAT = `[
  {
    "question": "'মহানবী' কোন সমাস?",
    "options": ["কর্মধারয়", "তৎপুরুষ", "বহুব্রীহি", "দ্বিগু"],
    "answer": "কর্মধারয়",
    "exam": "৪৪তম বিসিএস",
    "year": "2022",
    "explanation": "মহান যে নবী = মহানবী (কর্মধারয়)।",
    "subject": "Bangla",
    "topic": "সমাস"
  }
]
• answer: the option text, or "B" / "খ" / 2
• options: ["…"] or {"A": "…", "B": "…"}
• subject, topic, explanation, year are optional —
  subject/topic are worked out from the question
• {"questions": [ … ]} works too
• a mistake-bank export (with myAnswer / wrongCount) goes to Mistakes`;

/** "+ Import questions (JSON)": one or more files; own MCQs → the bank (and the shared library), mistake exports → Mistakes. */
function ImportRow() {
  const input = useRef<HTMLInputElement>(null);
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState<string | null>(null);
  const [format, setFormat] = useState(false);
  async function pick(files: FileList | null) {
    if (!files?.length) return;
    setBusy(true);
    const lines: string[] = [];
    for (const f of Array.from(files)) lines.push(await importFile(f.name, await f.text()).catch((e) => `${f.name}: import failed (${e.message})`));
    setMsg(show(lines.join("\n")));
    setBusy(false);
    if (input.current) input.current.value = "";
  }
  return (
    <>
      <hr className="rule" />
      <div className="row">
        <button className="btn text" style={{ paddingLeft: 0 }} disabled={busy} onClick={() => input.current?.click()}>{busy ? "Importing…" : "+ Import questions (JSON)"}</button>
        <span className="grow" />
        <button className="btn text small" onClick={() => setFormat(!format)}>{format ? "Hide format" : "Format"}</button>
      </div>
      <input ref={input} type="file" accept="application/json,.json,text/plain" multiple hidden onChange={(e) => pick(e.target.files)} />
      {format && <pre className="muted small" style={{ whiteSpace: "pre-wrap", margin: 0 }}>{FORMAT}</pre>}
      {msg && <div className="msg row" style={{ marginTop: 8, whiteSpace: "pre-wrap" }}><div className="grow">{msg}</div><button className="btn text" onClick={() => setMsg(null)}>OK</button></div>}
    </>
  );
}

/** Score % of the last attempts as a small line chart. */
function Trend({ points }: { points: number[] }) {
  const w = 300, h = 90, step = points.length > 1 ? w / (points.length - 1) : w;
  const y = (p: number) => h - 6 - (p / 100) * (h - 12);
  return (
    <svg viewBox={`0 0 ${w} ${h}`} style={{ width: "100%", height: 110, marginTop: 6 }} role="img" aria-label="Score trend">
      {[0, 50, 100].map((g) => <line key={g} x1={0} x2={w} y1={y(g)} y2={y(g)} stroke="var(--outline2)" strokeWidth={0.6} />)}
      <polyline fill="none" stroke="var(--primary)" strokeWidth={2} points={points.map((p, i) => `${i * step},${y(p)}`).join(" ")} />
      {points.map((p, i) => <circle key={i} cx={i * step} cy={y(p)} r={2.6} fill="var(--primary)" />)}
    </svg>
  );
}
