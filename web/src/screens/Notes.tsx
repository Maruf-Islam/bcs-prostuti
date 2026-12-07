import { useEffect, useMemo, useRef, useState } from "react";
import { addNote, deleteLocalNote, findDuplicate, GENERAL, localNotes, MAX_NOTE_BYTES, noteKey, titleOf } from "../data/notes";
import { config } from "../data/config";
import { useKnobs } from "../data/settings";
import { useLiveQuery } from "dexie-react-hooks";
import { listNotes, noteHtml, noteId, noteLocal, noteState, quotes, resetNote, saveNoteLocal, saveNoteState, withBridge, type NoteRow, type Quote } from "../data/notes";
import { subjectLabel } from "../data/config";
import { show } from "../core/bn";
import { shuffled, rng } from "../core/quiz";
import { Card, Loading, Message, ScreenHeader, Stamp } from "../ui/components";
import { back, go } from "../ui/router";

/** Notes tab: Study Notes (the community library's HTML notes) and Quotes. */
export function NotesScreen() {
  const [tab, setTab] = useState<"notes" | "quotes">(() => (sessionStorage.getItem("notes.tab") as "quotes") ?? "notes");
  const pick = (t: "notes" | "quotes") => { setTab(t); sessionStorage.setItem("notes.tab", t); };
  return (
    <>
      <ScreenHeader title="Notes" sub="Study notes and quotes for the written exam" />
      <div className="seg">
        <button className={tab === "notes" ? "on" : ""} onClick={() => pick("notes")}>Study Notes</button>
        <button className={tab === "quotes" ? "on" : ""} onClick={() => pick("quotes")}>Quotes</button>
      </div>
      {tab === "notes" ? <NoteList /> : <Quotes />}
    </>
  );
}

type ListedNote = NoteRow & { local?: boolean };

function NoteList() {
  const [lib, setLib] = useState<NoteRow[] | null>(null);
  const [err, setErr] = useState<string | null>(null);
  const [q, setQ] = useState("");
  const [subject, setSubject] = useState<string | null>(null);
  const [msg, setMsg] = useState<string | null>(null);
  const [pending, setPending] = useState<{ html: string; title: string } | null>(null);
  const [refresh, setRefresh] = useState(0);
  const input = useRef<HTMLInputElement>(null);
  const mine = useLiveQuery(localNotes, [], []);
  useEffect(() => {
    listNotes(false).then((l) => l.length && setLib(l));
    // offline / library unreachable: still show private notes and the Import button
    listNotes(true).then(setLib).catch((e) => { setErr(String(e.message ?? e)); setLib((l) => l ?? []); });
  }, [refresh]);
  const list: ListedNote[] | null = lib && [...mine.map((n) => ({ sha: n.sha, title: n.title, subject: n.subject, size: n.html.length, created_at: n.addedAt, local: true })), ...lib];
  const subjects = useMemo(() => [...new Set((list ?? []).map((n) => n.subject))], [lib, mine]);

  async function pick(f: File | undefined) {
    if (input.current) input.current.value = "";
    if (!f) return;
    if (f.size > MAX_NOTE_BYTES) { setMsg("That file is larger than 6 MB — too big for the shared library."); return; }
    const html = await f.text();
    if (!/<[a-z!]/i.test(html)) { setMsg("That doesn't look like an HTML file."); return; }
    const dup = await findDuplicate(await noteKey(html));
    if (dup) { setMsg(`This note already exists: “${dup}”.`); return; }
    setPending({ html, title: titleOf(html) ?? f.name.replace(/\.[^.]*$/, "") });
  }

  if (!list) return <Loading />;
  const s = q.trim().toLowerCase();
  const shown = list.filter((n) => (!subject || n.subject === subject) && (!s || n.title.toLowerCase().includes(s))).sort((a, b) => a.title.localeCompare(b.title));
  return (
    <>
      <div className="pad row">
        <input className="field grow" placeholder="Search notes" value={q} onChange={(e) => setQ(e.target.value)} />
        <button className="btn" onClick={() => input.current?.click()}>+ Import HTML</button>
      </div>
      <input ref={input} type="file" accept=".html,.htm,text/html" hidden onChange={(e) => pick(e.target.files?.[0])} />
      <Message text={msg} onClose={() => setMsg(null)} />
      {err && !lib?.length && <Message text={`Couldn't reach the shared library (${err.slice(0, 80)}) — showing notes saved in this browser.`} kind="err" />}
      {pending && <ImportNoteDialog title={pending.title} onCancel={() => setPending(null)}
        onSave={async (title, subj, share) => { const html = pending.html; setPending(null); setMsg("Saving…"); setMsg(await addNote(html, title, subj, share)); setRefresh((r) => r + 1); }} />}
      <div className="chips" style={{ paddingTop: 8 }}>
        <button className={`chip ${!subject ? "on" : ""}`} onClick={() => setSubject(null)}>All · {list.length}</button>
        {subjects.map((x) => <button key={x} className={`chip ${subject === x ? "on" : ""}`} onClick={() => setSubject(subject === x ? null : x)}>{subjectLabel(x)}</button>)}
      </div>
      {shown.length === 0 && <p className="muted pad">No notes{s ? " match" : " yet"}. Notes you import on the phone (with sharing on) show up here.</p>}
      <div className="grid">{shown.map((n) => (
        <Card key={n.sha} onClick={() => go(["note", n.sha], { t: n.title })}>
          <h3>{show(n.title)}</h3>
          <div className="row wrap" style={{ marginTop: 6 }}>
            <Stamp>{subjectLabel(n.subject)}</Stamp>
            {n.local && <Stamp color="var(--ink2)">Private · this browser</Stamp>}
            <span className="muted small grow">{Math.max(1, Math.round(n.size / 1024))} KB</span>
            {n.local && <button className="btn text small" onClick={(e) => {
              e.stopPropagation();
              if (confirm(`Delete “${n.title}” from this browser?`)) deleteLocalNote(n.sha);
            }}>Delete</button>}
          </div>
        </Card>
      ))}</div>
    </>
  );
}

