import { Fragment, useState, type ReactNode } from "react";
import { show } from "../core/bn";
import { LETTERS } from "../core/srs";

/** Content text with "<u>…</u>" marks (underlined words in the book) — rendered as elements, never as HTML. */
export function Marked({ text }: { text: string }) {
  const parts = show(text).split(/<u>([\s\S]*?)<\/u>/);
  return <>{parts.map((p, i) => (i % 2 ? <u key={i} className="mark">{p}</u> : <Fragment key={i}>{p}</Fragment>))}</>;
}
export const unmarked = (t: string) => show(t.replaceAll("<u>", "").replaceAll("</u>", ""));

/**
 * One MCQ answered by tapping an option: right/wrong, the correct option and the explanation appear at once.
 * Doubtful questions (needsCorrection) open in "fix" mode: the tapped option is saved as the answer (onCorrect).
 */
export function McqCard(p: {
  question: string; options: string[]; answer: string; explanation: string; header?: string; footer?: string;
  revealAll?: boolean; needsCorrection?: boolean; corrected?: boolean;
  onCorrect?: (answer: string) => void; onEdit?: (q: string, options: string[], answer: string) => void;
  onAnswer?: (chosen: string, right: boolean) => void; note?: ReactNode;
}) {
  const [chosen, setChosen] = useState<string | null>(null);
  const [shown, setShown] = useState(false);
  const [editing, setEditing] = useState(false);
  const [dialog, setDialog] = useState(false);
  const fixMode = !!p.onCorrect && (!!p.needsCorrection || editing);
  const reveal = !fixMode && (!!p.revealAll || chosen != null || shown);
  return (
    <div className="card" style={{ margin: "6px 3px 9px 0" }}>
      {p.header && <div className="mcq-head">{show(p.header)}</div>}
      {fixMode && (
        <div className="fixbox">
          <b>{editing ? "Change answer" : "Needs correction"}</b>
          <div>Book / current answer: <Marked text={p.answer} /></div>
          {p.explanation && <div className="muted"><Marked text={p.explanation} /></div>}
          <div className="muted small">Check it and tap the right option — it is saved as the answer. If no option is right, two are, or a word is wrong, use "Edit question/options".</div>
        </div>
      )}
      <div className="mcq-q"><Marked text={p.question} /></div>
      {p.options.map((opt, i) => {
        const isChosen = !fixMode && chosen === opt;
        const right = reveal && opt === p.answer;
        const cls = fixMode && opt === p.answer ? "current" : right ? "right" : isChosen ? "wrong" : "";
        return (
          <button key={i} className={`opt ${cls}`} disabled={!fixMode && reveal}
            onClick={() => {
              if (fixMode) { setEditing(false); p.onCorrect?.(opt); }
              else { setChosen(opt); p.onAnswer?.(opt, opt === p.answer); }
            }}>
            <span className="letter">{LETTERS[i] ?? i + 1}.</span>
            <span className="grow"><Marked text={opt} /></span>
            {right ? <b className="ok">✓</b> : isChosen ? <b className="bad">✗</b> : null}
          </button>
        );
      })}
      {fixMode ? (
        <div className="row" style={{ justifyContent: "flex-end" }}>
          {p.onEdit && <button className="btn text" onClick={() => setDialog(true)}>Edit question/options</button>}
          {editing && <button className="btn text" onClick={() => setEditing(false)}>Cancel</button>}
        </div>
      ) : !reveal ? (
        <div className="row" style={{ justifyContent: "flex-end" }}>
          <button className="btn text" onClick={() => setShown(true)}>{p.options.length ? "Reveal without answering" : "Show answer"}</button>
        </div>
      ) : (
        <div style={{ marginTop: 6 }}>
          {chosen == null ? (p.options.length === 0 && <div className="ok"><Marked text={`Answer: ${p.answer}`} /></div>)
            : chosen === p.answer ? <b className="ok">Correct!</b>
            : <b className="bad"><Marked text={`Wrong — right answer: ${p.answer}`} /></b>}
          {p.explanation && <div className="muted small" style={{ marginTop: 2 }}><Marked text={p.explanation} /></div>}
          {p.footer && <div className="muted small">{show(p.footer)}</div>}
        </div>
      )}
      {p.corrected && !fixMode && (
        <div className="row">
          <span className="ok small grow">✓ Your verified answer</span>
          {p.onCorrect && <button className="btn text" onClick={() => setEditing(true)}>Change</button>}
        </div>
      )}
      {p.note}
      {dialog && p.onEdit && (
        <EditMcqDialog question={p.question} options={p.options} answer={p.answer} onClose={() => setDialog(false)}
          onSave={(q, o, a) => { setDialog(false); setEditing(false); p.onEdit!(q, o, a); }} />
      )}
    </div>
  );
}

function EditMcqDialog(p: { question: string; options: string[]; answer: string; onClose: () => void; onSave: (q: string, o: string[], a: string) => void }) {
  const [q, setQ] = useState(p.question);
  const [opts, setOpts] = useState([...p.options, ...Array(Math.max(0, 4 - p.options.length)).fill("")]);
  const [right, setRight] = useState(Math.max(0, p.options.indexOf(p.answer)));
  const clean = opts.map((o) => o.trim());
  const filled = clean.filter(Boolean);
  const ok = q.trim() && clean[right] && filled.length >= 2 && new Set(filled).size === filled.length;
  return (
    <div className="overlay" onClick={p.onClose}>
      <div className="dialog" onClick={(e) => e.stopPropagation()}>
        <h3>Edit question</h3>
        <label className="lbl">Question</label>
        <textarea className="field" rows={3} value={q} onChange={(e) => setQ(e.target.value)} />
        <div className="muted small" style={{ marginTop: 6 }}>Pick the right option with the circle. Text inside &lt;u&gt;…&lt;/u&gt; shows underlined.</div>
        {opts.map((o, i) => (
          <div className="row" key={i} style={{ marginTop: 6 }}>
            <input type="radio" name="right" checked={right === i} onChange={() => setRight(i)} aria-label={`Option ${LETTERS[i]} is right`} />
            <input className="field" value={o} placeholder={LETTERS[i]} onChange={(e) => setOpts(opts.map((x, j) => (j === i ? e.target.value : x)))} />
          </div>
        ))}
        <div className="row" style={{ justifyContent: "flex-end", marginTop: 12 }}>
          <button className="btn outline" onClick={p.onClose}>Cancel</button>
          <button className="btn" disabled={!ok} onClick={() => p.onSave(q.trim(), filled, clean[right])}>Save</button>
        </div>
      </div>
    </div>
  );
}
