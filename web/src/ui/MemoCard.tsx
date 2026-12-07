import { useState } from "react";
import { show } from "../core/bn";
import type { MemoEntry } from "../core/memo";

const ROW_COLOR: Record<string, string> = { "বাংলা": "var(--primary)", Synonyms: "var(--success)", Antonyms: "var(--error)", Note: "var(--ink2)" };

/**
 * A word / idiom / entry as a card (the phone's VocabCard): term (+ part of speech), one labelled row per fact.
 * A tap opens the rest in a bordered panel under a divider, and the open card gets an ink border.
 * [hidden] = revision mode: values behind bars until the card is tapped.
 */
export function MemoCard({ m, hidden, status }: { m: MemoEntry; hidden?: boolean; status?: string }) {
  const [open, setOpen] = useState(false);
  const [revealed, setRevealed] = useState(false);
  const covered = !!hidden && !revealed;
  const more = open && !covered && m.details.length > 0;
  const tap = () => { if (covered) setRevealed(true); else if (m.details.length) setOpen(!open); };
  return (
    <div className={`memo ${more ? "open" : ""}`} onClick={tap} role="button" tabIndex={0} onKeyDown={(e) => e.key === "Enter" && tap()}>
      <div className="row">
        <b className="term">{show(m.term)}</b>
        {m.tag && <i className="tag">{m.tag}</i>}
        {status === "learned" && <span className="badge ok" title="Learned (Easy in flashcards)">✓ learned</span>}
        {status === "mastered" && <span className="badge gold" title="Mastered (Easy on 3 different days)">★ mastered</span>}
        <span className="grow" />
        {m.details.length > 0 && !covered && <span className="muted">{open ? "▴" : "▾"}</span>}
      </div>
      <div className="rows">
        {m.rows.map((r) => (
          <div className="mrow" key={r.label}>
            <span className="lab">{r.label}</span>
            {covered ? <span className="bar">{r.text.slice(0, 30)}</span>
              : <span style={{ color: ROW_COLOR[r.label], fontStyle: r.label === "Example" ? "italic" : undefined }}>{show(r.text)}</span>}
          </div>
        ))}
      </div>
      {more && (
        <div className="more">
          {m.details.map((d) => (
            <div key={d.label}>
              <div className="dl">{d.label}</div>
              <div style={{ whiteSpace: "pre-line" }}>{show(d.text)}</div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