/** Title + subject for a just-picked note, and whether it goes to the shared library. */
function ImportNoteDialog({ title, onSave, onCancel }: { title: string; onSave: (t: string, s: string, share: boolean) => void; onCancel: () => void }) {
  const knobs = useKnobs();
  const [t, setT] = useState(title);
  const [subj, setSubj] = useState(GENERAL);
  const [share, setShare] = useState(knobs.shareMine !== false);
  const subjects = [GENERAL, ...config.subjects.map((x) => x.name)];
  return (
    <div className="overlay" onClick={onCancel}>
      <div className="dialog" onClick={(e) => e.stopPropagation()}>
        <h3>Note details</h3>
        <label className="lbl">Title</label>
        <input className="field" value={t} onChange={(e) => setT(e.target.value)} />
        <label className="lbl">Subject</label>
        <div className="row wrap">{subjects.map((x) => <button key={x} className={`chip ${subj === x ? "on" : ""}`} onClick={() => setSubj(x)}>{x === GENERAL ? "General" : subjectLabel(x)}</button>)}</div>
        <label className="row" style={{ marginTop: 14, cursor: "pointer" }}>
          <input type="checkbox" checked={share} onChange={(e) => setShare(e.target.checked)} style={{ width: 20, height: 20 }} />
          <span className="grow"><b>Share with everyone</b><br /><span className="muted small">Goes to the shared library — you'll also see it in the phone app. The same file is never stored twice. Off = this browser only.</span></span>
        </label>
        <div className="row" style={{ justifyContent: "flex-end", marginTop: 14 }}>
          <button className="btn outline" onClick={onCancel}>Cancel</button>
          <button className="btn" disabled={!t.trim()} onClick={() => onSave(t.trim(), subj, share)}>Save</button>
        </div>
      </div>
    </div>
  );
}

/**
 * One HTML note in a sandboxed frame (scripts run, but it can't touch this app's data or sign-in). Its saved state
 * (answers, flipped cards …) goes to kv note.state.<same id as the phone>, so it travels with the backup.
 */
