import { useEffect, useState } from "react";
import { FlashcardSession, type Rating } from "../core/flashcards";
import { shuffled, rng } from "../core/quiz";
import { show } from "../core/bn";
import type { MemoEntry } from "../core/memo";
import { Stamp } from "./components";
import { recordRating } from "../data/learned";

const ROW_COLOR: Record<string, string> = { "বাংলা": "var(--primary)", Synonyms: "var(--success)", Antonyms: "var(--error)", Note: "var(--ink2)" };

/**
 * Full-screen deck (the phone's FlashcardDialog): front = the word, tap (or Space) flips to its rows;
 * Again / Hard / Easy (keys 1 / 2 / 3).
 */
export function Flashcards({ title, items, onClose }: { title: string; items: MemoEntry[]; onClose: () => void }) {
  const [session] = useState(() => new FlashcardSession(shuffled(items, rng(Date.now()))));
  const [, setTick] = useState(0);
  const [flipped, setFlipped] = useState(false);
  const [gained, setGained] = useState({ learned: 0, mastered: 0 });
  const card = session.current;
  const rate = (r: Rating) => {
    const c = session.current;
    if (c?.ref) recordRating(c.ref, r).then((l) => {
      if (r === "easy") setGained((g) => l.status === "mastered" ? { ...g, mastered: g.mastered + 1 } : { ...g, learned: g.learned + 1 });
    });
    session.rate(r); setFlipped(false); setTick((t) => t + 1);
  };

  useEffect(() => {
    const on = (e: KeyboardEvent) => {
      if (e.key === "Escape") onClose();
      if (!session.current) return;
      if (e.key === " " || e.key === "Enter") { e.preventDefault(); setFlipped((f) => !f); }
      else if (e.key === "1") rate("again"); else if (e.key === "2") rate("hard"); else if (e.key === "3") rate("easy");
    };
    addEventListener("keydown", on);
    document.body.style.overflow = "hidden";
    return () => { removeEventListener("keydown", on); document.body.style.overflow = ""; };
  }, []);

  return (
    <div className="deck">
      <div className="deck-inner">
        <div className="row">
          <div className="grow">
            <h2 style={{ margin: 0 }}>Flashcards</h2>
            <div className="muted small">{title}</div>
          </div>
          <button className="btn text" onClick={onClose}>Close</button>
        </div>
        {session.total > 0 && (
          <>
            <div className="progress"><div style={{ width: `${(session.done / session.total) * 100}%`, background: "var(--success)" }} /></div>
            <div className="row wrap">
              <Stamp>{session.done}/{session.total} learned</Stamp>
              {session.again > 0 && <Stamp color="var(--primary)">Again ×{session.again}</Stamp>}
              <Stamp>{session.remaining} in queue</Stamp>
            </div>
          </>
        )}
        {!card ? (
          <div className="card" style={{ marginTop: 16 }}>
            <h2>{session.total === 0 ? "No cards here yet." : "Deck done!"}</h2>
            {session.total > 0 && <p className="muted">{session.total} cards · {session.again} times "Again"</p>}
            {(gained.learned > 0 || gained.mastered > 0) && (
              <p style={{ fontWeight: 600 }}>
                Saved: <span className="ok">{gained.learned} learned ✓</span>{gained.mastered > 0 && <> · <span style={{ color: "var(--gold)" }}>{gained.mastered} mastered ★</span></>}
                <br /><span className="muted small" style={{ fontWeight: 400 }}>See them in Vocab → Learned. Easy on 3 different days = mastered.</span>
              </p>
            )}
            <button className="btn" onClick={onClose}>Finish</button>
          </div>
        ) : (
          <>
            <div className={`flip ${flipped ? "on" : ""}`} onClick={() => setFlipped(!flipped)} role="button" tabIndex={0} aria-label="Flip card">
              <div className="face front">
                <div className="fc-term">{show(card.term)}</div>
                {card.tag && <i className="tag" style={{ color: "var(--tertiary)" }}>{card.tag}</i>}
                <div className="muted small" style={{ marginTop: 12 }}>Tap or press Space to reveal</div>
              </div>
              <div className="face back">
                <div className="muted" style={{ fontWeight: 600, marginBottom: 8, textAlign: "center" }}>{show(card.term)}</div>
                <div className="rows" style={{ display: "grid", gap: 6 }}>
                  {(card.rows.length ? card.rows : [{ label: "Answer", text: card.answer }]).map((r) => (
                    <div className="mrow" key={r.label}>
                      <span className="lab">{r.label}</span>
                      <span style={{ color: ROW_COLOR[r.label], fontStyle: r.label === "Example" ? "italic" : undefined }}>{show(r.text)}</span>
                    </div>
                  ))}
                </div>
              </div>
            </div>
            <div className="row" style={{ marginTop: 12 }}>
              <button className="btn outline grow" style={{ color: "var(--error)" }} onClick={() => rate("again")}>Again <small className="kbd">1</small></button>
              <button className="btn outline grow" onClick={() => rate("hard")}>Hard <small className="kbd">2</small></button>
              <button className="btn grow" onClick={() => rate("easy")}>Easy <small className="kbd">3</small></button>
            </div>
          </>
        )}
      </div>
    </div>
  );
}