export function NoteViewer({ sha, title }: { sha: string; title: string }) {
  const [doc, setDoc] = useState<string | null>(null);
  const [err, setErr] = useState<string | null>(null);
  const [n, setN] = useState(0);
  const id = useRef<string>("");
  const token = useRef(Math.random().toString(36).slice(2));
  const frame = useRef<HTMLIFrameElement>(null);
  useEffect(() => {
    (async () => {
      try {
        id.current = await noteId(sha);
        const [html, state, local] = await Promise.all([noteHtml(sha), noteState(id.current), noteLocal(id.current)]);
        setDoc(withBridge(html, state, local, token.current));
      } catch (e) { setErr(String((e as Error).message ?? e)); }
    })();
  }, [sha, n]);
  useEffect(() => {
    const on = (e: MessageEvent) => {
      if (e.source !== frame.current?.contentWindow || e.data?.bcsNote !== token.current) return;
      if (e.data.t === "state") saveNoteState(id.current, e.data.v);
      else if (e.data.t === "local") saveNoteLocal(id.current, e.data.v);
    };
    addEventListener("message", on);
    return () => removeEventListener("message", on);
  }, []);
  async function reset() {
    if (!confirm("Reset this note? Your answers and progress inside it are cleared.")) return;
    await resetNote(id.current); setDoc(null); setN(n + 1);
  }
  return (
    <div style={{ display: "flex", flexDirection: "column", height: "calc(100dvh - 24px)" }}>
      <ScreenHeader title={show(title || "Note")} onBack={back} trailing={<button className="btn text" onClick={reset}>Reset</button>} />
      {err ? <Message text={err} kind="err" /> : !doc ? <Loading /> : (
        <iframe ref={frame} title={title} srcDoc={doc} sandbox="allow-scripts allow-popups allow-popups-to-escape-sandbox allow-forms allow-modals"
          style={{ flex: 1, width: "100%", border: 0, borderTop: "1.5px solid var(--ink)", background: "#fff" }} />
      )}
    </div>
  );
}

/** The quote without its own surrounding quotation marks (the card adds them). */
const bare = (t: string) => show(t.trim().replace(/^["'“”‘’«»]+|["'“”‘’«»]+$/g, ""));

function Quotes() {
  const [list, setList] = useState<Quote[] | null>(null);
  const [q, setQ] = useState("");
  const [revise, setRevise] = useState(false);
  useEffect(() => { quotes().then(setList); }, []);
  if (!list) return <Loading />;
  const s = q.trim().toLowerCase();
  const shown = list.filter((x) => !s || [x.text, x.meaning, x.author, x.topic].some((f) => f?.toLowerCase().includes(s)));
  if (revise && shown.length) return <Revise list={shown} onDone={() => setRevise(false)} />;
  return (
    <>
      <div className="pad row">
        <input className="field grow" placeholder="Search quotes" value={q} onChange={(e) => setQ(e.target.value)} />
        <button className="btn" disabled={!shown.length} onClick={() => setRevise(true)}>Revise</button>
      </div>
      <div className="muted small pad" style={{ marginTop: 6 }}>{shown.length} quotes · yours from the phone backup + the shared library</div>
      <div className="grid">{shown.map((x) => (
        <Card key={x.id}>
          <div style={{ fontSize: 17, fontStyle: "italic" }}>“{bare(x.text)}”</div>
          {x.author && <div style={{ textAlign: "right", fontWeight: 600 }}>— {show(x.author)}</div>}
          {x.meaning && <div className="muted" style={{ marginTop: 4 }}>{show(x.meaning)}</div>}
          {x.topic && <div className="small" style={{ marginTop: 6, color: "var(--secondary)", fontWeight: 600 }}>{show(x.topic)}</div>}
        </Card>
      ))}</div>
    </>
  );
}

/** Quote flashcards: see the quote, recall the meaning/author, tap to check. */
function Revise({ list, onDone }: { list: Quote[]; onDone: () => void }) {
  const [order] = useState(() => shuffled(list, rng(Date.now())));
  const [i, setI] = useState(0);
  const [open, setOpen] = useState(false);
  const x = order[i];
  return (
    <div className="pad">
      <div className="muted small">{i + 1} / {order.length}</div>
      <Card onClick={() => setOpen(true)} style={{ margin: "8px 3px 12px 0", minHeight: 180 }}>
        <div style={{ fontSize: 19, fontStyle: "italic" }}>“{bare(x.text)}”</div>
        {open ? (
          <>
            {x.author && <div style={{ textAlign: "right", fontWeight: 600 }}>— {show(x.author)}</div>}
            {x.meaning && <div style={{ marginTop: 6 }}>{show(x.meaning)}</div>}
            {x.topic && <div className="muted small" style={{ marginTop: 6 }}>{show(x.topic)}</div>}
          </>
        ) : <div className="muted small" style={{ marginTop: 12 }}>Who said it, and what does it mean? Tap to check.</div>}
      </Card>
      <div className="row">
        <button className="btn outline" onClick={onDone}>Done</button>
        <span className="grow" />
        <button className="btn" onClick={() => { if (i + 1 >= order.length) onDone(); else { setI(i + 1); setOpen(false); } }}>{i + 1 >= order.length ? "Finish" : "Next"}</button>
      </div>
    </div>
  );
}
